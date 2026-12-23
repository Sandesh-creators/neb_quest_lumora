-- ==============================================================================
-- Lumora — Supabase Schema
-- Run this FIRST in Supabase SQL Editor (or `supabase db push`).
-- ==============================================================================

-- ---------------------------------------------------------------- profiles ---
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  full_name text not null default '',
  email text not null default '',
  role text not null default 'student'
    check (role in ('student','teacher','supervisor')),
  approval_status text not null default 'approved'
    check (approval_status in ('approved','pending','rejected','suspended')),
  grade_level text default '',
  section text default '',
  qualifications text default '',
  requested_subjects uuid[] default '{}',
  rejection_reason text default '',
  created_at timestamptz not null default now()
);

-- auto-create profile on signup (default student, approved; teachers set later)
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
  v_meta_role text := lower(coalesce(new.raw_user_meta_data ->> 'role', 'student'));
  v_role text;
  v_requested uuid[] := '{}'::uuid[];
begin
  -- Only student/teacher can self-register. Supervisors are promoted manually by an admin.
  v_role := case when v_meta_role = 'teacher' then 'teacher' else 'student' end;

  -- Resolve requested subject slugs for teacher applications (best-effort; never blocks signup).
  if v_role = 'teacher' then
    begin
      select coalesce(array_agg(distinct s.id), '{}'::uuid[])
        into v_requested
      from public.subjects s
      where lower(s.slug) = any (
        select lower(trim(t.v))
        from unnest(
          string_to_array(coalesce(new.raw_user_meta_data ->> 'requested_subjects', ''), ',')
        ) as t(v)
        where trim(t.v) <> ''
      );
    exception when others then
      raise warning 'handle_new_user: requested_subjects lookup failed: %', sqlerrm;
      v_requested := '{}'::uuid[];
    end;
  end if;

  insert into public.profiles (
    id, full_name, email, role, approval_status,
    grade_level, section, qualifications, requested_subjects
  )
  values (
    new.id,
    coalesce(new.raw_user_meta_data ->> 'full_name', ''),
    coalesce(new.email, ''),
    v_role,
    case when v_role = 'teacher' then 'pending' else 'approved' end,
    coalesce(new.raw_user_meta_data ->> 'grade_level', ''),
    coalesce(new.raw_user_meta_data ->> 'section', ''),
    coalesce(new.raw_user_meta_data ->> 'qualifications', ''),
    v_requested
  )
  on conflict (id) do nothing;

  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();

-- --------------------------------------------------------------- subjects ---
create table if not exists public.subjects (
  id uuid primary key default gen_random_uuid(),
  slug text unique not null,
  name text not null,
  color_hex text not null default '#3B82F6',
  description text default '',
  is_active boolean not null default true,
  created_at timestamptz not null default now()
);

-- --------------------------------------------------- teacher / subject links
create table if not exists public.teacher_subject_requests (
  id uuid primary key default gen_random_uuid(),
  teacher_id uuid not null references public.profiles(id) on delete cascade,
  subject_id uuid not null references public.subjects(id) on delete cascade,
  status text not null default 'pending' check (status in ('pending','approved','rejected')),
  created_at timestamptz not null default now(),
  unique (teacher_id, subject_id)
);

create table if not exists public.teacher_subjects (
  teacher_id uuid not null references public.profiles(id) on delete cascade,
  subject_id uuid not null references public.subjects(id) on delete cascade,
  assigned_by uuid references public.profiles(id),
  assigned_at timestamptz not null default now(),
  primary key (teacher_id, subject_id)
);

