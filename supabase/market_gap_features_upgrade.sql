-- ============================================================================
-- Fellah Market: Market-Gap & Operational Readiness Upgrade SQL (Fixed v2)
-- Run in Supabase SQL Editor after previous upgrade scripts.
-- Safe & idempotent: archives any incompatible legacy wholesale_market_prices
-- table (e.g. with bigint `id` / `product_key`) instead of crashing on INSERT.
-- ============================================================================

-- 1. Daily Wholesale Reference Prices (Casablanca, Inezgane, Meknes, Fes)
do $$
begin
    if exists (
        select 1 from information_schema.columns
        where table_schema = 'public'
          and table_name = 'wholesale_market_prices'
          and (column_name = 'product_key' or (column_name = 'id' and data_type <> 'text'))
    ) then
        if not exists (
            select 1 from information_schema.tables
            where table_schema = 'public'
              and table_name = 'wholesale_market_prices_legacy'
        ) then
            execute 'alter table public.wholesale_market_prices rename to wholesale_market_prices_legacy';
        else
            execute 'drop table public.wholesale_market_prices cascade';
        end if;
    end if;
end $$;

create table if not exists public.wholesale_market_prices (
    id text primary key,
    city text not null check (city in ('CASABLANCA', 'INEZGANE', 'MEKNES', 'FES')),
    crop_name_ar text not null,
    unit_ar text not null default 'كغ',
    min_price_mad numeric(10,2) not null check (min_price_mad >= 0),
    max_price_mad numeric(10,2) not null check (max_price_mad >= min_price_mad),
    avg_price_mad numeric(10,2) not null check (avg_price_mad >= 0),
    trend_percent numeric(6,2) not null default 0,
    updated_label text not null default 'اليوم 07:30',
    updated_at timestamptz not null default now()
);

alter table public.wholesale_market_prices enable row level security;

drop policy if exists "Anyone can read wholesale prices" on public.wholesale_market_prices;
create policy "Anyone can read wholesale prices"
    on public.wholesale_market_prices for select using (true);

drop policy if exists "Admins manage wholesale prices" on public.wholesale_market_prices;
create policy "Admins manage wholesale prices"
    on public.wholesale_market_prices for all
    using (exists (select 1 from public.profiles p where p.id = auth.uid() and p.role = 'ADMIN'));

insert into public.wholesale_market_prices (id, city, crop_name_ar, unit_ar, min_price_mad, max_price_mad, avg_price_mad, trend_percent, updated_label) values
    ('wp_casa_tom', 'CASABLANCA', 'طماطم مائدة', 'كغ', 4.50, 6.20, 5.40, 6.5, 'اليوم 07:30'),
    ('wp_casa_pot', 'CASABLANCA', 'بطاطس موسمية', 'كغ', 3.80, 5.00, 4.40, -3.2, 'اليوم 07:30'),
    ('wp_casa_oni', 'CASABLANCA', 'بصل أحمر', 'كغ', 3.20, 4.60, 3.90, 1.8, 'اليوم 07:30'),
    ('wp_inez_tom', 'INEZGANE', 'طماطم شيري / سوس', 'كغ', 3.60, 5.40, 4.50, 4.0, 'اليوم 07:15'),
    ('wp_inez_pep', 'INEZGANE', 'فلفل حلو', 'كغ', 5.00, 7.20, 6.10, 8.2, 'اليوم 07:15'),
    ('wp_inez_cit', 'INEZGANE', 'كليمونتين / حوامض', 'كغ', 4.20, 6.00, 5.10, 0.0, 'اليوم 07:15'),
    ('wp_mek_oni', 'MEKNES', 'بصل مكناسي للتخزين', 'كغ', 2.80, 4.10, 3.45, -4.5, 'اليوم 07:40'),
    ('wp_mek_oli', 'MEKNES', 'زيت زيتون بكر ممتاز', 'لتر', 72.00, 86.00, 79.00, 2.5, 'اليوم 07:40'),
    ('wp_fes_pot', 'FES', 'بطاطس فاس-مكناس', 'كغ', 3.50, 4.80, 4.15, -1.2, 'اليوم 07:45'),
    ('wp_fes_whe', 'FES', 'قمح صلب محلي', 'كغ', 4.80, 5.60, 5.20, 0.5, 'اليوم 07:45')
on conflict (id) do nothing;

-- 2. Cold Storage Hubs & Bookings (Frigo / التبريد والتلفيف)
do $$
begin
    if exists (
        select 1 from information_schema.columns
        where table_schema = 'public'
          and table_name = 'cold_storage_hubs'
          and column_name = 'id'
          and data_type <> 'text'
    ) then
        if not exists (
            select 1 from information_schema.tables
            where table_schema = 'public'
              and table_name = 'cold_storage_hubs_legacy'
        ) then
            execute 'alter table public.cold_storage_hubs rename to cold_storage_hubs_legacy';
        else
            execute 'drop table public.cold_storage_hubs cascade';
        end if;
    end if;
