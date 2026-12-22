-- Optional Supabase Storage setup for Fellah Market (run safely on top of existing schema.sql)
-- This script does NOT drop or alter any existing tables.

insert into storage.buckets (id, name, public)
values ('fellah-media', 'fellah-media', true)
on conflict (id) do nothing;

-- Public read access for product images, avatars, and uploaded media
drop policy if exists "fellah_media_public_read" on storage.objects;
create policy "fellah_media_public_read"
on storage.objects for select
using (bucket_id = 'fellah-media');

-- Authenticated users can upload into their own folder: <auth.uid()>/<filename>
drop policy if exists "fellah_media_auth_insert" on storage.objects;
create policy "fellah_media_auth_insert"
on storage.objects for insert
to authenticated
with check (
  bucket_id = 'fellah-media'
  and (storage.foldername(name))[1] = auth.uid()::text
);

-- Authenticated users can update/delete only their own uploaded files
drop policy if exists "fellah_media_auth_update" on storage.objects;
create policy "fellah_media_auth_update"
on storage.objects for update
to authenticated
using (
  bucket_id = 'fellah-media'
  and (storage.foldername(name))[1] = auth.uid()::text
);

drop policy if exists "fellah_media_auth_delete" on storage.objects;
create policy "fellah_media_auth_delete"
on storage.objects for delete
to authenticated
using (
  bucket_id = 'fellah-media'
  and (storage.foldername(name))[1] = auth.uid()::text
);
