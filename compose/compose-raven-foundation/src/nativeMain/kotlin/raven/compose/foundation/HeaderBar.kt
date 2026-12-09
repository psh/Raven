@file:OptIn(kotlin.experimental.ExperimentalNativeApi::class)

package raven.compose.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import raven.cinterop.R_FALSE
import raven.cinterop.R_HEADER_CLOSE
import raven.cinterop.R_HEADER_MAXIMIZE
import raven.cinterop.R_HEADER_MINIMIZE
import raven.cinterop.R_HEADER_NO_BUTTONS
import raven.cinterop.RHAlign
import raven.cinterop.R_HALIGN_CENTER
import raven.cinterop.R_HALIGN_LEFT
import raven.cinterop.R_HALIGN_RIGHT
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_HEADER_BAR
import raven.cinterop.Rheader_bar_set_background
import raven.cinterop.Rheader_bar_set_button_side
import raven.cinterop.Rheader_bar_set_buttons
import raven.cinterop.Rheader_bar_set_title
import raven.cinterop.Rheader_bar_set_title_align
import raven.cinterop.Rheader_bar_set_title_notch
import raven.cinterop.Rid
import raven.compose.ui.AlignElement
import raven.compose.ui.Alignment
import raven.compose.ui.ChildKind
import raven.compose.ui.LayoutAxis
import raven.compose.ui.MainAxis
import raven.compose.ui.Modifier
import raven.compose.ui.PanelLayout
import raven.compose.ui.Property
import raven.compose.ui.RavenWidget
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.bind
import raven.compose.ui.layoutWarningSink
import raven.compose.ui.windowHasCustomHeader
import kotlin.native.OsFamily
import kotlin.native.Platform

/** A button a [HeaderBar] draws for its window. */
public enum class WindowButton {
    Close,
    Minimize,

    /** Shown only on a resizable window. */
    Maximize,
    ;

    public companion object {
        /** Every button: the default. */
        public fun all(): Set<WindowButton> = entries.toSet()
    }
}

/** Where a [HeaderBar] puts its title. */
public enum class HeaderTitleAlignment(internal val raven: RHAlign) {
    /** In the middle of the bar: the default. */
    Center(R_HALIGN_CENTER),

    /** On the left, after the children packed there. */
    Start(R_HALIGN_LEFT),
}

/** Which side of a [HeaderBar] its window buttons are on, and so how they look. */
public enum class WindowButtonSide(internal val raven: RHAlign) {
    /** Three round coloured buttons on the left, as on macOS. */
    Left(R_HALIGN_LEFT),

    /** Minimize, maximize and close on the right, as on Windows. */
    Right(R_HALIGN_RIGHT),
    ;

    internal companion object {
        /** The side Raven takes until one is set: the system's, whatever the look. */
        val System: WindowButtonSide = if (Platform.osFamily == OsFamily.MACOSX) Left else Right
    }
}

/** The header bar's calls whose effect Raven has no getter for, so the tests replace [headerBarCalls] to see them. */
internal open class HeaderBarCalls {
    open fun setButtonSide(bar: Rid, side: WindowButtonSide) = Rheader_bar_set_button_side(bar, side.raven)

    open fun setTitleAlignment(bar: Rid, alignment: HeaderTitleAlignment) = Rheader_bar_set_title_align(bar, alignment.raven)

    open fun setTitleNotch(bar: Rid, notch: Boolean) = Rheader_bar_set_title_notch(bar, if (notch) R_TRUE else R_FALSE)
}

internal var headerBarCalls: HeaderBarCalls = HeaderBarCalls()

/** What a [HeaderBar]'s children can say about their place in it. */
public interface HeaderBarScope {
    /**
     * [Alignment.End] packs the child on the right, before the window's buttons; [Alignment.Start],
     * the default, packs it on the left. A header bar can't centre a child: the title is there.
     */
    public fun Modifier.align(alignment: Alignment.Horizontal): Modifier = this then AlignElement(alignment, null)
}

private object HeaderBarScopeInstance : HeaderBarScope

private val HeaderBarWidget = WidgetDescriptor("HeaderBar", R_WIDGET_HEADER_BAR, ChildKind.Many)

private val HeaderBarBackground = Property<Boolean> { widget, shown -> Rheader_bar_set_background(widget, if (shown) R_TRUE else R_FALSE) }

/** Raven shows the window's title for a null one. */
private val HeaderBarTitle = Property<String?> { widget, title -> Rheader_bar_set_title(widget, title) }

private val HeaderBarButtons = Property<Set<WindowButton>> { widget, buttons ->
    var mask = R_HEADER_NO_BUTTONS
    if (WindowButton.Close in buttons) mask = mask or R_HEADER_CLOSE
    if (WindowButton.Minimize in buttons) mask = mask or R_HEADER_MINIMIZE
    if (WindowButton.Maximize in buttons) mask = mask or R_HEADER_MAXIMIZE
    Rheader_bar_set_buttons(widget, mask)
}

// Raven has no way back to "the system's side" once a side is set, so null sets the system's.
private val ButtonSide = Property<WindowButtonSide?> { widget, side ->
    if (side != null) headerBarCalls.setButtonSide(widget, side) else headerBarCalls.setButtonSide(widget, WindowButtonSide.System)
}
private val TitleAlignment = Property<HeaderTitleAlignment> { widget, alignment -> headerBarCalls.setTitleAlignment(widget, alignment) }
private val TitleNotch = Property<Boolean> { widget, notch -> headerBarCalls.setTitleNotch(widget, notch) }

/**
 * The window's title bar, drawn in its content: it shows [title] (`null` shows the window's) and
 * the window [buttons], and the user drags the window by it. Its children are packed from the
 * left, or from the right with `Modifier.align(Alignment.End)`, each centred vertically.
 *
 * Without [background], it draws no bar of its own, and what is behind it shows: the window's
 * content, or the glass of a glass look.
 *
 * [titleAlignment] puts the title in the middle or on the left, and [titleNotch] draws it in a dark
 * tab hanging from the top edge. [buttonSide] puts the window buttons on the left, round and
 * coloured as on macOS, or on the right as on Windows; null is the side of the system the app runs
 * on, whatever the look.
 *
 * It takes the place of the system's title bar only in a `Window(customHeader = true)`; in any
 * other window it logs a warning when it enters the composition.
 */
@Composable
public fun HeaderBar(
    modifier: Modifier = Modifier,
    title: String? = null,
    buttons: Set<WindowButton> = WindowButton.all(),
    background: Boolean = true,
    titleAlignment: HeaderTitleAlignment = HeaderTitleAlignment.Center,
    titleNotch: Boolean = false,
    buttonSide: WindowButtonSide? = null,
    content: @Composable HeaderBarScope.() -> Unit = {},
) {
    val customHeader = windowHasCustomHeader()
    DisposableEffect(Unit) {
        if (!customHeader) layoutWarningSink("HeaderBar: the window has no customHeader, so the system's title bar stays above it")
        onDispose {}
    }
    RavenWidget(HeaderBarWidget, modifier, {
        bind(PanelLayout(LayoutAxis.Horizontal, vertical = Alignment.CenterVertically, mainAxis = MainAxis.Packed))
        bind(title, HeaderBarTitle)
        bind(buttons, HeaderBarButtons)
        bind(background, HeaderBarBackground)
        bind(titleAlignment, TitleAlignment)
        bind(titleNotch, TitleNotch)
        bind(buttonSide, ButtonSide)
    }) { HeaderBarScopeInstance.content() }
}
