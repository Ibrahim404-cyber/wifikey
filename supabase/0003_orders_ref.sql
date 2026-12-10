-- WiFi Key — 0003_orders_ref.sql
-- Add sender reference (last digits / TrxID) + amount sent to deposit orders.

alter table public.orders add column if not exists reference text default '';
alter table public.orders add column if not exists amount_sent numeric(10,2);

drop function if exists public.submit_order(uuid);

create or replace function public.submit_order(
  p_package uuid,
  p_reference text default '',
  p_amount numeric default 0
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
  insert into public.orders (user_id, phone, credits, price, reference, amount_sent)
  values (auth.uid(), coalesce(ph,''), p.credits, p.price, coalesce(p_reference,''), coalesce(p_amount,0));
  return json_build_object('success', true, 'message', 'Order placed — admin will verify & approve');
end;
$$;
