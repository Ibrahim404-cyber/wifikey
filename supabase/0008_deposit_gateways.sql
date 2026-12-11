-- WiFi Key — 0008_deposit_gateways.sql
-- Multi-gateway deposits (bKash / Nagad / Rocket) + store method on orders.

alter table public.orders add column if not exists method text not null default 'Nagad';

-- seed gateway receiver numbers (admin edits via the admin panel)
insert into public.settings (key, value) values ('bkash_number', '+8801XXXXXXXXX')
on conflict (key) do nothing;
insert into public.settings (key, value) values ('rocket_number', '+8801XXXXXXXXX')
on conflict (key) do nothing;

-- replace the 3-arg submit_order with a 4-arg version that records the gateway.
drop function if exists public.submit_order(uuid, text, numeric);

create or replace function public.submit_order(
  p_package uuid,
  p_reference text default '',
  p_amount numeric default 0,
  p_method text default 'Nagad'
)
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
  insert into public.orders (user_id, phone, credits, price, reference, amount_sent, method)
  values (auth.uid(), coalesce(ph,''), p.credits, p.price,
          coalesce(p_reference,''), coalesce(p_amount,0), coalesce(p_method,'Nagad'));
  return json_build_object('success', true, 'message', 'Order placed — admin will verify & approve');
end;
$$;
