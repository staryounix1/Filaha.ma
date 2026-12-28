-- ============================================================================
-- Fellah Market: Full Governance, Persistent Admin Settings, Audit Trail,
-- Account Moderation & Atomic Growth RPCs (12-Region National Rollout)
-- Safe & idempotent. Run in Supabase SQL Editor after growth_and_trust_features_upgrade.sql.
-- ============================================================================

-- 1. Account Moderation Columns on public.profiles
alter table public.profiles
    add column if not exists account_status text not null default 'ACTIVE'
        check (account_status in ('ACTIVE', 'BID_RESTRICTED', 'SUSPENDED', 'BANNED')),
    add column if not exists status_reason_ar text not null default '',
    add column if not exists verification_status text not null default 'UNVERIFIED';

-- Prevent non-admin users from self-modifying role or account_status
create or replace function public.protect_profile_moderation_fields()
returns trigger
language plpgsql
security definer set search_path = public
as $$
begin
    if (new.account_status is distinct from old.account_status
        or new.status_reason_ar is distinct from old.status_reason_ar
        or new.role is distinct from old.role)
       and not public.is_admin()
       and current_user <> 'postgres' then
        raise exception 'لا تملك صلاحية تعديل حالة الحساب أو الدور الإداري';
    end if;
    return new;
end;
$$;

drop trigger if exists trg_protect_profile_moderation_fields on public.profiles;
create trigger trg_protect_profile_moderation_fields
    before update on public.profiles
    for each row execute function public.protect_profile_moderation_fields();

-- 2. Moderation Status Columns on Growth & Cold Storage Tables
alter table public.group_input_deals
    add column if not exists is_open boolean not null default true;

alter table public.flash_auctions
    add column if not exists is_paused boolean not null default false;

alter table public.cold_storage_hubs
    add column if not exists is_active boolean not null default true;

-- 3. Persistent Platform Settings (Singleton Feature Flags & Fee Config)
create table if not exists public.platform_settings (
    id text primary key check (id = 'default'),
    flash_auctions_enabled boolean not null default true,
    group_input_buy_enabled boolean not null default true,
    pre_harvest_contracts_enabled boolean not null default true,
    machinery_rental_enabled boolean not null default true,
    cold_storage_enabled boolean not null default true,
    wholesale_prices_enabled boolean not null default true,
    qr_passport_enabled boolean not null default true,
    referral_program_enabled boolean not null default true,
    simple_voice_mode_enabled boolean not null default true,
    maintenance_mode_enabled boolean not null default false,
    commission_pct numeric(5,2) not null default 3.50 check (commission_pct >= 0 and commission_pct <= 25),
    transport_base_fee_mad numeric(10,2) not null default 250.00 check (transport_base_fee_mad >= 0),
    escrow_hold_hours int not null default 48 check (escrow_hold_hours >= 1 and escrow_hold_hours <= 720),
    referral_discount_pct int not null default 5 check (referral_discount_pct >= 0 and referral_discount_pct <= 50),
    updated_by uuid references auth.users(id) on delete set null,
    updated_at timestamptz not null default now()
);

insert into public.platform_settings (id) values ('default')
on conflict (id) do nothing;

alter table public.platform_settings enable row level security;

drop policy if exists "Anyone reads platform settings" on public.platform_settings;
create policy "Anyone reads platform settings"
    on public.platform_settings for select using (true);

drop policy if exists "Admins update platform settings" on public.platform_settings;
create policy "Admins update platform settings"
    on public.platform_settings for update
    using (public.is_admin())
    with check (public.is_admin());

drop policy if exists "Admins insert platform settings" on public.platform_settings;
create policy "Admins insert platform settings"
    on public.platform_settings for insert
    with check (public.is_admin());

-- 4. Immutable Append-Only Admin Audit Logs
create table if not exists public.admin_audit_logs (
    id uuid primary key default gen_random_uuid(),
    actor_id uuid references auth.users(id) on delete set null,
    action_label_ar text not null,
    target_label_ar text not null,
    reason_ar text not null default '',
    created_at timestamptz not null default now()
);

