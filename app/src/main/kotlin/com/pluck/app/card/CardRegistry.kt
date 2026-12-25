package com.pluck.app.card

import com.pluck.app.card.appleoffortune.AppleOfFortuneBinding

/**
 * Known game cards, by name. Adding a game means adding a [CardBinding] here —
 * nothing in the Brain or the engine changes (spec §2).
 */
object CardRegistry {

    private val bindings: List<CardBinding> = listOf(
        AppleOfFortuneBinding(),
        // Later: Gems & Mines and other cards (spec §13).
    )

    fun all(): List<CardBinding> = bindings

    fun byName(name: String): CardBinding? = bindings.firstOrNull { it.card.name == name }
}
