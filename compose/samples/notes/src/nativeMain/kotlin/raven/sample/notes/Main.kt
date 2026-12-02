package raven.sample.notes

import compose_raven.samples.notes.generated.resources.Res
import raven.compose.ui.res.stringResource
import raven.compose.ui.res.pluralStringResource
import raven.compose.ui.layout.Layout
import raven.compose.ui.layout.Constraints
import raven.compose.ui.RavenLocale
import raven.compose.foundation.ComboBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import kotlinx.serialization.Serializable
import raven.compose.foundation.Button
import raven.compose.foundation.Text
import raven.compose.foundation.TextField
import raven.compose.foundation.layout.Arrangement
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.fillMaxWidth
import raven.compose.foundation.layout.padding
import raven.compose.mcp.McpConfig
import raven.compose.mcp.McpDescription
import raven.compose.mcp.McpHint
import raven.compose.mcp.McpStatus
import raven.compose.mcp.McpTool
import raven.compose.mcp.singleWindowApplication
import raven.compose.ui.Modifier
import raven.compose.ui.WindowState
import raven.compose.ui.input.key.Key
import raven.compose.ui.input.key.KeyEventType
import raven.compose.ui.input.key.onKeyEvent
import raven.compose.ui.semantics.semantics
import raven.compose.ui.testTag
import raven.compose.ui.unit.DpSize
import raven.compose.ui.unit.dp

/** A note of the list. */
class Note(val text: String)

@Serializable
data class AddNote(@McpDescription("The note's text") val text: String)

@Serializable
data class DeleteNote(@McpDescription("The note's position, from 0") val index: Int)

fun main() = singleWindowApplication(
    mcp = McpConfig.fromEnvironment(McpConfig(name = "notes", instructions = "A list of notes: add, list and delete them.")),
    state = WindowState(size = DpSize(360.dp, 320.dp)),
    title = "Notes",
) {
    NotesApp()
}

/** The languages of the picker: their codes and their names, each in itself. */
internal val Languages = listOf("en" to "English", "fr" to "Français", "ar" to "العربية")

/**
 * The notepad: a field and Add, the notes in a staggered grid with a Delete each, their count, the
 * language, and the agent marker. Its texts are strings.xml's in the language chosen; Arabic lays the
 * window out from right to left (RavenLocale's direction is the language's).
 */
@Composable
fun NotesApp(notes: SnapshotStateList<Note> = remember { mutableStateListOf() }) {
    var draft by remember { mutableStateOf("") }
    NotesTools(notes)
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            fun add() {
                if (draft.isNotBlank()) notes += Note(draft)
                draft = ""
            }
            val placeholder = stringResource(Res.string.new_note)
            TextField(
                draft, { draft = it },
                Modifier.weight(1f).testTag("draft").semantics { contentDescription = placeholder }
                    .onKeyEvent { if (it.type == KeyEventType.KeyDown && it.key == Key.Enter) { add(); true } else false },
                placeholder = placeholder,
            )
            Button(onClick = ::add, Modifier.testTag("add")) { Text(stringResource(Res.string.add)) }
        }
        StaggeredGrid(Modifier.fillMaxWidth().testTag("notes")) {
            notes.forEachIndexed { index, note ->
                Row(Modifier.testTag("note-$index"), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(note.text, Modifier.weight(1f))
                    Button(onClick = { notes.removeAt(index) }, Modifier.testTag("delete-$index")) { Text(stringResource(Res.string.delete)) }
                }
            }
        }
        Text(pluralStringResource(Res.plurals.notes, notes.size, notes.size), Modifier.testTag("count"))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.language))
            val chosen = Languages.indexOfFirst { it.first == RavenLocale.language.substringBefore('-') }
            ComboBox(Languages.map { it.second }, chosen, { RavenLocale.language = Languages[it].first }, Modifier.testTag("language"))
        }
        McpStatus()
    }
}

/**
 * Its children in two columns, each in the shorter one, as a staggered grid: a custom `Layout`
 * placing them with `placeRelative`, so the first column is on the right from right to left.
 */
@Composable
fun StaggeredGrid(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        val gap = 8
        // Measured unbounded first: the width of the notepad's column then.
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else 336
        val column = (width - gap) / 2
        val heights = IntArray(2)
        val places = measurables.map { measurable ->
            val placeable = measurable.measure(Constraints(minWidth = column, maxWidth = column))
            val shorter = if (heights[1] < heights[0]) 1 else 0
            val place = Triple(placeable, shorter * (column + gap), heights[shorter])
            heights[shorter] += placeable.height + gap
            place
        }
        layout(width, (heights.max() - gap).coerceAtLeast(0)) {
            for ((placeable, x, y) in places) placeable.placeRelative(x, y)
        }
    }
}

/** What an agent can do with the notes, while the notepad is composed. */
@Composable
private fun NotesTools(notes: SnapshotStateList<Note>) {
    McpTool<AddNote>("notes.add", "Add a note at the end of the list", hints = setOf(McpHint.NotDestructive, McpHint.ClosedWorld)) { args ->
        require(args.text.isNotBlank()) { "a note needs some text" }
        notes += Note(args.text)
        "added note ${notes.size - 1}"
    }
    McpTool("notes.list", "The notes, one a line, each after its position", hints = setOf(McpHint.ReadOnly, McpHint.ClosedWorld)) {
        if (notes.isEmpty()) "no notes" else notes.withIndex().joinToString("\n") { (i, note) -> "$i: ${note.text}" }
    }
    McpTool<DeleteNote>("notes.delete", "Delete the note at a position", hints = setOf(McpHint.ClosedWorld)) { args ->
        require(args.index in notes.indices) { "there is no note ${args.index}" }
        val note = notes.removeAt(args.index)
        "deleted \"${note.text}\""
    }
}
