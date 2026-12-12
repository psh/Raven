package raven.compose.foundation.interaction

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import raven.compose.ui.geometry.Offset

/** Something the user does to a composable, as Compose's: a hover, a press, the focus, a drag. */
public interface Interaction

/**
 * The interactions of one or more composables, as Compose's: what [interactions] emits. compose-raven
 * emits them from the widgets' Raven events (spec section 6, Interaction and semantics).
 */
@Stable
public interface InteractionSource {
    public val interactions: Flow<Interaction>
}

/** An [InteractionSource] a composable emits into, as Compose's; [tryEmit] for code that can't suspend. */
@Stable
public interface MutableInteractionSource : InteractionSource {
    public suspend fun emit(interaction: Interaction)

    public fun tryEmit(interaction: Interaction): Boolean
}

/** A new [MutableInteractionSource], as Compose's. */
public fun MutableInteractionSource(): MutableInteractionSource = SharedInteractionSource()

private class SharedInteractionSource : MutableInteractionSource {
    override val interactions = MutableSharedFlow<Interaction>(extraBufferCapacity = 16, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    override suspend fun emit(interaction: Interaction) = interactions.emit(interaction)

    override fun tryEmit(interaction: Interaction): Boolean = interactions.tryEmit(interaction)
}

/** The pointer over a composable, and leaving it. */
public object HoverInteraction {
    public class Enter : Interaction

    public class Exit(public val enter: Enter) : Interaction
}

/** A press, and its end: released over the composable, or cancelled (released elsewhere, or taken by a drag). */
public object PressInteraction {
    public class Press(public val pressPosition: Offset) : Interaction

    public class Release(public val press: Press) : Interaction

    public class Cancel(public val press: Press) : Interaction
}

/** The keyboard focus, and losing it. */
public object FocusInteraction {
    public class Focus : Interaction

    public class Unfocus(public val focus: Focus) : Interaction
}

/** A drag, and its end. */
public object DragInteraction {
    public class Start : Interaction

    public class Stop(public val start: Start) : Interaction

    public class Cancel(public val start: Start) : Interaction
}

/** Whether the source has an unfinished interaction of the kind [starts] and [ends] describe. */
@Composable
private fun InteractionSource.collectIsActive(starts: (Interaction) -> Boolean, ended: (Interaction) -> Interaction?): State<Boolean> {
    val active = remember { mutableStateOf(false) }
    LaunchedEffect(this) {
        val open = ArrayList<Interaction>()
        interactions.collect { interaction ->
            if (starts(interaction)) open += interaction
            ended(interaction)?.let { open -= it }
            active.value = open.isNotEmpty()
        }
    }
    return active
}

/** Whether the pointer is over a composable emitting into this source, as Compose's. */
@Composable
public fun InteractionSource.collectIsHoveredAsState(): State<Boolean> =
    collectIsActive({ it is HoverInteraction.Enter }, { (it as? HoverInteraction.Exit)?.enter })

/** Whether a composable emitting into this source is pressed, as Compose's. */
@Composable
public fun InteractionSource.collectIsPressedAsState(): State<Boolean> =
    collectIsActive({ it is PressInteraction.Press }, { (it as? PressInteraction.Release)?.press ?: (it as? PressInteraction.Cancel)?.press })

/** Whether a composable emitting into this source has the focus, as Compose's. */
@Composable
public fun InteractionSource.collectIsFocusedAsState(): State<Boolean> =
    collectIsActive({ it is FocusInteraction.Focus }, { (it as? FocusInteraction.Unfocus)?.focus })

/** Whether a composable emitting into this source is being dragged, as Compose's. */
@Composable
public fun InteractionSource.collectIsDraggedAsState(): State<Boolean> =
    collectIsActive({ it is DragInteraction.Start }, { (it as? DragInteraction.Stop)?.start ?: (it as? DragInteraction.Cancel)?.start })
