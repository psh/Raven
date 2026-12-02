package raven.sample.workspace

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.compose.foundation.ComboBox
import raven.compose.foundation.ContextMenuItem
import raven.compose.foundation.Table
import raven.compose.foundation.TableColumnKind
import raven.compose.foundation.TableSort
import raven.compose.foundation.Text
import raven.compose.foundation.layout.Arrangement
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.foundation.layout.fillMaxWidth
import raven.compose.foundation.layout.padding
import raven.compose.foundation.layout.width
import raven.compose.ui.Alignment
import raven.compose.ui.Modifier
import raven.compose.ui.alpha
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.math.roundToLong

// The Tasks panel: a table edited in place, as upstream's examples/workspace has it.
//
//   Table          several rows selected, its first column frozen, grid lines and stripes; Task,
//                  Owner, Estimate and Notes edited in place, Done a check column and Progress a
//                  progress bar, drawn by Raven from the texts
//   onCellEdit     the app checks what was typed: an estimate is a number of hours, kept as "4.50"
//   ComboBox       searchable: the person chosen is given to every selected task, as is the one
//                  chosen in the table's "Assign to…" context menu

/** A task: a row of the table, its cells as texts. */
internal data class Task(
    val name: String,
    val done: Boolean,
    val owner: String,
    val status: String,
    val progress: String,
    val estimate: String,
    val due: String,
    val notes: String,
)

internal val TaskHeaders = listOf("Task", "Done", "Owner", "Status", "Progress", "Estimate (h)", "Due", "Notes")

internal val People = listOf(
    "Zoë Martin", "Mazé Costa", "João Silva", "Ana Müller", "Björn Ångström",
    "Chloé Dubois", "Łukasz Nowak", "Renée Fournier", "Søren Holm", "Zoltán Kovács",
)

/** The tasks, the rows selected and the person chosen; what happens is told through [say]. */
internal class Tasks(private val say: (String, String) -> Unit) {
    val tasks = mutableStateListOf(
        Task("Dock layout", true, "Zoë Martin", "Done", "1", "6", "2026-11-02", "Saved with the window"),
        Task("Table editing", false, "Mazé Costa", "Review", "0.9", "12", "2026-11-20", "Tab goes to the next cell"),
        Task("Frozen columns", false, "João Silva", "Review", "0.8", "5", "2026-11-20", "The task stays at the left"),
        Task("Searchable combo", false, "Ana Müller", "In progress", "55%", "8", "2026-11-24", "Accents do not matter"),
        Task("Several rows", false, "Søren Holm", "In progress", "40%", "6", "2026-11-28", "Shift+click, Ctrl/Cmd+click, Space"),
        Task("Glass popups", false, "Björn Ångström", "To do", "0.1", "3", "2026-12-01", ""),
        Task("Screen readers", false, "Chloé Dubois", "To do", "0", "4", "2026-12-05", "The editor is a text field"),
        Task("Release notes", false, "Renée Fournier", "To do", "0", "2", "2026-12-10", ""),
    )

    /** The order shown: Raven sorts a stored table itself, numbers first by value, then texts without regard to case. */
    var sort by mutableStateOf<TableSort?>(null)
    var selection by mutableStateOf(setOf<Int>())
    var assignee by mutableIntStateOf(-1)

    val shown: List<Task>
        get() {
            val by = sort ?: return tasks.toList()
            val sorted = tasks.sortedWith(
                compareBy<Task>({ it.cell(by.column).toDoubleOrNull() == null }, { it.cell(by.column).toDoubleOrNull() }, { it.cell(by.column).lowercase() }),
            )
            return if (by.descending) sorted.reversed() else sorted
        }

    fun sortBy(by: TableSort?) {
        // The indices are of the order shown: a new order starts the selection over.
        sort = by
        selection = emptySet()
    }

