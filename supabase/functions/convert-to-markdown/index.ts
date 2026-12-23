// ==============================================================================
// Lumora Edge Function: convert-to-markdown
// AI PDF/Document -> Markdown DRAFT pipeline.
//
// Contract:
//   POST /functions/v1/convert-to-markdown  { "material_id": "<uuid>" }
//   Authorization: Bearer <teacher-or-supervisor-jwt>
//
// - Verifies caller is an approved teacher assigned to the material's subject
//   (or a supervisor).
// - Marks conversion_status: queued -> processing.
// - Downloads the original file from the private `study-materials` bucket.
// - Calls the pluggable convertFileToMarkdown(fileBytes, mimeType) adapter,
//   configured purely through server-side environment secrets. No AI keys are
//   ever embedded in the Android APK.
// - Uploads the generated .md to `study-materials` and creates a SEPARATE
//   study_materials row with material_type='markdown', is_published=false,
//   conversion_status='needs_review', source_material_id=<original>.
//   The original PDF/document is kept untouched alongside the draft.
// - Never auto-publishes. The teacher must open Markdown Studio, verify, and
//   tap "Approve & Publish".
// - Returns HTTP 501 with a clean, informative JSON body when no conversion
//   provider env is configured (the Android app handles this gracefully).
// ==============================================================================

import { createClient } from "npm:@supabase/supabase-js@2";

const CORS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

const BUCKET = "study-materials";

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...CORS, "Content-Type": "application/json" },
  });
}

function env(name: string): string {
  return (Deno.env.get(name) ?? "").trim();
}

class NotConfiguredError extends Error {}

/**
 * Pluggable adapter: plug in ANY externally hosted model endpoint + secret.
 * Supported env configuration (all server-side only):
 *   AI_CONVERSION_ENDPOINT     e.g. https://api.example-ai.com/v1/convert
 *   AI_CONVERSION_API_KEY      bearer secret for that endpoint
 *   AI_CONVERSION_MODEL        optional model identifier
 *   AI_CONVERSION_TIMEOUT_MS   optional, default 120000
 *
 * Request sent to the endpoint (multipart/form-data):
 *   file: the original PDF/document bytes
 *   mime_type: original mime type
 *   model: AI_CONVERSION_MODEL (if set)
 * Expected response: either { "markdown": "..." } JSON or text/markdown body.
 */
export async function convertFileToMarkdown(
  fileBytes: Uint8Array,
  mimeType: string,
  fileName = "source.pdf",
): Promise<string> {
  const endpoint = env("AI_CONVERSION_ENDPOINT");
  const apiKey = env("AI_CONVERSION_API_KEY");
  if (!endpoint || !apiKey) {
    throw new NotConfiguredError(
      "AI conversion provider is not configured. Set AI_CONVERSION_ENDPOINT and AI_CONVERSION_API_KEY as Edge Function secrets.",
    );
  }
  const model = env("AI_CONVERSION_MODEL");
  const timeoutMs = Number(env("AI_CONVERSION_TIMEOUT_MS") || "120000");
  const form = new FormData();
  form.append(
    "file",
    new Blob([fileBytes], { type: mimeType || "application/octet-stream" }),
    fileName,
  );
  form.append("mime_type", mimeType || "application/octet-stream");
  if (model) form.append("model", model);

  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    const resp = await fetch(endpoint, {
      method: "POST",
      headers: { Authorization: `Bearer ${apiKey}` },
      body: form,
      signal: controller.signal,
    });
    if (!resp.ok) {
      const text = (await resp.text()).slice(0, 400);
      throw new Error(`Provider error HTTP ${resp.status}: ${text}`);
    }
    const contentType = resp.headers.get("content-type") || "";
    if (contentType.includes("application/json")) {
      const data = await resp.json();
      const md = typeof data?.markdown === "string"
        ? data.markdown
        : typeof data?.content === "string"
        ? data.content
        : typeof data?.result === "string"
        ? data.result
        : "";
      if (!md.trim()) throw new Error("Provider returned an empty markdown result");
      return md;
    }
    const text = await resp.text();
    if (!text.trim()) throw new Error("Provider returned an empty markdown result");
    return text;
  } finally {
    clearTimeout(timer);
  }
}

function safeName(s: string): string {
  return s.replace(/[^A-Za-z0-9._-]/g, "_").slice(0, 60) || "converted";
}