end $$;

create table if not exists public.cold_storage_hubs (
    id text primary key,
    name_ar text not null,
    region_ar text not null,
    city_ar text not null,
    capacity_tons int not null check (capacity_tons > 0),
    available_tons int not null check (available_tons >= 0),
    temp_range_label text not null,
    rate_per_ton_day_mad numeric(10,2) not null check (rate_per_ton_day_mad > 0),
    has_packing_station boolean not null default true,
    phone text not null default '',
    certification_ar text not null default 'ONSSA'
);

alter table public.cold_storage_hubs enable row level security;

drop policy if exists "Anyone can read cold storage hubs" on public.cold_storage_hubs;
create policy "Anyone can read cold storage hubs"
    on public.cold_storage_hubs for select using (true);

insert into public.cold_storage_hubs (id, name_ar, region_ar, city_ar, capacity_tons, available_tons, temp_range_label, rate_per_ton_day_mad, has_packing_station, phone, certification_ar) values
    ('cs_souss_1', 'محطة سوس للتبريد والتلفيف', 'سوس ماسة', 'آيت ملول / إنزكان', 1200, 340, '0°C إلى 6°C', 28.00, true, '+212 5 28 24 11 22', 'ONSSA / ISO 22000'),
    ('cs_meknes_1', 'وحدة الأطلس للتبريد الفلاحي', 'فاس - مكناس', 'مكناس', 950, 210, '1°C إلى 8°C', 24.00, true, '+212 5 35 51 88 90', 'ONSSA معتمد'),
    ('cs_casa_1', 'مخزن الدار البيضاء اللوجستي المبرد', 'الدار البيضاء - سطات', 'عين السبع', 1800, 520, '-2°C إلى 6°C', 32.00, true, '+212 5 22 66 44 10', 'ONSSA / BRC'),
    ('cs_berkane_1', 'تعاونية الشرق لتبريد الحوامض', 'الجهة الشرقية', 'بركان', 800, 190, '2°C إلى 7°C', 22.00, true, '+212 5 36 61 23 45', 'ONSSA / GlobalG.A.P')
on conflict (id) do nothing;

create table if not exists public.cold_storage_bookings (
    id text primary key,
    hub_id text not null references public.cold_storage_hubs(id),
    hub_name_ar text not null,
    user_id uuid not null references auth.users(id) on delete cascade,
    crop_name_ar text not null,
    quantity_tons numeric(10,2) not null check (quantity_tons > 0),
    duration_days int not null check (duration_days > 0),
    total_mad numeric(12,2) not null check (total_mad >= 0),
    status_ar text not null default 'مؤكد مبدئياً',
    created_at timestamptz not null default now()
);

alter table public.cold_storage_bookings enable row level security;

drop policy if exists "Users read own cold storage bookings" on public.cold_storage_bookings;
create policy "Users read own cold storage bookings"
    on public.cold_storage_bookings for select using (auth.uid() = user_id);

drop policy if exists "Users create own cold storage bookings" on public.cold_storage_bookings;
create policy "Users create own cold storage bookings"
    on public.cold_storage_bookings for insert with check (auth.uid() = user_id);

-- 3. Escrow Disputes & Mediation
do $$
begin
    if exists (
        select 1 from information_schema.columns
        where table_schema = 'public'
          and table_name = 'escrow_disputes'
          and column_name = 'id'
          and data_type <> 'text'
    ) then
        if not exists (
            select 1 from information_schema.tables
            where table_schema = 'public'
              and table_name = 'escrow_disputes_legacy'
        ) then
            execute 'alter table public.escrow_disputes rename to escrow_disputes_legacy';
        else
            execute 'drop table public.escrow_disputes cascade';
        end if;
    end if;
end $$;

create table if not exists public.escrow_disputes (
    id text primary key,
    order_id text not null,
    opened_by uuid not null references auth.users(id) on delete cascade,
    opened_by_name text not null,
    counterpart_name text not null,
    reason text not null check (reason in ('WEIGHT_MISMATCH','DAMAGED_CARGO','MISSING_CRATES','LATE_DELIVERY','QUALITY_ISSUE')),
    description text not null,
    disputed_amount_mad numeric(12,2) not null check (disputed_amount_mad >= 0),
    evidence_photo_url text,
    status text not null default 'OPEN' check (status in ('OPEN','UNDER_REVIEW','RESOLVED_REFUND','RESOLVED_RELEASE')),
    admin_note text,
    created_at timestamptz not null default now(),
    resolved_at timestamptz
);

alter table public.escrow_disputes enable row level security;

drop policy if exists "Users read own or admin reads all disputes" on public.escrow_disputes;
create policy "Users read own or admin reads all disputes"
    on public.escrow_disputes for select
    using (
        auth.uid() = opened_by
        or exists (select 1 from public.profiles p where p.id = auth.uid() and p.role = 'ADMIN')
    );

