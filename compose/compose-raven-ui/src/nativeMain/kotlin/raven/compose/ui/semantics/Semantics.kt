package raven.compose.ui.semantics

import raven.cinterop.RAccessibleRole
import raven.cinterop.R_FALSE
import raven.cinterop.R_ROLE_ALERT
import raven.cinterop.R_ROLE_BUTTON
import raven.cinterop.R_ROLE_CANVAS
import raven.cinterop.R_ROLE_CHECKBOX
import raven.cinterop.R_ROLE_COMBO_BOX
import raven.cinterop.R_ROLE_DIALOG
import raven.cinterop.R_ROLE_DOCUMENT
import raven.cinterop.R_ROLE_GROUP
import raven.cinterop.R_ROLE_HEADING
import raven.cinterop.R_ROLE_IMAGE
import raven.cinterop.R_ROLE_LINK
import raven.cinterop.R_ROLE_LIST
import raven.cinterop.R_ROLE_LIST_ITEM
import raven.cinterop.R_ROLE_MENU
import raven.cinterop.R_ROLE_MENU_BAR
import raven.cinterop.R_ROLE_MENU_ITEM
import raven.cinterop.R_ROLE_NONE
import raven.cinterop.R_ROLE_PANE
import raven.cinterop.R_ROLE_PROGRESS_BAR
import raven.cinterop.R_ROLE_RADIO_BUTTON
import raven.cinterop.R_ROLE_SCROLL_BAR
import raven.cinterop.R_ROLE_SEPARATOR
import raven.cinterop.R_ROLE_SLIDER
import raven.cinterop.R_ROLE_SPIN_BUTTON
import raven.cinterop.R_ROLE_STATUS_BAR
import raven.cinterop.R_ROLE_TAB
import raven.cinterop.R_ROLE_TABLE
import raven.cinterop.R_ROLE_TAB_LIST
import raven.cinterop.R_ROLE_TAB_PANEL
import raven.cinterop.R_ROLE_TEXT
import raven.cinterop.R_ROLE_TEXT_FIELD
import raven.cinterop.R_ROLE_TOGGLE_BUTTON
import raven.cinterop.R_ROLE_TOOLBAR
import raven.cinterop.R_ROLE_TREE
import raven.cinterop.R_ROLE_TREE_ITEM
import raven.cinterop.R_ROLE_WINDOW
import raven.cinterop.R_TRUE
import raven.cinterop.Raccessibility_announce
import raven.cinterop.Rid
import raven.cinterop.Rwidget_set_accessible_description
import raven.compose.ui.Modifier

// What the screen reader sees beyond Raven's own description of each widget (section 7). Raven
// names and describes every widget by itself; these replace or add to what it says.

/** What a widget is, for the screen reader, as in Compose. [AccessibleRole] has every role Raven knows. */
public enum class Role(internal val raven: RAccessibleRole) {
    Button(R_ROLE_BUTTON),
    Checkbox(R_ROLE_CHECKBOX),
    Switch(R_ROLE_TOGGLE_BUTTON),
    RadioButton(R_ROLE_RADIO_BUTTON),
    Tab(R_ROLE_TAB),
    Image(R_ROLE_IMAGE),
    DropdownList(R_ROLE_COMBO_BOX),
}

/** Each of Raven's accessible roles: compose-raven's extension of [Role]. [None] leaves the widget out, its children kept. */
public enum class AccessibleRole(internal val raven: RAccessibleRole) {
    None(R_ROLE_NONE),
    Window(R_ROLE_WINDOW),
    Group(R_ROLE_GROUP),
    Text(R_ROLE_TEXT),
    Heading(R_ROLE_HEADING),
    Link(R_ROLE_LINK),
    Button(R_ROLE_BUTTON),
    ToggleButton(R_ROLE_TOGGLE_BUTTON),
    Checkbox(R_ROLE_CHECKBOX),
    RadioButton(R_ROLE_RADIO_BUTTON),
    Slider(R_ROLE_SLIDER),
    ProgressBar(R_ROLE_PROGRESS_BAR),
    SpinButton(R_ROLE_SPIN_BUTTON),
    TextField(R_ROLE_TEXT_FIELD),
    Document(R_ROLE_DOCUMENT),
    ComboBox(R_ROLE_COMBO_BOX),
    List(R_ROLE_LIST),
    ListItem(R_ROLE_LIST_ITEM),
    Tree(R_ROLE_TREE),
    TreeItem(R_ROLE_TREE_ITEM),
    Table(R_ROLE_TABLE),
    MenuBar(R_ROLE_MENU_BAR),
    Menu(R_ROLE_MENU),
    MenuItem(R_ROLE_MENU_ITEM),
    TabList(R_ROLE_TAB_LIST),
    Tab(R_ROLE_TAB),
    TabPanel(R_ROLE_TAB_PANEL),
    Toolbar(R_ROLE_TOOLBAR),
    StatusBar(R_ROLE_STATUS_BAR),
    Dialog(R_ROLE_DIALOG),
    Alert(R_ROLE_ALERT),
    Image(R_ROLE_IMAGE),
    Canvas(R_ROLE_CANVAS),
    Separator(R_ROLE_SEPARATOR),
    ScrollBar(R_ROLE_SCROLL_BAR),
    Pane(R_ROLE_PANE),
}