alter table public.admin_audit_logs enable row level security;

drop policy if exists "Admins read audit logs" on public.admin_audit_logs;
create policy "Admins read audit logs"
    on public.admin_audit_logs for select
    using (public.is_admin());

drop policy if exists "Admins insert audit logs" on public.admin_audit_logs;
create policy "Admins insert audit logs"
    on public.admin_audit_logs for insert
    with check (public.is_admin());

-- Deliberately no UPDATE/DELETE policies on admin_audit_logs (append-only trail).

-- 5. Admin Moderation RLS Policies on Growth, Cold Storage & Wholesale Tables
drop policy if exists "Admins manage group input deals" on public.group_input_deals;
create policy "Admins manage group input deals"
    on public.group_input_deals for all
    using (public.is_admin())
    with check (public.is_admin());

drop policy if exists "Admins manage pre harvest contracts" on public.pre_harvest_contracts;
create policy "Admins manage pre harvest contracts"
    on public.pre_harvest_contracts for all
    using (public.is_admin())
    with check (public.is_admin());

drop policy if exists "Admins manage machinery listings" on public.machinery_listings;
create policy "Admins manage machinery listings"
    on public.machinery_listings for all
    using (public.is_admin())
    with check (public.is_admin());

drop policy if exists "Admins manage flash auctions" on public.flash_auctions;
create policy "Admins manage flash auctions"
    on public.flash_auctions for all
    using (public.is_admin())
    with check (public.is_admin());

drop policy if exists "Admins manage cold storage hubs" on public.cold_storage_hubs;
create policy "Admins manage cold storage hubs"
    on public.cold_storage_hubs for all
    using (public.is_admin())
    with check (public.is_admin());

drop policy if exists "Admins manage wholesale prices" on public.wholesale_market_prices;
create policy "Admins manage wholesale prices"
    on public.wholesale_market_prices for all
    using (public.is_admin())
    with check (public.is_admin());

drop policy if exists "Admins read all referrals" on public.referrals;
create policy "Admins read all referrals"
    on public.referrals for select
    using (public.is_admin());

-- 6. Atomic Server-Side Admin RPCs
create or replace function public.admin_list_users_rpc()
returns jsonb
language plpgsql
security definer set search_path = public
as $$
declare
    v_items jsonb;
begin
    if not public.is_admin() then
        return jsonb_build_object('ok', false, 'error', 'يتطلب صلاحيات الإدارة');
    end if;

    select coalesce(jsonb_agg(row_json order by created_at desc), '[]'::jsonb)
    into v_items
    from (
        select
            p.created_at,
            jsonb_build_object(
                'id', p.id::text,
                'name_ar', coalesce(nullif(p.full_name, ''), p.coop_name, p.email, 'مستخدم'),
                'phone', coalesce(p.phone, ''),
                'region_ar', coalesce(nullif(p.region, ''), 'سوس ماسة'),
                'role', coalesce(p.role, 'BUYER'),
                'verification_status', coalesce(p.verification_status, case when p.is_verified then 'VERIFIED' else 'UNVERIFIED' end),
                'account_status', coalesce(p.account_status, 'ACTIVE'),
                'status_reason_ar', coalesce(p.status_reason_ar, ''),
                'orders_count', coalesce((select count(*) from public.orders o where o.buyer_id = p.id), 0)
            ) as row_json
        from public.profiles p
        where p.role <> 'ADMIN'
        order by p.created_at desc
        limit 200
    ) t;

    return jsonb_build_object('ok', true, 'items', v_items);
end;
$$;

create or replace function public.admin_update_user_status_rpc(
    p_user_id uuid,
    p_status text,
    p_reason_ar text default ''
)
returns jsonb
language plpgsql
security definer set search_path = public
as $$
declare
    v_name text;
