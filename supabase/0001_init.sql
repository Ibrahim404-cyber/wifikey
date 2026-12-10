-- WiFi Key — 0001_init.sql
-- Backend: Supabase project fuptnjprvcmzpmqrrntz (https://fuptnjprvcmzpmqrrntz.supabase.co)
-- Applied via supabase/apply.py through the Management API /database/query endpoint.

-- 1) Password vault (source of truth for SSID/BSSID/Password "patch" sync)
create table if not exists public.wifi_passwords (
  id         uuid primary key default gen_random_uuid(),
  ssid       text not null,
  bssid      text,
  password   text not null,
  security   text not null default 'WPA2',
  note       text,
  active     boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists wifi_passwords_ssid_idx on public.wifi_passwords (lower(ssid));

-- 2) Bump updated_at on any edit — this is what triggers "Patch update found"
create or replace function public.set_updated_at()
returns trigger
language plpgsql
as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

drop trigger if exists trg_wifi_passwords_updated_at on public.wifi_passwords;
create trigger trg_wifi_passwords_updated_at
before update on public.wifi_passwords
for each row execute function public.set_updated_at();

-- 3) Admin allow-list (email -> admin). Seed the owner.
create table if not exists public.admins (
  email    text primary key,
  added_at timestamptz not null default now()
);

insert into public.admins (email)
values ('dr.ibrrahim.khalil@gmail.com')
on conflict (email) do nothing;

-- 4) is_admin() — reads the session user's email and checks the allow-list.
--    security definer -> runs as owner, can read auth.users + public.admins.
create or replace function public.is_admin()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1
    from public.admins a
    where a.email = coalesce(
      (select email from auth.users where id = auth.uid()),
      ''
    )
  );
$$;

-- 5) Enable row level security
alter table public.wifi_passwords enable row level security;
alter table public.admins enable row level security;

-- 6) Policies — anyone (anon, on-device) can READ active passwords; only admin writes.
drop policy if exists "wifi_passwords_select_active" on public.wifi_passwords;
create policy "wifi_passwords_select_active"
on public.wifi_passwords for select
using (active = true);

drop policy if exists "wifi_passwords_admin_insert" on public.wifi_passwords;
create policy "wifi_passwords_admin_insert"
on public.wifi_passwords for insert
with check (public.is_admin());

drop policy if exists "wifi_passwords_admin_update" on public.wifi_passwords;
create policy "wifi_passwords_admin_update"
on public.wifi_passwords for update
using (public.is_admin())
with check (public.is_admin());

drop policy if exists "wifi_passwords_admin_delete" on public.wifi_passwords;
create policy "wifi_passwords_admin_delete"
on public.wifi_passwords for delete
using (public.is_admin());

drop policy if exists "admins_select" on public.admins;
create policy "admins_select"
on public.admins for select
using (public.is_admin());

drop policy if exists "admins_insert" on public.admins;
create policy "admins_insert"
on public.admins for insert
with check (public.is_admin());

drop policy if exists "admins_delete" on public.admins;
create policy "admins_delete"
on public.admins for delete
using (public.is_admin());
