-- WiFi Key — 0006_app_update.sql
-- Admin-controlled, forced in-app update gate.

create table if not exists public.app_update (
  id           integer primary key default 1,
  version_code integer not null default 0,
  version_name text not null default '',
  apk_url      text not null default '',
  force        boolean not null default true,
  updated_at   timestamptz not null default now()
);

insert into public.app_update (id, version_code, version_name, apk_url, force)
values (1, 0, '', '', true)
on conflict (id) do nothing;

alter table public.app_update enable row level security;

drop policy if exists "app_update_select" on public.app_update;
create policy "app_update_select" on public.app_update for select using (true);

drop policy if exists "app_update_admin_all" on public.app_update;
create policy "app_update_admin_all" on public.app_update for all using (public.is_admin());
