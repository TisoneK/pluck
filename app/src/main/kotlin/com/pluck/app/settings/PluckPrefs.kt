package com.pluck.app.settings

import android.content.Context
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
