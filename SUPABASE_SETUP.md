# Lumora — Supabase Setup Guide

Lumora (package `com.lumora.learning`) stores all school data in Supabase and talks to it over
HTTPS REST (`/auth/v1`, `/rest/v1`, `/storage/v1`) using `HttpURLConnection` + `org.json`.
No SQL passwords or service-role keys are ever embedded in the Android app: the app only uses
the project URL + **anon/public** key, and access is enforced by Row Level Security (RLS).

## 1. Create the Supabase project

1. Create a project at <https://supabase.com/dashboard>.
2. Open **Project Settings → API** and note:
   - **Project URL** (e.g. `https://abcd1234.supabase.co`)
   - **anon / public** API key (never use the `service_role` key in the app)
3. In **Authentication → Providers → Email**, keep Email enabled.
   - For quick classroom testing you may turn **Confirm email** off so student sign-up returns a
     session immediately. With confirmation on, users must confirm their email before login.

## 2. Run the SQL files (in this order)

Open **SQL Editor → New query** and run each file from the `supabase/` folder in order:

| Order | File | Purpose |
|-------|------|---------|
| 1 | `supabase/schema.sql` | Tables: `profiles`, `subjects`, `teacher_subject_requests`, `teacher_subjects`, `lessons`, `study_materials`, `questions`, `lesson_progress`, `quiz_attempts`, `assignments`, `assignment_submissions`, `announcements`; indexes; signup trigger `handle_new_user()`. |
| 2 | `supabase/rls_policies.sql` | Row Level Security policies + helper functions (`current_profile`, `is_role`, `is_approved_teacher_for`, `is_supervisor`, `teacher_can_read_student`). |
| 3 | `supabase/storage.sql` | Creates the **private** storage bucket `study-materials` and its storage policies (teachers upload only under their assigned subject folder; authenticated users read; uploader/supervisor delete). |
| 4 | `supabase/seed_questions.sql` | Seeds 4 subjects (Physics, Mathematics, Chemistry, Biology), 4 starter lessons (Heat And Thermodynamics, Calculus, Benzene Reactions, Cell), required + optional study materials, 109 NEB-style questions (33 + 33 + 33 + 10 Biology) and a welcome announcement. Safe to re-run (deterministic UUIDs, upsert). |

The bucket `study-materials` is created by `storage.sql`; you can verify it under **Storage**.
It stays **private** — the app downloads files with the logged-in user's JWT.

> Order matters: `schema.sql` must exist before `rls_policies.sql` and `seed_questions.sql`.

### What the schema/RLS enforces

- **Student**: reads active subjects, published lessons, materials of published lessons, active
  questions, assignments, announcements; writes only their own `lesson_progress`,
  `quiz_attempts` and `assignment_submissions`.
- **Teacher**: must be `role = 'teacher'` and `approval_status = 'approved'`; can read/write
  lessons, materials, questions, assignments and notices only for subjects assigned in
  `teacher_subjects`. Pending/rejected/suspended teachers have no write access and the app shows
  a clean status screen with no workspace access.
- **Supervisor**: `role = 'supervisor'` + `approval_status = 'approved'`; full access to profiles,
  subjects, teacher assignments, announcements, etc.
- The signup trigger only allows self-registration as `student` or `teacher` (teacher starts as
  `pending`), so nobody can self-promote to supervisor via metadata.

## 3. Create the first supervisor

The Supervisor tab has **login only** — no public signup. Bootstrap the first supervisor manually:

1. Go to **Authentication → Users → Add user → Create new user**. Enter email + password and
   enable **Auto Confirm User** (or confirm via email). Copy the created user's UUID if you like.
2. In **SQL Editor** run (replace the email/name):

```sql
insert into public.profiles (id, full_name, email, role, approval_status)
select id, 'School Supervisor', email, 'supervisor', 'approved'
from auth.users
where email = 'supervisor@yourschool.edu'
on conflict (id) do update
  set role = 'supervisor',
      approval_status = 'approved',
      full_name = excluded.full_name;
```

The signup trigger creates a default `student` profile row for the new auth user; the statement
above promotes that row to an approved supervisor. You can repeat this for additional supervisors.

### Signup error: "Database error saving new user"

Supabase returns this when the `auth.users` signup trigger (`public.handle_new_user()`) raises
an exception. Run `supabase/fix_signup_trigger.sql` once in **SQL Editor** — it is idempotent,
hardens the trigger (explicit `search_path`, safe subject lookup, saves `section`, explicit
types), ensures the profile columns exist, and prints the active trigger for verification.
Fresh projects using the updated `schema.sql` already contain this fix.

## 4. Configure the Android app

1. Copy the template and fill in your project values:

   ```bash
   cp local.properties.example local.properties
   ```

   ```properties
   sdk.dir=/home/sandesh/android-sdk
   SUPABASE_URL=https://YOUR-PROJECT.supabase.co
   SUPABASE_ANON_KEY=YOUR_ANON_PUBLIC_KEY_HERE
   ```

   `local.properties` is git-ignored/local only — never commit real keys.
   The values are compiled into `BuildConfig.SUPABASE_URL` / `BuildConfig.SUPABASE_ANON_KEY`.
