package com.pluck.app.card

import androidx.annotation.DrawableRes
import com.pluck.app.R
import com.pluck.app.eyes.ScreenRecognizer
import com.pluck.app.hands.TapPlan
import com.pluck.core.card.GameCard

/**
 * Binds a pure [GameCard] (its rules and cash-out points, from `:cards`) to its
 * Android-specific parts: how to recognise its screen and where to tap. This is
 * the seam that keeps the Brain and the card rules portable while the pixels
 * and coordinates stay in the app (spec §2, §13).
 */
interface CardBinding {
    val card: GameCard
    val recognizer: ScreenRecognizer
    val tapPlan: TapPlan

    /** The game's logo, shown on the Games list and the game screen. */
    @get:DrawableRes
    val iconRes: Int get() = R.drawable.ic_games_24
}
