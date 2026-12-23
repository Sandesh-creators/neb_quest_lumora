# Lumora — AI PDF → Markdown Conversion Setup

Lumora ships a **future-ready, server-side** AI conversion pipeline. The Android
app **never embeds any third-party AI API key**. All AI provider credentials
live only as Supabase Edge Function secrets.

---

## 1. Apply the database migration

Run `supabase/md_ai_migration.sql` in the Supabase SQL Editor (or `supabase db push`).
It adds to `study_materials`:

| Column | Purpose |
|---|---|
| `converted_md_path text` | storage path of generated `.md` |
| `conversion_status text` | `none \| queued \| processing \| needs_review \| approved \| failed` |
| `conversion_error text` | last failure / 501 message |
| `source_material_id uuid` | links AI draft back to original PDF/document |
| `is_published boolean` | drafts are `false`; students never see them until approved |
| `updated_at timestamptz` + trigger | offline update detection |

Also adds `file_size_bytes` / `updated_at` trigger on `lessons`, and tightens
RLS so students only read published, non-`needs_review` materials.

## 2. Deploy the Edge Function

```bash
supabase functions deploy convert-to-markdown --no-verify-jwt
```

`--no-verify-jwt` is optional; the function verifies the bearer JWT itself via
`auth.getUser()` and checks that the caller is an **approved teacher assigned to
the material's subject** or a **supervisor**.

Required automatic Supabase secrets (provided by the platform):
- `SUPABASE_URL`
- `SUPABASE_ANON_KEY`
- `SUPABASE_SERVICE_ROLE_KEY`

## 3. Configure any AI provider (server-side only)

Set the adapter's generic endpoint + secret — works with any hosted model that
accepts `multipart/form-data` (`file`, `mime_type`, `model`) and returns
`{ "markdown": "..." }` JSON or a `text/markdown` body:

```bash
supabase secrets set \
  AI_CONVERSION_ENDPOINT="https://your-provider.example/v1/convert" \
  AI_CONVERSION_API_KEY="sk-..." \
  AI_CONVERSION_MODEL="your-model-id"
# optional: AI_CONVERSION_TIMEOUT_MS=120000
```

Or plug your own provider logic directly into `convertFileToMarkdown()` in
`supabase/functions/convert-to-markdown/index.ts`.

## 4. Behaviour without configuration

If `AI_CONVERSION_ENDPOINT` / `AI_CONVERSION_API_KEY` are not set, the function
returns **HTTP 501** with a clean JSON body:

```json
{
  "ok": false,
  "code": "ai_not_configured",
  "error": "AI conversion is not configured on the server yet.",
  "message": "AI conversion provider is not configured. Set AI_CONVERSION_ENDPOINT and AI_CONVERSION_API_KEY as Edge Function secrets.",
  "setup_doc": "AI_CONVERSION_SETUP.md"
}
```

The Teacher Materials screen shows the graceful message and marks the material
`failed` with the explanation. Nothing is auto-published.

## 5. Teacher workflow (never auto-publish)

1. Teacher opens **Lessons & Materials → lesson → material**.
2. Taps **Convert to Markdown (AI Draft)** on a PDF/document.
3. Status chip progresses: `Not Converted → Queued → Processing → Needs Review`.
4. Original PDF remains visible and untouched.
5. Teacher opens the AI draft in **Markdown Studio** (`Needs Review` badge),
   verifies/edits content, then taps **Approve & Publish**.
6. Draft `is_published=true`, `conversion_status='approved'`; source material is
   marked `approved`. Students now see the `.md` and can download it offline.

## 6. API contract

```
POST /functions/v1/convert-to-markdown
Authorization: Bearer <teacher/supervisor access token>
Content-Type: application/json

{ "material_id": "<study_materials.id>" }
```

Success `200`:
```json
{
  "ok": true,
  "status": "needs_review",
  "draft_material_id": "…",
  "converted_md_path": "…",
  "message": "AI draft created. Open Markdown Studio to review and approve before publishing."
}
```
