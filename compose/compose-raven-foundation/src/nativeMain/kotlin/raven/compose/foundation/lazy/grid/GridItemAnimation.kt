package raven.compose.foundation.lazy.grid

import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_WIDGET_SCROLL_BOX
import raven.cinterop.Rid
import raven.cinterop.Rscroll_box_get_offset
import raven.cinterop.Rwidget_get_parent
import raven.cinterop.Rwidget_get_rect
import raven.cinterop.Rwidget_get_type
import raven.compose.animation.core.Animatable
import raven.compose.animation.core.AnimationSpec
import raven.compose.animation.core.Spring
import raven.compose.animation.core.SpringSpec
import raven.compose.animation.core.TweenSpec
import raven.compose.animation.core.spring
import raven.compose.ui.Modifier
import raven.compose.ui.WidgetFollower
import raven.compose.ui.geometry.Offset
import raven.compose.ui.graphics.graphicsLayer
import raven.compose.ui.unit.IntOffset

internal val DefaultGridFadeSpec: AnimationSpec<Float> = spring(stiffness = Spring.StiffnessMediumLow)
internal val DefaultGridPlacementSpec: AnimationSpec<IntOffset> = spring(stiffness = Spring.StiffnessMediumLow)

/** The animations of one grid's items, by key: where each was in the scroll content, and its glide. */
internal class GridItemAnimator {
    private class ItemAnimation(val fadeIn: AnimationSpec<Float>?, val placement: AnimationSpec<IntOffset>?) {
        val x = Animatable(0f)
        val y = Animatable(0f)
        val alpha = Animatable(1f)
        var place: Offset? = null
    }

    var scope: CoroutineScope? = null
    private val animations = HashMap<Any, ItemAnimation>()
    private var previousCount = -1
    private var inserting = false
    private val gone = HashSet<Any>()

    /**
     * In composition: a set of items with more of them than the last composition's means an insert,
     * whose new keys fade in; in any other composition, new cells are scrolled into view, not inserted.
     */
    fun contentChanged(content: LazyGridContent) {
        // Cells gone since the last composition that didn't come back (in another line) are forgotten.
        gone.forEach { animations.remove(it) }
        gone.clear()
        inserting = previousCount >= 0 && content.count > previousCount
        previousCount = content.count
    }

    fun modifier(key: Any, fadeIn: AnimationSpec<Float>?, placement: AnimationSpec<IntOffset>?): Modifier {
        val animation = animations[key]
        if (animation == null || animation.fadeIn != fadeIn || animation.placement != placement) {
            animations[key] = ItemAnimation(fadeIn, placement).also { it.place = animation?.place }
        }
        return Modifier.graphicsLayer {
            val a = animations[key] ?: return@graphicsLayer
            translationX = a.x.value
            translationY = a.y.value
            alpha = a.alpha.value.coerceIn(0f, 1f)
        }
    }

    /** The cell of [key] is at [place] in the scroll content: one that moved glides from where it was, a new one may fade in. */
    fun placed(key: Any, place: Offset) {
        gone -= key
        val animation = animations[key] ?: return
        val was = animation.place
        animation.place = place
        val placement = animation.placement
        if (was != null && was != place && placement != null) {
            val spec = placement.forFloat()
            val fromX = animation.x.value + (was.x - place.x)
            val fromY = animation.y.value + (was.y - place.y)
            scope?.launch {
                animation.x.snapTo(fromX)
                animation.x.animateTo(0f, spec)
            }
            scope?.launch {
                animation.y.snapTo(fromY)
                animation.y.animateTo(0f, spec)
            }
        } else if (was == null && inserting && animation.fadeIn != null) {
            val fadeIn = animation.fadeIn
            scope?.launch {
                animation.alpha.snapTo(0f)
                animation.alpha.animateTo(1f, fadeIn)
            }
        }
    }

    /**
     * The cell of [key] left the grid's composition: kept until the next one, as an item moved to
     * another line comes back in a new cell of that line, and glides from its old place.
     */
    fun gone(key: Any) {
        gone += key
    }
}

/** Reports its cell's place in the grid's scroll content, once the frame's changes are laid out. */
internal class CellFollower(private val animator: GridItemAnimator, private val key: Any) : WidgetFollower {
    override fun attach(widget: Rid) {}

    override fun follow(widget: Rid) {}

    override fun settle(widget: Rid) {
        contentPlace(widget)?.let { animator.placed(key, it) }
    }

    override fun detach(widget: Rid) {
        animator.gone(key)
    }
}

/** Where [widget] is in the content of the scroll box around it: its place in the box plus the box's offset. */
private fun contentPlace(widget: Rid): Offset? = memScoped {
    var box = Rwidget_get_parent(widget)
    while (box != R_INVALID_ID && Rwidget_get_type(box) != R_WIDGET_SCROLL_BOX) box = Rwidget_get_parent(box)
    if (box == R_INVALID_ID) return null
    val x = alloc<FloatVar>()
    val y = alloc<FloatVar>()
    val bx = alloc<FloatVar>()
    val by = alloc<FloatVar>()
    val ox = alloc<FloatVar>()
    val oy = alloc<FloatVar>()
    Rwidget_get_rect(widget, x.ptr, y.ptr, null, null)
    Rwidget_get_rect(box, bx.ptr, by.ptr, null, null)
    Rscroll_box_get_offset(box, ox.ptr, oy.ptr)
    Offset(x.value - bx.value + ox.value, y.value - by.value + oy.value)
}

@Suppress("UNCHECKED_CAST")
private fun AnimationSpec<*>.forFloat(): AnimationSpec<Float> = when (this) {
    is SpringSpec<*> -> SpringSpec(dampingRatio, stiffness, null)
    is TweenSpec<*> -> this as AnimationSpec<Float>
    else -> spring()
}
