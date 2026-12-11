-- WiFi Key 0009 — drop the old 1-arg approve_wifi_request overload
-- (kept only the 2-arg version so PostgREST stops reporting ambiguity)
drop function if exists public.approve_wifi_request(uuid);
