package raven.compose.ui.theme

import raven.cinterop.RColorRole
import raven.cinterop.R_COLOR_WINDOW
import raven.cinterop.R_COLOR_PANEL
import raven.cinterop.R_COLOR_BORDER
import raven.cinterop.R_COLOR_TEXT
import raven.cinterop.R_COLOR_TEXT_DISABLED
import raven.cinterop.R_COLOR_TEXT_PLACEHOLDER
import raven.cinterop.R_COLOR_ACCENT
import raven.cinterop.R_COLOR_ACCENT_HOVERED
import raven.cinterop.R_COLOR_ACCENT_PRESSED
import raven.cinterop.R_COLOR_ACCENT_TEXT
import raven.cinterop.R_COLOR_CONTROL
import raven.cinterop.R_COLOR_CONTROL_HOVERED
import raven.cinterop.R_COLOR_CONTROL_PRESSED
import raven.cinterop.R_COLOR_CONTROL_BORDER
import raven.cinterop.R_COLOR_INPUT
import raven.cinterop.R_COLOR_FOCUS
import raven.cinterop.R_COLOR_SELECTION
import raven.cinterop.R_COLOR_ROW_HOVERED
import raven.cinterop.R_COLOR_TRACK
import raven.cinterop.R_COLOR_HANDLE
import raven.cinterop.R_COLOR_HANDLE_HOVERED
import raven.cinterop.R_COLOR_SEPARATOR
import raven.cinterop.R_COLOR_HEADER
import raven.cinterop.R_COLOR_HEADER_HOVERED
import raven.cinterop.R_COLOR_TAB_ACTIVE
import raven.cinterop.R_COLOR_POPUP
import raven.cinterop.R_COLOR_POPUP_BORDER
import raven.cinterop.R_COLOR_SHADOW
import raven.cinterop.R_COLOR_TOOLTIP
import raven.cinterop.R_COLOR_TOOLTIP_TEXT
import raven.cinterop.R_COLOR_SWITCH
import raven.cinterop.R_COLOR_SUCCESS
import raven.cinterop.R_COLOR_WARNING
import raven.cinterop.R_COLOR_DANGER
import raven.cinterop.R_COLOR_LINK
import raven.cinterop.R_COLOR_CODE
import raven.cinterop.R_COLOR_SEARCH_MATCH
import raven.cinterop.R_COLOR_SEARCH_CURRENT
import raven.cinterop.R_COLOR_SPELLING
import raven.cinterop.R_COLOR_DIFF_ADDED
import raven.cinterop.R_COLOR_DIFF_REMOVED
import raven.cinterop.R_COLOR_DIFF_ADDED_WORD
import raven.cinterop.R_COLOR_DIFF_REMOVED_WORD
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.Material

/** A colour role of Raven's themes: what [RavenColors] reads, and what a [ThemeStyle] gives. */
public enum class ColorRole(internal val raven: RColorRole) {
    Window(R_COLOR_WINDOW),
    Panel(R_COLOR_PANEL),
    Border(R_COLOR_BORDER),
    Text(R_COLOR_TEXT),
    TextDisabled(R_COLOR_TEXT_DISABLED),
    TextPlaceholder(R_COLOR_TEXT_PLACEHOLDER),
    Accent(R_COLOR_ACCENT),
    AccentHovered(R_COLOR_ACCENT_HOVERED),
    AccentPressed(R_COLOR_ACCENT_PRESSED),
    AccentText(R_COLOR_ACCENT_TEXT),
    Control(R_COLOR_CONTROL),
    ControlHovered(R_COLOR_CONTROL_HOVERED),
    ControlPressed(R_COLOR_CONTROL_PRESSED),
    ControlBorder(R_COLOR_CONTROL_BORDER),
    Input(R_COLOR_INPUT),
    Focus(R_COLOR_FOCUS),
    Selection(R_COLOR_SELECTION),
    RowHovered(R_COLOR_ROW_HOVERED),
    Track(R_COLOR_TRACK),
    Handle(R_COLOR_HANDLE),
    HandleHovered(R_COLOR_HANDLE_HOVERED),
    Separator(R_COLOR_SEPARATOR),
    Header(R_COLOR_HEADER),
    HeaderHovered(R_COLOR_HEADER_HOVERED),
    TabActive(R_COLOR_TAB_ACTIVE),
    Popup(R_COLOR_POPUP),
    PopupBorder(R_COLOR_POPUP_BORDER),
    Shadow(R_COLOR_SHADOW),
    Tooltip(R_COLOR_TOOLTIP),
    TooltipText(R_COLOR_TOOLTIP_TEXT),
    Switch(R_COLOR_SWITCH),
    Success(R_COLOR_SUCCESS),
    Warning(R_COLOR_WARNING),
    Danger(R_COLOR_DANGER),
    Link(R_COLOR_LINK),
    Code(R_COLOR_CODE),
    SearchMatch(R_COLOR_SEARCH_MATCH),
    SearchCurrent(R_COLOR_SEARCH_CURRENT),
    Spelling(R_COLOR_SPELLING),
    DiffAdded(R_COLOR_DIFF_ADDED),
    DiffRemoved(R_COLOR_DIFF_REMOVED),
    DiffAddedWord(R_COLOR_DIFF_ADDED_WORD),
    DiffRemovedWord(R_COLOR_DIFF_REMOVED_WORD),
}

/**
 * Colours, metrics and a material for some widgets, instead of the theme's: those of Raven's widget
 * type [widgetType] ("Button", "TextInput", as Raven's XML names them), those with the class
 * [styleClass] (`Modifier.styleClass`), or those of the type with the class. A [RavenTheme] gives
 * them to the app (`Rtheme_set_style_color`, `_metric`, `_material`), as a theme file's
 * `<Style Widget="Button" Class="danger" .../>` does.
 *
 * When several styles give a widget the same value, the one with a type and a class wins over the
 * one with a class, which wins over the one with a type; between equals, the later one in the list.
 * [material] null gives none; [Material.Default] gives none either.
 */
public data class ThemeStyle(
    val widgetType: String? = null,
    val styleClass: String? = null,
    val colors: Map<ColorRole, Color> = emptyMap(),
    val metrics: Map<ThemeMetric, Float> = emptyMap(),
    val material: Material? = null,
) {
    init {
        require(widgetType != null || styleClass != null) { "a ThemeStyle is for a widget type, a class, or both" }
        require(styleClass == null || (styleClass.isNotEmpty() && styleClass.none { it.isWhitespace() })) {
            "a style class is one word, not \"$styleClass\""
        }
    }
}
