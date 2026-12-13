package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.cinterop.R_TRUE
import raven.cinterop.Rrich_text_editor_get_markdown
import raven.cinterop.Rrich_text_editor_get_toolbar
import raven.cinterop.Rrich_text_editor_is_read_only
import raven.cinterop.Rwidget_focus
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.ui.Modifier
import raven.compose.ui.input.key.Key
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.native.toRavenString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** RichTextEditor over Raven's rich text editor. */
class RichTextEditorTest {
    private val note = "# Groceries\n\n- **eggs**\n- *milk*\n\nFrom the [shop](https://example.com)."

    @Test
    fun theDocumentIsTheMarkdownGiven() = runRavenTest {
        val state = RichTextEditorState()
        var markdown by mutableStateOf(note)
        setContent { RichTextEditor(markdown, { markdown = it }, Modifier.testTag("rich").fillMaxSize(), state = state) }
        val editor = onNodeWithTag("rich").fetchWidget()
        assertEquals(note + "\n", Rrich_text_editor_get_markdown(editor).toRavenString(), "Markdown comes back as it was given, with a line break at the end")
        assertEquals(
            listOf(
                RichTextParagraph("Groceries", RichTextBlock.Heading1, 0),
                RichTextParagraph("eggs", RichTextBlock.BulletList, 0),
                RichTextParagraph("milk", RichTextBlock.BulletList, 0),
                RichTextParagraph("From the shop.", RichTextBlock.Paragraph, 0),
            ),
            state.paragraphs(),
        )
        assertEquals(setOf(RichTextStyle.Bold), state.styleAt(RichTextPosition(1, 1)))
        assertTrue("<h1>Groceries</h1>" in state.html(), state.html())
        assertTrue("<a href=\"https://example.com\">shop</a>" in state.html(), state.html())
        assertEquals("Groceries\neggs\nmilk\nFrom the shop.", state.text())

        markdown = "Another note"
        waitForIdle()
        assertEquals(listOf("Another note"), state.paragraphs().map { it.text }, "the app's new document")
    }

    @Test
    fun aChangeIsTheAppsAndARefusalReverts() = runRavenTest {
        val state = RichTextEditorState()
        var markdown by mutableStateOf("Hello")
        var take by mutableStateOf(true)
        val reported = mutableListOf<String>()
        setContent {
            RichTextEditor(markdown, { reported += it; if (take) markdown = it }, Modifier.testTag("rich").fillMaxSize(), state = state)
        }
        val editor = onNodeWithTag("rich").fetchWidget()
        state.select(RichTextPosition(0, 5))
        state.insertText(" world")
        waitForIdle()
        assertEquals("Hello world\n", markdown, "Raven ends what it writes with a line break")
        assertEquals("Hello world\n", reported.last())
        assertTrue(state.canUndo)

        take = false
        state.insertText("!")
        waitForIdle()
        assertEquals("Hello world!\n", reported.last())
        assertEquals("Hello world\n", Rrich_text_editor_get_markdown(editor).toRavenString(), "refused, it reverts")
    }

    @Test
    fun looksAndBlocksFollowTheSelectionAndTheCommands() = runRavenTest {
        val state = RichTextEditorState()
        var markdown by mutableStateOf("Plain words\n\nmore\n\nlast")
        setContent { RichTextEditor(markdown, { markdown = it }, Modifier.fillMaxSize(), state = state) }
        state.select(RichTextPosition(0, 0), RichTextPosition(0, 5))
        state.toggleStyle(RichTextStyle.Bold)
        waitForIdle()
        assertEquals(setOf(RichTextStyle.Bold), state.style)
        assertTrue(markdown.startsWith("**Plain** words"), markdown)
        assertEquals("Plain", state.selectedText())

        state.setBlock(RichTextBlock.Heading2)
        waitForIdle()
        assertEquals(RichTextBlock.Heading2, state.block)
        assertTrue(markdown.startsWith("## **Plain** words"), markdown)

        state.select(RichTextPosition(1, 0), RichTextPosition(2, 0))
        state.setBlock(RichTextBlock.BulletList)
        // (an item goes in the one before it)
        state.select(RichTextPosition(2, 0))
        state.indent()
        waitForIdle()
        assertEquals(RichTextParagraph("last", RichTextBlock.BulletList, 1), state.paragraphs().last())

        state.undo()
        waitForIdle()
        assertEquals(0, state.paragraphs().last().indent, "undone")
        assertTrue(state.canRedo)
        state.redo()
        waitForIdle()
        assertEquals(1, state.paragraphs().last().indent, "redone")
        state.clearHistory()
        waitForIdle()
        assertFalse(state.canUndo)
    }

