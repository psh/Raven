package raven.sample.board

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import raven.compose.animation.core.animateFloatAsState
import raven.compose.foundation.DropdownMenu
import raven.compose.foundation.Item
import raven.compose.foundation.Surface
import raven.compose.foundation.Text
import raven.compose.foundation.TextField
import raven.compose.foundation.draganddrop.dragAndDropSource
import raven.compose.foundation.draganddrop.dragAndDropTarget
import raven.compose.foundation.gestures.Orientation
import raven.compose.foundation.gestures.detectTapGestures
import raven.compose.foundation.gestures.draggable
import raven.compose.foundation.gestures.rememberDraggableState
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.fillMaxHeight
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.foundation.layout.fillMaxWidth
import raven.compose.foundation.layout.height
import raven.compose.foundation.layout.padding
import raven.compose.foundation.layout.width
import raven.compose.foundation.lazy.LazyColumn
import raven.compose.foundation.lazy.items
import raven.compose.foundation.rememberDropdownMenuState
import raven.compose.ui.Modifier
import raven.compose.ui.Window
import raven.compose.ui.application
import raven.compose.ui.draganddrop.DragAndDropEvent
import raven.compose.ui.draganddrop.DragAndDropTarget
import raven.compose.ui.draganddrop.DragAndDropTransferData
import raven.compose.ui.draganddrop.DragContent
import raven.compose.ui.geometry.Offset
import raven.compose.ui.graphics.Color
import raven.compose.ui.input.nestedscroll.NestedScrollConnection
import raven.compose.ui.input.nestedscroll.NestedScrollSource
import raven.compose.ui.input.nestedscroll.nestedScroll
import raven.compose.ui.input.pointer.PointerIcon
import raven.compose.ui.input.pointer.pointerHoverIcon
import raven.compose.ui.input.pointer.pointerInput
import raven.compose.ui.rememberWindowState
import raven.compose.ui.testTag
import raven.compose.ui.theme.RavenTheme
import raven.compose.ui.unit.DpSize
import raven.compose.ui.unit.dp

// A sample of compose-raven's own proving batch 11, gestures and drag: a board of cards.
//
//   dragAndDropSource / dragAndDropTarget   cards moved within a column and between columns
//   detectTapGestures                       a tap selects, a double tap edits, a long press opens the menu
//   Raven's text widgets                    text dragged between the cards' notes
//   nestedScroll                            the header collapses as a column scrolls down
//   draggable                               the handle after a column resizes it

fun main() = application {
    RavenTheme(dark = true) {
        Window(
            onCloseRequest = ::exitApplication,
            state = rememberWindowState(size = DpSize(980.dp, 640.dp)),
            title = "Raven - board",
        ) { BoardScreen(remember { Board.sample() }) }
    }
}

/** The drag type of a card: its id travels as a `DragContent.App` value. */
const val CARD: String = "card"

data class Card(val id: Int, val title: String)

/** A column of the board: its name, its cards in order, and its width in dp. */
@Stable
class BoardColumn(val name: String, cards: List<Card>) {
    val cards = mutableStateListOf<Card>().apply { addAll(cards) }
    var width by mutableStateOf(DEFAULT_WIDTH)

    companion object {
        const val DEFAULT_WIDTH = 240f
        const val MIN_WIDTH = 160f
        const val MAX_WIDTH = 420f
    }
}

/** The board: its columns, each card's note, the card selected and the one being edited. */
@Stable
class Board(val columns: List<BoardColumn>) {
    val notes = mutableStateMapOf<Int, String>()
    var selected by mutableStateOf<Int?>(null)
    var editing by mutableStateOf<Int?>(null)

    fun columnOf(id: Int): BoardColumn? = columns.firstOrNull { column -> column.cards.any { it.id == id } }

    /** Moves the card [id] to [to], before the card [before] there, or to its end when null. */
    fun move(id: Int, to: BoardColumn, before: Int? = null) {
        if (id == before) return
        val from = columnOf(id) ?: return
        val card = from.cards.first { it.id == id }
        from.cards.remove(card)
        val index = before?.let { b -> to.cards.indexOfFirst { it.id == b } }?.takeIf { it >= 0 } ?: to.cards.size
        to.cards.add(index, card)
    }

    fun rename(id: Int, title: String) {
        val column = columnOf(id) ?: return
        val index = column.cards.indexOfFirst { it.id == id }
        column.cards[index] = column.cards[index].copy(title = title)
    }

    fun delete(id: Int) {
        columnOf(id)?.cards?.removeAll { it.id == id }
        if (selected == id) selected = null
        if (editing == id) editing = null
    }

