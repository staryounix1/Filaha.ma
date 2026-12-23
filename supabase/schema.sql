-- ============================================================================
-- Fellah Market (فلاح ماركت) — Clean Reset + Complete Schema, RLS & Seed
-- Run this ENTIRE script once in Supabase Dashboard -> SQL Editor.
-- Drops leftover old conflicting tables (including old profiles & escrow_contracts)
-- and recreates everything cleanly.
-- ============================================================================

create extension if not exists "pgcrypto";

-- Drop old conflicting trigger & functions first
drop trigger if exists on_auth_user_created on auth.users;
drop function if exists public.handle_new_user() cascade;
drop function if exists public.is_admin() cascade;
drop function if exists public.current_user_role() cascade;
drop function if exists public.set_updated_at() cascade;

-- Drop old tables cleanly (child tables first, with CASCADE)
drop table if exists public.contract_clause_edits cascade;
drop table if exists public.escrow_contracts cascade;
drop table if exists public.tender_bids cascade;
drop table if exists public.rfq_tenders cascade;
drop table if exists public.order_items cascade;
drop table if exists public.orders cascade;
drop table if exists public.cart_items cascade;
drop table if exists public.favorites cascade;
drop table if exists public.saved_addresses cascade;
drop table if exists public.saved_payment_methods cascade;
drop table if exists public.wallet_transactions cascade;
drop table if exists public.support_messages cascade;
drop table if exists public.notifications cascade;
drop table if exists public.notification_preferences cascade;
drop table if exists public.admin_alerts cascade;
drop table if exists public.coupons cascade;
drop table if exists public.products cascade;
drop table if exists public.categories cascade;
drop table if exists public.profiles cascade;

-- Helper trigger function for updated_at columns
create function public.set_updated_at()
returns trigger
language plpgsql
as $$
begin
    new.updated_at = now();
    return new;
end;
$$;

-- ============================================================================
-- 1. PROFILES (Linked to auth.users)
-- ============================================================================
create table public.profiles (
    id uuid primary key references auth.users(id) on delete cascade,
    full_name text not null default '',
    email text not null default '',
    phone text not null default '',
    role text not null default 'BUYER' check (role in ('BUYER', 'FARMER', 'ADMIN')),
    region text not null default 'جهة سوس ماسة - تارودانت',
    coop_name text not null default '',
    is_verified boolean not null default false,
    avatar_url text,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create trigger trg_profiles_updated_at
    before update on public.profiles
    for each row execute function public.set_updated_at();

create function public.current_user_role()
returns text
language sql
stable
security definer set search_path = public
as $$
    select role from public.profiles where id = auth.uid();
$$;

create function public.is_admin()
returns boolean
language sql
stable
security definer set search_path = public
as $$
    select exists (
        select 1 from public.profiles
        where id = auth.uid() and role = 'ADMIN'
    );
$$;

create function public.handle_new_user()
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
            when (new.raw_user_meta_data->>'role') in ('BUYER', 'FARMER')
                then new.raw_user_meta_data->>'role'
            else 'BUYER'
        end
    )
    on conflict (id) do nothing;
    return new;
end;
$$;

create trigger on_auth_user_created
    after insert on auth.users
    for each row execute function public.handle_new_user();

alter table public.profiles enable row level security;

create policy "Users can view own profile"
    on public.profiles for select
    using (auth.uid() = id);

create policy "Users can insert own profile"
    on public.profiles for insert
    with check (auth.uid() = id and role in ('BUYER', 'FARMER'));

create policy "Users can update own profile"
    on public.profiles for update
    using (auth.uid() = id)
    with check (auth.uid() = id and role = public.current_user_role());

-- ============================================================================
-- 2. CATEGORIES
-- ============================================================================
create table public.categories (
    id text primary key,
    title_ar text not null,
    sort_order integer not null default 0,
    created_at timestamptz not null default now()
);

