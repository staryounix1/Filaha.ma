-- ============================================================================
-- Fellah Market — Safe Incremental Upgrade for Crop Publishing & Media Storage
-- Run this script in Supabase Dashboard -> SQL Editor.
-- Does NOT drop or reset any existing tables or data.
-- ============================================================================

-- 1. Storage bucket for product photos, ONSSA certificates, avatars & attachments
insert into storage.buckets (id, name, public)
values ('fellah-media', 'fellah-media', true)
on conflict (id) do nothing;

drop policy if exists "fellah_media_public_read" on storage.objects;
create policy "fellah_media_public_read"
on storage.objects for select
using (bucket_id = 'fellah-media');

drop policy if exists "fellah_media_auth_insert" on storage.objects;
create policy "fellah_media_auth_insert"
on storage.objects for insert
to authenticated
with check (
  bucket_id = 'fellah-media'
  and (storage.foldername(name))[1] = auth.uid()::text
);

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

-- 2. Extended columns on public.products for Moroccan farmer listings
alter table public.products
    add column if not exists image_urls text[] not null default '{}',
    add column if not exists quality_grade text not null default 'ممتاز (Calibre A)',
    add column if not exists harvest_date text,
    add column if not exists min_order_qty integer not null default 1 check (min_order_qty >= 1),
    add column if not exists wholesale_price_mad numeric(12, 2) check (wholesale_price_mad is null or wholesale_price_mad >= 0),
    add column if not exists delivery_option text not null default 'متوفر الشحن',
    add column if not exists onssa_cert_number text,
    add column if not exists onssa_cert_url text;

-- 3. Reload PostgREST schema cache so new columns work immediately
notify pgrst, 'reload schema';
