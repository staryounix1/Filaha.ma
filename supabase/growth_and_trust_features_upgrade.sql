-- ============================================================================
-- Fellah Market: Cooperative Growth, Trust & Smart Farming Upgrade SQL
-- Safe & idempotent. Run in Supabase SQL Editor after market_gap_features_upgrade.sql.
-- ============================================================================

-- 1. Group Input Buying (الشراء الجماعي للمدخلات الفلاحية)
create table if not exists public.group_input_deals (
    id text primary key,
    title_ar text not null,
    supplier_ar text not null,
    region_ar text not null,
    category text not null check (category in ('SEEDS','FERTILIZER','FEED','CRATES')),
    unit_ar text not null default 'كيس 50 كغ',
    market_price_mad numeric(10,2) not null check (market_price_mad > 0),
    factory_price_mad numeric(10,2) not null check (factory_price_mad > 0),
    target_qty int not null check (target_qty > 0),
    pledged_qty int not null default 0 check (pledged_qty >= 0),
    participants_count int not null default 0,
    deadline_label text not null default 'خلال 5 أيام',
    created_at timestamptz not null default now()
);

create table if not exists public.group_input_pledges (
    id text primary key,
    deal_id text not null references public.group_input_deals(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    quantity int not null check (quantity > 0),
    created_at timestamptz not null default now()
);

alter table public.group_input_deals enable row level security;
alter table public.group_input_pledges enable row level security;

drop policy if exists "Anyone reads group input deals" on public.group_input_deals;
create policy "Anyone reads group input deals" on public.group_input_deals for select using (true);

drop policy if exists "Users read own group pledges" on public.group_input_pledges;
create policy "Users read own group pledges" on public.group_input_pledges for select using (auth.uid() = user_id);

drop policy if exists "Users create own group pledges" on public.group_input_pledges;
create policy "Users create own group pledges" on public.group_input_pledges for insert with check (auth.uid() = user_id);

-- 2. Pre-Harvest & Recurring Supply Contracts (العقود الموسمية)
create table if not exists public.pre_harvest_contracts (
    id text primary key,
    created_by uuid references auth.users(id) on delete set null,
    buyer_name_ar text not null,
    farmer_name_ar text not null,
    crop_name_ar text not null,
    qty_per_delivery_kg int not null check (qty_per_delivery_kg > 0),
    agreed_price_per_kg_mad numeric(10,2) not null check (agreed_price_per_kg_mad > 0),
    frequency text not null check (frequency in ('WEEKLY','BIWEEKLY','MONTHLY')),
    harvest_date_label text not null,
    region_ar text not null,
    status text not null default 'OPEN' check (status in ('OPEN','ACTIVE','PAUSED','COMPLETED')),
    created_at timestamptz not null default now()
);

alter table public.pre_harvest_contracts enable row level security;

drop policy if exists "Anyone reads supply contracts" on public.pre_harvest_contracts;
create policy "Anyone reads supply contracts" on public.pre_harvest_contracts for select using (true);

drop policy if exists "Authenticated creates supply contracts" on public.pre_harvest_contracts;
create policy "Authenticated creates supply contracts" on public.pre_harvest_contracts for insert with check (auth.uid() = created_by);

-- 3. Machinery Rental (الماكينة والكراء الفلاحي)
create table if not exists public.machinery_listings (
    id text primary key,
    title_ar text not null,
    type text not null check (type in ('TRACTOR','HARVESTER','DRONE_SPRAYER','BALER')),
    owner_name_ar text not null,
    owner_phone text not null default '',
    region_ar text not null,
    price_per_day_mad numeric(10,2) not null check (price_per_day_mad >= 0),
    price_per_ha_mad numeric(10,2) not null check (price_per_ha_mad >= 0),
    specs_ar text not null default '',
    rating numeric(3,2) not null default 4.8,
    available boolean not null default true
);

create table if not exists public.machinery_bookings (
    id text primary key,
    listing_id text not null references public.machinery_listings(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    unit_label text not null,
    quantity int not null check (quantity > 0),
    total_mad numeric(12,2) not null check (total_mad >= 0),
    date_label text not null,
    status_ar text not null default 'مؤكد مبدئياً',
    created_at timestamptz not null default now()
);

alter table public.machinery_listings enable row level security;
alter table public.machinery_bookings enable row level security;

drop policy if exists "Anyone reads machinery listings" on public.machinery_listings;
create policy "Anyone reads machinery listings" on public.machinery_listings for select using (true);

drop policy if exists "Users read own machinery bookings" on public.machinery_bookings;
create policy "Users read own machinery bookings" on public.machinery_bookings for select using (auth.uid() = user_id);

drop policy if exists "Users create own machinery bookings" on public.machinery_bookings;
create policy "Users create own machinery bookings" on public.machinery_bookings for insert with check (auth.uid() = user_id);

-- 4. Flash Harvest Auctions (المزاد السريع — تصفية 6 ساعات)
create table if not exists public.flash_auctions (
    id text primary key,
    seller_id uuid references auth.users(id) on delete set null,
    crop_name_ar text not null,
    seller_name_ar text not null,
    region_ar text not null,
    weight_kg int not null check (weight_kg > 0),
    start_price_mad numeric(12,2) not null check (start_price_mad > 0),
    current_bid_mad numeric(12,2) not null check (current_bid_mad >= 0),
    highest_bidder_name text not null default '',
    bids_count int not null default 0,
    ends_at timestamptz not null,
    urgency_note_ar text not null default 'حصاد اليوم — تصفية سريعة',
    is_closed boolean not null default false,
    created_at timestamptz not null default now()
);

create table if not exists public.flash_auction_bids (
    id text primary key,
    auction_id text not null references public.flash_auctions(id) on delete cascade,
    bidder_id uuid not null references auth.users(id) on delete cascade,
    bidder_name text not null,
    amount_mad numeric(12,2) not null check (amount_mad > 0),
    created_at timestamptz not null default now()
);

alter table public.flash_auctions enable row level security;
alter table public.flash_auction_bids enable row level security;

drop policy if exists "Anyone reads flash auctions" on public.flash_auctions;
create policy "Anyone reads flash auctions" on public.flash_auctions for select using (true);

drop policy if exists "Authenticated creates flash auctions" on public.flash_auctions;
create policy "Authenticated creates flash auctions" on public.flash_auctions for insert with check (auth.uid() = seller_id);

drop policy if exists "Anyone reads auction bids" on public.flash_auction_bids;
create policy "Anyone reads auction bids" on public.flash_auction_bids for select using (true);

drop policy if exists "Authenticated places auction bids" on public.flash_auction_bids;
create policy "Authenticated places auction bids" on public.flash_auction_bids for insert with check (auth.uid() = bidder_id);

-- 5. Referral & Ambassador Tracking (سفير فلاح ماركت)
create table if not exists public.referrals (
    id text primary key,
    referrer_code text not null,
    referred_user_id uuid not null references auth.users(id) on delete cascade,
    discount_pct int not null default 5,
    created_at timestamptz not null default now(),
    unique (referred_user_id)
);

alter table public.referrals enable row level security;

drop policy if exists "Users read own referrals" on public.referrals;
create policy "Users read own referrals" on public.referrals for select using (auth.uid() = referred_user_id);

drop policy if exists "Users insert own referral" on public.referrals;
create policy "Users insert own referral" on public.referrals for insert with check (auth.uid() = referred_user_id);

-- 6. Seed Data (Idempotent)
insert into public.group_input_deals (id, title_ar, supplier_ar, region_ar, category, unit_ar, market_price_mad, factory_price_mad, target_qty, pledged_qty, participants_count, deadline_label) values
    ('gid_npk_1', 'سماد NPK 15-15-15 ممتاز للتسميد الأساسي', 'مصنع الأسمدة المتوسطي', 'سوس ماسة', 'FERTILIZER', 'كيس 50 كغ', 340, 265, 200, 148, 19, 'ينتهي خلال 3 أيام'),
    ('gid_crates_1', 'كاجوات بلاستيك فلاحية معززة (50×30)', 'بلاستيك الدار البيضاء الصناعي', 'الدار البيضاء - سطات', 'CRATES', 'حزمة 20 كاجو', 580, 440, 120, 92, 14, 'ينتهي خلال يومين'),
    ('gid_seeds_1', 'بذور طماطم هجينة مقاومة للملوحة', 'تعاونية البذور المعتمدة', 'فاس - مكناس', 'SEEDS', 'علبة 1000 بذرة', 460, 355, 80, 61, 11, 'ينتهي خلال 5 أيام'),
    ('gid_feed_1', 'علف مركب للأبقار الحلوب (بروتين 18%)', 'مطحنة تادلة للأعلاف', 'بني ملال - خنيفرة', 'FEED', 'كيس 40 كغ', 210, 168, 300, 210, 24, 'ينتهي خلال 4 أيام')
on conflict (id) do nothing;

insert into public.machinery_listings (id, title_ar, type, owner_name_ar, owner_phone, region_ar, price_per_day_mad, price_per_ha_mad, specs_ar, rating, available) values
    ('mach_1', 'جرار Massey Ferguson 110 حصان مع محراث', 'TRACTOR', 'سعيد الكراوي', '+212661445566', 'فاس - مكناس', 950, 320, 'مجهز بمحراث عميق وسائق محترف', 4.9, true),
    ('mach_2', 'درون رش فلاحية 30 لتر (دقة GPS)', 'DRONE_SPRAYER', 'شركة سوس سمارت أغرو', '+212662778899', 'سوس ماسة', 1800, 240, 'رش دقيق يوفر 35% من الدواء والماء', 4.8, true),
    ('mach_3', 'حصادة حبوب New Holland CX', 'HARVESTER', 'تعاونية الشاوية للآليات', '+212663112233', 'الدار البيضاء - سطات', 2600, 520, 'مناسبة للقمح والشعير بمساحات كبيرة', 4.7, true),
    ('mach_4', 'آلة حزم التبن الأوتوماتيكية', 'BALER', 'رشيد بني عامر', '+212664556677', 'بني ملال - خنيفرة', 700, 190, 'سرعة حزم عالية مع ربط مزدوج', 4.6, true)
on conflict (id) do nothing;
