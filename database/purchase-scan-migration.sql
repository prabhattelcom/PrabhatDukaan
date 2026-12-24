-- Prabhat Telecom: purchase invoice scan fields
-- Run this once in Supabase SQL Editor before using bulk purchase scan.
alter table public.products
  add column if not exists purchase_rate numeric(12,2) not null default 0,
  add column if not exists markup_percent numeric(6,2) not null default 5;

comment on column public.products.purchase_rate is 'Last verified purchase rate per sellable unit';
comment on column public.products.markup_percent is 'Default selling markup percentage applied to purchase rate';