/** What a [semantics] block sets. A property left null keeps what Raven says by itself. */
public class SemanticsPropertyReceiver internal constructor() {
    /** The name the screen reader reads, in place of the widget's text or the Text that labels it. */
    public var contentDescription: String? = null

    /** What the widget is. */
    public var role: Role? = null

    /** What the widget is, from all of Raven's roles. It wins over [role] and [heading]. */
    public var accessibleRole: AccessibleRole? = null

    /** A longer explanation, read after the name. */
    public var accessibleDescription: String? = null

    /**
     * The on or off state the screen reader reads, for a widget that toggles without being a
     * Checkbox or a Switch (a custom toggle). null keeps the widget's own. The app owns it: an
     * [onClick] action updates it.
     */
    public var toggleableState: ToggleableState? = null

    /**
     * Whether the widget is the one selected among its kind (a tab, a radio button, a row), as
     * Compose's: Raven's checked state, which [toggleableState] wins over.
     */
    public var selected: Boolean? = null

    /** What state the widget is in, in words ("Muted", "3 of 5"): the description, which [accessibleDescription] wins over. */
    public var stateDescription: String? = null

    /** Announces the widget's text, or [contentDescription], each time it changes, as Compose's live region. */
    public var liveRegion: LiveRegionMode? = null

    internal var isHeading = false
    internal var isHidden = false
    internal var onClickAction: (() -> Boolean)? = null

    /**
     * What a screen reader's press does (VoiceOver's, Narrator's), a custom widget's too; it
     * doesn't change what the pointer or the keyboard do. A disabled widget can't be pressed. The
     * returned value is Compose's "handled", which Raven doesn't use.
     */
    public fun onClick(action: () -> Boolean) {
        onClickAction = action
    }

    /** Makes the widget a heading, which screen readers let the user jump between. A [role] wins over it. */
    public fun heading() {
        isHeading = true
    }

    /** Hides the widget, and everything in it, from screen readers: for decoration. */
    public fun hideFromAccessibility() {
        isHidden = true
    }
}

