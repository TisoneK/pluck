package com.pluck.app.settings

import android.content.Context

/**
 * Small app-preferences seam (SharedPreferences) for session-level options set
 * on the Settings screen. Kept deliberately tiny — one file, typed accessors —
 * so the service and UI share one source of truth without a DI framework.
 */
object PluckPrefs {

    private const val FILE = "pluck_settings"
    private const val KEY_RECORD_ALL = "record_entire_session"
    private const val KEY_SHOW_TAP_TARGETS = "show_tap_targets"

    private fun prefs(context: Context) =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /**
     * When true, the watch-only recorder saves **every** captured frame until the
     * user hits Stop — a diagnostic capture of a whole run, including the result
     * and non-game screens that the default gating skips. Default false keeps the
     * privacy-preserving behaviour (only recognised gameplay frames are saved).
     */
    fun recordEntireSession(context: Context): Boolean =
        prefs(context).getBoolean(KEY_RECORD_ALL, false)

    fun setRecordEntireSession(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_RECORD_ALL, value).apply()
    }

    /**
     * When true, the overlay draws a marker on each located tap target (the active
     * row's tiles and the cash-out / start button) over the live screen, so the
     * owner can confirm the aim lands correctly before LIVE tapping is enabled. A
     * validation aid; default false. No taps are dispatched either way.
     */
    fun showTapTargets(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHOW_TAP_TARGETS, false)

    fun setShowTapTargets(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_SHOW_TAP_TARGETS, value).apply()
    }
}
