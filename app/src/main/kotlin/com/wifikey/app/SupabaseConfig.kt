package com.wifikey.app

/**
 * Supabase connection config (public client values — anon role, read-only).
 * Project: https://fuptnjprvcmzpmqrrntz.supabase.co
 *
 * The publishable key maps to the `anon` Postgres role, which can only READ
 * active rows of `wifi_passwords`. Admin writes happen from admin.html with
 * an authenticated admin session (RLS + is_admin()), never from the app.
 */
object SupabaseConfig {
    const val URL = "https://fuptnjprvcmzpmqrrntz.supabase.co"
    const val ANON_KEY = "sb_publishable_RoumzuVEQPkozYg_vXHe8w__osKmVSp"
    const val TABLE = "wifi_passwords"
}