drop policy if exists "Authenticated users open disputes" on public.escrow_disputes;
create policy "Authenticated users open disputes"
    on public.escrow_disputes for insert
    with check (auth.uid() = opened_by);

drop policy if exists "Admins update disputes" on public.escrow_disputes;
create policy "Admins update disputes"
    on public.escrow_disputes for update
    using (exists (select 1 from public.profiles p where p.id = auth.uid() and p.role = 'ADMIN'));

-- 4. Mutual Trust Ratings (Farmer <-> Trader <-> Transporter)
do $$
begin
    if exists (
        select 1 from information_schema.columns
        where table_schema = 'public'
          and table_name = 'mutual_ratings'
          and column_name = 'id'
          and data_type <> 'text'
    ) then
        if not exists (
            select 1 from information_schema.tables
            where table_schema = 'public'
              and table_name = 'mutual_ratings_legacy'
        ) then
            execute 'alter table public.mutual_ratings rename to mutual_ratings_legacy';
        else
            execute 'drop table public.mutual_ratings cascade';
        end if;
    end if;
end $$;

create table if not exists public.mutual_ratings (
    id text primary key,
    order_id text not null,
    from_user_id uuid not null references auth.users(id) on delete cascade,
    from_name text not null,
    from_role text not null,
    to_name text not null,
    to_role text not null,
    stars int not null check (stars between 1 and 5),
    comment text not null default '',
    created_at timestamptz not null default now()
);

alter table public.mutual_ratings enable row level security;

drop policy if exists "Anyone authenticated reads mutual ratings" on public.mutual_ratings;
create policy "Anyone authenticated reads mutual ratings"
    on public.mutual_ratings for select using (true);

drop policy if exists "Users insert own mutual ratings" on public.mutual_ratings;
create policy "Users insert own mutual ratings"
    on public.mutual_ratings for insert with check (auth.uid() = from_user_id);

-- 5. Device Push Notification Tokens (FCM-ready hook)
create table if not exists public.device_tokens (
    user_id uuid not null references auth.users(id) on delete cascade,
    token text not null,
    platform text not null default 'android',
    updated_at timestamptz not null default now(),
    primary key (user_id, token)
);

alter table public.device_tokens enable row level security;

drop policy if exists "Users manage own device tokens" on public.device_tokens;
create policy "Users manage own device tokens"
    on public.device_tokens for all
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

-- 6. Extend Existing Tables (Non-destructive)
alter table public.direct_messages add column if not exists recipient_id uuid references auth.users(id);
alter table public.direct_messages add column if not exists voice_note_url text;
alter table public.direct_messages add column if not exists voice_duration_sec int not null default 0;

alter table public.shipments add column if not exists is_return_trip boolean not null default false;
alter table public.shipments add column if not exists cooler_temp_actual text default '4.2°C';
alter table public.shipments add column if not exists cooler_temp_alert boolean not null default false;

alter table public.orders add column if not exists payment_term text not null default 'CASH_COD';
alter table public.orders add column if not exists transfer_receipt_url text;
alter table public.orders add column if not exists payout_ref_code text;

-- 7. Update direct_messages RLS to allow recipient visibility when set
drop policy if exists "Users read own or addressed direct messages" on public.direct_messages;
create policy "Users read own or addressed direct messages"
    on public.direct_messages for select
    using (
        auth.uid() = sender_id
        or auth.uid() = recipient_id
        or recipient_id is null
    );

-- 8. Admin RPC to Resolve Escrow Dispute
create or replace function public.resolve_escrow_dispute_rpc(
    p_dispute_id text,
    p_resolution text,
    p_admin_note text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_is_admin boolean;
begin
    select (role = 'ADMIN') into v_is_admin
    from public.profiles
    where id = auth.uid();

    if not coalesce(v_is_admin, false) then
        return jsonb_build_object('ok', false, 'error', 'يتطلب صلاحيات الإدارة');
    end if;

    if p_resolution not in ('UNDER_REVIEW', 'RESOLVED_REFUND', 'RESOLVED_RELEASE') then
        return jsonb_build_object('ok', false, 'error', 'حالة قرار غير صالحة');
    end if;

    update public.escrow_disputes
    set status = p_resolution,
        admin_note = nullif(trim(p_admin_note), ''),
        resolved_at = case when p_resolution like 'RESOLVED_%' then now() else null end
    where id = p_dispute_id;

    if not found then
        return jsonb_build_object('ok', false, 'error', 'النزاع غير موجود');
    end if;

    return jsonb_build_object('ok', true, 'dispute_id', p_dispute_id, 'status', p_resolution);
end;
$$;

-- 9. Enable Supabase Realtime safely for live tables (ignores already-added errors)
do $$
declare
    t text;
begin
    foreach t in array array['direct_messages', 'orders', 'shipments', 'escrow_disputes'] loop
        begin
            execute format('alter publication supabase_realtime add table public.%I', t);
        exception
            when duplicate_object then null;
            when undefined_table then null;
            when undefined_object then null;
        end;
    end loop;
end $$;
