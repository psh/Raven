@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui

import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.RectangleShape
import raven.compose.ui.graphics.RoundedCornerShape
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** How a chain is split into decorations (spec section 6, Modifiers that draw). */
class DecorationsPlanTest {
    private val red = BackgroundElement(Color.Red, RectangleShape)
    private val blue = BackgroundElement(Color.Blue, RectangleShape)
    private val outline = BorderElement(1.dp, Color.Black, RectangleShape)
    private val shadow = ShadowElement(4.dp, RectangleShape, clip = true)
    private val padding = PaddingElement(16.dp, 16.dp, 16.dp, 16.dp)

    private fun plan(vararg elements: Modifier.Element): LayerPlan = planLayers(elements.fold(Modifier as Modifier) { chain, e -> chain then e })

    @Test
    fun aChainWithoutDrawingHasNoDecorationAndOneSegment() {
        val plan = plan(padding, SizeElement(48.dp, 48.dp))
        assertEquals(0, plan.decorations.size)
        assertEquals(listOf(listOf(padding, SizeElement(48.dp, 48.dp))), plan.segments)
    }

    @Test
    fun shadowBackgroundAndBorderInDrawingOrderAreOneBorder() {
        val plan = plan(shadow, red, outline, padding)
        assertEquals(listOf<DecorationSpec>(BorderSpec(RectangleShape, shadow, red, outline)), plan.decorations)
        assertEquals(listOf(emptyList(), listOf<Modifier.Element>(padding)), plan.segments, "the padding is inside the border")
    }

    @Test
    fun paddingBetweenNestsASecondBorder() {
        val plan = plan(red, padding, blue)
        assertEquals(2, plan.decorations.size)
        assertEquals(listOf(emptyList(), listOf<Modifier.Element>(padding), emptyList()), plan.segments)
    }

    @Test
    fun aPartTakenOrOutOfOrderOrAnotherShapeNests() {
        assertEquals(2, plan(red, blue).decorations.size, "a second background")
        assertEquals(2, plan(outline, red).decorations.size, "a background after a border would hide it")
        assertEquals(2, plan(red, BorderElement(1.dp, Color.Black, RoundedCornerShape(8.dp))).decorations.size, "another shape")
    }

    @Test
    fun nodeWideElementsNeitherBreakARunNorTakeALayer() {
        val plan = plan(red, TestTagElement("t"), FillElement(horizontal = true, vertical = false), outline)
        assertEquals(1, plan.decorations.size)
        assertTrue(plan.segments[1].any { it is TestTagElement })
    }

    @Test
    fun drawBehindIsADecorationOfItsOwn() {
        val draw = DrawBehindElement {}
        val plan = plan(red, draw, outline)
        assertEquals(3, plan.decorations.size)
        assertIs<DrawBehindSpec>(plan.decorations[1])
    }

    @Test
    fun withoutDecorationsTheDrawingElementsAreDropped() {
        assertEquals(listOf(listOf<Modifier.Element>(padding)), LayerPlan.none(Modifier.then(red).then(padding)).segments)
    }
}
