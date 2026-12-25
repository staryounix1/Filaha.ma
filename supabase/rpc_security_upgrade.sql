-- ============================================================================
-- Fellah Market (فلاح ماركت) — Server-Side Atomic RPCs, Incidents & RLS Upgrade
-- Safe to run repeatedly in Supabase Dashboard -> SQL Editor (NO DROP TABLE!).
-- ============================================================================

-- 1. Extend shipments with POD proof metadata
alter table public.shipments
    add column if not exists pod_code text,
    add column if not exists recipient_name text,
    add column if not exists pod_notes text,
    add column if not exists loading_photo_url text;

-- Allow Traders whose order_id matches the shipment to view live GPS & POD proof
drop policy if exists "Farmers and parties view shipments" on public.shipments;
create policy "Farmers and parties view shipments"
    on public.shipments for select
    using (
        auth.uid() = farmer_id
        or auth.uid() = trader_id
        or auth.uid() = transporter_id
        or exists (
            select 1 from public.orders o
            where o.id = shipments.order_id and o.buyer_id = auth.uid()
        )
        or (status = 'OPEN' and public.current_user_role() = 'TRANSPORTER')
        or public.is_admin()
    );

-- 2. Field Incident Reports table (Bلاغات الميدان للناقلين)
create table if not exists public.field_incidents (
    id text primary key,
    trip_id text not null,
    user_id uuid not null references auth.users(id) on delete cascade,
    category_ar text not null,
    description text not null,
    photo_url text,
    status text not null default 'OPEN' check (status in ('OPEN', 'REVIEWING', 'RESOLVED')),
    created_at timestamptz not null default now()
);

create index if not exists idx_field_incidents_user on public.field_incidents (user_id, created_at desc);

alter table public.field_incidents enable row level security;

drop policy if exists "Users view own field incidents" on public.field_incidents;
create policy "Users view own field incidents"
    on public.field_incidents for select
    using (auth.uid() = user_id or public.is_admin());

drop policy if exists "Users create own field incidents" on public.field_incidents;
create policy "Users create own field incidents"
    on public.field_incidents for insert
    with check (auth.uid() = user_id);

-- 3. Atomic RPC: Transporter accepts an OPEN shipment (prevents double-claiming)
create or replace function public.accept_shipment_rpc(p_shipment_id text)
returns jsonb
language plpgsql
security definer set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_order_id text;
begin
    if v_uid is null then
        return jsonb_build_object('ok', false, 'error', 'يرجى تسجيل الدخول أولاً');
    end if;

    update public.shipments
    set transporter_id = v_uid,
        status = 'ASSIGNED',
        updated_at = now()
    where id = p_shipment_id
      and status = 'OPEN'
      and transporter_id is null
    returning order_id into v_order_id;

    if not found then
        return jsonb_build_object('ok', false, 'error', 'هذه المهمة تم حجزها مسبقاً من ناقل آخر أو لم تعد متاحة');
    end if;

    if v_order_id is not null and v_order_id <> '' then
        update public.orders
        set status = 'DELIVERING',
            farmer_stage = 'WAITING_TRANSPORT',
            updated_at = now()
        where id = v_order_id;
    end if;

    return jsonb_build_object('ok', true, 'shipment_id', p_shipment_id, 'order_id', coalesce(v_order_id, ''));
end;
$$;

-- 4. Atomic RPC: Submit POD, complete shipment & order, and credit wallet safely
create or replace function public.submit_shipment_pod_rpc(
    p_shipment_id text,
    p_pod_code text,
    p_recipient_name text,
    p_pod_notes text default '',
    p_loading_photo_url text default null,
    p_proof_photo_url text default null
)
returns jsonb
language plpgsql
security definer set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_shipment record;
    v_tx_id text;
begin
    if v_uid is null then
        return jsonb_build_object('ok', false, 'error', 'يرجى تسجيل الدخول أولاً');
    end if;

    if length(trim(coalesce(p_pod_code, ''))) < 4 then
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

    update public.shipments
    set status = 'DELIVERED',
        pod_code = trim(p_pod_code),
        recipient_name = nullif(trim(p_recipient_name), ''),
        pod_notes = nullif(trim(p_pod_notes), ''),
        loading_photo_url = coalesce(nullif(trim(p_loading_photo_url), ''), loading_photo_url),
        proof_photo_url = coalesce(nullif(trim(p_proof_photo_url), ''), proof_photo_url),
        updated_at = now()
    where id = p_shipment_id;

    if v_shipment.order_id is not null and v_shipment.order_id <> '' then
        update public.orders
        set status = 'COMPLETED',
            farmer_stage = 'COMPLETED',
            updated_at = now()
        where id = v_shipment.order_id;
    end if;

    if coalesce(v_shipment.fee_mad, 0) > 0 and v_shipment.transporter_id is not null then
        v_tx_id := 'ttx_' || p_shipment_id;
        insert into public.wallet_transactions (id, user_id, title_ar, amount_mad, is_credit, status_ar)
        values (
            v_tx_id,
            v_shipment.transporter_id,
            'أجرة شحنة ' || p_shipment_id || ' (POD ' || trim(p_pod_code) || ')',
            v_shipment.fee_mad,
            true,
            'مكتملة'
        )
        on conflict (id) do nothing;
    end if;

    return jsonb_build_object('ok', true, 'shipment_id', p_shipment_id, 'credited_mad', coalesce(v_shipment.fee_mad, 0));
end;
$$;

-- 5. Atomic RPC: Server-verified bank withdrawal request (minimum 100 MAD)
create or replace function public.request_wallet_withdrawal_rpc(
    p_amount_mad numeric,
    p_rib text default ''
)
returns jsonb
language plpgsql
security definer set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_has_rows boolean;
    v_balance numeric := 0;
    v_tx_id text;
begin
    if v_uid is null then
        return jsonb_build_object('ok', false, 'error', 'يرجى تسجيل الدخول أولاً');
    end if;

    if p_amount_mad is null or p_amount_mad < 100 then
        return jsonb_build_object('ok', false, 'error', 'الحد الأدنى للسحب البنكي هو 100 درهم');
    end if;

    select exists(select 1 from public.wallet_transactions where user_id = v_uid),
           coalesce(sum(case when is_credit then amount_mad else -amount_mad end), 0)
    into v_has_rows, v_balance
    from public.wallet_transactions
    where user_id = v_uid;

    if v_has_rows and v_balance < p_amount_mad then
        return jsonb_build_object('ok', false, 'error', 'الرصيد المتاح غير كافٍ لإتمام عملية السحب');
    end if;

    v_tx_id := 'wd_' || replace(gen_random_uuid()::text, '-', '');
    insert into public.wallet_transactions (id, user_id, title_ar, amount_mad, is_credit, status_ar)
    values (
        v_tx_id,
        v_uid,
        case when length(trim(coalesce(p_rib, ''))) > 0
             then 'تحويل بنكي (' || trim(p_rib) || ')'
             else 'طلب سحب بنكي فوري' end,
        p_amount_mad,
        false,
        'قيد التحويل'
    );

    return jsonb_build_object('ok', true, 'tx_id', v_tx_id);
end;
$$;

-- Refresh PostgREST schema & function cache immediately
notify pgrst, 'reload schema';
