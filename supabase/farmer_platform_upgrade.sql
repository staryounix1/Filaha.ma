-- ============================================================================
-- Fellah Market (فلاح ماركت) — Safe Incremental Upgrade for 3 Role Platforms
-- Roles: FARMER (فلاح), TRADER (تاجر - legacy BUYER compatible), TRANSPORTER (صاحب نقل)
-- Safe to run repeatedly in Supabase Dashboard -> SQL Editor (NO DROP TABLE!).
-- ============================================================================

-- 1. Expand profiles.role check constraint to include TRADER & TRANSPORTER
alter table public.profiles
    drop constraint if exists profiles_role_check;

alter table public.profiles
    add constraint profiles_role_check
    check (role in ('BUYER', 'TRADER', 'FARMER', 'TRANSPORTER', 'ADMIN'));

-- Update insert policy to allow self-signup for all 3 public platforms (never ADMIN)
drop policy if exists "Users can insert own profile" on public.profiles;
create policy "Users can insert own profile"
    on public.profiles for insert
    with check (
        auth.uid() = id
        and role in ('BUYER', 'TRADER', 'FARMER', 'TRANSPORTER')
    );

-- Keep handle_new_user() aligned with all 3 roles
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer set search_path = public
as $$
begin
    insert into public.profiles (id, full_name, email, role)
    values (
        new.id,
        coalesce(new.raw_user_meta_data->>'full_name', ''),
        coalesce(new.email, ''),
        case
            when (new.raw_user_meta_data->>'role') in ('BUYER', 'TRADER', 'FARMER', 'TRANSPORTER')
                then new.raw_user_meta_data->>'role'
            else 'TRADER'
        end
    )
    on conflict (id) do nothing;
    return new;
end;
$$;

-- 2. Add products.is_paused for Farmer crop pause/resume control
alter table public.products
    add column if not exists is_paused boolean not null default false;

-- Allow farmers to still view their own paused/inactive products
drop policy if exists "Anyone can view active products" on public.products;
create policy "Anyone can view active products"
    on public.products for select
    using (
        (is_active = true and is_paused = false)
        or auth.uid() = seller_id
        or public.is_admin()
    );

-- 3. Extend orders with seller_id, trader_name, and farmer_stage workflow
alter table public.orders
    add column if not exists seller_id uuid references auth.users(id) on delete set null,
    add column if not exists trader_name text,
    add column if not exists farmer_stage text not null default 'NEW';

alter table public.orders
    drop constraint if exists orders_farmer_stage_check;

alter table public.orders
    add constraint orders_farmer_stage_check
    check (farmer_stage in ('NEW', 'PREPARING', 'WAITING_TRANSPORT', 'COMPLETED', 'REJECTED'));

create index if not exists idx_orders_seller on public.orders (seller_id, created_at desc);

-- Update orders RLS so sellers (farmers) can see and manage their incoming orders
drop policy if exists "Buyers can view own orders" on public.orders;
create policy "Buyers and sellers can view own orders"
    on public.orders for select
    using (
        auth.uid() = buyer_id
        or auth.uid() = seller_id
        or public.is_admin()
    );

drop policy if exists "Buyers can update own orders" on public.orders;
create policy "Buyers and sellers can update own orders"
    on public.orders for update
    using (
        auth.uid() = buyer_id
        or auth.uid() = seller_id
        or public.is_admin()
    )
    with check (
        auth.uid() = buyer_id
        or auth.uid() = seller_id
        or public.is_admin()
    );

-- 4. Create shipments table for Transporter platform & live map tracking
create table if not exists public.shipments (
    id text primary key default ('shp_' || replace(gen_random_uuid()::text, '-', '')),
    order_id text references public.orders(id) on delete set null,
    farmer_id uuid not null references auth.users(id) on delete cascade,
    trader_id uuid references auth.users(id) on delete set null,
    transporter_id uuid references auth.users(id) on delete set null,
    pickup_region text not null default '',
    dropoff_address text not null default '',
    cargo_summary text not null default '',
    estimated_weight_kg integer not null default 0 check (estimated_weight_kg >= 0),
    fee_mad numeric(12, 2) not null default 0 check (fee_mad >= 0),
    status text not null default 'OPEN'
        check (status in ('OPEN', 'ASSIGNED', 'PICKED_UP', 'IN_TRANSIT', 'DELIVERED', 'CANCELLED')),
    current_lat double precision,
    current_lng double precision,
    proof_photo_url text,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index if not exists idx_shipments_farmer on public.shipments (farmer_id, created_at desc);
create index if not exists idx_shipments_transporter on public.shipments (transporter_id, status);
create index if not exists idx_shipments_open on public.shipments (status, created_at desc);

drop trigger if exists trg_shipments_updated_at on public.shipments;
create trigger trg_shipments_updated_at
    before update on public.shipments
    for each row execute function public.set_updated_at();

alter table public.shipments enable row level security;

drop policy if exists "Farmers and parties view shipments" on public.shipments;
create policy "Farmers and parties view shipments"
    on public.shipments for select
    using (
        auth.uid() = farmer_id
        or auth.uid() = trader_id
        or auth.uid() = transporter_id
        or (status = 'OPEN' and public.current_user_role() = 'TRANSPORTER')
        or public.is_admin()
    );

drop policy if exists "Farmers create shipments" on public.shipments;
create policy "Farmers create shipments"
    on public.shipments for insert
    with check (auth.uid() = farmer_id);

drop policy if exists "Parties update shipments" on public.shipments;
create policy "Parties update shipments"
    on public.shipments for update
    using (
        auth.uid() = farmer_id
        or auth.uid() = transporter_id
        or (status = 'OPEN' and public.current_user_role() = 'TRANSPORTER')
        or public.is_admin()
    )
    with check (
        auth.uid() = farmer_id
        or auth.uid() = transporter_id
        or public.is_admin()
    );

-- 5. Refresh PostgREST schema cache immediately
notify pgrst, 'reload schema';
