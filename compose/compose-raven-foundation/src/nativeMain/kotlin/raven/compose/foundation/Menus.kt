package raven.compose.foundation

import raven.compose.ui.graphics.toRaven
import raven.compose.ui.graphics.isSpecified
import raven.compose.ui.graphics.Color
import raven.cinterop.Rmenu_item_set_shortcut_text
import raven.cinterop.Rmenu_set_title_color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import raven.cinterop.R_FALSE
import raven.cinterop.R_ROLE_SEPARATOR
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_MENU
import raven.cinterop.R_WIDGET_MENU_BAR
import raven.cinterop.R_WIDGET_MENU_ITEM
import raven.cinterop.Rmenu_bar_set_native
import raven.cinterop.R_INVALID_ID
import raven.cinterop.Rid
import raven.cinterop.Rmenu_item_set_checkable
import raven.cinterop.Rmenu_item_set_icon
import raven.cinterop.Rmenu_item_set_text
import raven.cinterop.Rmenu_set_title
import raven.cinterop.Rwidget_set_attribute
import raven.compose.ui.ChildKind
import raven.compose.ui.MenuItemChecked
import raven.compose.ui.MenuItemCheckedChanged
import raven.compose.ui.MenuItemClicked
import raven.compose.ui.MenuItemShortcut
import raven.compose.ui.Modifier
import raven.compose.ui.Property
import raven.compose.ui.RavenNode
import raven.compose.ui.RavenWidget
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.bind
import raven.compose.ui.graphics.painter.Painter
import raven.compose.ui.graphics.painter.TextureRegion
import raven.compose.ui.input.key.KeyShortcut
import raven.compose.ui.openMenuUnderParent
import raven.compose.ui.unit.DpOffset

/** What a [MenuBar] holds: only [Menu]s. */
public interface MenuBarScope

/** What a [Menu] holds: [Item]s, [CheckboxItem]s, [Separator]s and sub-[Menu]s. */
public interface MenuScope

private object MenuBarScopeInstance : MenuBarScope
private object MenuScopeInstance : MenuScope

/** [content] as a menu's, for the menus composed apart from any window (a tray's, the Dock's). */
@Composable
internal fun MenuContent(content: @Composable MenuScope.() -> Unit) {
    MenuScopeInstance.content()
}

private val MenuBarWidget = WidgetDescriptor("MenuBar", R_WIDGET_MENU_BAR, ChildKind.Many)
private val MenuWidget = WidgetDescriptor("Menu", R_WIDGET_MENU, ChildKind.Many)
private val ItemWidget = WidgetDescriptor("Item", R_WIDGET_MENU_ITEM, events = listOf(MenuItemClicked))
private val CheckboxItemWidget = WidgetDescriptor("CheckboxItem", R_WIDGET_MENU_ITEM, events = listOf(MenuItemCheckedChanged))
private val DropdownMenuWidget = WidgetDescriptor("DropdownMenu", R_WIDGET_MENU, ChildKind.Many, popup = true)
private val SeparatorWidget = WidgetDescriptor("Separator", R_WIDGET_MENU_ITEM, role = R_ROLE_SEPARATOR)

private val Native = Property<Boolean> { widget, native -> Rmenu_bar_set_native(widget, if (native) R_TRUE else R_FALSE) }
private val MenuTitle = Property<String> { widget, title -> Rmenu_set_title(widget, title) }
private val ItemText = Property<String> { widget, text -> Rmenu_item_set_text(widget, text) }
private val Checkable = Property<Boolean> { widget, checkable -> Rmenu_item_set_checkable(widget, if (checkable) R_TRUE else R_FALSE) }

/**
 * Raven's menu separator is a MenuItem with its separator flag, which only the `Separator`
 * attribute sets on an item made apart from its menu (a Separator widget is no menu separator).
 */
private val MenuSeparator = Property<Boolean> { widget, separator ->
    Rwidget_set_attribute(widget, "Separator", if (separator) "true" else "false")
}

/**
 * A bar of [Menu]s, each opened by its title. Unlike Compose Desktop's, it is a composable of the
 * layout, drawn where the app places it (in a Column above the content, or in a header bar).
 *
 * With [native], the first MenuBar of a macOS window is shown in the system's menu bar instead,
 * where it takes no room in the window; elsewhere it is drawn in the window either way. Off by
 * default, unlike Raven's, so the bar is in the window everywhere.
 */
@Composable
public fun MenuBar(
    modifier: Modifier = Modifier,
    native: Boolean = false,
    content: @Composable MenuBarScope.() -> Unit,
) {
    RavenWidget(MenuBarWidget, modifier, { bind(native, Native) }) { MenuBarScopeInstance.content() }
}

/**
 * A menu of the bar, titled [text], in [titleColor] (unspecified: the theme's). The colour is for a
 * bar drawn in the window: a native macOS menu bar keeps its own.
 */
@Composable
public fun MenuBarScope.Menu(text: String, titleColor: Color = Color.Unspecified, content: @Composable MenuScope.() -> Unit) {
    RavenMenu(text, titleColor, content)
}

/** A sub-menu, titled [text], opened from its entry in this menu. */
@Composable
public fun MenuScope.Menu(text: String, content: @Composable MenuScope.() -> Unit) {
    RavenMenu(text, Color.Unspecified, content)
}

