-- ==============================================================================
-- Lumora — Row Level Security Policies
-- Run AFTER schema.sql
-- ==============================================================================

-- Helper: current user's profile row
create or replace function public.current_profile()
returns public.profiles language sql stable security definer as $$
  select * from public.profiles where id = auth.uid();
$$;

create or replace function public.is_role(r text)
returns boolean language sql stable security definer as $$
  select exists (
    select 1 from public.profiles
    where id = auth.uid() and role = r and approval_status = 'approved'
  );
$$;

create or replace function public.is_approved_teacher_for(sid uuid)
returns boolean language sql stable security definer as $$
  select exists (
    select 1 from public.teacher_subjects ts
    join public.profiles p on p.id = ts.teacher_id
    where ts.teacher_id = auth.uid()
      and ts.subject_id = sid
      and p.role = 'teacher'
      and p.approval_status = 'approved'
  );
$$;

create or replace function public.is_supervisor()
returns boolean language sql stable security definer as $$
  select public.is_role('supervisor');
$$;

-- ----------------------------------------------------------------- profiles ---
alter table public.profiles enable row level security;

drop policy if exists profiles_self_read on public.profiles;
create policy profiles_self_read on public.profiles
  for select using (id = auth.uid() or public.is_supervisor());

drop policy if exists profiles_self_update on public.profiles;
create policy profiles_self_update on public.profiles
  for update using (id = auth.uid())
  with check (
    id = auth.uid()
    -- users cannot promote themselves or change approval status
    and role = (public.current_profile()).role
    and approval_status = (public.current_profile()).approval_status
  );

-- supervisors manage everything
drop policy if exists profiles_supervisor_all on public.profiles;
create policy profiles_supervisor_all on public.profiles
  for all using (public.is_supervisor())
  with check (public.is_supervisor());

-- teachers may read student basic info for students active in their assigned subjects
-- (security definer avoids recursive RLS evaluation across profiles/lessons/progress)
create or replace function public.teacher_can_read_student(student uuid)
returns boolean language sql stable security definer as $$
  select exists (
    select 1
    from public.lesson_progress lp
    join public.lessons l on l.id = lp.lesson_id
    join public.teacher_subjects ts on ts.subject_id = l.subject_id
    where lp.student_id = student and ts.teacher_id = auth.uid()
  ) or exists (
    select 1
    from public.quiz_attempts qa
    join public.teacher_subjects ts on ts.subject_id = qa.subject_id
    where qa.student_id = student and ts.teacher_id = auth.uid()
  ) or exists (
    select 1
    from public.assignment_submissions sub
    join public.assignments a on a.id = sub.assignment_id
    join public.teacher_subjects ts on ts.subject_id = a.subject_id
    where sub.student_id = student and ts.teacher_id = auth.uid()
  );
$$;

drop policy if exists profiles_teacher_read_students on public.profiles;
create policy profiles_teacher_read_students on public.profiles
  for select using (
    role = 'student'
    and public.is_role('teacher')
    and public.teacher_can_read_student(id)
  );

-- ---------------------------------------------------------------- subjects ---
alter table public.subjects enable row level security;

drop policy if exists subjects_read on public.subjects;
create policy subjects_read on public.subjects
  for select using (is_active or public.is_supervisor());

drop policy if exists subjects_supervisor_all on public.subjects;
create policy subjects_supervisor_all on public.subjects
  for all using (public.is_supervisor())
  with check (public.is_supervisor());

-- ------------------------------------------------- teacher_subject_requests ---
alter table public.teacher_subject_requests enable row level security;

drop policy if exists tsr_read on public.teacher_subject_requests;
create policy tsr_read on public.teacher_subject_requests
  for select using (teacher_id = auth.uid() or public.is_supervisor());

drop policy if exists tsr_supervisor_all on public.teacher_subject_requests;
create policy tsr_supervisor_all on public.teacher_subject_requests
  for all using (public.is_supervisor())
  with check (public.is_supervisor());

-- ------------------------------------------------------- teacher_subjects ---
alter table public.teacher_subjects enable row level security;

drop policy if exists ts_read on public.teacher_subjects;
create policy ts_read on public.teacher_subjects
  for select using (teacher_id = auth.uid() or public.is_supervisor());

drop policy if exists ts_supervisor_all on public.teacher_subjects;
create policy ts_supervisor_all on public.teacher_subjects
  for all using (public.is_supervisor())
  with check (public.is_supervisor());

-- ----------------------------------------------------------------- lessons ---
alter table public.lessons enable row level security;

drop policy if exists lessons_read_published on public.lessons;
create policy lessons_read_published on public.lessons
  for select using (
    (auth.uid() is not null and is_published)
    or public.is_supervisor()
    or public.is_approved_teacher_for(subject_id)
  );

drop policy if exists lessons_teacher_write on public.lessons;
create policy lessons_teacher_write on public.lessons
  for all using (public.is_approved_teacher_for(subject_id))
  with check (public.is_approved_teacher_for(subject_id));

drop policy if exists lessons_supervisor_all on public.lessons;
create policy lessons_supervisor_all on public.lessons
  for all using (public.is_supervisor())
  with check (public.is_supervisor());

-- --------------------------------------------------------- study_materials ---
alter table public.study_materials enable row level security;

