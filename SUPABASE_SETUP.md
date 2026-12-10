# Supabase setup — WiFi Key

The backend is already live and migrated. This file documents the state so a
future agent (or you) can reproduce or extend it.

## Access

- Management API token: `~/.config/supabase/access-token` (sbp_…).
- Run SQL server-side (no direct DB password needed):
  `POST https://api.supabase.com/v1/projects/<ref>/database/query` with body
  `{"query":"…"}` and `Authorization: Bearer <token>`.
- Note: the *previous* project `kivgugrschajpzexsbef` had a broken
  `/database/query` (internal "password authentication failed for user postgres").
  This project `fuptnjprvcmzpmqrrntz` was created 2026-12-10 and works cleanly.

## Project

| key | value |
|---|---|
| ref / id | `fuptnjprvcmzpmqrrntz` |
| URL | `https://fuptnjprvcmzpmqrrntz.supabase.co` |
| organization | `ipstjqxhtzepbhqrgvyu` |
| region | ap-southeast-1, Postgres 17 |

## Keys

- anon (JWT): see `GET /v1/projects/{ref}/api-keys` — role `anon`.
- service_role (JWT): role `service_role` (bypasses RLS — never ship in app/repo).
- publishable: `sb_publishable_RoumzuVEQPkozYg_vXHe8w__osKmVSp` (client, anon role).
- secret: `sb_secret_…` (server-only, not committed).

## Auth config

- `external_email_enabled = true`
- `mailer_autoconfirm = true` (sign-ups auto-confirm — no email verification step)
- `disable_signup = false`

## Schema

`supabase/0001_init.sql` -> `python3 supabase/apply.py`

- `public.wifi_passwords` (id, ssid, bssid, password, security, note, active,
  created_at, updated_at) + `set_updated_at()` trigger bumping `updated_at`.
- `public.admins` (email PK) seeded with `dr.ibrrahim.khalil@gmail.com`.
- `public.is_admin()` (SECURITY DEFINER, reads `auth.users` email vs `admins`).
- RLS: `wifi_passwords` -> anon SELECT on `active=true`; insert/update/delete
  via `is_admin()`. `admins` -> select/insert/delete via `is_admin()` only.

## Verified (2026-12-10)

- Data API round-trip: service_role insert → anon(publishable) read → service_role
  delete all returned 200/204.
