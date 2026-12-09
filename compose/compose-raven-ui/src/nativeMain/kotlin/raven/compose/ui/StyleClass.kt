@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui

import raven.cinterop.Rid
import raven.cinterop.Rwidget_add_class
import raven.cinterop.Rwidget_remove_class

/** The classes a `styleClass` adds to its widget, and takes away again when it leaves the chain. */
private data class StyleClassElement(val classes: List<String>) : WidgetAttachedElement {
    override fun attach(widget: Rid) = classes.forEach { Rwidget_add_class(widget, it) }

    override fun detach(widget: Rid) = classes.forEach { Rwidget_remove_class(widget, it) }
}

/**
 * Gives the widget the style classes [classes] ("danger"): the `RavenTheme(styles)` made for them,
 * and a theme file's `<Style Class="danger" .../>`, apply to it. Several `styleClass` in a chain add
 * up. A class is one word.
 */
public fun Modifier.styleClass(vararg classes: String): Modifier {
    require(classes.all { it.isNotEmpty() && it.none(Char::isWhitespace) }) { "a style class is one word: ${classes.toList()}" }
    return if (classes.isEmpty()) this else this then StyleClassElement(classes.toList())
}