begin
    if not public.is_admin() then
        return jsonb_build_object('ok', false, 'error', 'يتطلب صلاحيات الإدارة');
    end if;
    if p_status not in ('ACTIVE', 'BID_RESTRICTED', 'SUSPENDED', 'BANNED') then
        return jsonb_build_object('ok', false, 'error', 'حالة الحساب غير صالحة');
    end if;

    update public.profiles
    set account_status = p_status,
        status_reason_ar = coalesce(nullif(trim(p_reason_ar), ''), '')
    where id = p_user_id
    returning coalesce(nullif(full_name, ''), email, p_user_id::text) into v_name;

    if v_name is null then
        return jsonb_build_object('ok', false, 'error', 'المستخدم غير موجود');
    end if;

    insert into public.admin_audit_logs (actor_id, action_label_ar, target_label_ar, reason_ar)
    values (
        auth.uid(),
        case p_status
            when 'ACTIVE' then 'تفعيل حساب'
            when 'BID_RESTRICTED' then 'تقييد المزادات'
            when 'SUSPENDED' then 'تعليق مؤقت للحساب'
            else 'حظر دائم للحساب'
        end,
        v_name,
        coalesce(trim(p_reason_ar), '')
    );

    return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.admin_update_platform_settings_rpc(
    p_flash_auctions_enabled boolean,
    p_group_input_buy_enabled boolean,
    p_pre_harvest_contracts_enabled boolean,
    p_machinery_rental_enabled boolean,
    p_cold_storage_enabled boolean,
    p_wholesale_prices_enabled boolean,
    p_qr_passport_enabled boolean,
    p_referral_program_enabled boolean,
    p_simple_voice_mode_enabled boolean,
    p_maintenance_mode_enabled boolean,
    p_commission_pct numeric,
    p_transport_base_fee_mad numeric,
    p_escrow_hold_hours int,
    p_referral_discount_pct int,
    p_audit_action_ar text default 'تحديث إعدادات المنصة',
    p_audit_reason_ar text default ''
)
returns jsonb
language plpgsql
security definer set search_path = public
as $$
begin
    if not public.is_admin() then
        return jsonb_build_object('ok', false, 'error', 'يتطلب صلاحيات الإدارة');
    end if;

    insert into public.platform_settings (
        id,
        flash_auctions_enabled,
        group_input_buy_enabled,
        pre_harvest_contracts_enabled,
        machinery_rental_enabled,
        cold_storage_enabled,
        wholesale_prices_enabled,
        qr_passport_enabled,
        referral_program_enabled,
        simple_voice_mode_enabled,
        maintenance_mode_enabled,
        commission_pct,
        transport_base_fee_mad,
        escrow_hold_hours,
        referral_discount_pct,
        updated_by,
        updated_at
    ) values (
        'default',
        p_flash_auctions_enabled,
        p_group_input_buy_enabled,
        p_pre_harvest_contracts_enabled,
        p_machinery_rental_enabled,
        p_cold_storage_enabled,
        p_wholesale_prices_enabled,
        p_qr_passport_enabled,
        p_referral_program_enabled,
        p_simple_voice_mode_enabled,
        p_maintenance_mode_enabled,
        least(greatest(p_commission_pct, 0), 25),
        greatest(p_transport_base_fee_mad, 0),
        least(greatest(p_escrow_hold_hours, 1), 720),
        least(greatest(p_referral_discount_pct, 0), 50),
        auth.uid(),
        now()
    )
    on conflict (id) do update set
        flash_auctions_enabled = excluded.flash_auctions_enabled,
        group_input_buy_enabled = excluded.group_input_buy_enabled,
        pre_harvest_contracts_enabled = excluded.pre_harvest_contracts_enabled,
        machinery_rental_enabled = excluded.machinery_rental_enabled,
        cold_storage_enabled = excluded.cold_storage_enabled,
        wholesale_prices_enabled = excluded.wholesale_prices_enabled,
        qr_passport_enabled = excluded.qr_passport_enabled,
        referral_program_enabled = excluded.referral_program_enabled,
        simple_voice_mode_enabled = excluded.simple_voice_mode_enabled,
        maintenance_mode_enabled = excluded.maintenance_mode_enabled,
        commission_pct = excluded.commission_pct,
        transport_base_fee_mad = excluded.transport_base_fee_mad,
        escrow_hold_hours = excluded.escrow_hold_hours,
        referral_discount_pct = excluded.referral_discount_pct,
        updated_by = auth.uid(),
        updated_at = now();

    insert into public.admin_audit_logs (actor_id, action_label_ar, target_label_ar, reason_ar)
    values (
        auth.uid(),
        coalesce(nullif(trim(p_audit_action_ar), ''), 'تحديث إعدادات المنصة'),
        'إعدادات فلاح ماركت العامة',
        coalesce(trim(p_audit_reason_ar), '')
    );

    return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.admin_log_audit_rpc(
    p_action_label_ar text,
    p_target_label_ar text,
    p_reason_ar text default ''
)
returns jsonb
language plpgsql
security definer set search_path = public
as $$
begin
    if not public.is_admin() then
        return jsonb_build_object('ok', false, 'error', 'يتطلب صلاحيات الإدارة');
    end if;

    insert into public.admin_audit_logs (actor_id, action_label_ar, target_label_ar, reason_ar)
    values (auth.uid(), trim(p_action_label_ar), trim(p_target_label_ar), coalesce(trim(p_reason_ar), ''));

    return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.admin_extend_flash_auction_rpc(
    p_auction_id text,
    p_extra_hours int default 2
)
returns jsonb
language plpgsql
security definer set search_path = public
as $$
declare
    v_crop text;
    v_hours int := least(greatest(coalesce(p_extra_hours, 2), 1), 48);
