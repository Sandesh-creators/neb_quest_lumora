-- ==============================================================================
-- Lumora — Storage bucket + policies for study materials
-- Run AFTER schema.sql and rls_policies.sql
-- ==============================================================================

-- Private bucket for lesson PDFs / images / documents
insert into storage.buckets (id, name, public)
values ('study-materials', 'study-materials', false)
on conflict (id) do nothing;

-- Teachers (approved, assigned to that subject path) may upload
create policy "teachers_upload_assigned_subject"
on storage.objects for insert to authenticated
with check (
  bucket_id = 'study-materials'
  and public.is_approved_teacher_for(
    (split_part(name, '/', 1))::uuid
  )
);

-- update/delete by uploader or supervisor
create policy "materials_owner_update"
on storage.objects for update to authenticated
using (
  bucket_id = 'study-materials'
  and (owner = auth.uid() or public.is_supervisor())
);

create policy "materials_owner_delete"
on storage.objects for delete to authenticated
using (
  bucket_id = 'study-materials'
  and (owner = auth.uid() or public.is_supervisor())
);

-- Any authenticated user (students + teachers) may read materials
create policy "authenticated_read_materials"
on storage.objects for select to authenticated
using (bucket_id = 'study-materials');