Deno.serve(async (req: Request): Promise<Response> => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: CORS });
  if (req.method !== "POST") return json({ error: "Method not allowed" }, 405);

  const supabaseUrl = env("SUPABASE_URL");
  const serviceKey = env("SUPABASE_SERVICE_ROLE_KEY");
  const anonKey = env("SUPABASE_ANON_KEY");
  if (!supabaseUrl || !serviceKey) {
    return json({ error: "Server is missing SUPABASE_URL / SUPABASE_SERVICE_ROLE_KEY" }, 500);
  }

  const authHeader = req.headers.get("Authorization") ?? "";
  const jwt = authHeader.replace(/^Bearer\s+/i, "").trim();
  if (!jwt) return json({ error: "Missing Authorization bearer token" }, 401);

  const userClient = createClient(supabaseUrl, anonKey || serviceKey, {
    global: { headers: { Authorization: `Bearer ${jwt}` } },
    auth: { persistSession: false, autoRefreshToken: false },
  });
  const { data: userData, error: userErr } = await userClient.auth.getUser();
  if (userErr || !userData?.user) return json({ error: "Invalid or expired session" }, 401);
  const userId = userData.user.id;

  let materialId = "";
  try {
    const body = await req.json();
    materialId = String(body?.material_id ?? "").trim();
  } catch {
    return json({ error: "Invalid JSON body" }, 400);
  }
  if (!materialId) return json({ error: "material_id is required" }, 400);

  const admin = createClient(supabaseUrl, serviceKey, {
    auth: { persistSession: false, autoRefreshToken: false },
  });

  // Caller profile + authorization (approved teacher assigned to subject OR supervisor)
  const { data: profile } = await admin
    .from("profiles")
    .select("id, role, approval_status")
    .eq("id", userId)
    .maybeSingle();
  if (!profile) return json({ error: "Profile not found" }, 403);
  const isSupervisor = profile.role === "supervisor" && profile.approval_status === "approved";
  const isTeacher = profile.role === "teacher" && profile.approval_status === "approved";
  if (!isSupervisor && !isTeacher) {
    return json({ error: "Only approved teachers or supervisors can convert materials" }, 403);
  }

  const { data: material, error: matErr } = await admin
    .from("study_materials")
    .select("id, subject_id, lesson_id, title, material_type, storage_path, converted_md_path, conversion_status, source_material_id")
    .eq("id", materialId)
    .maybeSingle();
  if (matErr || !material) return json({ error: "Material not found" }, 404);
  if (!["pdf", "document"].includes(material.material_type)) {
    return json({ error: "Only PDF or document materials can be converted to Markdown" }, 400);
  }
  if (!material.storage_path) {
    return json({ error: "Material has no uploaded file to convert" }, 400);
  }

  if (isTeacher) {
    const { data: assignment } = await admin
      .from("teacher_subjects")
      .select("subject_id")
      .eq("teacher_id", userId)
      .eq("subject_id", material.subject_id)
      .maybeSingle();
    if (!assignment) {
      return json({ error: "You are not assigned to this subject" }, 403);
    }
  }

  // Mark queued then processing
  await admin
    .from("study_materials")
    .update({ conversion_status: "queued", conversion_error: "" })
    .eq("id", materialId);
  await admin
    .from("study_materials")
    .update({ conversion_status: "processing" })
    .eq("id", materialId);

  try {
    // Download original bytes from private bucket
    const { data: blob, error: dlErr } = await admin.storage
      .from(BUCKET)
      .download(material.storage_path);
    if (dlErr || !blob) throw new Error(`Could not download source file: ${dlErr?.message ?? "unknown"}`);
    const fileBytes = new Uint8Array(await blob.arrayBuffer());
    const mimeType = blob.type || (material.material_type === "pdf" ? "application/pdf" : "application/octet-stream");
    const fileName = material.storage_path.split("/").pop() || `${material.id}.pdf`;

    const markdown = await convertFileToMarkdown(fileBytes, mimeType, fileName);
    const mdBytes = new TextEncoder().encode(markdown);
    const lessonSeg = material.lesson_id || "standalone";
    const mdPath = `${material.subject_id}/${lessonSeg}/${Date.now()}_${safeName(material.title)}.md`;

    const { error: upErr } = await admin.storage
      .from(BUCKET)
      .upload(mdPath, mdBytes, { contentType: "text/markdown", upsert: false });
    if (upErr) throw new Error(`Markdown upload failed: ${upErr.message}`);

    // Draft row: unpublished, needs_review, linked to original. Original untouched.
    const { data: draft, error: insErr } = await admin
      .from("study_materials")
      .insert({
        lesson_id: material.lesson_id,
        subject_id: material.subject_id,
        title: `${material.title} (AI draft)`,
        material_type: "markdown",
        storage_path: mdPath,
        note_text: markdown,
        file_size_bytes: mdBytes.length,
        is_required: false,
        is_published: false,
        converted_md_path: mdPath,
        conversion_status: "needs_review",
        conversion_error: "",
        source_material_id: material.id,
      })
      .select("id")
      .single();
    if (insErr || !draft) throw new Error(`Could not create markdown draft: ${insErr?.message ?? "unknown"}`);

    await admin
      .from("study_materials")
      .update({
        conversion_status: "needs_review",
        converted_md_path: mdPath,
        conversion_error: "",
      })
      .eq("id", materialId);

    return json({
      ok: true,
      status: "needs_review",
      draft_material_id: draft.id,
      converted_md_path: mdPath,
      message: "AI draft created. Open Markdown Studio to review and approve before publishing.",
    });
  } catch (e) {
    if (e instanceof NotConfiguredError) {
      // Revert status gracefully; nothing was converted or published.
      await admin
        .from("study_materials")
        .update({ conversion_status: "failed", conversion_error: e.message })
        .eq("id", materialId);
      return json(
        {
          ok: false,
          code: "ai_not_configured",
          error: "AI conversion is not configured on the server yet.",
          message: e.message,
          setup_doc: "AI_CONVERSION_SETUP.md",
        },
        501,
      );
    }
    const message = e instanceof Error ? e.message : String(e);
    await admin
      .from("study_materials")
      .update({ conversion_status: "failed", conversion_error: message.slice(0, 500) })
      .eq("id", materialId);
    return json({ ok: false, error: message }, 500);
  }
});
