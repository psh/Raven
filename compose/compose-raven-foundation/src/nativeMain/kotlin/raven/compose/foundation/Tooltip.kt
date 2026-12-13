package raven.compose.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import raven.compose.foundation.gestures.MutatePriority
import raven.compose.foundation.layout.Box
import raven.compose.ui.Alignment
import raven.compose.ui.Modifier
import raven.compose.ui.Popup
import raven.compose.ui.PopupPositionProvider
import raven.compose.ui.PopupProperties
import raven.compose.ui.geometry.Offset
import raven.compose.ui.input.key.onPreviewKeyEvent
import raven.compose.ui.input.pointer.PointerEventType
import raven.compose.ui.input.pointer.onPointerEvent
import raven.compose.ui.unit.DpOffset
import raven.compose.ui.unit.IntOffset
import raven.compose.ui.unit.IntSize
import raven.compose.ui.unit.LayoutDirection
import raven.compose.ui.unit.dp
import kotlin.math.roundToInt

// TooltipArea and BasicTooltipBox (spec section 6, Keys and tooltips): a composable tooltip in a
// Popup, shown by hovering. Modifier.tooltip(text) stays as Raven's own text tooltip.

/** Waits [millis] of the frame clock, which the test clock drives. */
private suspend fun awaitMillis(millis: Long) {
    val start = withFrameMillis { it }
    while (withFrameMillis { it } - start < millis) Unit
}

/** Where [alignment] puts a popup of [size] against [point]: `BottomEnd` below and after it, `Center` on it. */
private fun placeAgainst(point: IntOffset, size: IntSize, alignment: Alignment, direction: LayoutDirection): IntOffset {
    val fx = when (alignment.horizontal) {
        Alignment.Start -> 0f
        Alignment.End -> 1f
        else -> 0.5f
    }.let { if (direction == LayoutDirection.Rtl) 1f - it else it }
    val fy = when (alignment.vertical) {
        Alignment.Top -> 0f
        Alignment.Bottom -> 1f
        else -> 0.5f
    }
    return IntOffset(point.x - (size.width * (1f - fx)).roundToInt(), point.y - (size.height * (1f - fy)).roundToInt())
}

/** Kept [margin] inside the window where it fits. */
private fun IntOffset.inside(size: IntSize, window: IntSize, margin: Int): IntOffset = IntOffset(
    x.coerceIn(margin, maxOf(margin, window.width - size.width - margin)),
    y.coerceIn(margin, maxOf(margin, window.height - size.height - margin)),
)

/** Where a [TooltipArea]'s tooltip goes, as Compose's. */
public sealed interface TooltipPlacement {
    /**
     * At the pointer, as it was when the tooltip showed, moved by [offset] and placed against it by
     * [alignment] (`BottomEnd`: below and after it), kept [windowMargin] inside the window.
     */
    public class CursorPoint(
        public val offset: DpOffset = DpOffset(0.dp, 0.dp),
        public val alignment: Alignment = Alignment.BottomEnd,
        public val windowMargin: raven.compose.ui.unit.Dp = 4.dp,
    ) : TooltipPlacement

    /** Against the point [anchor] gives on the area's rectangle, placed by [alignment] and moved by [offset]. */
    public class ComponentRect(
        public val anchor: Alignment = Alignment.BottomCenter,
        public val alignment: Alignment = Alignment.BottomCenter,
        public val offset: DpOffset = DpOffset(0.dp, 0.dp),
    ) : TooltipPlacement
}

/** The popup position a placement gives, the pointer at [cursor] in the area. */
private fun TooltipPlacement.provider(cursor: Offset): PopupPositionProvider = PopupPositionProvider { bounds, window, direction, size ->
    when (this) {
        is TooltipPlacement.CursorPoint -> {
            val point = IntOffset(
                bounds.left + (cursor.x + offset.x.value).roundToInt(),
                bounds.top + (cursor.y + offset.y.value).roundToInt(),
            )
            placeAgainst(point, size, alignment, direction).inside(size, window, windowMargin.value.roundToInt())
        }
        is TooltipPlacement.ComponentRect -> {
            val fx = when (anchor.horizontal) {
                Alignment.Start -> 0f
                Alignment.End -> 1f
                else -> 0.5f
            }.let { if (direction == LayoutDirection.Rtl) 1f - it else it }
            val fy = when (anchor.vertical) {
                Alignment.Top -> 0f
                Alignment.Bottom -> 1f
                else -> 0.5f
            }
            val point = IntOffset(
                bounds.left + (bounds.width * fx).roundToInt() + offset.x.value.roundToInt(),
                bounds.top + (bounds.height * fy).roundToInt() + offset.y.value.roundToInt(),
            )
            placeAgainst(point, size, alignment, direction).inside(size, window, 0)
        }
    }
}

