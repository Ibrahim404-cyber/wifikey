-- WiFi Key — 0004_wifi_requests.sql
-- User-submitted WiFi password proposals, admin-approved -> live + reward.

create table if not exists public.wifi_requests (
  id         uuid primary key default gen_random_uuid(),
  user_id    uuid not null references auth.users(id) on delete cascade,
  phone      text not null default '',
  ssid       text not null,
  bssid      text,
  password   text not null,
  security   text not null default 'WPA2',
  status     text not null default 'pending',
  created_at timestamptz not null default now()
);

alter table public.wifi_requests enable row level security;

drop policy if exists "wifi_requests_select_own" on public.wifi_requests;
create policy "wifi_requests_select_own" on public.wifi_requests for select using (auth.uid() = user_id);
drop policy if exists "wifi_requests_insert_own" on public.wifi_requests;
create policy "wifi_requests_insert_own" on public.wifi_requests for insert with check (auth.uid() = user_id);
drop policy if exists "wifi_requests_admin_all" on public.wifi_requests;
create policy "wifi_requests_admin_all" on public.wifi_requests for all using (public.is_admin());

-- submit (validates: SSID required, password >= 8 unless OPEN)
create or replace function public.submit_wifi_request(
  p_ssid text, p_bssid text, p_password text, p_security text
)
returns json language plpgsql security definer set search_path = public as $$
declare
  ph text;
begin
  if p_ssid is null or length(trim(p_ssid)) = 0 then
    return json_build_object('success', false, 'message', 'SSID required');
  end if;
  if upper(coalesce(p_security,'')) <> 'OPEN' and coalesce(length(p_password),0) < 8 then
    return json_build_object('success', false, 'message', 'Password must be at least 8 characters');
  end if;
  select phone into ph from public.profiles where id = auth.uid();
  insert into public.wifi_requests (user_id, phone, ssid, bssid, password, security)
  values (auth.uid(), coalesce(ph,''), trim(p_ssid), nullif(trim(coalesce(p_bssid,'')),''), p_password, coalesce(p_security,'WPA2'));
  return json_build_object('success', true, 'message', 'WiFi submitted — pending admin approval');
end;
$$;

-- approve -> publish to wifi_passwords + grant +1 diamond
create or replace function public.approve_wifi_request(p_req uuid)
returns json language plpgsql security definer set search_path = public as $$
declare
  r public.wifi_requests%rowtype;
begin
  if not public.is_admin() then return json_build_object('success', false, 'message','not admin'); end if;
  select * into r from public.wifi_requests where id = p_req;
  if r.id is null then return json_build_object('success', false, 'message','request not found'); end if;
  if r.status <> 'pending' then return json_build_object('success', false, 'message','already processed'); end if;
  update public.wifi_requests set status = 'approved' where id = p_req;
  insert into public.wifi_passwords (ssid, bssid, password, security, active)
  values (r.ssid, r.bssid, r.password, r.security, true);
  update public.profiles set credits = credits + 1 where id = r.user_id;
  return json_build_object('success', true, 'message', 'Approved — live +1 diamond');
end;
$$;

-- reject
create or replace function public.reject_wifi_request(p_req uuid)
returns json language plpgsql security definer set search_path = public as $$
begin
  if not public.is_admin() then return json_build_object('success', false, 'message','not admin'); end if;
  update public.wifi_requests set status = 'rejected' where id = p_req and status = 'pending';
  return json_build_object('success', true, 'message', 'Rejected');
end;
$$;
