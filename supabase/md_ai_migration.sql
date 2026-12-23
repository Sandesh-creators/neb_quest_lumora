-- ==============================================================================
-- Lumora — Markdown Studio + AI PDF -> Markdown conversion migration
-- Idempotent: safe to run on an existing database created from schema.sql.
-- ==============================================================================

-- 1) lessons: file size + updated_at trigger
alter table public.lessons add column if not exists file_size_bytes bigint default 0;
alter table public.lessons add column if not exists updated_at timestamptz not null default now();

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

-- 2) study_materials: markdown type, publishing flag, AI pipeline columns
alter table public.study_materials add column if not exists updated_at timestamptz not null default now();
alter table public.study_materials add column if not exists is_published boolean not null default true;
alter table public.study_materials add column if not exists converted_md_path text default '';
alter table public.study_materials add column if not exists conversion_status text not null default 'none';
alter table public.study_materials add column if not exists conversion_error text default '';
alter table public.study_materials add column if not exists source_material_id uuid references public.study_materials(id) on delete set null;

-- extend material_type check to include markdown
do $$
declare
  c record;
begin
  for c in
    select conname from pg_constraint
    where conrelid = 'public.study_materials'::regclass
      and contype = 'c'
      and pg_get_constraintdef(oid) ilike '%material_type%'
  loop
    execute format('alter table public.study_materials drop constraint %I', c.conname);
  end loop;
  alter table public.study_materials
    add constraint study_materials_material_type_check
    check (material_type in ('pdf','image','document','link','note','markdown'));
end $$;

-- conversion_status check (drop old if exists)
do $$
declare
  c record;
begin
  for c in
    select conname from pg_constraint
    where conrelid = 'public.study_materials'::regclass
      and contype = 'c'
      and pg_get_constraintdef(oid) ilike '%conversion_status%'
  loop
    execute format('alter table public.study_materials drop constraint %I', c.conname);
  end loop;
  alter table public.study_materials
    add constraint study_materials_conversion_status_check
    check (conversion_status in ('none','queued','processing','needs_review','approved','failed'));
end $$;

drop trigger if exists study_materials_set_updated_at on public.study_materials;
create trigger study_materials_set_updated_at
  before update on public.study_materials
  for each row execute function public.set_updated_at();

create index if not exists idx_materials_source on public.study_materials(source_material_id);
create index if not exists idx_materials_conversion on public.study_materials(conversion_status);

-- 3) RLS: students must never see unpublished drafts or AI drafts awaiting review
drop policy if exists materials_read on public.study_materials;
create policy materials_read on public.study_materials
  for select using (
    public.is_supervisor()
    or public.is_approved_teacher_for(subject_id)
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
    or (
      lesson_id is null
      and auth.uid() is not null
      and study_materials.is_published
      and study_materials.conversion_status <> 'needs_review'
    )
  );

-- Teachers can read their assigned subjects through is_approved_teacher_for above;
-- storage objects remain readable by authenticated users for approved materials.
