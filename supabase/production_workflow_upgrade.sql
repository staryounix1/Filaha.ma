-- ============================================================================
-- Fellah Market (فلاح ماركت) — Production Workflow Upgrade (All 6 Features)
-- Safe to run repeatedly in Supabase Dashboard -> SQL Editor (NO DROP TABLE!).
-- ============================================================================

-- 1. Dynamic Trader-Owned POD PIN & Route Metadata
alter table public.orders
    add column if not exists delivery_pin text;

alter table public.shipments
    add column if not exists delivery_pin text,
    add column if not exists freight_distance_km integer default 0,
    add column if not exists platform_commission_mad numeric(12,2) default 0,
    add column if not exists origin_lat double precision,
    add column if not exists origin_lng double precision,
    add column if not exists dest_lat double precision,
    add column if not exists dest_lng double precision;

-- 2. Verification Status on Profiles & Submissions Pipeline
alter table public.profiles
    add column if not exists is_verified boolean not null default false,
    add column if not exists verification_status text not null default 'UNVERIFIED';

create table if not exists public.verification_submissions (
    id text primary key,
    user_id uuid not null references auth.users(id) on delete cascade,
    role text not null check (role in ('FARMER', 'TRANSPORTER', 'TRADER')),
    doc_type_ar text not null,
    doc_number text not null default '',
    doc_url text not null,
    status text not null default 'PENDING' check (status in ('PENDING', 'VERIFIED', 'REJECTED')),
    review_note text,
    created_at timestamptz not null default now()
);

create index if not exists idx_verification_submissions_user
    on public.verification_submissions (user_id, created_at desc);

alter table public.verification_submissions enable row level security;

drop policy if exists "Users view own verification submissions" on public.verification_submissions;
create policy "Users view own verification submissions"
    on public.verification_submissions for select
    using (auth.uid() = user_id or public.is_admin());

drop policy if exists "Users insert own verification submissions" on public.verification_submissions;
create policy "Users insert own verification submissions"
    on public.verification_submissions for insert
    with check (auth.uid() = user_id);

drop policy if exists "Admins update verification submissions" on public.verification_submissions;
create policy "Admins update verification submissions"
    on public.verification_submissions for update
    using (public.is_admin());

-- RPC: Submit verification document and mark profile PENDING safely
create or replace function public.submit_verification_doc_rpc(
    p_id text,
    p_role text,
    p_doc_type_ar text,
    p_doc_number text,
    p_doc_url text
)
returns jsonb
language plpgsql
security definer set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
begin
    if v_uid is null then
        return jsonb_build_object('ok', false, 'error', 'يرجى تسجيل الدخول أولاً');
    end if;

    insert into public.verification_submissions (id, user_id, role, doc_type_ar, doc_number, doc_url, status)
    values (
        p_id,
        v_uid,
        upper(coalesce(nullif(trim(p_role), ''), 'FARMER')),
        coalesce(nullif(trim(p_doc_type_ar), ''), 'وثيقة توثيق'),
        coalesce(trim(p_doc_number), ''),
        p_doc_url,
        'PENDING'
    )
    on conflict (id) do update
    set doc_url = excluded.doc_url,
        doc_number = excluded.doc_number,
        status = 'PENDING';

    update public.profiles
    set verification_status = case when is_verified then 'VERIFIED' else 'PENDING' end,
        updated_at = now()
    where id = v_uid;

    return jsonb_build_object('ok', true, 'submission_id', p_id, 'status', 'PENDING');
end;
$$;

-- 3. Upgraded Atomic POD RPC: Enforce Trader PIN + Escrow Payout Split (Transporter + Farmer - 5% Fee)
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
        platform_commission_mad = v_commission,
        updated_at = now()
    where id = p_shipment_id;

    if v_order.id is not null then
        update public.orders
        set status = 'COMPLETED',
            farmer_stage = 'COMPLETED',
            updated_at = now()
        where id = v_order.id;
    end if;

    -- Credit Transporter Freight Fee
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

    -- Credit Farmer Net Product Payout (Order Total - 5% Platform Fee - Freight)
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

-- 4. Allow TRADER / TRANSPORTER roles in profiles safely
alter table public.profiles drop constraint if exists profiles_role_check;
alter table public.profiles
    add constraint profiles_role_check
    check (role in ('BUYER', 'TRADER', 'FARMER', 'TRANSPORTER', 'ADMIN'));