-- ----------------------------------------------------------------- lessons ---
create table if not exists public.lessons (
  id uuid primary key default gen_random_uuid(),
  subject_id uuid not null references public.subjects(id) on delete cascade,
  teacher_id uuid references public.profiles(id) on delete set null,
  chapter_title text not null,
  summary text default '',
  content_markdown text default '',
  file_size_bytes bigint default 0,
  key_concepts jsonb not null default '[]',
  examples jsonb not null default '[]',
  estimated_minutes int default 20,
  difficulty text default 'beginner' check (difficulty in ('beginner','intermediate','advanced')),
  order_index int not null default 0,
  is_published boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- --------------------------------------------------------- study materials ---
create table if not exists public.study_materials (
  id uuid primary key default gen_random_uuid(),
  lesson_id uuid references public.lessons(id) on delete cascade,
  subject_id uuid not null references public.subjects(id) on delete cascade,
  uploaded_by uuid references public.profiles(id) on delete set null,
  title text not null,
  material_type text not null default 'pdf'
    check (material_type in ('pdf','image','document','link','note','markdown')),
  storage_path text default '',
  external_url text default '',
  note_text text default '',
  file_size_bytes bigint default 0,
  is_required boolean not null default false,
  is_published boolean not null default true,
  -- AI PDF -> Markdown conversion pipeline
  converted_md_path text default '',
  conversion_status text not null default 'none'
    check (conversion_status in ('none','queued','processing','needs_review','approved','failed')),
  conversion_error text default '',
  source_material_id uuid references public.study_materials(id) on delete set null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- --------------------------------------------------------------- questions ---
create table if not exists public.questions (
  id uuid primary key default gen_random_uuid(),
  subject_id uuid not null references public.subjects(id) on delete cascade,
  lesson_id uuid references public.lessons(id) on delete set null,
  created_by uuid references public.profiles(id) on delete set null,
  badge text default '',
  mode text default 'Step-by-Step Process',
  prompt text not null,
  formula text default '',
  hint text default '',
  steps jsonb not null default '[]',
  options jsonb not null default '[]',
  difficulty text default 'beginner' check (difficulty in ('beginner','intermediate','advanced')),
  is_active boolean not null default true,
  created_at timestamptz not null default now()
);

-- --------------------------------------------------------- lesson progress ---
create table if not exists public.lesson_progress (
  id uuid primary key default gen_random_uuid(),
  student_id uuid not null references public.profiles(id) on delete cascade,
  lesson_id uuid not null references public.lessons(id) on delete cascade,
  read_completed boolean not null default false,
  completed_material_ids jsonb not null default '[]',
  unlocked_quiz boolean not null default false,
  completed_at timestamptz,
  updated_at timestamptz not null default now(),
  unique (student_id, lesson_id)
);

-- ------------------------------------------------------------ quiz attempts ---
create table if not exists public.quiz_attempts (
  id uuid primary key default gen_random_uuid(),
  student_id uuid not null references public.profiles(id) on delete cascade,
  subject_id uuid references public.subjects(id) on delete cascade,
  lesson_id uuid references public.lessons(id) on delete set null,
  score int not null default 0,
  total_questions int not null default 0,
  answers jsonb not null default '[]',
  created_at timestamptz not null default now()
);

-- ------------------------------------------------------------- assignments ---
create table if not exists public.assignments (
  id uuid primary key default gen_random_uuid(),
  subject_id uuid not null references public.subjects(id) on delete cascade,
  teacher_id uuid references public.profiles(id) on delete set null,
  title text not null,
  instructions text default '',
  attachment_path text default '',
  due_at timestamptz,
  created_at timestamptz not null default now()
);

create table if not exists public.assignment_submissions (
  id uuid primary key default gen_random_uuid(),
  assignment_id uuid not null references public.assignments(id) on delete cascade,
  student_id uuid not null references public.profiles(id) on delete cascade,
  status text not null default 'pending' check (status in ('pending','submitted','graded')),
  note text default '',
  attachment_path text default '',
  grade int,
  feedback text default '',
  submitted_at timestamptz,
  unique (assignment_id, student_id)
);

-- ------------------------------------------------------------ announcements ---
create table if not exists public.announcements (
  id uuid primary key default gen_random_uuid(),
  subject_id uuid references public.subjects(id) on delete cascade, -- null = school-wide
  author_id uuid references public.profiles(id) on delete set null,
  title text not null,
  body text default '',
  created_at timestamptz not null default now()
);

-- ------------------------------------------------ updated_at triggers ---
create or replace function public.set_updated_at()
returns trigger language plpgsql as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

drop trigger if exists lessons_set_updated_at on public.lessons;
create trigger lessons_set_updated_at
  before update on public.lessons
  for each row execute function public.set_updated_at();

drop trigger if exists study_materials_set_updated_at on public.study_materials;
create trigger study_materials_set_updated_at
  before update on public.study_materials
  for each row execute function public.set_updated_at();

-- -------------------------------------------------------- helpful indexes ---
create index if not exists idx_lessons_subject on public.lessons(subject_id, order_index);
create index if not exists idx_materials_subject on public.study_materials(subject_id);
create index if not exists idx_materials_lesson on public.study_materials(lesson_id);
create index if not exists idx_questions_subject on public.questions(subject_id) where is_active;
create index if not exists idx_progress_student on public.lesson_progress(student_id);
create index if not exists idx_attempts_student on public.quiz_attempts(student_id);
create index if not exists idx_teacher_subjects on public.teacher_subjects(teacher_id);
