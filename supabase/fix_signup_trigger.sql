-- ==============================================================================
-- Lumora — Fix "Database error saving new user" on signup
--
-- Run this whole file in Supabase Dashboard → SQL Editor → New query → Run.
-- It is idempotent and safe to run on an existing database.
--
-- Why this happens: Supabase Auth wraps any exception thrown by the
-- `on_auth_user_created` trigger on `auth.users` as
-- "Database error saving new user". This script:
--   1. Ensures the profile columns the trigger writes exist (incl. section).
--   2. Replaces public.handle_new_user() with a hardened version:
--        - explicit search_path on the SECURITY DEFINER function
--        - explicit uuid[] types
--        - safe subject-slug resolution wrapped in an exception block
--          (a subject lookup problem can never block account creation again)
--        - stores section from signup metadata
--        - ON CONFLICT DO NOTHING so retries cannot fail on duplicate profile
--   3. Recreates the auth.users trigger.
-- ==============================================================================

-- 1) Make sure the expected profile columns exist (older schema versions may
--    be missing some of them, which makes the trigger insert fail).
alter table public.profiles add column if not exists full_name text not null default '';
alter table public.profiles add column if not exists email text not null default '';
alter table public.profiles add column if not exists role text not null default 'student';
alter table public.profiles add column if not exists approval_status text not null default 'approved';
alter table public.profiles add column if not exists grade_level text default '';
alter table public.profiles add column if not exists section text default '';
alter table public.profiles add column if not exists qualifications text default '';
alter table public.profiles add column if not exists requested_subjects uuid[] default '{}';
alter table public.profiles add column if not exists rejection_reason text default '';
alter table public.profiles add column if not exists created_at timestamptz not null default now();

-- 2) Hardened signup trigger function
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
  -- Only student/teacher can self-register. Supervisors are promoted manually.
  v_role := case when v_meta_role = 'teacher' then 'teacher' else 'student' end;

  -- Resolve requested subject slugs for teacher applications. This is best-effort
  -- and must never break signup if subjects are missing or misconfigured.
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

-- 3) Recreate the auth.users trigger
drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();

-- 4) Verification: should show exactly one on_auth_user_created trigger.
select tgname,
       tgenabled,
       pg_get_triggerdef(oid) as definition
from pg_trigger
where tgrelid = 'auth.users'::regclass
  and not tgisinternal;

-- If signup still fails after this script:
-- 1) Check for OTHER triggers on auth.users returned above. Any legacy trigger
--    from an older schema can raise the same error. Drop it if unused, e.g.:
--    drop trigger if exists <old_trigger_name> on auth.users;
-- 2) Check the profile table constraints match the schema:
--    select conname, pg_get_constraintdef(oid)
--    from pg_constraint where conrelid = 'public.profiles'::regclass;
-- 3) Check Auth → Logs / Postgres logs for the exact trigger exception.
