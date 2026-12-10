package raven.sample.sqlitebrowser

import androidx.compose.runtime.LaunchedEffect
import platform.posix.getenv
import platform.posix.remove
import kotlinx.cinterop.toKString
import raven.compose.foundation.NodeGraph
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.foundation.rememberNodeGraphState
import raven.compose.ui.test.renderPreview
import raven.compose.ui.Modifier
import raven.compose.ui.unit.dp
import kotlin.test.Test

// Pictures of the diagram, to judge its layout by eye: the demo's and the shop's, framed whole.
// Written to build/previews/ (or $DIAGRAM_PREVIEWS); without Vulkan nothing is written.
class DiagramPreviewTest {
    private val out = getenv("DIAGRAM_PREVIEWS")?.toKString() ?: "build/previews"

    private fun preview(name: String, wires: DiagramWires = DiagramWires.Step, make: (String) -> Unit) {
        val path = testPath("preview-$name")
        make(path)
        val db = Database.open(path)
        try {
            val diagram = readDiagram(db, wires)
            renderPreview("$out/diagram-$name.png", width = 1600.dp, height = 1000.dp, darkTheme = true) {
                val state = rememberNodeGraphState()
                LaunchedEffect(Unit) { state.frameAll() }
                NodeGraph(diagram.nodes, diagram.links, Modifier.fillMaxSize(), state = state, readOnly = true, flow = false)
            }
        } finally {
            db.close()
            remove(path)
        }
    }

    @Test
    fun theShop() = preview("shop", make = ::createShop)

    @Test
    fun theShopCurved() = preview("shop-curved", DiagramWires.Curved, make = ::createShop)

    @Test
    fun theDemo() = preview("demo") { createDemo(it, tracks = 10) }
}
