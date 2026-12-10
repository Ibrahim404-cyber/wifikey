-- WiFi Key — 0005_reports_unlock.sql
-- User reports + pay-for-unlock (spend 1 diamond to reveal a password).

create table if not exists public.reports (
  id         uuid primary key default gen_random_uuid(),
  user_id    uuid not null references auth.users(id) on delete cascade,
  phone      text not null default '',
  ssid       text not null,
  reason     text not null default '',
  status     text not null default 'pending',
  created_at timestamptz not null default now()
);

alter table public.reports enable row level security;

drop policy if exists "reports_select_own" on public.reports;
create policy "reports_select_own" on public.reports for select using (auth.uid() = user_id);
drop policy if exists "reports_insert_own" on public.reports;
create policy "reports_insert_own" on public.reports for insert with check (auth.uid() = user_id);
drop policy if exists "reports_admin_all" on public.reports;
create policy "reports_admin_all" on public.reports for all using (public.is_admin());

-- submit a report on a network
create or replace function public.submit_report(p_ssid text, p_reason text)
returns json language plpgsql security definer set search_path = public as $$
declare
  ph text;
begin
  if p_ssid is null or length(trim(p_ssid)) = 0 then
    return json_build_object('success', false, 'message', 'SSID required');
  end if;
  select phone into ph from public.profiles where id = auth.uid();
  insert into public.reports (user_id, phone, ssid, reason)
  values (auth.uid(), coalesce(ph,''), trim(p_ssid), coalesce(p_reason,''));
  return json_build_object('success', true, 'message', 'Report submitted');
end;
$$;

-- spend 1 diamond to unlock a password view
create or replace function public.spend_unlock()
returns json language plpgsql security definer set search_path = public as $$
declare
  c int;
begin
  insert into public.profiles (id, phone) values (auth.uid(), '')
  on conflict (id) do nothing;
  select credits into c from public.profiles where id = auth.uid();
  if c < 1 then
    return json_build_object('success', false, 'message', 'no_balance', 'credits', c);
  end if;
  update public.profiles set credits = credits - 1 where id = auth.uid() returning credits into c;
  return json_build_object('success', true, 'message', 'unlocked', 'credits', c);
end;
$$;