drop policy if exists materials_read on public.study_materials;
create policy materials_read on public.study_materials
  for select using (
    public.is_supervisor()
    or public.is_approved_teacher_for(subject_id)
    -- students: only materials of published lessons in active subjects,
    -- and never unpublished drafts (e.g. AI conversion awaiting teacher review)
    or (
      public.is_role('student')
      and study_materials.is_published
      and study_materials.conversion_status <> 'needs_review'
      and exists (
        select 1 from public.lessons l
        join public.subjects s on s.id = l.subject_id
        where l.id = study_materials.lesson_id
          and l.is_published and s.is_active
      )
    )
    -- standalone published materials (lesson_id null) visible to all authenticated
    or (
      lesson_id is null
      and auth.uid() is not null
      and study_materials.is_published
      and study_materials.conversion_status <> 'needs_review'
    )
  );

drop policy if exists materials_teacher_write on public.study_materials;
create policy materials_teacher_write on public.study_materials
  for all using (public.is_approved_teacher_for(subject_id))
  with check (public.is_approved_teacher_for(subject_id));

drop policy if exists materials_supervisor_all on public.study_materials;
create policy materials_supervisor_all on public.study_materials
  for all using (public.is_supervisor())
  with check (public.is_supervisor());

-- --------------------------------------------------------------- questions ---
alter table public.questions enable row level security;

drop policy if exists questions_read on public.questions;
create policy questions_read on public.questions
  for select using (
    auth.uid() is not null and (is_active or public.is_supervisor())
  );

drop policy if exists questions_teacher_write on public.questions;
create policy questions_teacher_write on public.questions
  for all using (public.is_approved_teacher_for(subject_id))
  with check (public.is_approved_teacher_for(subject_id));

drop policy if exists questions_supervisor_all on public.questions;
create policy questions_supervisor_all on public.questions
  for all using (public.is_supervisor())
  with check (public.is_supervisor());

-- --------------------------------------------------------- lesson_progress ---
alter table public.lesson_progress enable row level security;

drop policy if exists progress_own on public.lesson_progress;
create policy progress_own on public.lesson_progress
  for all using (student_id = auth.uid())
  with check (student_id = auth.uid());

drop policy if exists progress_teacher_read on public.lesson_progress;
create policy progress_teacher_read on public.lesson_progress
  for select using (
    public.is_supervisor()
    or public.is_approved_teacher_for(
      (select subject_id from public.lessons where id = lesson_progress.lesson_id)
    )
  );

-- ------------------------------------------------------------ quiz attempts ---
alter table public.quiz_attempts enable row level security;

drop policy if exists attempts_own on public.quiz_attempts;
create policy attempts_own on public.quiz_attempts
  for all using (student_id = auth.uid())
  with check (student_id = auth.uid());

drop policy if exists attempts_teacher_read on public.quiz_attempts;
create policy attempts_teacher_read on public.quiz_attempts
  for select using (
    public.is_supervisor()
    or public.is_approved_teacher_for(
      (select subject_id from public.quiz_attempts qa where qa.id = quiz_attempts.id)
    )
  );

-- ------------------------------------------------------------- assignments ---
alter table public.assignments enable row level security;

drop policy if exists assignments_read on public.assignments;
create policy assignments_read on public.assignments
  for select using (
    public.is_supervisor()
    or public.is_approved_teacher_for(subject_id)
    or auth.uid() is not null
  );

drop policy if exists assignments_teacher_write on public.assignments;
create policy assignments_teacher_write on public.assignments
  for all using (public.is_approved_teacher_for(subject_id))
  with check (public.is_approved_teacher_for(subject_id));

drop policy if exists assignments_supervisor_all on public.assignments;
create policy assignments_supervisor_all on public.assignments
  for all using (public.is_supervisor())
  with check (public.is_supervisor());

-- ------------------------------------------------- assignment_submissions ---
alter table public.assignment_submissions enable row level security;

drop policy if exists submissions_own on public.assignment_submissions;
create policy submissions_own on public.assignment_submissions
  for all using (student_id = auth.uid())
  with check (student_id = auth.uid());

drop policy if exists submissions_teacher_read on public.assignment_submissions;
create policy submissions_teacher_read on public.assignment_submissions
  for select using (
    public.is_supervisor()
    or public.is_approved_teacher_for(
      (select subject_id from public.assignments a where a.id = assignment_submissions.assignment_id)
    )
  );

-- teachers grade submissions for their subjects
drop policy if exists submissions_teacher_grade on public.assignment_submissions;
create policy submissions_teacher_grade on public.assignment_submissions
  for update using (
    public.is_approved_teacher_for(
      (select subject_id from public.assignments a where a.id = assignment_submissions.assignment_id)
    )
  )
  with check (
    public.is_approved_teacher_for(
      (select subject_id from public.assignments a where a.id = assignment_submissions.assignment_id)
    )
  );

-- ------------------------------------------------------------ announcements ---
alter table public.announcements enable row level security;

drop policy if exists announcements_read on public.announcements;
create policy announcements_read on public.announcements
  for select using (auth.uid() is not null);

drop policy if exists announcements_teacher_write on public.announcements;
create policy announcements_teacher_write on public.announcements
  for all using (
    public.is_supervisor()
    or (public.is_role('teacher') and (subject_id is null or public.is_approved_teacher_for(subject_id)))
  )
  with check (
    public.is_supervisor()
    or (public.is_role('teacher') and (subject_id is null or public.is_approved_teacher_for(subject_id)))
  );
