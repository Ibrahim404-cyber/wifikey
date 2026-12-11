-- WiFi Key — 0007_password_requests.sql
-- "Request password" (user asks admin to add a password, supplies none) +
-- admin approves with an admin-typed password.

-- 1) user requests the password for a nearby network (no password provided).
create or replace function public.request_wifi_password(
  p_ssid text, p_bssid text
)
returns json language plpgsql security definer set search_path = public as $$
declare
  ph text;
begin
  if p_ssid is null or length(trim(p_ssid)) = 0 then
    return json_build_object('success', false, 'message', 'SSID required');
  end if;
  select phone into ph from public.profiles where id = auth.uid();
  insert into public.wifi_requests (user_id, phone, ssid, bssid, password, security)
  values (auth.uid(), coalesce(ph,''), trim(p_ssid), nullif(trim(coalesce(p_bssid,'')),''), '', 'WPA2');
  return json_build_object('success', true, 'message', 'Password request sent — admin will add it');
end;
$$;

-- 2) approve: accept an optional admin-supplied password (needed when the request
--    was a "request password" with an empty password). Reward +1 diamond only when
--    the user actually contributed a password.
create or replace function public.approve_wifi_request(p_req uuid, p_password text default '')
returns json language plpgsql security definer set search_path = public as $$
declare
  r public.wifi_requests%rowtype;
  final_pass text;
begin
  if not public.is_admin() then return json_build_object('success', false, 'message','not admin'); end if;
  select * into r from public.wifi_requests where id = p_req;
  if r.id is null then return json_build_object('success', false, 'message','request not found'); end if;
  if r.status <> 'pending' then return json_build_object('success', false, 'message','already processed'); end if;

  final_pass := nullif(trim(coalesce(p_password, '')), '');
  if final_pass is null then
    final_pass := nullif(trim(coalesce(r.password, '')), '');
  end if;

  if upper(coalesce(r.security,'')) <> 'OPEN' and (final_pass is null or length(final_pass) < 1) then
    return json_build_object('success', false, 'message', 'Admin must type the password to approve this request');
  end if;

  update public.wifi_requests set status = 'approved', password = coalesce(final_pass, r.password) where id = p_req;
  insert into public.wifi_passwords (ssid, bssid, password, security, active)
  values (r.ssid, r.bssid, coalesce(final_pass, ''), r.security, true);

  -- reward only a real password contribution, not a bare "request password"
  if nullif(trim(coalesce(r.password,'')),'') is not null then
    update public.profiles set credits = credits + 1 where id = r.user_id;
  end if;

  return json_build_object('success', true, 'message', 'Approved — live');
end;
$$;
