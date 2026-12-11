package raven.compose.animation.core

import androidx.compose.runtime.Immutable

/** How a repeated animation goes again: from the start, or back the way it came. */
public enum class RepeatMode { Restart, Reverse }

/** How a [StartOffset] moves a repeated animation's start: later, or partway in. */
public enum class StartOffsetType { Delay, FastForward }

/** A repeated animation's start moved by [offsetMillis]: delayed, or fast-forwarded into it, as Compose's. */
@Immutable
public data class StartOffset(val offsetMillis: Int, val offsetType: StartOffsetType = StartOffsetType.Delay)

/**
 * [animation] played [iterations] times, as Compose's: each again from the start, or back and forth
 * with [RepeatMode.Reverse]. It ends where the last play ends.
 */
@Immutable
public class RepeatableSpec<out T>(
    public val iterations: Int,
    public val animation: DurationBasedAnimationSpec<T>,
    public val repeatMode: RepeatMode = RepeatMode.Restart,
    public val initialStartOffset: StartOffset = StartOffset(0),
) : AnimationSpec<T> {
    init {
        require(iterations > 0) { "a repeatable plays at least once, not $iterations times" }
    }

    override fun equals(other: Any?): Boolean =
        other is RepeatableSpec<*> && iterations == other.iterations && animation == other.animation &&
            repeatMode == other.repeatMode && initialStartOffset == other.initialStartOffset

    override fun hashCode(): Int = ((iterations * 31 + animation.hashCode()) * 31 + repeatMode.hashCode()) * 31 + initialStartOffset.hashCode()
}

/** [animation] played for ever, as Compose's; it ends only when cancelled. */
@Immutable
public class InfiniteRepeatableSpec<out T>(
    public val animation: DurationBasedAnimationSpec<T>,
    public val repeatMode: RepeatMode = RepeatMode.Restart,
    public val initialStartOffset: StartOffset = StartOffset(0),
) : AnimationSpec<T> {
    override fun equals(other: Any?): Boolean =
        other is InfiniteRepeatableSpec<*> && animation == other.animation && repeatMode == other.repeatMode &&
            initialStartOffset == other.initialStartOffset

    override fun hashCode(): Int = (animation.hashCode() * 31 + repeatMode.hashCode()) * 31 + initialStartOffset.hashCode()
}

/** [animation] played [iterations] times. */
public fun <T> repeatable(
    iterations: Int,
    animation: DurationBasedAnimationSpec<T>,
    repeatMode: RepeatMode = RepeatMode.Restart,
    initialStartOffset: StartOffset = StartOffset(0),
): RepeatableSpec<T> = RepeatableSpec(iterations, animation, repeatMode, initialStartOffset)

/** [animation] played for ever. */
public fun <T> infiniteRepeatable(
    animation: DurationBasedAnimationSpec<T>,
    repeatMode: RepeatMode = RepeatMode.Restart,
    initialStartOffset: StartOffset = StartOffset(0),
): InfiniteRepeatableSpec<T> = InfiniteRepeatableSpec(animation, repeatMode, initialStartOffset)
