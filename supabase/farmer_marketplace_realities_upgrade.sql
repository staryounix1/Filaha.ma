-- ============================================================================
-- Fellah Market (فلاح ماركت) — Farmer Realities & Direct Chat Upgrade
-- Adds: Direct Multi-Party Chat, Price Counter-Offers, Actual Scale Weight &
-- Empty Crates (Tare/Cagots) Tracking, Group Load Consolidation, and
-- CashPlus / WafaCash Agency Withdrawal Channels.
-- Safe to run repeatedly in Supabase Dashboard -> SQL Editor (NO DROP TABLE!).
-- ============================================================================

-- 1. Products: Harvest readiness (على الشجر / جاهز للجني) + Smallholder Group Truck flag
alter table public.products
    add column if not exists harvest_readiness text default 'جاهز للجني فوراً',
    add column if not exists allow_group_transport boolean not null default true;

-- 2. Orders: Actual scale weight (الباسكول), crates count, and negotiated price
alter table public.orders
    add column if not exists actual_weight_kg integer,
    add column if not exists crates_count integer default 0,
    add column if not exists negotiated_price_mad numeric(12,2);

-- 3. Shipments: Actual scale weight, crates delivered/returned, consolidated load flag
alter table public.shipments
    add column if not exists actual_weight_kg integer,
    add column if not exists crates_delivered integer default 0,
    add column if not exists crates_returned integer default 0,
    add column if not exists is_consolidated_load boolean not null default false;

-- 4. Direct Multi-Party Chat & Counter-Offer Negotiation Table
create table if not exists public.direct_messages (
    id text primary key,
    thread_id text not null,
    thread_type text not null default 'TRADER' check (thread_type in ('TRADER', 'TRANSPORTER', 'SUPPORT')),
    sender_id uuid not null references auth.users(id) on delete cascade,
    recipient_id uuid references auth.users(id) on delete set null,
    sender_name text not null,
    partner_name text not null default 'مستخدم فلاح ماركت',
    partner_phone text not null default '',
    body text not null,
    product_id text,
    offer_price_mad numeric(12,2),
    offer_qty integer,
    offer_unit text,
    offer_status text check (offer_status in ('PENDING', 'ACCEPTED', 'COUNTERED', 'REJECTED')),
    attachment_url text,
    created_at timestamptz not null default now()
);

create index if not exists idx_direct_messages_thread
    on public.direct_messages (thread_id, created_at asc);

create index if not exists idx_direct_messages_parties
    on public.direct_messages (sender_id, recipient_id, created_at desc);

alter table public.direct_messages enable row level security;

drop policy if exists "Parties view own direct messages" on public.direct_messages;
create policy "Parties view own direct messages"
    on public.direct_messages for select
    using (
        auth.uid() = sender_id
        or auth.uid() = recipient_id
        or public.is_admin()
    );

drop policy if exists "Authenticated users send direct messages" on public.direct_messages;
create policy "Authenticated users send direct messages"
    on public.direct_messages for insert
    with check (auth.uid() = sender_id);

drop policy if exists "Parties update offer status in direct messages" on public.direct_messages;
create policy "Parties update offer status in direct messages"
    on public.direct_messages for update
    using (
        auth.uid() = sender_id
        or auth.uid() = recipient_id
        or public.is_admin()
    );

-- 5. Upgraded Withdrawal RPC: Supports Bank RIB, CashPlus, and WafaCash Agency Payouts
create or replace function public.request_wallet_withdrawal_rpc(
    p_amount_mad numeric,
    p_rib text default '',
    p_payout_method text default 'تحويل بنكي (RIB)'
)
returns jsonb
language plpgsql
security definer set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_balance numeric(12,2) := 0;
    v_tx_id text;
    v_method text := coalesce(nullif(trim(p_payout_method), ''), 'تحويل بنكي (RIB)');
    v_ref text := trim(coalesce(p_rib, ''));
begin
    if v_uid is null then
        return jsonb_build_object('ok', false, 'error', 'يرجى تسجيل الدخول أولاً');
    end if;

    if p_amount_mad is null or p_amount_mad < 100 then
        return jsonb_build_object('ok', false, 'error', 'الحد الأدنى للسحب هو 100.00 درهم');
    end if;

    select coalesce(sum(case when is_credit then amount_mad else -amount_mad end), 0)
    into v_balance
    from public.wallet_transactions
    where user_id = v_uid
      and status_ar <> 'مرفوضة';

    if p_amount_mad > v_balance then
        return jsonb_build_object('ok', false, 'error', 'الرصيد المتاح (' || round(v_balance, 2) || ' د.م) لا يكفي');
    end if;

    v_tx_id := 'wd_' || replace(gen_random_uuid()::text, '-', '');
    insert into public.wallet_transactions (id, user_id, title_ar, amount_mad, is_credit, status_ar)
    values (
        v_tx_id,
        v_uid,
        'سحب عبر ' || v_method || case when v_ref <> '' then ' (' || left(v_ref, 28) || ')' else '' end,
        round(p_amount_mad, 2),
        false,
        'قيد التحويل'
    );

    return jsonb_build_object('ok', true, 'tx_id', v_tx_id, 'remaining_balance', round(v_balance - p_amount_mad, 2));
end;
$$;

