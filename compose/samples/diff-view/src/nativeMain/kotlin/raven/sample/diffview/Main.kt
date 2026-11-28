package raven.sample.diffview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import raven.compose.foundation.Button
import raven.compose.foundation.ComboBox
import raven.compose.foundation.DiffAnnotation
import raven.compose.foundation.DiffContent
import raven.compose.foundation.DiffMode
import raven.compose.foundation.DiffSide
import raven.compose.foundation.DiffView
import raven.compose.foundation.DiffViewState
import raven.compose.foundation.DiffWhitespace
import raven.compose.foundation.OutlinedButton
import raven.compose.foundation.Switch
import raven.compose.foundation.Text
import raven.compose.foundation.layout.Arrangement
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.foundation.layout.fillMaxWidth
import raven.compose.foundation.layout.padding
import raven.compose.foundation.rememberDiffViewState
import raven.compose.ui.Alignment
import raven.compose.ui.Modifier
import raven.compose.ui.Window
import raven.compose.ui.alpha
import raven.compose.ui.application
import raven.compose.ui.rememberWindowState
import raven.compose.ui.testTag
import raven.compose.ui.theme.RavenTheme
import raven.compose.ui.unit.DpSize
import raven.compose.ui.unit.dp
import raven.compose.ui.unit.sp

// A port of Raven's examples/diff_view: two versions of a small C file (samples/v1.0 and v1.1 of
// Raven's example, read where they are) side by side or in one column, the spaces and the case
// that count or not, the context around the changes, Previous and Next going from change to
// change, a review note on a line, and a note added where a line is clicked.
//
//   DiffView(DiffContent.Files(...), state, mode, context, whitespace, ignoreCase, annotations, onLineClick)
//   rememberDiffViewState()   the changes counted, and the moves between them
//
// F7 / Shift + F7 (or Alt + Down / Alt + Up) go to the next / previous change in the view; a click
// on a fold opens it; drag to select, Ctrl + C to copy.

fun main() = application {
    RavenTheme(dark = true) {
        Window(
            onCloseRequest = ::exitApplication,
            state = rememberWindowState(size = DpSize(1180.dp, 760.dp)),
            title = "Raven diff view",
        ) { DiffViewSample() }
    }
}

/** The two versions compared, under the names the C example gives them. */
internal val Versions = DiffContent.Files(
    "$EXAMPLE_DIR/samples/v1.0/server.c", "$EXAMPLE_DIR/samples/v1.1/server.c",
    leftName = "v1.0/server.c", rightName = "v1.1/server.c",
)

/** The C example's review comment, on the line that adds the logging. */
internal val ReviewNote = DiffAnnotation(DiffSide.Right, 62, "Is localtime() safe here? The server may get threads later.")

internal val Contexts = listOf("3 lines of context" to 3, "10 lines of context" to 10, "Every line" to -1)

/** The line clicked last, as the status says it: "right line 12", "(its number)" for the gutter. */
internal fun clickedLine(side: DiffSide, line: Int, inGutter: Boolean): String =
    "${if (side == DiffSide.Left) "left" else "right"} line $line${if (inGutter) " (its number)" else ""}"

/** The status: the change gone to ("Change 2 of 5") or how many there are, then the line clicked. */
internal fun status(state: DiffViewState, line: String?): String {
    val changes = if (state.currentChange >= 0) "Change ${state.currentChange + 1} of ${state.changeCount}" else "${state.changeCount} changes"
    return if (line == null) changes else "$changes  -  $line"
}

/** The window's content: the bar and the view of the two versions. */
@Composable
fun DiffViewSample() {
    val state = rememberDiffViewState()
    var split by remember { mutableStateOf(true) }
    var ignoreSpaces by remember { mutableStateOf(false) }
    var ignoreCase by remember { mutableStateOf(false) }
    var context by remember { mutableIntStateOf(0) }
    var line by remember { mutableStateOf<String?>(null) }
    // The review note, then a note on each line clicked.
    var notes by remember { mutableStateOf(listOf(ReviewNote)) }

    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Diff view", fontSize = 24.sp)
                Text(status(state, line), Modifier.alpha(0.6f).testTag("status"))
            }
            LabelledSwitch("Side by side", split, { split = it }, "split")
            LabelledSwitch("Ignore spaces", ignoreSpaces, { ignoreSpaces = it }, "spaces")
            LabelledSwitch("Ignore case", ignoreCase, { ignoreCase = it }, "case")
            ComboBox(Contexts.map { it.first }, context, { context = it }, Modifier.testTag("context"))
            OutlinedButton({
                // Before the first: the last one, as the C example goes round.
                if (state.previousChange() < 0 && state.changeCount > 0) state.goToChange(state.changeCount - 1)
            }, Modifier.testTag("previous")) { Text("Previous") }
            Button({ if (state.nextChange() < 0 && state.changeCount > 0) state.goToChange(0) }, Modifier.testTag("next")) {
                Text("Next change")
            }
        }

        DiffView(
            Versions, Modifier.weight(1f).fillMaxWidth().testTag("diff"), state,
            mode = if (split) DiffMode.Split else DiffMode.Unified,
            context = Contexts[context].second,
            whitespace = if (ignoreSpaces) DiffWhitespace.All else DiffWhitespace.None,
            ignoreCase = ignoreCase,
            annotations = notes,
            onLineClick = { side, number, inGutter ->
                line = clickedLine(side, number, inGutter)
                if (notes.none { it.side == side && it.line == number }) notes = notes + DiffAnnotation(side, number, "A note on ${clickedLine(side, number, false)}")
            },
        )

        Text(
            "F7 / Shift+F7 or Alt+Down / Alt+Up: next / previous change  -  click a fold to open it  -  click a line to note it  -  drag to select, Ctrl+C to copy",
            Modifier.alpha(0.5f),
        )
    }
}

@Composable
private fun LabelledSwitch(text: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, tag: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Switch(checked, onCheckedChange, Modifier.testTag(tag))
        Text(text)
    }
}