alter table public.categories enable row level security;

create policy "Anyone can view categories"
    on public.categories for select
    using (true);

create policy "Admins manage categories"
    on public.categories for all
    using (public.is_admin())
    with check (public.is_admin());

-- ============================================================================
-- 3. PRODUCTS
-- ============================================================================
create table public.products (
    id text primary key default ('p_' || replace(gen_random_uuid()::text, '-', '')),
    seller_id uuid references auth.users(id) on delete set null,
    category_id text not null references public.categories(id) on update cascade,
    name_ar text not null,
    subtitle_ar text not null default '',
    price_mad numeric(12, 2) not null check (price_mad >= 0),
    original_price_mad numeric(12, 2) check (original_price_mad is null or original_price_mad >= 0),
    unit_ar text not null default 'كغ',
    badge_text text,
    badge_style text not null default 'NEW' check (badge_style in ('DISCOUNT', 'NEW', 'BEST_SELLER')),
    origin_ar text not null default 'المغرب',
    seller_name_ar text not null default 'فلاح معتمد',
    seller_coop_ar text not null default 'تعاونية تادلة الخضراء • معتمد',
    rating numeric(3, 2) not null default 4.8 check (rating between 0 and 5),
    review_count integer not null default 0 check (review_count >= 0),
    season_ar text not null default 'حصاد الشتاء والربيع',
    shelf_life_ar text not null default '7 إلى 10 أيام في مكان جاف ومعتدل',
    cert_ar text not null default 'معيار السلامة الصحية ONSSA',
    description_ar text not null default '',
    stock_kg integer not null default 0 check (stock_kg >= 0),
    is_featured_offer boolean not null default false,
    image_url text,
    image_urls text[] not null default '{}',
    quality_grade text not null default 'ممتاز (Calibre A)',
    harvest_date text,
    min_order_qty integer not null default 1 check (min_order_qty >= 1),
    wholesale_price_mad numeric(12, 2) check (wholesale_price_mad is null or wholesale_price_mad >= 0),
    delivery_option text not null default 'متوفر الشحن',
    onssa_cert_number text,
    onssa_cert_url text,
    is_active boolean not null default true,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index idx_products_category on public.products (category_id);
create index idx_products_seller on public.products (seller_id);
create index idx_products_active on public.products (is_active, created_at desc);

create trigger trg_products_updated_at
    before update on public.products
    for each row execute function public.set_updated_at();

alter table public.products enable row level security;

create policy "Anyone can view active products"
    on public.products for select
    using (is_active = true or auth.uid() = seller_id or public.is_admin());

create policy "Authenticated sellers can insert products"
    on public.products for insert
    with check (auth.uid() is not null and auth.uid() = seller_id);

create policy "Sellers can update own products"
    on public.products for update
    using (auth.uid() = seller_id or public.is_admin())
    with check (auth.uid() = seller_id or public.is_admin());

create policy "Sellers can delete own products"
    on public.products for delete
    using (auth.uid() = seller_id or public.is_admin());

-- ============================================================================
-- 4. CART ITEMS
-- ============================================================================
create table public.cart_items (
    user_id uuid not null references auth.users(id) on delete cascade,
    product_id text not null references public.products(id) on delete cascade,
    quantity integer not null default 1 check (quantity > 0),
    selected boolean not null default true,
    updated_at timestamptz not null default now(),
    primary key (user_id, product_id)
);

alter table public.cart_items enable row level security;

create policy "Users manage own cart"
    on public.cart_items for all
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

-- ============================================================================
-- 5. FAVORITES
-- ============================================================================
create table public.favorites (
    user_id uuid not null references auth.users(id) on delete cascade,
    product_id text not null,
    created_at timestamptz not null default now(),
    primary key (user_id, product_id)
);

alter table public.favorites enable row level security;

create policy "Users manage own favorites"
    on public.favorites for all
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

-- ============================================================================
-- 6. SAVED ADDRESSES
-- ============================================================================
create table public.saved_addresses (
    id text primary key default ('addr_' || replace(gen_random_uuid()::text, '-', '')),
    user_id uuid not null references auth.users(id) on delete cascade,
    label_ar text not null,
    city_ar text not null,
    district_ar text not null,
    street_ar text not null,
    phone text not null,
    is_default boolean not null default false,
    created_at timestamptz not null default now()
);

create index idx_saved_addresses_user on public.saved_addresses (user_id);

alter table public.saved_addresses enable row level security;

create policy "Users manage own addresses"
    on public.saved_addresses for all
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

-- ============================================================================
-- 7. SAVED PAYMENT METHODS (metadata only — no full card number or CVV)
-- ============================================================================
create table public.saved_payment_methods (
    id text primary key default ('card_' || replace(gen_random_uuid()::text, '-', '')),
    user_id uuid not null references auth.users(id) on delete cascade,
    brand text not null default 'Visa',
    last4 text not null check (char_length(last4) = 4),
    expiry text not null,
    is_primary boolean not null default false,
    created_at timestamptz not null default now()
);

create index idx_saved_cards_user on public.saved_payment_methods (user_id);

alter table public.saved_payment_methods enable row level security;

create policy "Users manage own payment methods"
    on public.saved_payment_methods for all
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

-- ============================================================================
-- 8. COUPONS
-- ============================================================================
create table public.coupons (
    code text primary key,
    description_ar text not null default '',
    discount_percent numeric(5, 2) not null default 0 check (discount_percent between 0 and 100),
    free_shipping boolean not null default false,
    is_active boolean not null default true,
    expires_at timestamptz,
    created_at timestamptz not null default now()
);

alter table public.coupons enable row level security;

create policy "Anyone can read active coupons"
    on public.coupons for select
    using (is_active = true or public.is_admin());

create policy "Admins manage coupons"
    on public.coupons for all
    using (public.is_admin())
    with check (public.is_admin());

-- ============================================================================
-- 9. ORDERS & ORDER ITEMS
-- ============================================================================
create table public.orders (
    id text primary key,
    buyer_id uuid not null references auth.users(id) on delete cascade,
    seller_ar text not null default 'تعاونية فلاحية',
    items_summary_ar text not null default '',
    items_count_label text not null default '1 منتج',
    subtotal_mad numeric(12, 2) not null default 0 check (subtotal_mad >= 0),
    delivery_fee_mad numeric(12, 2) not null default 0 check (delivery_fee_mad >= 0),
    discount_mad numeric(12, 2) not null default 0 check (discount_mad >= 0),
    total_mad numeric(12, 2) not null default 0 check (total_mad >= 0),
    status text not null default 'PROCESSING'
        check (status in ('DELIVERING', 'PROCESSING', 'COMPLETED', 'CANCELLED')),
    eta_label text,
    payment_label text not null default 'الدفع نقدًا عند الاستلام (COD)',
    delivery_address text,
    coupon_code text references public.coupons(code) on delete set null,
    rating_given integer check (rating_given is null or rating_given between 1 and 5),
    rating_comment text,
    cancel_reason text,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index idx_orders_buyer on public.orders (buyer_id, created_at desc);

create trigger trg_orders_updated_at
    before update on public.orders
    for each row execute function public.set_updated_at();

alter table public.orders enable row level security;

create policy "Buyers can view own orders"
    on public.orders for select
    using (auth.uid() = buyer_id or public.is_admin());

create policy "Buyers can insert own orders"
    on public.orders for insert
    with check (auth.uid() = buyer_id);

create policy "Buyers can update own orders"
    on public.orders for update
    using (auth.uid() = buyer_id or public.is_admin())
    with check (auth.uid() = buyer_id or public.is_admin());

create table public.order_items (
    id uuid primary key default gen_random_uuid(),
    order_id text not null references public.orders(id) on delete cascade,
    product_id text references public.products(id) on delete set null,
    name_ar text not null,
    qty_label text not null,
    unit_price_mad numeric(12, 2) not null default 0 check (unit_price_mad >= 0),
    created_at timestamptz not null default now()
);

create index idx_order_items_order on public.order_items (order_id);

alter table public.order_items enable row level security;

create policy "Users view items of own orders"
    on public.order_items for select
    using (
        exists (
            select 1 from public.orders o
            where o.id = order_id and (o.buyer_id = auth.uid() or public.is_admin())
        )
    );

create policy "Users insert items for own orders"
    on public.order_items for insert
    with check (
        exists (
            select 1 from public.orders o
            where o.id = order_id and o.buyer_id = auth.uid()
        )
    );

-- ============================================================================
-- 10. WALLET TRANSACTIONS
-- ============================================================================
create table public.wallet_transactions (
    id text primary key default ('w_' || replace(gen_random_uuid()::text, '-', '')),
    user_id uuid not null references auth.users(id) on delete cascade,
    title_ar text not null,
    amount_mad numeric(12, 2) not null check (amount_mad >= 0),
    is_credit boolean not null default false,
    status_ar text not null default 'قيد التحويل',
    created_at timestamptz not null default now()
);

create index idx_wallet_tx_user on public.wallet_transactions (user_id, created_at desc);

alter table public.wallet_transactions enable row level security;

create policy "Users view own wallet transactions"
    on public.wallet_transactions for select
    using (auth.uid() = user_id or public.is_admin());

create policy "Users insert own wallet transactions"
    on public.wallet_transactions for insert
    with check (auth.uid() = user_id and is_credit = false);

-- ============================================================================
-- 11. SUPPORT MESSAGES
-- ============================================================================
create table public.support_messages (
    id text primary key default ('m_' || replace(gen_random_uuid()::text, '-', '')),
    user_id uuid not null references auth.users(id) on delete cascade,
    sender_name text not null,
    body text not null,
    attachment_url text,
    is_from_user boolean not null default true,
    created_at timestamptz not null default now()
);

create index idx_support_messages_user on public.support_messages (user_id, created_at asc);

alter table public.support_messages enable row level security;

create policy "Users manage own support messages"
    on public.support_messages for all
    using (auth.uid() = user_id or public.is_admin())
    with check (auth.uid() = user_id or public.is_admin());

-- ============================================================================
-- 12. NOTIFICATIONS & PREFERENCES
-- ============================================================================
create table public.notification_preferences (
    user_id uuid primary key references auth.users(id) on delete cascade,
    order_updates boolean not null default true,
    seasonal_offers boolean not null default true,
    wholesale_tenders boolean not null default true,
    support_messages boolean not null default true,
    updated_at timestamptz not null default now()
);

alter table public.notification_preferences enable row level security;

create policy "Users manage own notification prefs"
    on public.notification_preferences for all
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

create table public.notifications (
    id text primary key default ('n_' || replace(gen_random_uuid()::text, '-', '')),
    user_id uuid not null references auth.users(id) on delete cascade,
    title_ar text not null,
    is_unread boolean not null default true,
    created_at timestamptz not null default now()
);

create index idx_notifications_user on public.notifications (user_id, created_at desc);

alter table public.notifications enable row level security;

create policy "Users manage own notifications"
    on public.notifications for all
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

-- ============================================================================
-- 13. B2B WHOLESALE: RFQ TENDERS, BIDS & ESCROW CONTRACTS
-- ============================================================================
create table public.rfq_tenders (
    id text primary key default ('rfq_' || replace(gen_random_uuid()::text, '-', '')),
    buyer_id uuid not null references auth.users(id) on delete cascade,
    crop_name text not null,
    quantity_text text not null,
    max_price_per_kg text,
    warehouse_name text not null default 'مخزن برشيد المركزي',
    deadline_label text,
    status text not null default 'OPEN' check (status in ('OPEN', 'AWARDED', 'CLOSED')),
    accepted_bid_id text,
    created_at timestamptz not null default now()
);

alter table public.rfq_tenders enable row level security;

create policy "Authenticated users view open tenders"
    on public.rfq_tenders for select
    using (status = 'OPEN' or auth.uid() = buyer_id or public.is_admin());

create policy "Buyers create own tenders"
    on public.rfq_tenders for insert
    with check (auth.uid() = buyer_id);

create policy "Buyers update own tenders"
    on public.rfq_tenders for update
    using (auth.uid() = buyer_id or public.is_admin())
    with check (auth.uid() = buyer_id or public.is_admin());

create table public.tender_bids (
    id text primary key default ('bid_' || replace(gen_random_uuid()::text, '-', '')),
    tender_id text not null references public.rfq_tenders(id) on delete cascade,
    bidder_id uuid not null references auth.users(id) on delete cascade,
    bidder_name text not null,
    region_ar text not null default 'المغرب',
    price_per_kg numeric(10, 2) not null check (price_per_kg > 0),
    delivery_days integer not null default 2 check (delivery_days > 0),
    rating numeric(3, 2) not null default 4.8 check (rating between 0 and 5),
    verified boolean not null default false,
    note text,
    created_at timestamptz not null default now()
);

create index idx_tender_bids_tender on public.tender_bids (tender_id);

alter table public.tender_bids enable row level security;

create policy "Participants view tender bids"
    on public.tender_bids for select
    using (
        auth.uid() = bidder_id
        or exists (select 1 from public.rfq_tenders t where t.id = tender_id and t.buyer_id = auth.uid())
        or public.is_admin()
    );

create policy "Authenticated suppliers submit bids"
    on public.tender_bids for insert
    with check (auth.uid() = bidder_id);

create table public.escrow_contracts (
    id text primary key default ('AGR-' || replace(gen_random_uuid()::text, '-', '')),
    tender_id text references public.rfq_tenders(id) on delete set null,
    buyer_id uuid not null references auth.users(id) on delete cascade,
    supplier_id uuid references auth.users(id) on delete set null,
    total_mad numeric(12, 2) not null default 0 check (total_mad >= 0),
    signed_by_buyer boolean not null default false,
    signed_by_supplier boolean not null default false,
    signed_at timestamptz,
    created_at timestamptz not null default now()
);

alter table public.escrow_contracts enable row level security;

create policy "Parties view own contracts"
    on public.escrow_contracts for select
    using (auth.uid() = buyer_id or auth.uid() = supplier_id or public.is_admin());

create policy "Buyers create own contracts"
    on public.escrow_contracts for insert
    with check (auth.uid() = buyer_id);

create policy "Parties update own contracts"
    on public.escrow_contracts for update
    using (auth.uid() = buyer_id or auth.uid() = supplier_id or public.is_admin())
    with check (auth.uid() = buyer_id or auth.uid() = supplier_id or public.is_admin());

create table public.contract_clause_edits (
    id uuid primary key default gen_random_uuid(),
    contract_id text not null references public.escrow_contracts(id) on delete cascade,
    requested_by uuid not null references auth.users(id) on delete cascade,
    clause_name text not null,
    details text not null,
    status text not null default 'PENDING' check (status in ('PENDING', 'APPROVED', 'REJECTED')),
    created_at timestamptz not null default now()
);

alter table public.contract_clause_edits enable row level security;

create policy "Parties view clause edits"
    on public.contract_clause_edits for select
    using (
        auth.uid() = requested_by
        or exists (
            select 1 from public.escrow_contracts c
            where c.id = contract_id and (c.buyer_id = auth.uid() or c.supplier_id = auth.uid())
        )
        or public.is_admin()
    );

create policy "Parties insert clause edits"
    on public.contract_clause_edits for insert
    with check (auth.uid() = requested_by);

-- ============================================================================
-- 14. ADMIN ALERTS & GOVERNANCE
-- ============================================================================
create table public.admin_alerts (
    id text primary key default ('a_' || replace(gen_random_uuid()::text, '-', '')),
    title_ar text not null,
    detail_ar text not null,
    category_ar text not null,
    severity_high boolean not null default false,
    resolved boolean not null default false,
    created_at timestamptz not null default now()
);

alter table public.admin_alerts enable row level security;

create policy "Admins manage alerts"
    on public.admin_alerts for all
    using (public.is_admin())
    with check (public.is_admin());

-- ============================================================================
-- 15. EXPLICIT GRANTS (RLS still restricts every row per user)
-- ============================================================================
grant usage on schema public to anon, authenticated;
grant select on public.categories, public.products, public.coupons to anon, authenticated;
grant insert, update, delete on public.products, public.categories, public.coupons to authenticated;
grant select, insert, update, delete on
    public.profiles,
    public.cart_items,
    public.favorites,
    public.saved_addresses,
    public.saved_payment_methods,
    public.orders,
    public.order_items,
    public.wallet_transactions,
    public.support_messages,
    public.notification_preferences,
    public.notifications,
    public.rfq_tenders,
    public.tender_bids,
    public.escrow_contracts,
    public.contract_clause_edits,
    public.admin_alerts
to authenticated;

-- ============================================================================
-- 16. INITIAL SEED DATA
-- ============================================================================
insert into public.categories (id, title_ar, sort_order) values
    ('equipment', 'معدات فلاحية', 1),
    ('crops',     'محاصيل زراعية', 2),
    ('produce',   'خضر وفواكه', 3),
    ('livestock', 'مواشي ومنتجاتها', 4),
    ('seeds',     'بذور وأسمدة', 5),
    ('honey',     'منتجات عسلية', 6),
    ('tools',     'أدوات فلاحية', 7),
    ('services',  'خدمات فلاحية', 8);

insert into public.products (
    id, category_id, name_ar, subtitle_ar, price_mad, original_price_mad,
    unit_ar, badge_text, badge_style, origin_ar, description_ar, stock_kg, is_featured_offer
) values
    ('p_tomato', 'produce', 'طماطم بلدية طازجة', 'جودة عالية من المزارع المحلية', 16.00, 19.00, 'كغ', 'خصم 15%-', 'DISCOUNT', 'حقول اشتوكة أيت باها، سوس ماسة', 'طماطم بلدية مستديرة ذات لون قرمزي غني ونكهة أصيلة متوازنة الحلاوة والحموضة.', 240, true),
    ('p_potato', 'produce', 'بطاطس طازجة', 'من أفضل المحاصيل المعتمدة', 12.00, 14.00, 'كغ', 'جديد', 'NEW', 'سهل سايس، مكناس - فاس', 'بطاطس ديزيري عضوية محصودة حديثاً، قشرة رقيقة ونكهة غنية.', 500, true),
    ('p_orange', 'produce', 'برتقال محلي', 'طعم طبيعي وجودة مضمونة', 14.00, 17.50, 'كغ', 'الأكثر مبيعاً', 'BEST_SELLER', 'بساتين بركان، الجهة الشرقية', 'برتقال نافل غني بالعصير والفيتامين C مقطوف في الصباح الباكر.', 380, true),
    ('p_apple', 'produce', 'تفاح بلدي ممتاز', 'قطف الصباح من جبال الأطلس', 25.00, 32.00, 'كغ', '20% خصم', 'DISCOUNT', 'إقليم ميدلت، درعة تافيلالت', 'تفاح أطلسي مقرمش وحلو المذاق يروى بمياه الجبال النقية.', 190, true),
    ('p_onion', 'produce', 'بصل أحمر حلو', 'محصول موسمي طبيعي 100%', 12.00, null, 'كغ', 'جديد', 'NEW', 'تادلة أزيلال', 'بصل أحمر بلدي عالي الجودة مناسب للتخزين الطويل والتحضير اليومي.', 310, false),
    ('p_cucumber', 'produce', 'خيار بلدي مقرمش', 'زراعة مستدامة بدون مبيدات', 10.00, null, 'كغ', 'طبيعي 100%', 'NEW', 'حقول سوس ماسة', 'خيار أخضر طازج ومقرمش يقطف يومياً لضمان الطراوة.', 160, false),
    ('p_olive_oil', 'crops', 'زيت زيتون بكر ممتاز', 'عصرة أولى على البارد', 85.00, 95.00, 'لتر', 'الأكثر مبيعاً', 'BEST_SELLER', 'وزان، طنجة تطوان الحسيمة', 'زيت زيتون مغربي أصيل معصور على البارد بنسبة حموضة أقل من 0.4%.', 95, false),
    ('p_honey', 'honey', 'عسل سدر جبلي حر', 'طبيعي 100% ومختبر مخبرياً', 220.00, 260.00, 'كغ', 'خصم 15%-', 'DISCOUNT', 'مرتفعات تارودانت والأطلس الصغير', 'عسل سدر مغربي أصلي غني بالفوائد الغذائية والنكهة العطرية.', 45, false),
    ('p_alfalfa', 'livestock', 'فصة خضراء مجففة', 'أعلاف طبيعية عالية البروتين', 3.80, null, 'كغ', 'معتمد', 'NEW', 'سهل الغرب، الرباط القنيطرة', 'بالات فصة مجففة طبيعياً غنية بالعناصر الغذائية لتربية الأبقار والأغنام.', 1200, false),
    ('p_grains', 'crops', 'قمح صلب منتقى', 'حبوب موسم 2026 نظيفة', 5.50, null, 'كغ', 'الأكثر مبيعاً', 'BEST_SELLER', 'الشاوية ورديغة', 'قمح صلب مغربي عالي الجودة مناسب للطحين التقليدي والكسكس البلدي.', 2000, false),
    ('p_seeds', 'seeds', 'بذور خضروات معتمدة', 'نسبة إنبات تفوق 96%', 45.00, null, 'علبة', 'جديد', 'NEW', 'مختبرات الرباط الفلاحية', 'مجموعة بذور هجينة ومنتقاة مقاومة للجفاف وملائمة للمناخ المغربي.', 300, false),
    ('p_irrigation', 'equipment', 'طقم السقي بالتنقيط', 'يوفر حتى 60% من المياه', 480.00, 560.00, 'طقم', 'خصم 15%-', 'DISCOUNT', 'تجهيزات فلاحية معتمدة - الدار البيضاء', 'نظام ري متكامل سهل التركيب يشمل أنابيب ووصلات ومنقطات متوازنة الضغط.', 28, false);

insert into public.coupons (code, description_ar, discount_percent, free_shipping, is_active) values
    ('FELLAH20', 'خصم 20% على سلة المحاصيل الطازجة', 20.00, false, true),
    ('FREESHIP', 'شحن مجاني على طلبك القادم', 0.00, true, true);

insert into public.admin_alerts (id, title_ar, detail_ar, category_ar, severity_high, resolved) values
    ('a1', 'طلب اعتماد تعاونية جديدة', 'تعاونية واحة درعة للتمور تنتظر التحقق من شهادة ONSSA.', 'التراخيص', false, false),
    ('a2', 'نزاع جودة مفتوح #DS-402', 'تفاوت في وزن صندوق الحمضيات بين البائع والناقل بجهة سوس.', 'الوساطة', true, false),
    ('a3', 'مراجعة تسعيرة اللوجستيك', 'تحديث رسوم الشحن المبرد لجهة الشرق بموسم الحوامض.', 'اللوجستيك', false, false);

notify pgrst, 'reload schema';