-- 6. Upgraded POD RPC: Saves Actual Scale Weight & Crates Delivered/Returned
create or replace function public.submit_shipment_pod_rpc(
    p_shipment_id text,
    p_pod_code text,
    p_recipient_name text,
    p_pod_notes text default '',
    p_loading_photo_url text default null,
    p_proof_photo_url text default null,
    p_actual_weight_kg integer default null,
    p_crates_delivered integer default 0,
    p_crates_returned integer default 0
)
returns jsonb
language plpgsql
security definer set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_shipment record;
    v_order record;
    v_expected_pin text;
    v_clean_code text := trim(coalesce(p_pod_code, ''));
    v_tx_id text;
    v_farmer_tx_id text;
    v_commission numeric(12,2) := 0;
    v_farmer_net numeric(12,2) := 0;
    v_farmer_uid uuid;
begin
    if v_uid is null then
        return jsonb_build_object('ok', false, 'error', 'يرجى تسجيل الدخول أولاً');
    end if;

    if length(v_clean_code) < 4 then
        return jsonb_build_object('ok', false, 'error', 'رمز تأكيد التسليم يجب أن يتكون من 4 أرقام على الأقل');
    end if;

    select * into v_shipment
    from public.shipments
    where id = p_shipment_id
    for update;

    if not found then
        return jsonb_build_object('ok', false, 'error', 'الشحنة غير موجودة');
    end if;

    if v_shipment.transporter_id is distinct from v_uid
       and v_shipment.farmer_id is distinct from v_uid
       and not public.is_admin() then
        return jsonb_build_object('ok', false, 'error', 'ليس لديك صلاحية إتمام هذه الشحنة');
    end if;

    if v_shipment.status = 'DELIVERED' then
        return jsonb_build_object('ok', false, 'error', 'تم تأكيد تسليم هذه الشحنة مسبقاً');
    end if;

    if v_shipment.order_id is not null and v_shipment.order_id <> '' then
        select * into v_order
        from public.orders
        where id = v_shipment.order_id
        for update;
    end if;

    v_expected_pin := coalesce(nullif(trim(v_shipment.delivery_pin), ''), nullif(trim(v_order.delivery_pin), ''));
    if v_expected_pin is not null and v_clean_code <> v_expected_pin then
        return jsonb_build_object('ok', false, 'error', 'رمز تأكيد التسليم غير مطابق لرمز التاجر');
    end if;

    if v_order.id is not null and coalesce(v_order.total_mad, 0) > 0 then
        v_commission := round(v_order.total_mad * 0.05, 2);
        v_farmer_net := round(greatest(v_order.total_mad - v_commission - coalesce(v_shipment.fee_mad, 0), 0), 2);
        v_farmer_uid := coalesce(v_shipment.farmer_id, v_order.seller_id);
    end if;

    update public.shipments
    set status = 'DELIVERED',
        pod_code = v_clean_code,
        recipient_name = nullif(trim(p_recipient_name), ''),
        pod_notes = nullif(trim(p_pod_notes), ''),
        loading_photo_url = coalesce(nullif(trim(p_loading_photo_url), ''), loading_photo_url),
        proof_photo_url = coalesce(nullif(trim(p_proof_photo_url), ''), proof_photo_url),
        actual_weight_kg = coalesce(p_actual_weight_kg, actual_weight_kg, estimated_weight_kg),
        crates_delivered = greatest(coalesce(p_crates_delivered, 0), 0),
        crates_returned = greatest(coalesce(p_crates_returned, 0), 0),
        platform_commission_mad = v_commission,
        updated_at = now()
    where id = p_shipment_id;

    if v_order.id is not null then
        update public.orders
        set status = 'COMPLETED',
            farmer_stage = 'COMPLETED',
            actual_weight_kg = coalesce(p_actual_weight_kg, actual_weight_kg),
            crates_count = case when coalesce(p_crates_delivered, 0) > 0 then p_crates_delivered else crates_count end,
            updated_at = now()
        where id = v_order.id;
    end if;

    if coalesce(v_shipment.fee_mad, 0) > 0 and v_shipment.transporter_id is not null then
        v_tx_id := 'ttx_' || p_shipment_id;
        insert into public.wallet_transactions (id, user_id, title_ar, amount_mad, is_credit, status_ar)
        values (
            v_tx_id,
            v_shipment.transporter_id,
            'أجرة شحنة ' || p_shipment_id || ' (POD ' || v_clean_code || ')',
            v_shipment.fee_mad,
            true,
            'مكتملة'
        )
        on conflict (id) do nothing;
    end if;

    if v_farmer_net > 0 and v_farmer_uid is not null then
        v_farmer_tx_id := 'ftx_' || coalesce(v_order.id, p_shipment_id);
        insert into public.wallet_transactions (id, user_id, title_ar, amount_mad, is_credit, status_ar)
        values (
            v_farmer_tx_id,
            v_farmer_uid,
            'مستحقات مبيعات الطلب ' || coalesce(v_order.id, p_shipment_id) || ' (صافي الضمان)',
            v_farmer_net,
            true,
            'مكتملة'
        )
        on conflict (id) do nothing;
    end if;

    return jsonb_build_object(
        'ok', true,
        'shipment_id', p_shipment_id,
        'credited_mad', coalesce(v_shipment.fee_mad, 0),
        'farmer_credited_mad', v_farmer_net,
        'commission_mad', v_commission
    );
end;
$$;

notify pgrst, 'reload schema';
