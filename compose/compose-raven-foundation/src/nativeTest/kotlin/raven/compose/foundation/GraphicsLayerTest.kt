@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import raven.compose.animation.core.Animatable
import raven.compose.animation.core.LinearEasing
import raven.compose.animation.core.tween
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.size
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.RenderTransformElement
import raven.compose.ui.geometry.Offset
import raven.compose.ui.graphics.TransformOrigin
import raven.compose.ui.graphics.graphicsLayer
import raven.compose.ui.test.click
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GraphicsLayerTest {
    @Test
    fun eachPropertyReachesRaven() = runRavenTest {
        setContent {
            Box(Modifier.size(100.dp, 40.dp).testTag("a").graphicsLayer(scaleX = 2f, scaleY = 3f, alpha = 0.5f, translationX = 10f, translationY = 20f, transformOrigin = TransformOrigin(0f, 0f))) {}
            Box(Modifier.size(100.dp, 40.dp).testTag("b").graphicsLayer(scaleX = 0.5f)) {}
        }
        val a = onNodeWithTag("a").fetchNode()
        assertEquals(0.5f, a.appliedAlpha)
        assertEquals(RenderTransformElement(10f, 20f, 2f, 3f, 0f, 0f), a.appliedRenderTransform)
        assertEquals(RenderTransformElement(0f, 0f, 0.5f, 1f, 50f, 20f), onNodeWithTag("b").fetchNode().appliedRenderTransform, "about the middle")
    }

    @Test
    fun theLambdaFormFollowsAnAnimatedValueWithoutRecomposing() = runRavenTest {
        var compositions = 0
        setContent {
            val x = remember { Animatable(0f) }
            LaunchedEffect(Unit) { x.animateTo(100f, tween(200, easing = LinearEasing)) }
            SideEffect { compositions++ }
            Box(Modifier.size(50.dp).testTag("box").graphicsLayer { translationX = x.value }) {}
        }
        mainClock.autoAdvance = false
        val before = compositions
        mainClock.advanceTimeBy(100)
        val mid = onNodeWithTag("box").fetchNode().appliedRenderTransform!!.translationX
        assertTrue(mid in 20f..80f, "mid-way: $mid")
        mainClock.advanceTimeBy(200)
        assertEquals(100f, onNodeWithTag("box").fetchNode().appliedRenderTransform!!.translationX)
        assertEquals(before, compositions, "it moved without recomposing")
    }

    @Test
    fun layoutAndHitTestingAreUnchanged() = runRavenTest {
        var clicks = 0
        setContent {
            Box(Modifier.size(200.dp)) {
                Box(Modifier.size(50.dp).testTag("box").graphicsLayer(translationX = 120f, scaleX = 2f).clickable { clicks++ }) {}
            }
        }
        val rect = widgetRect(onNodeWithTag("box").fetchWidget())
        assertEquals(50f, rect.width)
        onNodeWithTag("box").performMouseInput { click(Offset(25f, 25f)) }
        assertEquals(1, clicks, "where it is laid out, not where it is drawn")
    }
}
