# WiFi Key 🔑
Wi-Fi scanner + password sync app with a Supabase backend and an admin panel.

- **User app** (`app/`): Kotlin + Jetpack Compose. Scans nearby Wi-Fi (SSID list,
  numbered 1-by-1), pulls password entries from Supabase, and pops a
  **"Patch update found — Update / Later"** dialog when the admin changes data
  while the user is online. SSID-primary matching, BSSID shown where available.
- **Admin panel** (`admin.html`): single-file Supabase panel (email/password +
  RLS). Add/edit/delete SSID / BSSID / Password entries + bulk import + admin
  allow-list management.
- **Backend** (`supabase/`): migration + apply script for the Supabase project.

## Architecture

```
User app (.apk) ──scan──▶ phone Wi-Fi radio (SSID list)
      │
      └──GET /rest/v1/wifi_passwords (anon key, read-only)──▶ Supabase (Postgres+Auth)
                                                                  ▲
admin.html ──email/password login, CRUD via RLS is_admin()──────┘
```

The "patch" is **remote data sync**, not a code patch: since only
SSID / BSSID / Password change, the app diffs the server list against its local
cache (signature = `size + max(updated_at)`) and asks the user to Update or
Later. No Play Store push needed.

## Supabase (already provisioned)

| item | value |
|---|---|
| Project | `fuptnjprvcmzpmqrrntz` |
| URL | `https://fuptnjprvcmzpmqrrntz.supabase.co` |
| Region / engine | ap-southeast-1 / Postgres 17 |
| Publishable (anon) key | `sb_publishable_RoumzuVEQPkozYg_vXHe8w__osKmVSp` |
| Table | `public.wifi_passwords` (ssid, bssid, password, security, note, active) |
| Admin check | `public.is_admin()` vs `public.admins` allow-list |
| Seed admin | `dr.ibrrahim.khalil@gmail.com` |

Schema + RLS live in `supabase/0001_init.sql`. Re-apply with:

```bash
python3 supabase/apply.py
```

## Admin flow (first time)

1. Open `admin.html` (host on GitHub Pages / Netlify / Vercel, or open locally).
2. **Sign up** with `dr.ibrrahim.khalil@gmail.com` (already seeded as admin).
3. Add networks — they go live immediately; the app shows them as a patch update.

To promote another email: sign in as admin → "Admin allow-list" → add email.

## User app notes

- **Permissions:** Location (ACCESS_FINE_LOCATION) + Wi-Fi state. On Android 8.1+
  **Location services must be ON** or scan results are empty — the app prompts for it.
- **BSSID / MAC reality:** Android 10+ redacts the BSSID of *nearby* APs to
  `02:00:00:00:00:00` for normal apps; only the connected network's BSSID is
  visible. Matching is therefore SSID-primary; BSSID works on Android ≤ 9 and
  for the connected AP.
- **Connect:** uses `WifiNetworkSuggestion` (Android 10+). Android 9- shows copy
  instead (no programmatic WPA connect).

## Build (GitHub Actions — no local build)

Push to `main` → `.github/workflows/build.yml` runs `./gradlew assembleRelease`
(signed with the debug keystore) and publishes an installable APK to a GitHub
Release. The APK artifact is also uploaded to the run.

For a production/Play Store signature, add a keystore via repo secrets and wire
it into `app/build.gradle.kts` (currently `release.signingConfig = debug`).