begin
    if not public.is_admin() then
        return jsonb_build_object('ok', false, 'error', 'يتطلب صلاحيات الإدارة');
    end if;

    update public.flash_auctions
    set ends_at = greatest(ends_at, now()) + make_interval(hours => v_hours),
        is_closed = false
    where id = p_auction_id
    returning crop_name_ar into v_crop;

    if v_crop is null then
        return jsonb_build_object('ok', false, 'error', 'المزاد غير موجود');
    end if;

    insert into public.admin_audit_logs (actor_id, action_label_ar, target_label_ar, reason_ar)
    values (auth.uid(), 'تمديد مزاد سريع', v_crop, 'تمديد +' || v_hours || ' ساعات');

    return jsonb_build_object('ok', true);
end;
$$;

-- 7. Atomic User Growth RPCs (Enforcing Account Status & Feature Flags)
create or replace function public.join_group_input_deal_rpc(
    p_deal_id text,
    p_quantity int
)
returns jsonb
language plpgsql
security definer set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_status text;
    v_enabled boolean;
    v_open boolean;
    v_pledged int;
    v_participants int;
begin
    if v_uid is null then
        return jsonb_build_object('ok', false, 'error', 'يرجى تسجيل الدخول أولاً');
    end if;
    if p_quantity is null or p_quantity <= 0 then
        return jsonb_build_object('ok', false, 'error', 'الكمية غير صالحة');
    end if;

    select account_status into v_status from public.profiles where id = v_uid;
    if v_status in ('SUSPENDED', 'BANNED') then
        return jsonb_build_object('ok', false, 'error', 'حسابك غير مسموح له بالمشاركة حالياً');
    end if;

    select group_input_buy_enabled into v_enabled from public.platform_settings where id = 'default';
    if coalesce(v_enabled, true) = false then
        return jsonb_build_object('ok', false, 'error', 'خدمة الشراء الجماعي متوقفة مؤقتاً');
    end if;

    select is_open into v_open from public.group_input_deals where id = p_deal_id for update;
    if v_open is null then
        return jsonb_build_object('ok', false, 'error', 'صفقة الشراء الجماعي غير موجودة');
    end if;
    if not v_open then
        return jsonb_build_object('ok', false, 'error', 'تم إغلاق هذه الصفقة');
    end if;

    insert into public.group_input_pledges (id, deal_id, user_id, quantity)
    values ('gp_' || extract(epoch from now())::bigint || '_' || substr(md5(random()::text), 1, 6), p_deal_id, v_uid, p_quantity);

    update public.group_input_deals
    set pledged_qty = pledged_qty + p_quantity,
        participants_count = participants_count + 1
    where id = p_deal_id
    returning pledged_qty, participants_count into v_pledged, v_participants;

    return jsonb_build_object('ok', true, 'pledged_qty', v_pledged, 'participants_count', v_participants);
