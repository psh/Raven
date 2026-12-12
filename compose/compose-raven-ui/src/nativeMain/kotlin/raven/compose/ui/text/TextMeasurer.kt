@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui.text

import raven.compose.ui.unit.resolveSp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.R_TRUE
import raven.cinterop.Rfont_measure_text
import raven.cinterop.Ris_ui_thread
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.LocalRavenHost
import raven.compose.ui.RavenHost
import raven.compose.ui.geometry.Size
import raven.compose.ui.text.font.textFont
import raven.compose.ui.unit.isSpecified

/**
 * Measures text as Raven lays it out, in logical units: what `DrawScope.drawText` will cover, to
 * centre a label or fit a box around it. Valid on Raven's UI thread, in the composition, in a
 * `Canvas` or in a handler.
 */
@Stable
public class TextMeasurer internal constructor(private val host: RavenHost) {
    /**
     * The size of [text], every line of it, in [style]'s font, size, weight and style (the theme's
     * when unspecified). Its colour, alignment and the rest don't change the size.
     */
    public fun measure(text: String, style: TextStyle = TextStyle.Default): Size {
        check(Ris_ui_thread() == R_TRUE) { "TextMeasurer.measure is valid only on Raven's UI thread" }
        val font = host.textFont(style.fontFamily, style.fontWeight, style.fontStyle)
        val size = style.fontSize.resolveSp(raven.compose.ui.unit.TextUnit.Unspecified) { raven.cinterop.Rtheme_get_metric(raven.cinterop.R_METRIC_FONT_SIZE) }
        return memScoped {
            val width = alloc<FloatVar>()
            val height = alloc<FloatVar>()
            Rfont_measure_text(font, size, text, width.ptr, height.ptr)
            Size(width.value, height.value)
        }
    }
}

/** A [TextMeasurer] for this host's fonts, remembered across recompositions. */
@Composable
public fun rememberTextMeasurer(): TextMeasurer {
    val host = LocalRavenHost.current
    return remember(host) { TextMeasurer(host) }
}