/** What a [semantics] block set, read once when the chain is built, so equal blocks make equal chains. */
internal data class SemanticsElement(
    val contentDescription: String? = null,
    val role: Role? = null,
    val accessibleRole: AccessibleRole? = null,
    val accessibleDescription: String? = null,
    val isHeading: Boolean = false,
    val isHidden: Boolean = false,
    val toggleableState: ToggleableState? = null,
    val onClick: (() -> Boolean)? = null,
    val selected: Boolean? = null,
    val stateDescription: String? = null,
    val liveRegion: LiveRegionMode? = null,
    /** `semantics(mergeDescendants = true)`: named by its descendants' texts, which screen readers then skip. */
    val mergeDescendants: Boolean = false,
    /** `clearAndSetSemantics`: its descendants skipped, the widget only what the block sets. */
    val clearDescendants: Boolean = false,
) : Modifier.Element {
    /** This element, with what [later] sets in the same chain winning. */
    fun then(later: SemanticsElement): SemanticsElement = SemanticsElement(
        contentDescription = later.contentDescription ?: contentDescription,
        role = later.role ?: role,
        accessibleRole = later.accessibleRole ?: accessibleRole,
        accessibleDescription = later.accessibleDescription ?: accessibleDescription,
        isHeading = isHeading || later.isHeading,
        isHidden = isHidden || later.isHidden,
        toggleableState = later.toggleableState ?: toggleableState,
        onClick = later.onClick ?: onClick,
        selected = later.selected ?: selected,
        stateDescription = later.stateDescription ?: stateDescription,
        liveRegion = later.liveRegion ?: liveRegion,
        mergeDescendants = mergeDescendants || later.mergeDescendants,
        clearDescendants = clearDescendants || later.clearDescendants,
    )

    /** Raven's checked state: the toggleable state's, else the selection's; -1 for the widget's own. */
    val checked: Int get() = when (toggleableState) {
        ToggleableState.On -> 1
        ToggleableState.Off, ToggleableState.Indeterminate -> 0
        null -> when (selected) {
            true -> 1
            false -> 0
            null -> -1
        }
    }

    /** The description Raven is given: the accessible description, else the state's. */
    val description: String? get() = accessibleDescription ?: stateDescription

    /** Whether the node's names or announcements follow its descendants, read again each frame. */
    val followsDescendants: Boolean get() = mergeDescendants || clearDescendants || liveRegion != null

    /**
     * The role Raven is given: [accessibleRole], [role], then a heading's, or else [default]. A
     * widget Raven doesn't expose by itself ([bare]: a panel) is given one when it has something to
     * read: a checkbox's when it toggles, a radio button's when it is selectable, a group's when it
     * merges or clears its descendants; screen readers would not find it otherwise.
     */
    fun ravenRole(default: RAccessibleRole, bare: Boolean = false): RAccessibleRole =
        accessibleRole?.raven ?: role?.raven ?: when {
            isHeading -> R_ROLE_HEADING
            !bare -> default
            toggleableState != null -> R_ROLE_CHECKBOX
            selected != null -> R_ROLE_RADIO_BUTTON
            mergeDescendants || clearDescendants -> R_ROLE_GROUP
            else -> default
        }
}

/**
 * Tells screen readers about the widget: `Modifier.semantics { contentDescription = "Play" }`.
 * Several in a chain add up, the later one winning for each property. With [mergeDescendants],
 * the widget is read as one: named by what the block sets, else by its descendants' texts joined,
 * and its descendants are skipped (spec section 6, Interaction and semantics).
 */
public fun Modifier.semantics(mergeDescendants: Boolean = false, properties: SemanticsPropertyReceiver.() -> Unit): Modifier =
    this then elementOf(SemanticsPropertyReceiver().apply(properties), mergeDescendants, clear = false)

/**
 * Tells screen readers only what [properties] set, as Compose's: the widget's descendants are
 * skipped, and its name is the one set here.
 */
public fun Modifier.clearAndSetSemantics(properties: SemanticsPropertyReceiver.() -> Unit): Modifier =
    this then elementOf(SemanticsPropertyReceiver().apply(properties), merge = false, clear = true)

private fun elementOf(receiver: SemanticsPropertyReceiver, merge: Boolean, clear: Boolean): SemanticsElement = SemanticsElement(
    receiver.contentDescription, receiver.role, receiver.accessibleRole, receiver.accessibleDescription,
    receiver.isHeading, receiver.isHidden, receiver.toggleableState, receiver.onClickAction,
    receiver.selected, receiver.stateDescription, receiver.liveRegion, merge, clear,
)

/**
 * On, off or mixed, for [SemanticsPropertyReceiver.toggleableState]. Raven has no mixed state, so
 * [Indeterminate] reads as off.
 */
public enum class ToggleableState { On, Off, Indeterminate }

/** How a live region's changes are announced: [Assertive] interrupts what is being read. */
public enum class LiveRegionMode { Polite, Assertive }

/**
 * Has the screen reader read [text] (a save that ended, an error), through the window that is
 * active. With [assertive] it interrupts what is being read. Nothing happens while no screen
 * reader runs. Call it on the UI thread: from an event handler or an effect.
 */
public fun announceForAccessibility(text: String, assertive: Boolean = false) {
    accessibilityCalls.announce(text, assertive)
}

/** The accessibility calls whose effect Raven doesn't let a test read: the tests replace [accessibilityCalls]. */
internal open class AccessibilityCalls {
    open fun setDescription(widget: Rid, description: String?) = Rwidget_set_accessible_description(widget, description)

    open fun announce(text: String, assertive: Boolean) = Raccessibility_announce(text, if (assertive) R_TRUE else R_FALSE)
}

internal var accessibilityCalls: AccessibilityCalls = AccessibilityCalls()