/** The pointer over an area, and whether its tooltip shows. */
private class HoverState {
    var hovered by mutableStateOf(false)
    var cursor by mutableStateOf(Offset.Zero)
    // each move while it waits starts the wait again, as Compose's
    var moves by mutableStateOf(0)
    var shown by mutableStateOf(false)
    // where the pointer was when it showed: the tooltip stays there
    var shownAt by mutableStateOf(Offset.Zero)
}

/**
 * Shows [tooltip] in a popup when the pointer rests over [content] for [delayMillis], as
 * Compose's: placed by [tooltipPlacement], hidden when the pointer leaves, presses, or a key is
 * pressed. The tooltip takes no input and draws its own background (a `Surface`, say).
 */
@Composable
public fun TooltipArea(
    tooltip: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    delayMillis: Int = 500,
    tooltipPlacement: TooltipPlacement = TooltipPlacement.CursorPoint(offset = DpOffset(0.dp, 16.dp)),
    content: @Composable () -> Unit,
) {
    val state = remember { HoverState() }
    LaunchedEffect(state.hovered, state.moves) {
        if (!state.hovered || state.shown) return@LaunchedEffect
        awaitMillis(delayMillis.toLong())
        state.shownAt = state.cursor
        state.shown = true
    }
    Box(
        modifier
            .onPointerEvent(PointerEventType.Enter) { e ->
                state.cursor = e.changes.firstOrNull()?.position ?: state.cursor
                state.hovered = true
            }
            .onPointerEvent(PointerEventType.Move) { e ->
                state.cursor = e.changes.firstOrNull()?.position ?: state.cursor
                if (!state.shown) state.moves++
            }
            .onPointerEvent(PointerEventType.Exit) {
                state.hovered = false
                state.shown = false
            }
            .onPointerEvent(PointerEventType.Press) { state.shown = false }
            .onPreviewKeyEvent {
                state.shown = false
                false
            },
    ) {
        content()
        if (state.shown) {
            Popup(tooltipPlacement.provider(state.shownAt), properties = PopupProperties(focusable = false, dismissOnClickOutside = false)) { tooltip() }
        }
    }
}

/** Whether a [BasicTooltipBox]'s tooltip shows, as Compose's. */
@Stable
public interface BasicTooltipState {
    public val isVisible: Boolean

    /** Whether it stays until it is dismissed; otherwise it goes after 1.5 s. */
    public val isPersistent: Boolean

    /** Shows the tooltip, and waits until it goes. */
    public suspend fun show(mutatePriority: MutatePriority = MutatePriority.Default)

    /** Hides it. */
    public fun dismiss()

    /** Its box left the composition. */
    public fun onDispose()
}

private class TooltipStateImpl(initialIsVisible: Boolean, override val isPersistent: Boolean) : BasicTooltipState {
    override var isVisible by mutableStateOf(initialIsVisible)
    // which show is current: a dismiss or a newer show ends an older one's wait
    private var shows = 0

    override suspend fun show(mutatePriority: MutatePriority) {
        val mine = ++shows
        isVisible = true
        if (isPersistent) {
            while (isVisible && shows == mine) withFrameMillis { }
        } else {
            val start = withFrameMillis { it }
            while (isVisible && shows == mine && withFrameMillis { it } - start < 1500) Unit
            if (shows == mine) isVisible = false
        }
    }

    override fun dismiss() {
        shows++
        isVisible = false
    }

    override fun onDispose() = dismiss()
}

/** A [BasicTooltipState], remembered, as Compose's. */
@Composable
public fun rememberBasicTooltipState(initialIsVisible: Boolean = false, isPersistent: Boolean = true): BasicTooltipState =
    remember(isPersistent) { TooltipStateImpl(initialIsVisible, isPersistent) }

/**
 * [content] with [tooltip] in a popup placed by [positionProvider] while [state] says it shows, as
 * Compose's. With [enableUserInput], the pointer coming over the content shows it and leaving
 * hides it; [focusable] lets the tooltip take the keyboard.
 */
@Composable
public fun BasicTooltipBox(
    positionProvider: PopupPositionProvider,
    tooltip: @Composable () -> Unit,
    state: BasicTooltipState,
    modifier: Modifier = Modifier,
    focusable: Boolean = true,
    enableUserInput: Boolean = true,
    content: @Composable () -> Unit,
) {
    var hovered by remember { mutableStateOf(false) }
    LaunchedEffect(hovered, enableUserInput) {
        if (enableUserInput && hovered) state.show()
    }
    androidx.compose.runtime.DisposableEffect(state) { onDispose { state.onDispose() } }
    Box(
        if (!enableUserInput) modifier else modifier
            .onPointerEvent(PointerEventType.Enter) { hovered = true }
            .onPointerEvent(PointerEventType.Exit) {
                hovered = false
                if (!state.isPersistent) state.dismiss()
            },
    ) {
        content()
        if (state.isVisible) {
            Popup(positionProvider, onDismissRequest = { state.dismiss() }, properties = PopupProperties(focusable = focusable)) { tooltip() }
        }
    }
}