    companion object {
        fun sample(): Board {
            var id = 0
            fun cards(vararg titles: String) = titles.map { Card(++id, it) }
            return Board(
                listOf(
                    BoardColumn("To do", cards("Sketch the board", "Write the tests", "Pick colours", "Name the columns", "Plan the release", "Draw the icons", "Read the spec", "Tidy the code")),
                    BoardColumn("Doing", cards("Drag the cards", "Resize the columns")),
                    BoardColumn("Done", cards("Make a window")),
                ),
            )
        }
    }
}

/**
 * The header over the board: up to [MAX] dp, it gives up its height before a column scrolls down,
 * and takes it back with what is left once the column is at its top. What it took is [height]; the
 * header animates its own height towards it.
 */
class CollapsingHeader : NestedScrollConnection {
    var height by mutableStateOf(MAX)
        private set

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (available.y >= 0f) return Offset.Zero
        val taken = maxOf(available.y, -height)
        height += taken
        return Offset(0f, taken)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (available.y <= 0f) return Offset.Zero
        val taken = minOf(available.y, MAX - height)
        height += taken
        return Offset(0f, taken)
    }

    companion object {
        const val MAX = 64f
    }
}

@Composable
fun BoardScreen(board: Board, header: CollapsingHeader = remember { CollapsingHeader() }) {
    val shown by animateFloatAsState(header.height)
    Column(Modifier.fillMaxSize().nestedScroll(header)) {
        Surface(Modifier.fillMaxWidth().height(shown.dp).testTag("header"), color = Color(0xFF2A3348)) {
            Text("Board: drag cards between columns, double-click to rename, hold for the menu", Modifier.padding(12.dp))
        }
        Row(Modifier.weight(1f).fillMaxWidth()) {
            board.columns.forEach { column ->
                ColumnView(board, column)
                Handle(column)
            }
        }
    }
}

/** True for a transfer of a card. */
private fun isCard(event: DragAndDropEvent): Boolean = (event.content as? DragContent.App)?.type == CARD

private fun DragAndDropEvent.cardId(): Int = (content as DragContent.App).value as Int

@Composable
private fun ColumnView(board: Board, column: BoardColumn) {
    // Dropped on the column's empty space: the card goes to its end.
    val target = remember(column) {
        object : DragAndDropTarget {
            override fun onDrop(event: DragAndDropEvent): Boolean {
                board.move(event.cardId(), column)
                return true
            }
        }
    }
    Column(Modifier.width(column.width.dp).fillMaxHeight().padding(6.dp).testTag("column ${column.name}").dragAndDropTarget(::isCard, target)) {
        Text("${column.name} (${column.cards.size})", Modifier.padding(6.dp))
        LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("list ${column.name}")) {
            items(column.cards, key = { it.id }) { card -> CardView(board, column, card) }
        }
    }
}

@Composable
private fun CardView(board: Board, column: BoardColumn, card: Card) {
    val menu = rememberDropdownMenuState()
    // Dropped on a card: the dragged one goes before it.
    val target = remember(card.id, column) {
        object : DragAndDropTarget {
            override fun onDrop(event: DragAndDropEvent): Boolean {
                board.move(event.cardId(), column, before = card.id)
                return true
            }
        }
    }
    val selected = board.selected == card.id
    Surface(
        Modifier.fillMaxWidth().padding(4.dp).testTag("card ${card.id}")
            .dragAndDropSource { DragAndDropTransferData(DragContent.App(card.id, CARD), label = card.title) }
            .dragAndDropTarget(::isCard, target)
            .pointerInput(card.id) {
                detectTapGestures(
                    onDoubleTap = { board.editing = card.id },
                    onLongPress = { menu.open() },
                    onTap = { board.selected = card.id },
                )
            },
        color = if (selected) Color(0xFF3D5A8C) else Color(0xFF30343C),
    ) {
        Column(Modifier.padding(8.dp)) {
            if (board.editing == card.id) {
                TextField(card.title, { board.rename(card.id, it) }, Modifier.fillMaxWidth().testTag("title ${card.id}"))
            } else {
                Text(card.title)
            }
            TextField(
                board.notes[card.id].orEmpty(), { board.notes[card.id] = it },
                Modifier.fillMaxWidth().testTag("note ${card.id}"), placeholder = "Notes",
            )
            DropdownMenu(menu) {
                Item("Rename", { board.editing = card.id })
                Item("Delete", { board.delete(card.id) })
            }
        }
    }
}

/** The handle after a column: dragged, it makes the column wider or narrower. */
@Composable
private fun Handle(column: BoardColumn) {
    val state = rememberDraggableState { delta ->
        column.width = (column.width + delta).coerceIn(BoardColumn.MIN_WIDTH, BoardColumn.MAX_WIDTH)
    }
    Box(
        Modifier.width(6.dp).fillMaxHeight().testTag("handle ${column.name}")
            .pointerHoverIcon(PointerIcon.ResizeHorizontal)
            .draggable(state, Orientation.Horizontal),
    ) {}
}
