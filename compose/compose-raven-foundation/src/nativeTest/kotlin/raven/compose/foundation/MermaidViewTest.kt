package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.cinterop.ExperimentalForeignApi
import platform.posix.remove
import raven.cinterop.R_FALSE
import raven.cinterop.R_MERMAID_FIT_NONE
import raven.cinterop.R_TRUE
import raven.cinterop.Rlabel_get_mermaid
import raven.cinterop.Rmermaid_view_get_fit
import raven.cinterop.Rmermaid_view_get_source
import raven.cinterop.Rmermaid_view_get_zoom
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.ui.Modifier
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.native.toRavenString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** MermaidView, Mermaid.check and MarkdownText's diagrams. */
class MermaidViewTest {
    private val flowchart = "flowchart LR\n  A[Start] --> B{Ready?}\n  B -->|yes| C(Done)\n  B -->|no| A"

    @Test
    fun aFlowchartIsReadAndDrawn() = runRavenTest {
        val state = MermaidViewState()
        setContent { MermaidView(flowchart, Modifier.testTag("diagram").fillMaxSize(), state = state) }
        val view = onNodeWithTag("diagram").fetchWidget()
        assertEquals(flowchart, Rmermaid_view_get_source(view).toRavenString())
        assertEquals(MermaidKind.Flowchart, state.kind)
        assertNull(state.error)
        assertEquals(listOf("A" to "Start", "B" to "Ready?", "C" to "Done"), state.nodes.map { it.id to it.label })
        assertEquals(listOf(MermaidEdge(0, 1, ""), MermaidEdge(1, 2, "yes"), MermaidEdge(1, 0, "no")), state.edges)
        assertTrue("3 nodes" in state.summary, state.summary)
        assertTrue(state.diagramSize.width > 0f && state.diagramSize.height > 0f)
        assertTrue(state.nodes.all { it.bounds.right > it.bounds.left })
    }

    @Test
    fun anErrorIsToldWithItsLineAndTheTextReadAgain() = runRavenTest {
        val state = MermaidViewState()
        var source by mutableStateOf("flowchart TD\n  A --> B\n  this is not mermaid ((")
        setContent { MermaidView(source, Modifier.fillMaxSize(), state = state) }
        assertEquals(MermaidKind.None, state.kind)
        assertEquals(3, state.error?.line)
        assertTrue(state.error!!.message.isNotEmpty())

        source = "sequenceDiagram\n  Alice->>Bob: Hello\n  Bob-->>Alice: Hi"
        waitForIdle()
        assertEquals(MermaidKind.Sequence, state.kind)
        assertNull(state.error)
        assertEquals(listOf("Alice", "Bob"), state.nodes.map { it.id })
        assertEquals(2, state.edges.size)

        source = "pie title Pets\n  \"Dogs\" : 386\n  \"Cats\" : 85"
        waitForIdle()
        assertEquals(MermaidKind.Pie, state.kind)
        assertEquals(listOf("Dogs", "Cats"), state.nodes.map { it.label })
    }

    @Test
    fun fitAndZoomScaleIt() = runRavenTest {
        val state = MermaidViewState()
        var zoom by mutableStateOf(1f)
        setContent { MermaidView(flowchart, Modifier.testTag("diagram").fillMaxSize(), fit = MermaidFit.None, zoom = zoom, state = state) }
        val view = onNodeWithTag("diagram").fetchWidget()
        assertEquals(R_MERMAID_FIT_NONE, Rmermaid_view_get_fit(view))
        zoom = 2f
        waitForIdle()
        assertEquals(2f, Rmermaid_view_get_zoom(view))
        assertEquals(2f, state.scale)
        zoom = 100f
        waitForIdle()
        assertEquals(8f, Rmermaid_view_get_zoom(view), "within 0.25 to 8")
    }

    @OptIn(ExperimentalForeignApi::class)
    @Test
    fun theDiagramIsExportedAsSvg() = runRavenTest {
        val state = MermaidViewState()
        setContent { MermaidView(flowchart, Modifier.fillMaxSize(), state = state) }
        val svg = state.toSvg()
        assertTrue(svg.startsWith("<svg") || svg.startsWith("<?xml"), svg.take(60))
        assertTrue("Ready?" in svg)
        val path = "/tmp/compose-raven-mermaid-${platform.posix.getpid()}.svg"
        try {
            assertTrue(state.saveSvg(path))
        } finally {
            remove(path)
        }
    }

    @Test
    fun aTextIsCheckedWithoutAView() {
        assertEquals(MermaidCheck(MermaidKind.Flowchart, null), Mermaid.check(flowchart))
        val bad = Mermaid.check("graph TD\n  A --> B\n  ???")
        assertEquals(MermaidKind.None, bad.kind)
        assertEquals(3, bad.error?.line)
        assertEquals(MermaidCheck(MermaidKind.None, null), Mermaid.check(""))
    }

    @Test
    fun markdownDrawsItsDiagramsUnlessToldNot() = runRavenTest {
        var drawn by mutableStateOf(true)
        setContent { MarkdownText("# Flow\n\n```mermaid\n$flowchart\n```", Modifier.testTag("md"), mermaid = drawn) }
        val label = onNodeWithTag("md").fetchWidget()
        assertEquals(R_TRUE, Rlabel_get_mermaid(label))
        drawn = false
        waitForIdle()
        assertEquals(R_FALSE, Rlabel_get_mermaid(label))
    }
}
