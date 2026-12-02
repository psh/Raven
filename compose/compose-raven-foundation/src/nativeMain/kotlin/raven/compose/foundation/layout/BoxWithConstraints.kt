@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation.layout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.R_WIDGET_OVERLAY
import raven.cinterop.Rid
import raven.cinterop.Rwidget_get_rect
import raven.compose.ui.Alignment
import raven.compose.ui.ChildKind
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.PanelLayout
import raven.compose.ui.RavenWidget
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.WidgetFollower
import raven.compose.ui.bind
import raven.compose.ui.layout.Constraints
import raven.compose.ui.unit.Dp
import raven.compose.ui.unit.dp
import kotlin.math.roundToInt

/** What [BoxWithConstraints]'s content is composed in: a [BoxScope] that knows the box's size. */
public interface BoxWithConstraintsScope : BoxScope {
    /** The box's size from its last layout, as fixed constraints; unbounded before its first. */
    public val constraints: Constraints
    public val minWidth: Dp
    public val maxWidth: Dp
    public val minHeight: Dp
    public val maxHeight: Dp
}

private class BoxWithConstraintsScopeImpl(override val constraints: Constraints) : BoxWithConstraintsScope {
    private fun Int.toDp(): Dp = if (this == Constraints.Infinity) Dp.Infinity else this.dp
    override val minWidth: Dp get() = constraints.minWidth.toDp()
    override val maxWidth: Dp get() = constraints.maxWidth.toDp()
    override val minHeight: Dp get() = constraints.minHeight.toDp()
    override val maxHeight: Dp get() = constraints.maxHeight.toDp()
}

private val ConstraintsBoxWidget = WidgetDescriptor("BoxWithConstraints", R_WIDGET_OVERLAY, ChildKind.Many)

/**
 * A [Box] whose content knows the box's size, as Compose's: [content] is composed with the size
 * from the box's last layout, and again when it changes, so it settles a frame late (Raven lays out
 * after composing). Before the first layout the constraints are unbounded.
 */
@Composable
public fun BoxWithConstraints(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxWithConstraintsScope.() -> Unit,
) {
    val follower = remember { SizeFollower() }
    val scope = BoxWithConstraintsScopeImpl(follower.constraints)
    RavenWidget(ConstraintsBoxWidget, modifier, {
        bind(PanelLayout(raven.compose.ui.LayoutAxis.None, contentAlignment.horizontal, contentAlignment.vertical))
        bind(follower)
    }) { scope.content() }
}

/** Follows the box's size once a frame, as fixed constraints. */
private class SizeFollower : WidgetFollower {
    var constraints by mutableStateOf(Constraints())

    private fun read(widget: Rid): Constraints? = memScoped {
        val w = alloc<FloatVar>()
        val h = alloc<FloatVar>()
        Rwidget_get_rect(widget, null, null, w.ptr, h.ptr)
        // Not laid out yet: keep the constraints unbounded.
        if (w.value <= 0f && h.value <= 0f) null else Constraints.fixed(w.value.roundToInt(), h.value.roundToInt())
    }

    override fun attach(widget: Rid) {}

    override fun follow(widget: Rid) {
        val now = read(widget) ?: return
        if (now != constraints) constraints = now
    }

    override fun isSettling(widget: Rid): Boolean = read(widget)?.let { it != constraints } ?: false

    override fun detach(widget: Rid) {}
}
