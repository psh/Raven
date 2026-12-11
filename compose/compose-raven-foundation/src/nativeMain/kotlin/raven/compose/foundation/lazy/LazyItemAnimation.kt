package raven.compose.foundation.lazy

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import raven.compose.animation.core.Animatable
import raven.compose.animation.core.AnimationSpec
import raven.compose.animation.core.Spring
import raven.compose.animation.core.SpringSpec
import raven.compose.animation.core.TweenSpec
import raven.compose.animation.core.spring
import raven.compose.ui.Modifier
import raven.compose.ui.graphics.graphicsLayer
import raven.compose.ui.unit.IntOffset

// animateItem (section 8, Lazy list extras): a list's items gliding to new places, fading in when
// inserted and out when removed, driven once a frame through each item's graphics layer.

internal val DefaultItemFadeSpec: AnimationSpec<Float> = spring(stiffness = Spring.StiffnessMediumLow)
internal val DefaultItemPlacementSpec: AnimationSpec<IntOffset> = spring(stiffness = Spring.StiffnessMediumLow)

/** What an item asked [LazyItemScope.animateItem] for: a null spec turns its part off. */
internal class ItemSpecs(val fadeIn: AnimationSpec<Float>?, val placement: AnimationSpec<IntOffset>?, val fadeOut: AnimationSpec<Float>?)

/** A removed item still fading out: its key, and the index it had, where its slot stays. */
internal data class LazyGhost(val key: Any, val index: Int)

/** The animations of one list's items, by key. */
internal class LazyItemAnimator {
    /** The list's state, for its items' `fillParentMax*`: the list's size. */
    var listState: LazyListState? = null

    /** Where the animations run: the list's effect scope, once it has started. */
    var scope: CoroutineScope? = null

    private class ItemAnimation {
        val offset = Animatable(0f)
        val alpha = Animatable(1f)
        var job: Job? = null
    }

    private val specs = HashMap<Any, ItemSpecs>()
    private val animations = HashMap<Any, ItemAnimation>()
    private val lastPlace = HashMap<Any, Float>()
    private var previous: LazyListItems? = null

    /** Whether an item of the list has asked to be animated: its items are then movable content, for the ghosts. */
    var active: Boolean by mutableStateOf(false)
        private set

    /** The removed items fading out, which the list keeps composed in slots of no size where they were. */
    val ghosts = mutableStateListOf<LazyGhost>()

    /** The Modifier of an item that asked to be animated: its offset and alpha read once a frame. */
    fun modifier(key: Any, itemSpecs: ItemSpecs, vertical: Boolean): Modifier {
        specs[key] = itemSpecs
        if (!active) active = true
        return Modifier.graphicsLayer {
            val animation = animations[key] ?: return@graphicsLayer
            if (vertical) translationY = animation.offset.value else translationX = animation.offset.value
            alpha = animation.alpha.value.coerceIn(0f, 1f)
        }
    }

    /**
     * The list placed its composed items (their starts along the axis, by key): those that moved
     * glide from where they were, those inserted fade in, and those removed fade out as ghosts.
     */
    @Suppress("UNUSED_PARAMETER")
    fun placed(items: LazyListItems, places: Map<Any, Float>, indices: Map<Any, Int>) {
        val before = previous
        for ((key, place) in places) {
            val itemSpecs = specs[key]
            val was = lastPlace[key]
            if (itemSpecs != null) {
                val animation = animations.getOrPut(key) { ItemAnimation() }
                val placement = itemSpecs.placement
                val fadeIn = itemSpecs.fadeIn
                if (was != null && was != place && placement != null) {
                    // From where it is drawn now, which a glide under way has moved, to its new place.
                    val from = animation.offset.value + (was - place)
                    animation.job = scope?.launch {
                        animation.offset.snapTo(from)
                        animation.offset.animateTo(0f, placement.forFloat())
                    }
                } else if (was == null && before != null && fadeIn != null && inserted(key, before, items)) {
                    scope?.launch {
                        animation.alpha.snapTo(0f)
                        animation.alpha.animateTo(1f, fadeIn)
                    }
                }
            }
            lastPlace[key] = place
        }
        // Scrolled out of the window: it starts afresh when it comes back. (A removed one is a ghost.)
        for (key in lastPlace.keys.toList()) {
            if (key in places || ghosts.any { it.key == key }) continue
            lastPlace -= key
            forget(key)
        }
        previous = items
    }

    // The items composed last, by key, with their indices, and the list they were in.
    private var lastComposed: Map<Any, Int> = emptyMap()
    private var lastItems: LazyListItems? = null
    private var pending: List<LazyGhost> = emptyList()

    /**
     * In composition: the ghosts to compose, those fading and those just removed (composed last
     * time, gone from [items] where they were, with a fade out), so their composition is kept.
     */
    fun ghostsFor(items: LazyListItems, window: Map<Any, Int>): List<LazyGhost> {
        val before = lastItems
        pending = if (before == null) emptyList() else lastComposed.mapNotNull { (key, index) ->
            if (key in window || specs[key]?.fadeOut == null || ghosts.any { it.key == key }) null
            else if (removed(key, index, before, items)) LazyGhost(key, index) else null
        }
        return ghosts + pending
    }

    /** Once that composition is applied: the new ghosts fade out, and go when they have. */
    fun composed(items: LazyListItems, window: Map<Any, Int>) {
        for (ghost in pending) {
            val fadeOut = specs[ghost.key]?.fadeOut ?: continue
            val animation = animations.getOrPut(ghost.key) { ItemAnimation() }
            ghosts += ghost
            scope?.launch {
                try {
                    animation.alpha.animateTo(0f, fadeOut)
                } finally {
                    ghosts.removeAll { it.key == ghost.key }
                    lastPlace -= ghost.key
                    forget(ghost.key)
                }
            }
        }
        pending = emptyList()
        lastComposed = window
        lastItems = items
    }

    private fun forget(key: Any) {
        animations -= key
        specs -= key
    }

    /** A key new to the list where the list knew its keys before. */
    private fun inserted(key: Any, before: LazyListItems, now: LazyListItems): Boolean {
        val index = now.indexOf(key) ?: return false
        return before.indexOf(key) == null && index in before.keyRange
    }

    /** A key gone from the list where it was. */
    private fun removed(key: Any, index: Int, before: LazyListItems, now: LazyListItems): Boolean =
        before.indexOf(key) != null && now.indexOf(key) == null && (index in now.keyRange || now.count <= index)
}

/** A spec of another type, for animating one float of it. */
@Suppress("UNCHECKED_CAST")
private fun AnimationSpec<*>.forFloat(): AnimationSpec<Float> = when (this) {
    is SpringSpec<*> -> SpringSpec(dampingRatio, stiffness, null)
    is TweenSpec<*> -> this as AnimationSpec<Float>
    else -> spring()
}