-- 5. Admin Mini-Console RPCs (Verifications & Withdrawal Approvals)
create or replace function public.admin_list_pending_verifications_rpc()
returns jsonb
language plpgsql
security definer set search_path = public
as $$
declare
    v_rows jsonb;
begin
    if not public.is_admin() then
        return jsonb_build_object('ok', false, 'error', 'يتطلب صلاحيات الإدارة');
    end if;

    select coalesce(jsonb_agg(row_data), '[]'::jsonb)
    into v_rows
    from (
        select jsonb_build_object(
            'id', vs.id,
            'user_id', vs.user_id,
            'user_name', coalesce(nullif(p.full_name, ''), p.email, 'مستخدم'),
            'user_phone', coalesce(p.phone, ''),
            'role', vs.role,
            'doc_type_ar', vs.doc_type_ar,
            'doc_number', vs.doc_number,
            'doc_url', vs.doc_url,
            'status', vs.status,
            'created_at', to_char(vs.created_at, 'YYYY-MM-DD')
        ) as row_data
        from public.verification_submissions vs
        left join public.profiles p on p.id = vs.user_id
        order by case when vs.status = 'PENDING' then 0 else 1 end, vs.created_at desc
        limit 50
    ) t;

    return jsonb_build_object('ok', true, 'items', v_rows);
end;
$$;

create or replace function public.admin_review_verification_rpc(
    p_submission_id text,
    p_approve boolean,
    p_note text default ''
)
returns jsonb
language plpgsql
security definer set search_path = public
as $$
declare
    v_sub record;
    v_next_status text := case when p_approve then 'VERIFIED' else 'REJECTED' end;
begin
    if not public.is_admin() then
        return jsonb_build_object('ok', false, 'error', 'يتطلب صلاحيات الإدارة');
    end if;

    select * into v_sub from public.verification_submissions where id = p_submission_id for update;
    if not found then
        return jsonb_build_object('ok', false, 'error', 'الطلب غير موجود');
    end if;

    update public.verification_submissions
    set status = v_next_status,
        review_note = nullif(trim(p_note), '')
    where id = p_submission_id;

    update public.profiles
    set is_verified = p_approve,
        verification_status = v_next_status,
        updated_at = now()
    where id = v_sub.user_id;

    return jsonb_build_object('ok', true, 'status', v_next_status);
end;
$$;

create or replace function public.admin_list_pending_withdrawals_rpc()
returns jsonb
language plpgsql
security definer set search_path = public
as $$
declare
    v_rows jsonb;
begin
    if not public.is_admin() then
        return jsonb_build_object('ok', false, 'error', 'يتطلب صلاحيات الإدارة');
    end if;

    select coalesce(jsonb_agg(row_data), '[]'::jsonb)
    into v_rows
    from (
        select jsonb_build_object(
            'id', wt.id,
            'user_name', coalesce(nullif(p.full_name, ''), p.email, 'مستخدم'),
            'user_phone', coalesce(p.phone, ''),
            'role', coalesce(p.role, 'FARMER'),
            'title_ar', wt.title_ar,
            'amount_mad', wt.amount_mad,
            'status_ar', wt.status_ar,
            'created_at', to_char(wt.created_at, 'YYYY-MM-DD')
        ) as row_data
        from public.wallet_transactions wt
        left join public.profiles p on p.id = wt.user_id
        where wt.is_credit = false
        order by case when wt.status_ar = 'قيد التحويل' then 0 else 1 end, wt.created_at desc
        limit 50
    ) t;

    return jsonb_build_object('ok', true, 'items', v_rows);
end;
$$;

create or replace function public.admin_approve_withdrawal_rpc(
    p_tx_id text,
    p_approve boolean
)
returns jsonb
language plpgsql
security definer set search_path = public
as $$
declare
    v_next_status text := case when p_approve then 'مكتملة' else 'مرفوضة' end;
begin
    if not public.is_admin() then
        return jsonb_build_object('ok', false, 'error', 'يتطلب صلاحيات الإدارة');
    end if;

    update public.wallet_transactions
    set status_ar = v_next_status
    where id = p_tx_id and is_credit = false;

    if not found then
        return jsonb_build_object('ok', false, 'error', 'عملية السحب غير موجودة');
    end if;

    return jsonb_build_object('ok', true, 'status_ar', v_next_status);
end;
$$;

-- Refresh PostgREST schema & function cache immediately
notify pgrst, 'reload schema';
