package raven.compose.foundation

import raven.compose.foundation.layout.calculateEndPadding
import raven.compose.foundation.layout.calculateStartPadding
import raven.compose.ui.PaddingValues
import raven.compose.ui.unit.LayoutDirection
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/** Foundation's start and end of a `PaddingValues`, the same either way round. */
class PaddingValuesTest {
    @Test
    fun startAndEndAreTheSameEitherWayRound() {
        val padding = PaddingValues(start = 1.dp, top = 2.dp, end = 3.dp, bottom = 4.dp)
        for (direction in LayoutDirection.entries) {
            assertEquals(1.dp, padding.calculateStartPadding(direction), "$direction")
            assertEquals(3.dp, padding.calculateEndPadding(direction), "$direction")
        }
    }
}
