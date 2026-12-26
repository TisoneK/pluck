package com.pluck.app.ui.games

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.pluck.app.card.CardRegistry
import com.pluck.app.databinding.FragmentGamesBinding
import com.pluck.app.databinding.ItemGameCardBinding
import com.pluck.app.ui.setup.SetupActivity
import com.pluck.core.card.GameCard
import java.util.Locale

/**
 * Games tab (spec §9): the games Pluck supports, one card each. Today that is
 * Apple of Fortune; more ladder games slot in by adding a [CardRegistry] entry.
 * Tapping a card opens [SetupActivity] to configure rules/mode and start a run.
 */
class GamesFragment : Fragment() {

    private var _binding: FragmentGamesBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentGamesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val inflater = layoutInflater
        for (cardBinding in CardRegistry.all()) {
            val card = cardBinding.card
            val row = ItemGameCardBinding.inflate(inflater, binding.gamesList, false)
            row.gameName.text = card.name
            row.gameStatus.text = statusLabel(card)
            row.gameSpecs.text =
                "${card.tilesPerRow} tiles × ${card.rows} rows · min ${card.minStake}"
            row.gameCashouts.text = card.cashOuts.joinToString(
                prefix = "Cash-outs  ",
                separator = " · ",
            ) { "×%.2f".format(it.multiplier) }
            row.gameCardRoot.setOnClickListener {
                startActivity(Intent(requireContext(), SetupActivity::class.java))
            }
            binding.gamesList.addView(row.root)
        }
    }

    private fun statusLabel(card: GameCard): String =
        card.status.name.lowercase(Locale.getDefault())
            .replace('_', ' ')
            .replaceFirstChar { it.uppercase() }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