    @Test
    fun linksAreMadeAndRead() = runRavenTest {
        val state = RichTextEditorState()
        var markdown by mutableStateOf("See the docs")
        setContent { RichTextEditor(markdown, { markdown = it }, Modifier.fillMaxSize(), state = state) }
        state.select(RichTextPosition(0, 8), RichTextPosition(0, 12))
        state.setLink("https://example.com/docs")
        waitForIdle()
        assertEquals("See the [docs](https://example.com/docs)\n", markdown)
        assertEquals("https://example.com/docs", state.link)
        assertTrue(RichTextStyle.Link in state.style)
        state.setLink(null)
        waitForIdle()
        assertEquals("See the docs\n", markdown)
        assertNull(state.link)
    }

    @Test
    fun htmlAndTextAreWrittenAsMarkdown() = runRavenTest {
        val state = RichTextEditorState()
        var markdown by mutableStateOf("")
        setContent { RichTextEditor(markdown, { markdown = it }, Modifier.fillMaxSize(), state = state) }
        state.setHtml("<h2>Title</h2><p>Some <em>text</em><script>alert(1)</script></p>")
        waitForIdle()
        assertEquals("## Title\n\nSome *text*\n", markdown, "the script left out")
        state.selectAll()
        state.insertMarkdown("- one\n- two")
        waitForIdle()
        assertEquals("- one\n- two\n", markdown)
        state.setText("line one\nline two")
        waitForIdle()
        assertEquals(listOf(RichTextBlock.Paragraph, RichTextBlock.Paragraph), state.paragraphs().map { it.block })
    }

    @Test
    fun markdownTypedIsFormattedUnlessTheShortcutsAreOff() = runRavenTest {
        var markdown by mutableStateOf("")
        var shortcuts by mutableStateOf(true)
        setContent {
            RichTextEditor(markdown, { markdown = it }, Modifier.testTag("rich").fillMaxSize(), markdownShortcuts = shortcuts)
        }
        val editor = onNodeWithTag("rich").fetchWidget()
        Rwidget_focus(editor)
        onNodeWithTag("rich").performTextInput("# Title")
        waitForIdle()
        assertEquals("# Title\n", markdown)

        markdown = ""
        shortcuts = false
        waitForIdle()
        onNodeWithTag("rich").performTextInput("# Title")
        waitForIdle()
        assertEquals("\\# Title\n", markdown, "typed as it is")
    }

    @Test
    fun theOptionsAreRavens() = runRavenTest {
        var readOnly by mutableStateOf(false)
        var toolbar by mutableStateOf(true)
        setContent { RichTextEditor("text", {}, Modifier.testTag("rich").fillMaxSize(), readOnly = readOnly, toolbar = toolbar, placeholder = "Write") }
        val editor = onNodeWithTag("rich").fetchWidget()
        assertEquals(R_TRUE, Rrich_text_editor_get_toolbar(editor))
        readOnly = true
        toolbar = false
        waitForIdle()
        assertEquals(R_TRUE, Rrich_text_editor_is_read_only(editor))
        assertEquals(0, Rrich_text_editor_get_toolbar(editor))
        pressKey(Key.A)
    }
}
