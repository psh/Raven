@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.cinterop.Rid
import raven.compose.foundation.draganddrop.dragAndDropTarget
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.size
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.draganddrop.DragAndDropEvent
import raven.compose.ui.draganddrop.DragAndDropTarget
import raven.compose.ui.draganddrop.DragContent
import raven.compose.ui.geometry.Offset
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ViewDragAndDropTest {
    @AfterTest
    fun restoreCalls() {
        treeCalls = TreeCalls()
        tileCalls = TileCalls()
    }

    /** Where the item of [key] is, from the top of the view, found by asking [itemAt] down its left edge. */
    private fun RavenTestScope.findItem(tag: String, key: Any, itemAt: (Offset) -> Any?): Offset {
        val height = widgetRect(onNodeWithTag(tag).fetchWidget()).height
        var y = 1f
        while (y < height) {
            if (itemAt(Offset(20f, y)) == key) return Offset(20f, y + 4f)
            y += 2f
        }
        error("no item $key in $tag")
    }

    @Test
    fun aTreesItemsAreDraggedOntoAnotherItem() = runRavenTest {
        val roots = mutableStateListOf("a", "b", "c")
        var selection by mutableStateOf(setOf<Any>("a"))
        val state = TreeViewState()
        setContent {
            TreeView(
                roots, { emptyList() }, { it }, { it }, selection, { selection = it }, emptySet(), {},
                draggable = true, state = state,
                modifier = Modifier.size(200.dp, 200.dp).testTag("tree").dragAndDropTarget(
                    { (it.content as? DragContent.App)?.type == TreeViewDragType },
                    object : DragAndDropTarget {
                        override fun onDrop(event: DragAndDropEvent): Boolean {
                            @Suppress("UNCHECKED_CAST")
                            val moved = (event.content as DragContent.App).value as List<String>
                            val onto = state.itemAt(event.position) as String? ?: return false
                            roots.removeAll(moved)
                            roots.addAll(roots.indexOf(onto) + 1, moved)
                            return true
                        }
                    },
                ),
            )
        }
        val a = findItem("tree", "a", state::itemAt)
        val c = findItem("tree", "c", state::itemAt)
        assertNull(state.itemAt(Offset(20f, 195f)))
        onNodeWithTag("tree").performMouseInput {
            moveTo(a)
            press()
            moveBy(Offset(0f, 10f))
            moveTo(c)
            release()
        }
        assertEquals(listOf("b", "c", "a"), roots.toList())
    }

    @Test
    fun tilesAreDroppedOnANode() = runRavenTest {
        var selection by mutableStateOf(setOf<Any>(1, 2))
        var dropped: DragContent? = null
        val state = TileViewState()
        setContent {
            Row {
                TileView(
                    (1..6).toList(), { it }, selection, { selection = it }, Modifier.size(300.dp, 200.dp).testTag("tiles"),
                    draggable = true, state = state,
                ) { TileContent("Tile $it") }
                Box(
                    Modifier.size(100.dp).testTag("bin").dragAndDropTarget({ true }, object : DragAndDropTarget {
                        override fun onDrop(event: DragAndDropEvent): Boolean {
                            dropped = event.content
                            return true
                        }
                    }),
                ) {}
            }
        }
        val tile = findItem("tiles", 1, state::itemAt)
        val bin = widgetRect(onNodeWithTag("bin").fetchWidget())
        val tiles = widgetRect(onNodeWithTag("tiles").fetchWidget())
        onNodeWithTag("tiles").performMouseInput {
            moveTo(tile)
            press()
            moveBy(Offset(10f, 0f))
            moveTo(Offset(bin.x - tiles.x + 50f, bin.y - tiles.y + 50f))
            release()
        }
        val app = dropped as DragContent.App
        assertEquals(TileViewDragType, app.type)
        assertEquals(setOf<Any>(1, 2), (app.value as List<*>).toSet())
    }

    @Test
    fun theStatesHighlightWhereADropWouldGo() = runRavenTest {
        val treeHighlights = mutableListOf<Pair<Rid, Boolean>>()
        val tileHighlights = mutableListOf<Int>()
        treeCalls = object : TreeCalls() {
            override fun setDropHighlight(tree: Rid, item: Rid, wholeTree: Boolean) {
                treeHighlights += item to wholeTree
                super.setDropHighlight(tree, item, wholeTree)
            }
        }
        tileCalls = object : TileCalls() {
            override fun setDropHighlight(view: Rid, index: Int) {
                tileHighlights += index
                super.setDropHighlight(view, index)
            }
        }
        val tree = TreeViewState()
        val tiles = TileViewState()
        setContent {
            Row {
                TreeView(listOf("a", "b"), { emptyList() }, { it }, { it }, emptySet(), {}, emptySet(), {}, state = tree)
                TileView(listOf("x", "y", "z"), { it }, emptySet(), {}, state = tiles) { TileContent(it) }
            }
        }
        tree.showDropHighlight("b")
        tree.showDropHighlight(null, wholeTree = true)
        tree.showDropHighlight(null)
        assertEquals(listOf(true, false, false), treeHighlights.map { it.first != 0u && it.first != raven.cinterop.R_INVALID_ID })
        assertEquals(listOf(false, true, false), treeHighlights.map { it.second })
        tiles.showDropHighlight("z")
        tiles.showDropHighlight(null)
        assertEquals(listOf(2, -1), tileHighlights)
    }
}
