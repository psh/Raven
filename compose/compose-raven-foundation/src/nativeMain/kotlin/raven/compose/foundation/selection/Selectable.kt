package raven.compose.foundation.selection

import raven.compose.foundation.Indication
import raven.compose.foundation.clickable
import raven.compose.foundation.interaction.MutableInteractionSource
import raven.compose.ui.Modifier
import raven.compose.ui.semantics.AccessibleRole
import raven.compose.ui.semantics.Role
import raven.compose.ui.semantics.ToggleableState
import raven.compose.ui.semantics.semantics

// Compose's selection modifiers: a `clickable` with an accessible selected or checked state, which
// is Raven's checked state (spec section 6, Interaction and semantics).

/**
 * One of a set, chosen by clicking (a tab, a radio row), as Compose's: [onClick] when clicked,
 * [selected] read by screen readers, under [role], with `clickable`'s indication.
 */
public fun Modifier.selectable(selected: Boolean, enabled: Boolean = true, role: Role? = null, onClick: () -> Unit): Modifier =
    semantics { this.selected = selected }.clickable(enabled = enabled, role = role, onClick = onClick)

/** As [selectable], emitting into [interactionSource] and showing [indication], as `clickable`'s. */
public fun Modifier.selectable(
    selected: Boolean,
    interactionSource: MutableInteractionSource?,
    indication: Indication?,
    enabled: Boolean = true,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier = semantics { this.selected = selected }.clickable(interactionSource, indication, enabled, role = role, onClick = onClick)

/** On or off, flipped by clicking, as Compose's: [onValueChange] with the new value, [value] read by screen readers. */
public fun Modifier.toggleable(value: Boolean, enabled: Boolean = true, role: Role? = null, onValueChange: (Boolean) -> Unit): Modifier =
    semantics { toggleableState = if (value) ToggleableState.On else ToggleableState.Off }
        .clickable(enabled = enabled, role = role) { onValueChange(!value) }

/** As [toggleable], emitting into [interactionSource] and showing [indication]. */
public fun Modifier.toggleable(
    value: Boolean,
    interactionSource: MutableInteractionSource?,
    indication: Indication?,
    enabled: Boolean = true,
    role: Role? = null,
    onValueChange: (Boolean) -> Unit,
): Modifier = semantics { toggleableState = if (value) ToggleableState.On else ToggleableState.Off }
    .clickable(interactionSource, indication, enabled, role = role) { onValueChange(!value) }

/** On, off or mixed (a "select all"), as Compose's: [onClick] when clicked; Raven reads mixed as off. */
public fun Modifier.triStateToggleable(state: ToggleableState, enabled: Boolean = true, role: Role? = null, onClick: () -> Unit): Modifier =
    semantics { toggleableState = state }.clickable(enabled = enabled, role = role, onClick = onClick)

/** As [triStateToggleable], emitting into [interactionSource] and showing [indication]. */
public fun Modifier.triStateToggleable(
    state: ToggleableState,
    interactionSource: MutableInteractionSource?,
    indication: Indication?,
    enabled: Boolean = true,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier = semantics { toggleableState = state }.clickable(interactionSource, indication, enabled, role = role, onClick = onClick)

/** Marks a set of [selectable] items as one group for screen readers, as Compose's: Raven's group role. */
public fun Modifier.selectableGroup(): Modifier = semantics { accessibleRole = AccessibleRole.Group }