end;
$$;

create or replace function public.place_flash_auction_bid_rpc(
    p_auction_id text,
    p_bidder_name text,
    p_amount_mad numeric
)
returns jsonb
language plpgsql
security definer set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_status text;
    v_enabled boolean;
    v_auc public.flash_auctions%rowtype;
begin
    if v_uid is null then
        return jsonb_build_object('ok', false, 'error', 'يرجى تسجيل الدخول للمزايدة');
    end if;

    select account_status into v_status from public.profiles where id = v_uid;
    if v_status in ('BID_RESTRICTED', 'SUSPENDED', 'BANNED') then
        return jsonb_build_object('ok', false, 'error', 'حسابك مقيد عن المزايدة حالياً');
    end if;

    select flash_auctions_enabled into v_enabled from public.platform_settings where id = 'default';
    if coalesce(v_enabled, true) = false then
        return jsonb_build_object('ok', false, 'error', 'خدمة المزادات السريعة متوقفة مؤقتاً');
    end if;

    select * into v_auc from public.flash_auctions where id = p_auction_id for update;
    if not found then
        return jsonb_build_object('ok', false, 'error', 'المزاد غير موجود');
    end if;
    if v_auc.is_closed or v_auc.is_paused or v_auc.ends_at <= now() then
        return jsonb_build_object('ok', false, 'error', 'المزاد متوقف أو منتهي حالياً');
    end if;
    if p_amount_mad is null or p_amount_mad <= greatest(v_auc.current_bid_mad, 0) or p_amount_mad < v_auc.start_price_mad then
        return jsonb_build_object('ok', false, 'error', 'يجب أن يكون العرض أعلى من السعر الحالي');
    end if;

    insert into public.flash_auction_bids (id, auction_id, bidder_id, bidder_name, amount_mad)
    values ('bid_' || extract(epoch from now())::bigint || '_' || substr(md5(random()::text), 1, 6), p_auction_id, v_uid, coalesce(nullif(trim(p_bidder_name), ''), 'مزايد'), p_amount_mad);

    update public.flash_auctions
    set current_bid_mad = p_amount_mad,
        highest_bidder_name = coalesce(nullif(trim(p_bidder_name), ''), 'مزايد'),
        bids_count = bids_count + 1
    where id = p_auction_id;

    return jsonb_build_object('ok', true, 'current_bid_mad', p_amount_mad, 'bids_count', v_auc.bids_count + 1);
end;
$$;

create or replace function public.book_machinery_rpc(
    p_listing_id text,
    p_unit_label text,
    p_quantity int,
    p_date_label text
)
returns jsonb
language plpgsql
security definer set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_status text;
    v_enabled boolean;
    v_mach public.machinery_listings%rowtype;
    v_total numeric(12,2);
    v_booking_id text;
begin
    if v_uid is null then
        return jsonb_build_object('ok', false, 'error', 'يرجى تسجيل الدخول للحجز');
    end if;
    if p_quantity is null or p_quantity <= 0 then
        return jsonb_build_object('ok', false, 'error', 'الكمية غير صالحة');
    end if;

    select account_status into v_status from public.profiles where id = v_uid;
    if v_status in ('SUSPENDED', 'BANNED') then
        return jsonb_build_object('ok', false, 'error', 'حسابك غير مسموح له بالحجز حالياً');
    end if;

    select machinery_rental_enabled into v_enabled from public.platform_settings where id = 'default';
    if coalesce(v_enabled, true) = false then
        return jsonb_build_object('ok', false, 'error', 'خدمة كراء الآليات متوقفة مؤقتاً');
    end if;

    select * into v_mach from public.machinery_listings where id = p_listing_id;
    if not found or not v_mach.available then
        return jsonb_build_object('ok', false, 'error', 'هذه الآلية غير متاحة للحجز حالياً');
    end if;

    if p_unit_label like '%هكتار%' then
        v_total := v_mach.price_per_ha_mad * p_quantity;
    else
        v_total := v_mach.price_per_day_mad * p_quantity;
    end if;

    v_booking_id := 'mb_' || extract(epoch from now())::bigint || '_' || substr(md5(random()::text), 1, 6);

    insert into public.machinery_bookings (id, listing_id, user_id, unit_label, quantity, total_mad, date_label, status_ar)
    values (v_booking_id, p_listing_id, v_uid, p_unit_label, p_quantity, v_total, p_date_label, 'مؤكد مبدئياً');

    return jsonb_build_object('ok', true, 'id', v_booking_id, 'total_mad', v_total);
