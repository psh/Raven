@file:OptIn(InternalComposeRavenApi::class)

package raven.sample.board

import raven.cinterop.Rtext_input_select_all
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.geometry.Offset
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.click
import raven.compose.ui.test.doubleClick
import raven.compose.ui.test.longClick
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoardTest {
    private fun RavenTestScope.board(): Board {
        val board = Board.sample()
        setContent { BoardScreen(board) }
        return board
    }

    private fun ids(column: BoardColumn) = column.cards.map { it.id }

    /** Drags from the middle of the node tagged [from] onto [onto] in the one tagged [to], relative to it. */
    private fun RavenTestScope.drag(from: String, to: String, onto: (width: Float, height: Float) -> Offset) {
        val source = widgetRect(onNodeWithTag(from).fetchWidget())
        val target = widgetRect(onNodeWithTag(to).fetchWidget())
        val point = onto(target.width, target.height)
        onNodeWithTag(from).performMouseInput {
            moveTo(Offset(20f, 10f))
            press()
            moveBy(Offset(0f, 12f))
            moveTo(Offset(target.x - source.x + point.x, target.y - source.y + point.y))
            release()
        }
    }

    @Test
    fun aCardMovesWithinItsColumn() = runRavenTest {
        val board = board()
        drag("card 3", "card 1") { width, _ -> Offset(width / 2, 6f) }
        assertEquals(listOf(3, 1, 2, 4), ids(board.columns[0]).take(4))
    }

    @Test
    fun aCardMovesToAnotherColumn() = runRavenTest {
        val board = board()
        drag("card 1", "column Done") { width, height -> Offset(width / 2, height - 20f) }
        assertEquals(listOf(11, 1), ids(board.columns[2]))
        assertTrue(1 !in ids(board.columns[0]))
    }

    @Test
    fun aTapSelectsADoubleTapEditsAndALongPressOpensTheMenu() = runRavenTest {
        val board = board()
        onNodeWithTag("card 2").performMouseInput {
            click(Offset(20f, 10f))
            // A tap is one once the double-tap time has passed.
            advanceEventTime(450)
        }
        assertEquals(2, board.selected)
        onNodeWithTag("card 2").performMouseInput { doubleClick(Offset(20f, 10f)) }
        assertEquals(2, board.editing)
        onNodeWithTag("title 2").assertExists()
        onNodeWithTag("card 3").performMouseInput { longClick(Offset(20f, 10f)) }
        assertEquals(1, openMenuCount())
        clickOpenMenuItem("Delete")
        assertTrue(3 !in ids(board.columns[0]))
        assertNull(board.columns.firstOrNull { column -> column.cards.any { it.id == 3 } })
    }

    @Test
    fun noteTextDragsBetweenCards() = runRavenTest {
        val board = board()
        board.notes[1] = "call back"
        waitForIdle()
        Rtext_input_select_all(onNodeWithTag("note 1").fetchWidget())
        val from = widgetRect(onNodeWithTag("note 1").fetchWidget())
        val to = widgetRect(onNodeWithTag("note 2").fetchWidget())
        onNodeWithTag("note 1").performMouseInput {
            moveTo(Offset(10f, height / 2))
            press()
            moveBy(Offset(0f, 8f))
            moveTo(Offset(10f, to.y - from.y + to.height / 2))
            release()
        }
        assertEquals("", board.notes[1].orEmpty())
        assertEquals("call back", board.notes[2])
    }

    @Test
    fun theHeaderCollapsesAsAColumnScrollsDownAndComesBack() = runRavenTest {
        val header = CollapsingHeader()
        val board = Board.sample()
        setContent { BoardScreen(board, header) }
        onNodeWithTag("list To do").performMouseInput {
            moveTo(center)
            scroll(2f)
        }
        assertEquals(0f, header.height)
        onNodeWithTag("list To do").performMouseInput { scroll(-3f) }
        assertEquals(CollapsingHeader.MAX, header.height)
    }

    @Test
    fun theHandleResizesItsColumn() = runRavenTest {
        val board = board()
        val before = widgetRect(onNodeWithTag("column To do").fetchWidget()).width
        onNodeWithTag("handle To do").performMouseInput {
            moveTo(center)
            press()
            moveBy(Offset(10f, 0f))
            moveBy(Offset(40f, 0f))
            release()
        }
        // The first move past the slop of 8 counts what lies beyond it: 2, then 40.
        assertEquals(BoardColumn.DEFAULT_WIDTH + 42f, board.columns[0].width)
        assertEquals(before + 42f, widgetRect(onNodeWithTag("column To do").fetchWidget()).width)
    }
}