2. Build with Gradle 8.7:

   ```bash
   export ANDROID_SDK_ROOT=/home/sandesh/android-sdk
   export PATH=/home/sandesh/tools/gradle-8.7/bin:$PATH
   gradle :app:assembleDebug --no-daemon
   ```
3. Install the APK (`app/build/outputs/apk/debug/app-debug.apk`).

If `SUPABASE_URL` is left as the placeholder, the app runs in **offline preview mode** using
bundled content + local cache (no live accounts); student login/signup, lessons, readers and
quizzes still work locally so the UI can be demonstrated without a backend.

## 5. Try the role flows

### Student
- Auth screen → **Student** → **Sign up** (name, email, password ≥ 6 chars, grade, section) →
  immediate access to the Student workspace (periwinkle/blue).
- **Home**: greeting, synced streak/points/lessons, upcoming deadlines, announcements, subject
  cards, Continue Learning; offline/cache status.
- **Subject Hub**: Lessons / Study Materials / Quizzes / Assignments / Notices tabs.
  - A lesson's Knowledge Check stays **locked** until the lesson is marked read (button unlocks
    after meaningful reading time) **and** every required study material is opened/viewed
    (progress shown as `x/y`).
  - Study materials open in the inclusive reader: PDFs via `PdfRenderer` (page nav + zoom +
    scroll, cached in `filesDir/materials`), images, notes and external links. Reader has live
    font size, line spacing, letter spacing, theme/contrast, reduced motion, and Read Aloud
    Play/Stop (only when TTS is enabled in Settings).
  - Quizzes shuffle both the questions and the answer options every round; attempts are stored
    locally and synced to `quiz_attempts`; progress syncs to `lesson_progress`.
- **Games**: subject-relevant MCQ challenges using the same bank, options shuffled.
- **Progress & Settings**: real mastery bars, attempt history, achievements, accessibility
  controls (TTS toggle, high contrast, reduced motion, font/line/letter sliders, light/dark
  theme), offline cache status and Sign Out.
- Offline: subjects/lessons/materials/questions cached on disk (`filesDir/cache_*.json`);
  when offline, progress/attempts are queued and flushed automatically by `SyncManager` once
  connectivity returns (also on any `BaseActivity.onResume`).

### Teacher
- Auth screen → **Teacher** → **Apply** (name, email, password, qualifications, subject choices)
  creates a Supabase user with `role=teacher`, `approval_status=pending` and requested subjects.
  - Pending / rejected / suspended accounts can sign in but only see a clean status screen
    explaining their state and a Sign Out button — no workspace access.
- After a supervisor approves and assigns subjects, teacher login opens the teal/emerald
  Teacher workspace limited to assigned subjects:
  - **Overview** (stats, assigned subjects, quick actions)
  - **Lessons & Materials**: create/edit lessons, publish/unpublish, delete; attach study
    materials (PDF/image/document upload to `study-materials` Storage, link, note), toggle
    **Required before unlocking Knowledge Check**, delete materials.
  - **Question Bank**: browse/preview/create/delete questions per assigned subject (MCQ or
    True/False with formula, hint, rationale, step rationale).
  - **Assignments & Notices**: post assignments with optional due date, delete; post notices.
  - **Gradebook & Analytics**: per-student attempts, average score, lessons read, "needs
    support" flags for average < 50%.

### Supervisor
- Auth screen → **Supervisor** → login only; only verified `role=supervisor` accounts are routed
  to the slate/amber Supervisor console (any other account is signed out with a clear message).
- **Overview**: live counts (students, approved/pending teachers, supervisors, subjects, lessons,
  questions) and a pending-application badge/link.
- **Teachers** (Teacher Applications): filter by pending/approved/rejected/suspended;
  **Approve** with multi-select subject assignment, **Manage Subjects**, **Reject** with reason,
  **Suspend** with reason, **Revoke** (reject).
- **Subjects**: create/edit/archive subjects, assign approved teachers per subject.
- **Users**: browse all profiles, filter by role, change role, set approval status, view activity
  summary (lessons read, attempts, average score).
- **Notices**: post school-wide announcements; question bank health per subject
  (empty / low / healthy) — 0 questions warns before students hit an empty quiz.

## 6. Verify data (optional SQL)

```sql
select s.name as subject,
       count(distinct l.id) as lessons,
       count(distinct m.id) as materials,
       count(distinct q.id) as questions
from public.subjects s
left join public.lessons l on l.subject_id = s.id
left join public.study_materials m on m.subject_id = s.id
left join public.questions q on q.subject_id = s.id
group by s.name
order by s.name;
```

Expected seed result: **Biology** 1 lesson / 2 materials / 10 questions, **Chemistry**
1 / 2 / 33, **Mathematics** 1 / 2 / 33, **Physics** 1 / 2 / 33.

## 7. Security checklist

- [ ] Only the **anon** key is in `local.properties` / `BuildConfig`; never the service-role key.
- [ ] `local.properties` is not committed (only `local.properties.example` is tracked).
- [ ] RLS is enabled on every table (`schema.sql` / `rls_policies.sql` applied).
- [ ] Storage bucket `study-materials` is **private** with policies from `storage.sql`.
- [ ] First supervisor created manually and promoted via SQL; no public supervisor signup path.
- [ ] Optional: enable email confirmation / rate limits in Supabase Auth settings for production.
