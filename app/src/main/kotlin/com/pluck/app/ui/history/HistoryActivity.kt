package com.pluck.app.ui.history

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.color.MaterialColors
import com.pluck.app.R
import com.pluck.app.databinding.ActivityHistoryBinding
import com.pluck.app.databinding.ItemSessionBinding
import com.pluck.app.logbook.RoomLogbook
import com.pluck.app.logbook.room.LogbookDatabase
import com.pluck.core.logbook.SessionRecord
import com.pluck.core.model.Mode
import com.pluck.core.model.StopReason
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.google.android.material.R as MaterialR

/**
 * Past sessions (spec §9): a card list read from the persistent logbook, with a
 * friendly empty state until plays are recorded.
 */
class HistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoryBinding
    private val whenFormat = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val logbook = RoomLogbook(LogbookDatabase.get(this).logbookDao())
        lifecycleScope.launch { render(logbook.recentSessions(RECENT_LIMIT)) }
    }

    private fun render(sessions: List<SessionRecord>) {
        binding.sessionList.removeAllViews()
        binding.emptyState.visibility = if (sessions.isEmpty()) View.VISIBLE else View.GONE
        val inflater = layoutInflater
        for (session in sessions) {
            val row = ItemSessionBinding.inflate(inflater, binding.sessionList, false)
            bind(row, session)
            binding.sessionList.addView(row.root)
        }
    }

    private fun bind(row: ItemSessionBinding, s: SessionRecord) {
        row.sessionCard.text = s.cardName
        row.sessionMode.text = modeLabel(s.mode)
        row.sessionWhen.text = whenFormat.format(Date(s.startedAtMillis))
        row.sessionRounds.text = s.roundsPlayed.toString()

        row.sessionProfit.text = "KSh %+.2f".format(s.profit.shillings)
        val profitAttr = when {
            s.profit.cents > 0 -> MaterialR.attr.colorTertiary
            s.profit.cents < 0 -> MaterialR.attr.colorError
            else -> MaterialR.attr.colorOnSurface
        }
        row.sessionProfit.setTextColor(MaterialColors.getColor(row.sessionProfit, profitAttr))

        val reason = s.stopReason
        if (reason != null) {
            row.sessionStop.visibility = View.VISIBLE
            row.sessionStop.text = getString(R.string.history_stopped, reasonLabel(reason))
        } else {
            row.sessionStop.visibility = View.GONE
        }
    }

    private fun modeLabel(mode: Mode): String = getString(
        when (mode) {
            Mode.LIVE -> R.string.mode_live
            Mode.REPLAY -> R.string.mode_replay
            Mode.WATCH_ONLY -> R.string.mode_watch
        },
    )

    private fun reasonLabel(reason: StopReason): String =
        reason.name.lowercase(Locale.getDefault()).replace('_', ' ')

    private companion object {
        const val RECENT_LIMIT = 50
    }
}