@Composable
private fun RavenMenu(text: String, titleColor: Color, content: @Composable MenuScope.() -> Unit) {
    RavenWidget(MenuWidget, Modifier, {
        bind(text, MenuTitle)
        bind(titleColor, MenuTitleColor)
    }) { MenuScopeInstance.content() }
}

private val MenuTitleColor = Property<Color> { widget, color -> menuCalls.setTitleColor(widget, color) }

/** A menu item's shortcut as shown, over the one [MenuItemShortcut] formats; null: that one, "": none. */
private val ShortcutText = Property<String?> { widget, text -> menuCalls.setShortcutText(widget, text) }

/**
 * An entry showing [text], which calls [onClick] when chosen, or when [shortcut] is pressed in its
 * window. [icon] is drawn before the text, as it is. [shortcutText] is shown in place of the
 * shortcut, binding no key: a hint for a key handled elsewhere ("Space"), or "" to hide it.
 */
@Composable
public fun MenuScope.Item(
    text: String,
    onClick: () -> Unit,
    shortcut: KeyShortcut? = null,
    enabled: Boolean = true,
    icon: Painter? = null,
    shortcutText: String? = null,
) {
    RavenWidget(ItemWidget, Modifier, {
        bind(text, ItemText)
        bind(shortcut, MenuItemShortcut)
        bind(shortcutText, ShortcutText)
        bind(enabled, Enabled)
        bind(icon, ItemIcon)
        bind(onClick, MenuItemClicked)
    })
}

/** A menu item's icon, not tinted; null removes it. */
private val ItemIcon = Property<Painter?> { widget, icon ->
    if (icon == null) {
        menuCalls.setIcon(widget, R_INVALID_ID, TextureRegion.Whole)
    } else {
        menuCalls.setIcon(widget, icon.texture, icon.region)
        icon.addViewer(widget)
    }
}

/** The menus' calls Raven has no getter for: the tests replace [menuCalls] to see them. */
internal open class MenuCalls {
    open fun setShortcutText(item: Rid, text: String?) = Rmenu_item_set_shortcut_text(item, text)

    /** Unspecified: the theme's (alpha 0). */
    open fun setTitleColor(menu: Rid, color: Color) {
        if (color.isSpecified) color.toRaven { r, g, b, a -> Rmenu_set_title_color(menu, r, g, b, a) } else Rmenu_set_title_color(menu, 0f, 0f, 0f, 0f)
    }

    open fun setIcon(item: Rid, texture: Rid, region: TextureRegion) =
        Rmenu_item_set_icon(item, texture, region.minU, region.minV, region.maxU, region.maxV, R_FALSE)
}

internal var menuCalls: MenuCalls = MenuCalls()

/**
 * An entry with a check mark showing [checked], controlled as [Checkbox] is: choosing it calls
 * [onCheckedChange] with the new value, and if the app doesn't take it, the mark shows [checked]
 * again.
 */
@Composable
public fun MenuScope.CheckboxItem(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    shortcut: KeyShortcut? = null,
    enabled: Boolean = true,
    shortcutText: String? = null,
) {
    RavenWidget(CheckboxItemWidget, Modifier, {
        bind(text, ItemText)
        bind(true, Checkable)
        bind(shortcut, MenuItemShortcut)
        bind(shortcutText, ShortcutText)
        bind(enabled, Enabled)
        bind(checked, MenuItemChecked)
        bind(onCheckedChange, MenuItemCheckedChanged)
    })
}

/** A line between groups of entries. */
@Composable
public fun MenuScope.Separator() {
    RavenWidget(SeparatorWidget, Modifier, { bind(true, MenuSeparator) })
}

/**
 * Opens its [DropdownMenu]: hold it with [rememberDropdownMenuState], give it to the menu, and call
 * [open] from an event handler. Raven dismisses the menu by itself (a chosen entry, a click
 * outside, Escape) and reports no close, so there is no `expanded` state to keep.
 */
public class DropdownMenuState internal constructor() {
    internal var node: RavenNode? = null
    internal var offset: DpOffset = DpOffset.Zero

    /** Opens the menu under its parent. Throws if the menu isn't in the composition. */
    public fun open() {
        checkNotNull(node) { "open a DropdownMenuState given to a DropdownMenu" }.openMenuUnderParent(offset)
    }
}

/** A [DropdownMenuState] kept across recompositions. */
@Composable
public fun rememberDropdownMenuState(): DropdownMenuState = remember { DropdownMenuState() }

/**
 * A menu of [content]'s entries, opened from code by [state] under its parent, as Compose's
 * `DropdownMenu` anchors to its parent: at the parent's bottom-left, moved by [offset]. So
 * `Box { Button(onClick = { state.open() }) { }; DropdownMenu(state) { } }` opens under the
 * button. It holds what a [Menu] does, and takes no room where it is composed. Raven places the
 * menu itself, so [modifier]'s size and placement are ignored, with a warning.
 */
@Composable
public fun DropdownMenu(
    state: DropdownMenuState,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset.Zero,
    content: @Composable MenuScope.() -> Unit,
) {
    RavenWidget(DropdownMenuWidget, modifier, {
        set(state to offset) { (state, offset) ->
            state.node = this
            state.offset = offset
        }
    }) { MenuScopeInstance.content() }
}
