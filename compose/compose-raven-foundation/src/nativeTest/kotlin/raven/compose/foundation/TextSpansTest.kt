@file:OptIn(raven.compose.ui.InternalComposeRavenApi::class)

package raven.compose.foundation

import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.R_TEXT_OVERFLOW_ELLIPSIS
import raven.cinterop.Rlabel_get_max_lines
import raven.cinterop.Rlabel_get_overflow
import raven.cinterop.Rwidget_get_desired_size
import raven.cinterop.Rwidget_get_rect
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_mouse_button
import raven.cinterop.Rwindow_inject_mouse_move
import raven.cinterop.R_MOUSE_LEFT
import raven.cinterop.R_TRUE
import raven.cinterop.R_FALSE
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.width
import raven.compose.ui.Modifier
import raven.compose.ui.graphics.Color
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.text.LinkAnnotation
import raven.compose.ui.text.ProvideTextStyle
import raven.compose.ui.text.SpanStyle
import raven.compose.ui.text.TextStyle
import raven.compose.ui.text.buildAnnotatedString
import raven.compose.ui.text.font.FontWeight
import raven.compose.ui.text.style.TextDecoration
import raven.compose.ui.text.style.TextOverflow
import raven.compose.ui.text.withLink
import raven.compose.ui.text.withStyle
import raven.compose.ui.unit.dp
import raven.compose.ui.unit.em
import raven.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Text's line limits, AnnotatedString as Raven's styled spans, and em (spec section 6, Text). */
class TextSpansTest {
    private fun RavenTestScope.height(tag: String): Float = memScoped {
        val w = alloc<FloatVar>()
        val h = alloc<FloatVar>()
        Rwidget_get_desired_size(onNodeWithTag(tag).fetchWidget(), w.ptr, h.ptr)
        h.value
    }

    private val long = "a long sentence that goes on and on, wrapping over line after line in a narrow column of text"

    @Test
    fun maxLinesCutsTheTextAndWrapsIt() = runRavenTest {
        setContent {
            Column(Modifier.width(120.dp)) {
                Text("one\ntwo", Modifier.testTag("two"))
                Text(long, Modifier.testTag("cut"), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(long, Modifier.testTag("all"), softWrap = true)
                Text(long, Modifier.testTag("one"), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        val label = onNodeWithTag("cut").fetchWidget()
        assertEquals(2, Rlabel_get_max_lines(label))
        assertEquals(R_TEXT_OVERFLOW_ELLIPSIS, Rlabel_get_overflow(label))
        assertEquals(height("two"), height("cut"), "two lines, wrapped as maxLines asks for more than one")
        assertTrue(height("all") > height("cut"))
        assertEquals(height("two") / 2f, height("one"), 1f)
        assertEquals(0, Rlabel_get_max_lines(onNodeWithTag("all").fetchWidget()), "Int.MAX_VALUE: no limit")
    }

    @Test
    fun spansAreUtf8RangesOfTheText() = runRavenTest {
        val text = buildAnnotatedString {
            append("hé ")
            withStyle(SpanStyle(color = Color.Red, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline)) { append("😀x") }
            withLink(LinkAnnotation.Url("https://example.com")) { append("go") }
        }
        // h é(2) space  😀(4) x  g o
        assertEquals(listOf(0, 1, 3, 4, 4, 8, 9, 10, 11), utf8Offsets(text.text).toList())
        val (spans, links) = spansOf(text, TextDecoration.LineThrough, 14f, host)
        assertEquals(3, spans.size)
        assertEquals(LabelSpan(0, 11, flags = raven.cinterop.R_SPAN_LINE_THROUGH.toUInt()), spans[0], "the whole Text's decoration")
        val styled = spans[1]
        assertEquals(4 to 9, styled.start to styled.end)
        assertEquals(0xFF0000FFu, styled.color)
        assertEquals((raven.cinterop.R_SPAN_BOLD or raven.cinterop.R_SPAN_UNDERLINE).toUInt(), styled.flags)
        assertEquals(LabelSpan(9, 11, link = "0"), spans[2])
        assertEquals(listOf<LinkAnnotation>(LinkAnnotation.Url("https://example.com")), links)
    }

    @Test
    fun aStyledTextIsAsTallAsAPlainOne() = runRavenTest {
        setContent {
            Column {
                Text("plain text", Modifier.testTag("plain"))
                Text(buildAnnotatedString { append("plain "); withStyle(SpanStyle(color = Color.Red, background = Color.Yellow)) { append("text") } }, Modifier.testTag("styled"))
                Text(buildAnnotatedString { withStyle(SpanStyle(fontSize = 3.em)) { append("big") } }, Modifier.testTag("big"))
            }
        }
        assertEquals(height("plain"), height("styled"))
        assertTrue(height("big") > height("plain") * 2f, "3 em of the Text's size")
    }

    @Test
    fun emIsOfTheInheritedSize() = runRavenTest {
        setContent {
            ProvideTextStyle(TextStyle(fontSize = 10.sp)) {
                Column {
                    Text("x", Modifier.testTag("em"), fontSize = 3.em)
                    Text("x", Modifier.testTag("sp"), fontSize = 30.sp)
                }
            }
        }
        assertEquals(height("sp"), height("em"))
    }

    @Test
    fun aLinkGoesToItsListener() = runRavenTest {
        var clicked: LinkAnnotation? = null
        val link = LinkAnnotation.Clickable("tag") { clicked = it }
        setContent {
            Text(buildAnnotatedString { append("click "); withLink(link) { append("here, here, here") } }, Modifier.testTag("text"))
        }
        val label = onNodeWithTag("text").fetchWidget()
        val window = Rwidget_get_window(label)
        memScoped {
            val x = alloc<FloatVar>()
            val y = alloc<FloatVar>()
            val w = alloc<FloatVar>()
            val h = alloc<FloatVar>()
            Rwidget_get_rect(label, x.ptr, y.ptr, w.ptr, h.ptr)
            var at = 2f
            while (clicked == null && at < w.value) {
                Rwindow_inject_mouse_move(window, x.value + at, y.value + h.value / 2)
                Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_TRUE)
                Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_FALSE)
                frame()
                at += 4f
            }
            assertEquals<LinkAnnotation?>(link, clicked)
            assertTrue(at > 20f, "not on \"click \"")
        }
    }
}