end;
$$;

create or replace function public.apply_referral_code_rpc(p_referrer_code text)
returns jsonb
language plpgsql
security definer set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_enabled boolean;
    v_pct int;
    v_clean text := upper(trim(coalesce(p_referrer_code, '')));
begin
    if v_uid is null then
        return jsonb_build_object('ok', false, 'error', 'يرجى تسجيل الدخول لتفعيل كود الدعوة');
    end if;
    if length(v_clean) < 4 then
        return jsonb_build_object('ok', false, 'error', 'كود الدعوة غير صالح');
    end if;

    select referral_program_enabled, referral_discount_pct
    into v_enabled, v_pct
    from public.platform_settings where id = 'default';

    if coalesce(v_enabled, true) = false then
        return jsonb_build_object('ok', false, 'error', 'برنامج الإحالة متوقف مؤقتاً');
    end if;

    insert into public.referrals (id, referrer_code, referred_user_id, discount_pct)
    values ('ref_' || extract(epoch from now())::bigint || '_' || substr(md5(random()::text), 1, 6), v_clean, v_uid, coalesce(v_pct, 5));

    return jsonb_build_object('ok', true, 'discount_pct', coalesce(v_pct, 5));
exception
    when unique_violation then
        return jsonb_build_object('ok', false, 'error', 'لقد قمت بتفعيل كود دعوة مسبقاً');
end;
$$;

-- 8. National 12-Region Seed Coverage (Idempotent)
insert into public.cold_storage_hubs (id, name_ar, region_ar, city_ar, capacity_tons, available_tons, temp_range_label, rate_per_ton_day_mad, has_packing_station, phone, certification_ar, is_active) values
    ('cs_marrakech_1', 'محطة تانسيفت للتبريد الفلاحي', 'مراكش - آسفي', 'مراكش', 900, 280, '1°C إلى 7°C', 25.00, true, '+212 5 24 31 22 10', 'ONSSA معتمد', true),
    ('cs_tangier_1', 'وحدة اللوكوس لتبريد الفواكه الحمراء', 'طنجة - تطوان - الحسيمة', 'العرائش', 1100, 310, '0°C إلى 5°C', 29.00, true, '+212 5 39 91 44 55', 'ONSSA / GlobalG.A.P', true),
    ('cs_rabat_1', 'منصة الغرب للتخزين والتلفيف', 'الرباط - سلا - القنيطرة', 'القنيطرة', 1000, 350, '1°C إلى 6°C', 26.00, true, '+212 5 37 36 80 12', 'ONSSA', true),
    ('cs_benimellal_1', 'تعاونية تادلة للتبريد والفرز', 'بني ملال - خنيفرة', 'الفقيه بن صالح', 850, 260, '2°C إلى 8°C', 23.00, true, '+212 5 23 43 70 11', 'ONSSA', true),
    ('cs_draa_1', 'وحدة واحة درعة لتبريد التمور', 'درعة - تافيلالت', 'الرشيدية', 650, 220, '0°C إلى 4°C', 21.00, true, '+212 5 35 57 42 18', 'ONSSA معتمد', true),
    ('cs_dakhla_1', 'محطة الداخلة اللوجستية المبردة', 'الداخلة - وادي الذهب', 'الداخلة', 700, 250, '-1°C إلى 5°C', 30.00, true, '+212 5 28 89 31 00', 'ONSSA / BRC', true)
on conflict (id) do nothing;
