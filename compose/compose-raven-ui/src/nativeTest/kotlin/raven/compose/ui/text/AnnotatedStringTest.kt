package raven.compose.ui.text

import raven.compose.ui.graphics.Color
import raven.compose.ui.text.font.FontWeight
import raven.compose.ui.text.style.TextDecoration
import raven.compose.ui.unit.TextUnitType
import raven.compose.ui.unit.em
import raven.compose.ui.unit.resolveSp
import raven.compose.ui.unit.sp
import raven.compose.ui.unit.times
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** AnnotatedString, its builder, SpanStyle, TextDecoration and em (spec section 6, Text). */
class AnnotatedStringTest {
    private val red = SpanStyle(color = Color.Red)
    private val bold = SpanStyle(fontWeight = FontWeight.Bold)

    @Test
    fun theBuilderRecordsStylesLinksAndAnnotations() {
        val link = LinkAnnotation.Url("https://example.com")
        val text = buildAnnotatedString {
            append("Hello ")
            withStyle(red) {
                append("red ")
                withStyle(bold) { append("bold") }
            }
            append(" and ")
            withLink(link) { append("a link") }
            pushStringAnnotation("tag", "value")
            append("!")
            pop()
            addStyle(bold, 0, 5)
        }
        assertEquals("Hello red bold and a link!", text.text)
        assertEquals(
            listOf(AnnotatedString.Range(bold, 10, 14), AnnotatedString.Range(red, 6, 14), AnnotatedString.Range(bold, 0, 5)),
            text.spanStyles,
        )
        assertEquals(listOf(AnnotatedString.Range<LinkAnnotation>(link, 19, 25)), text.getLinkAnnotations(0, text.length))
        assertEquals("value", text.getStringAnnotations("tag", 25, 26).single().item)
        assertTrue(text.hasLinkAnnotations(20, 21))
        assertFalse(text.hasLinkAnnotations(0, 5))
    }

    @Test
    fun aSubSequenceAndAJoinMoveTheRanges() {
        val text = buildAnnotatedString {
            append("ab")
            withStyle(red) { append("cd") }
            append("ef")
        }
        val middle = text.subSequence(1, 5)
        assertEquals("bcde", middle.text)
        assertEquals(listOf(AnnotatedString.Range(red, 1, 3)), middle.spanStyles)
        val joined = middle + text
        assertEquals("bcdeabcdef", joined.text)
        assertEquals(listOf(AnnotatedString.Range(red, 1, 3), AnnotatedString.Range(red, 6, 8)), joined.spanStyles)
        // what is still pushed ends at the end
        val open = AnnotatedString.Builder().apply {
            pushStyle(red)
            append("xy")
        }.toAnnotatedString()
        assertEquals(listOf(AnnotatedString.Range(red, 0, 2)), open.spanStyles)
    }

    @Test
    fun decorationsCombine() {
        val both = TextDecoration.Underline + TextDecoration.LineThrough
        assertTrue(TextDecoration.Underline in both && TextDecoration.LineThrough in both)
        assertFalse(TextDecoration.LineThrough in TextDecoration.Underline)
        assertEquals(both, TextDecoration.combine(listOf(TextDecoration.LineThrough, TextDecoration.Underline)))
        assertEquals(SpanStyle(color = Color.Red, fontWeight = FontWeight.Bold), red.merge(bold))
    }

    @Test
    fun emIsOfTheSizeInherited() {
        assertEquals(TextUnitType.Em, 1.5.em.type)
        assertEquals(1.5f, 1.5.em.value)
        assertEquals(TextUnitType.Sp, 12.sp.type)
        assertEquals(3.em, 1.5.em * 2)
        assertEquals(30f, 2.em.resolveSp(15.sp) { 99f })
        assertEquals(198f, 2.em.resolveSp(raven.compose.ui.unit.TextUnit.Unspecified) { 99f }, "the theme's size when nothing is inherited")
        assertEquals(12f, 12.sp.resolveSp(15.sp) { 99f })
        assertEquals("2.0.em", 2.em.toString())
    }
}
