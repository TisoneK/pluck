package com.pluck.app.settings

import android.content.Context
import androidx.annotation.StyleRes
import androidx.appcompat.app.AppCompatDelegate
import com.pluck.app.R
import com.pluck.core.model.Money
import com.pluck.core.model.Rules
import com.pluck.core.model.TileStrategy

/**
 * Small app-preferences seam (SharedPreferences) for session-level options set
 * on the Settings screen. Kept deliberately tiny — one file, typed accessors —
 * so the service and UI share one source of truth without a DI framework.
 */
object PluckPrefs {

    private const val FILE = "pluck_settings"
    private const val KEY_RECORD_ALL = "record_entire_session"
    private const val KEY_SHOW_TAP_TARGETS = "show_tap_targets"
    private const val KEY_AUTOSAVE = "autosave_recordings"
    private const val KEY_LOCATION = "recording_location"
    private const val KEY_RETENTION = "recording_retention"
    private const val KEY_THEME = "brand_theme"
    private const val KEY_NIGHT = "night_mode"

    const val THEME_GREEN = "green"
    const val THEME_BERRY = "berry"
    const val THEME_INDIGO = "indigo"
    const val THEME_TEAL = "teal"

    const val NIGHT_SYSTEM = "system"
    const val NIGHT_LIGHT = "light"
    const val NIGHT_DARK = "dark"

    /** Default number of recordings to keep before the oldest are pruned. */
    const val RETENTION_DEFAULT = 25

    /** Retention value meaning "keep every recording". */
    const val RETENTION_ALL = 0

    /** Recordings are kept only in app-private storage (the source Replay reads). */
    const val LOCATION_APP = "app"

    /** Recordings are also auto-exported as a .zip to the public Downloads/Pluck. */
    const val LOCATION_DOWNLOADS = "downloads"

    private const val KEY_STAKE = "rule_stake_cents"
    private const val KEY_CASH_OUT_ROW = "rule_cash_out_row"
    private const val KEY_SESSION_LOSS = "rule_session_loss_cents"
    private const val KEY_PROFIT = "rule_profit_target_cents"
    private const val KEY_MAX_ROUNDS = "rule_max_rounds"
    private const val KEY_DAILY_LOSS = "rule_daily_loss_cents"
    private const val KEY_TILE_STRATEGY = "rule_tile_strategy" // "random" | "fixed:<col0>"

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

    /**
     * When true (the default), a Watch session's recording is kept automatically
     * when the run ends, so Replay can reuse it with no extra step. When false,
     * the session's frames are discarded on stop and nothing persists.
     */
    fun autosaveRecordings(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AUTOSAVE, true)

    fun setAutosaveRecordings(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTOSAVE, value).apply()
    }

    /**
     * Where an autosaved recording goes: [LOCATION_APP] (app-private only — this
     * is always the source Replay reads) or [LOCATION_DOWNLOADS] (also dropped as
     * a shareable .zip in the public Downloads/Pluck folder). Default app-only.
     */
    fun recordingLocation(context: Context): String =
        prefs(context).getString(KEY_LOCATION, LOCATION_APP) ?: LOCATION_APP

    fun setRecordingLocation(context: Context, value: String) {
        prefs(context).edit().putString(KEY_LOCATION, value).apply()
    }

    /**
     * The most recordings to keep; older ones are pruned when a new session ends.
     * [RETENTION_ALL] (0) keeps everything. Default [RETENTION_DEFAULT].
     */
    fun recordingRetention(context: Context): Int =
        prefs(context).getInt(KEY_RETENTION, RETENTION_DEFAULT)

    fun setRecordingRetention(context: Context, value: Int) {
        prefs(context).edit().putInt(KEY_RETENTION, value).apply()
    }

    /** The selected brand palette (default [THEME_TEAL]); recolors the whole app. */
    fun themeChoice(context: Context): String =
        prefs(context).getString(KEY_THEME, THEME_TEAL) ?: THEME_TEAL

    fun setThemeChoice(context: Context, value: String) {
        prefs(context).edit().putString(KEY_THEME, value).apply()
    }

    /** The theme style resource for the selected palette, to apply per-activity. */
    @StyleRes
    fun themeRes(context: Context): Int = when (themeChoice(context)) {
        THEME_GREEN -> R.style.Theme_Pluck_Green
        THEME_BERRY -> R.style.Theme_Pluck_Berry
        THEME_INDIGO -> R.style.Theme_Pluck_Indigo
        else -> R.style.Theme_Pluck // teal is the base/default
    }

    /** Light/dark preference (default [NIGHT_SYSTEM] — follow the device). */
    fun nightChoice(context: Context): String =
        prefs(context).getString(KEY_NIGHT, NIGHT_SYSTEM) ?: NIGHT_SYSTEM

    fun setNightChoice(context: Context, value: String) {
        prefs(context).edit().putString(KEY_NIGHT, value).apply()
    }

    /** The [AppCompatDelegate] night-mode constant for the saved preference. */
    fun nightMode(context: Context): Int = when (nightChoice(context)) {
        NIGHT_LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
        NIGHT_DARK -> AppCompatDelegate.MODE_NIGHT_YES
        else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
    }

    /**
     * The owner's saved game [Rules], or the spec defaults when nothing is saved
     * (or a saved value is somehow out of range). The engine reads these at
     * session start and locks them for the run (spec §5).
     */
    fun rules(context: Context): Rules {
        val p = prefs(context)
        val d = Rules.APPLE_OF_FORTUNE_DEFAULTS
        return try {
            Rules(
                stake = Money.cents(p.getLong(KEY_STAKE, d.stake.cents)),
                cashOutRow = p.getInt(KEY_CASH_OUT_ROW, d.cashOutRow),
                sessionLossLimit = Money.cents(p.getLong(KEY_SESSION_LOSS, d.sessionLossLimit.cents)),
                sessionProfitTarget = Money.cents(p.getLong(KEY_PROFIT, d.sessionProfitTarget.cents)),
                maxRoundsPerSession = p.getInt(KEY_MAX_ROUNDS, d.maxRoundsPerSession),
                dailyLossLimit = Money.cents(p.getLong(KEY_DAILY_LOSS, d.dailyLossLimit.cents)),
                tileStrategy = parseStrategy(p.getString(KEY_TILE_STRATEGY, null)) ?: d.tileStrategy,
            )
        } catch (_: IllegalArgumentException) {
            d
        }
    }

    fun setRules(context: Context, rules: Rules) {
        prefs(context).edit()
            .putLong(KEY_STAKE, rules.stake.cents)
            .putInt(KEY_CASH_OUT_ROW, rules.cashOutRow)
            .putLong(KEY_SESSION_LOSS, rules.sessionLossLimit.cents)
            .putLong(KEY_PROFIT, rules.sessionProfitTarget.cents)
            .putInt(KEY_MAX_ROUNDS, rules.maxRoundsPerSession)
            .putLong(KEY_DAILY_LOSS, rules.dailyLossLimit.cents)
            .putString(KEY_TILE_STRATEGY, strategyToString(rules.tileStrategy))
            .apply()
    }

    private fun strategyToString(s: TileStrategy): String = when (s) {
        TileStrategy.Random -> "random"
        is TileStrategy.FixedColumn -> "fixed:${s.column}"
    }

    private fun parseStrategy(raw: String?): TileStrategy? = when {
        raw == null -> null
        raw == "random" -> TileStrategy.Random
        raw.startsWith("fixed:") ->
            raw.removePrefix("fixed:").toIntOrNull()
                ?.takeIf { it >= 0 }
                ?.let { TileStrategy.FixedColumn(it) }
        else -> null
    }
}
