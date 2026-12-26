package com.pluck.app.card.appleoffortune

import com.pluck.core.model.Decision
import com.pluck.core.model.GameState
import com.pluck.core.model.ScreenKind
import com.pluck.vision.BoardGeometry
import com.pluck.vision.RatioPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppleOfFortuneTapPlanTest {

    private val geo = BoardGeometry(
        activeRowTiles = listOf(
            RatioPoint(0.21, 0.6), RatioPoint(0.36, 0.6), RatioPoint(0.50, 0.6),
            RatioPoint(0.64, 0.6), RatioPoint(0.79, 0.6),
        ),
        cashOut = RatioPoint(0.50, 0.95),
        start = RatioPoint(0.70, 0.88),
    )
    private val plan = AppleOfFortuneTapPlan()
    private val picking = GameState(screen = ScreenKind.PICKING)

    @Test fun start_maps_to_the_start_button() =
        assertEquals(geo.start, plan.tapFor(Decision.StartRound, picking, geo))

    @Test fun pick_maps_to_the_tile_in_that_column() =
        assertEquals(geo.activeRowTiles[2], plan.tapFor(Decision.PickTile(2), picking, geo))

    @Test fun cashout_maps_to_the_cashout_button() =
        assertEquals(geo.cashOut, plan.tapFor(Decision.CashOut, picking, geo))

    @Test fun wait_has_no_target() =
        assertNull(plan.tapFor(Decision.Wait, picking, geo))

    @Test fun no_geometry_means_no_target() =
        assertNull(plan.tapFor(Decision.StartRound, picking, null))

    @Test fun out_of_range_column_has_no_target() =
        assertNull(plan.tapFor(Decision.PickTile(9), picking, geo))
}