    /** The app checks what was typed in [column] of the task shown at [row]: false keeps the editor open. */
    fun edit(row: Int, column: Int, text: String): Boolean {
        val task = shown.getOrNull(row) ?: return false
        val at = tasks.indexOfFirst { it === task }
        if (column == 1) {
            // The Done check box: the task is finished, or opened again.
            val done = text == "1"
            tasks[at] = task.copy(done = done, status = if (done) "Done" else "In progress", progress = if (done) "1" else task.progress)
            say(if (done) "Task done" else "Task opened again", task.name)
            return true
        }
        var kept = text
        if (column == 5) {
            val hours = text.toDoubleOrNull()
            if (hours == null || hours < 0.0) {
                say("Not a number of hours", text)
                return false
            }
            // What is kept is written by the app: "4.50" for "4.5".
            kept = hoursText(hours)
        }
        tasks[at] = when (column) {
            0 -> task.copy(name = kept)
            2 -> task.copy(owner = kept)
            5 -> task.copy(estimate = kept)
            7 -> task.copy(notes = kept)
            else -> task
        }
        say("Task edited", "${task.name}, ${TaskHeaders[column]}: $text")
        return true
    }

    /** Gives the tasks shown at [rows] to [person]. */
    fun assign(rows: Collection<Int>, person: String) {
        val chosen = rows.mapNotNull { shown.getOrNull(it) }
        if (chosen.isEmpty()) return
        for (task in chosen) {
            val at = tasks.indexOfFirst { it === task }
            tasks[at] = task.copy(owner = person)
        }
        say("Assigned", "${chosen.size} task${if (chosen.size > 1) "s" else ""} to $person")
    }
}

private fun Task.cell(column: Int): String = when (column) {
    0 -> name
    1 -> if (done) "1" else "0"
    2 -> owner
    3 -> status
    4 -> progress
    5 -> estimate
    6 -> due
    else -> notes
}

/** [hours] with two digits after the point. */
internal fun hoursText(hours: Double): String {
    val cents = (hours * 100).roundToLong()
    return "${cents / 100}.${(cents % 100).toString().padStart(2, '0')}"
}

@Composable
internal fun TasksPanel(tasks: Tasks) {
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Assign the selected tasks to")
            ComboBox(People, tasks.assignee, {
                tasks.assignee = it
                tasks.assign(tasks.selection, People[it])
            }, Modifier.width(200.dp).testTag("assignee"), searchable = true)
        }
        val shown = tasks.shown
        Table(
            shown, tasks.selection, { tasks.selection = it }, Modifier.weight(1f).fillMaxWidth().testTag("tasks"),
            sort = tasks.sort,
            onSortChange = tasks::sortBy,
            gridLines = true,
            striped = true,
            contextMenu = { rows -> People.map { person -> ContextMenuItem("Assign to $person") { tasks.assign(rows, person) } } },
            onCellEdit = tasks::edit,
            frozenColumns = 1,
        ) {
            column("Task", width = 170.dp, editable = true) { it.name }
            column("Done", width = 56.dp, editable = true, kind = TableColumnKind.Check) { if (it.done) "1" else "0" }
            column("Owner", width = 130.dp, editable = true) { it.owner }
            column("Status", width = 100.dp) { it.status }
            column("Progress", width = 110.dp, kind = TableColumnKind.Progress) { it.progress }
            column("Estimate (h)", width = 100.dp, align = Alignment.End, editable = true) { it.estimate }
            column("Due", width = 100.dp) { it.due }
            column("Notes", width = 260.dp, fill = 1f, editable = true) { it.notes }
        }
        Text(
            "Double click a cell of Task, Owner, Estimate or Notes, or select a row and type. Enter keeps the text, Escape forgets it. " +
                "An estimate must be a number. Click Done (or press Space on it) to check a task. Ctrl/Cmd+click and Shift+click " +
                "select several tasks, which are all assigned at once, with the box above or the table's context menu.",
            Modifier.fillMaxWidth().alpha(0.6f),
            softWrap = true,
        )
    }
}
