-- WiFi Key — 0002_credits.sql
-- Phone profiles + credit economy (daily claim, packages, Nagad deposits, orders).

-- 1) profiles: one row per auth user (phone, credits, last daily claim)
create table if not exists public.profiles (
  id         uuid primary key references auth.users(id) on delete cascade,
  phone      text not null default '',
  credits    integer not null default 0,
  last_claim date,
  created_at timestamptz not null default now()
);

-- 2) packages: admin-managed credit bundles
create table if not exists public.packages (
  id         uuid primary key default gen_random_uuid(),
  credits    integer not null,
  price      numeric(10,2) not null,
  active     boolean not null default true,
  created_at timestamptz not null default now()
);

-- 3) orders: manual Nagad deposit requests
create table if not exists public.orders (
  id         uuid primary key default gen_random_uuid(),
  user_id    uuid not null references auth.users(id) on delete cascade,
  phone      text not null default '',
  credits    integer not null,
  price      numeric(10,2) not null,
  status     text not null default 'pending',
  created_at timestamptz not null default now()
);

-- 4) settings: key/value (nagad number etc.)
create table if not exists public.settings (
  key   text primary key,
  value text not null default ''
);

-- seed defaults (idempotent)
insert into public.settings (key, value)
select 'nagad_number', '+8801XXXXXXXXX'
where not exists (select 1 from public.settings where key = 'nagad_number');

insert into public.packages (credits, price)
select * from (values (10,10),(30,20),(50,30)) as v(c,p)
where not exists (select 1 from public.packages);

-- enable RLS
alter table public.profiles enable row level security;
alter table public.packages enable row level security;
alter table public.orders  enable row level security;
alter table public.settings enable row level security;

-- profiles: user reads/inserts own (NO update policy — credits via RPC/admin only)
drop policy if exists "profiles_select_own" on public.profiles;
create policy "profiles_select_own" on public.profiles for select using (auth.uid() = id);
drop policy if exists "profiles_insert_own" on public.profiles;
create policy "profiles_insert_own" on public.profiles for insert with check (auth.uid() = id);
drop policy if exists "profiles_admin_all" on public.profiles;
create policy "profiles_admin_all" on public.profiles for all using (public.is_admin());

-- packages: everyone reads active / admin full
drop policy if exists "packages_select" on public.packages;
create policy "packages_select" on public.packages for select using (active = true);
drop policy if exists "packages_admin_all" on public.packages;
create policy "packages_admin_all" on public.packages for all using (public.is_admin());

-- orders: user own select/insert / admin all
drop policy if exists "orders_select_own" on public.orders;
create policy "orders_select_own" on public.orders for select using (auth.uid() = user_id);
drop policy if exists "orders_insert_own" on public.orders;
create policy "orders_insert_own" on public.orders for insert with check (auth.uid() = user_id);
drop policy if exists "orders_admin_all" on public.orders;
create policy "orders_admin_all" on public.orders for all using (public.is_admin());

-- settings: everyone reads / admin writes
drop policy if exists "settings_select" on public.settings;
create policy "settings_select" on public.settings for select using (true);
drop policy if exists "settings_admin_all" on public.settings;
create policy "settings_admin_all" on public.settings for all using (public.is_admin());

-- RPC: set own phone (upsert profile)
create or replace function public.set_my_phone(p_phone text)
returns void language plpgsql security definer set search_path = public as $$
begin
  insert into public.profiles (id, phone) values (auth.uid(), p_phone)
  on conflict (id) do update set phone = excluded.phone;
end;
$$;

-- RPC: claim daily credit — server-enforced once per day (Bangladesh time)
create or replace function public.claim_daily_credit()
returns json language plpgsql security definer set search_path = public as $$
declare
  c int;
  d date := (now() at time zone 'Asia/Dhaka')::date;
  lastd date;
begin
  insert into public.profiles (id, phone) values (auth.uid(), '')
  on conflict (id) do nothing;
  select last_claim into lastd from public.profiles where id = auth.uid();
  if lastd is not distinct from d then
    select credits into c from public.profiles where id = auth.uid();
    return json_build_object('success', false, 'message', 'Already claimed today', 'credits', c);
  end if;
  update public.profiles set credits = credits + 1, last_claim = d
    where id = auth.uid() returning credits into c;
  return json_build_object('success', true, 'message', '+1 credit claimed', 'credits', c);
end;
$$;

-- RPC: submit a deposit order for a package (server derives user + price)
create or replace function public.submit_order(p_package uuid)
returns json language plpgsql security definer set search_path = public as $$
declare
  p public.packages%rowtype;
  ph text;
begin
  select * into p from public.packages where id = p_package and active = true;
  if p.id is null then
    return json_build_object('success', false, 'message', 'package not found');
  end if;
  select phone into ph from public.profiles where id = auth.uid();
  insert into public.orders (user_id, phone, credits, price)
  values (auth.uid(), coalesce(ph,''), p.credits, p.price);
  return json_build_object('success', true, 'message', 'Order placed — send payment, admin will approve');
end;
$$;

-- RPC: admin approves an order -> grants credits + marks paid
create or replace function public.approve_order(p_order uuid)
returns json language plpgsql security definer set search_path = public as $$
declare
  o public.orders%rowtype;
begin
  if not public.is_admin() then
    return json_build_object('success', false, 'message', 'not admin');
  end if;
  select * into o from public.orders where id = p_order;
  if o.id is null then return json_build_object('success', false, 'message', 'order not found'); end if;
  if o.status <> 'pending' then return json_build_object('success', false, 'message', 'already processed'); end if;
  update public.orders set status = 'paid' where id = p_order;
  update public.profiles set credits = credits + o.credits where id = o.user_id;
  return json_build_object('success', true, 'message', 'Approved +' || o.credits || ' credits');
end;
$$;

-- RPC: admin rejects an order
create or replace function public.reject_order(p_order uuid)
returns json language plpgsql security definer set search_path = public as $$
begin
  if not public.is_admin() then return json_build_object('success', false, 'message', 'not admin'); end if;
  update public.orders set status = 'rejected' where id = p_order and status = 'pending';
  return json_build_object('success', true, 'message', 'Rejected');
end;
$$;
