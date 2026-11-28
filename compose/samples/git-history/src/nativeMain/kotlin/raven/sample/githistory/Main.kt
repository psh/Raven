@file:OptIn(ExperimentalForeignApi::class, DelicateCoroutinesApi::class, ExperimentalCoroutinesApi::class)

package raven.sample.githistory

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.toKString
import kotlinx.coroutines.CloseableCoroutineDispatcher
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.newSingleThreadContext
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import platform.posix.PATH_MAX
import platform.posix.getcwd
import raven.compose.foundation.DiffContent
import raven.compose.foundation.DiffMode
import raven.compose.foundation.DiffView
import raven.compose.foundation.OutlinedButton
import raven.compose.foundation.Surface
import raven.compose.foundation.Switch
import raven.compose.foundation.Text
import raven.compose.foundation.layout.Arrangement
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.ColumnScope
import raven.compose.foundation.layout.HorizontalSplitter
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.foundation.layout.fillMaxWidth
import raven.compose.foundation.layout.padding
import raven.compose.foundation.lazy.LazyColumn
import raven.compose.foundation.lazy.itemsIndexed
import raven.compose.foundation.lazy.rememberLazyListState
import raven.compose.foundation.clickable
import raven.compose.foundation.rememberDiffViewState
import raven.compose.ui.Alignment
import raven.compose.ui.Modifier
import raven.compose.ui.Window
import raven.compose.ui.alpha
import raven.compose.ui.application
import raven.compose.ui.graphics.Color
import raven.compose.ui.rememberWindowState
import raven.compose.ui.testTag
import raven.compose.ui.text.font.FontFamily
import raven.compose.ui.theme.RavenTheme
import raven.compose.ui.unit.DpSize
import raven.compose.ui.unit.dp
import raven.compose.ui.unit.sp

// A small git history viewer, of compose-raven's own (no C example behind it): the first step
// towards a Raven take on gitk. The commits of HEAD in a list on the left, newest first, and on the
// right the selected commit's message and its changes in a DiffView.
//
//   ./git-history [a folder of a repository]     the current folder by default
//
// Git is read in-process, by libgit2 (installed: brew install libgit2, or libgit2-dev), on one thread
// of its own that owns the repository; no git command is needed.

fun main(args: Array<String>) = application {
    RavenTheme(dark = true) {
        Window(
            onCloseRequest = ::exitApplication,
            state = rememberWindowState(size = DpSize(1240.dp, 800.dp)),
            title = "Raven git history",
        ) { GitHistory(remember { args.firstOrNull() ?: currentDirectory() }) }
    }
}

private fun currentDirectory(): String = memScoped {
    val buffer = allocArray<ByteVar>(PATH_MAX)
    getcwd(buffer, PATH_MAX.toULong())?.toKString() ?: "."
}

/** The commits read per page: a few hundred at the start, more as the list is scrolled to its end. */
const val PageSize: Int = 300

/**
 * The history of a repository, read on [git], the thread that owns it: the commits read so far,
 * whether that is all of them, and a commit's patch.
 */
@Stable
class History internal constructor(private val repository: GitRepository, private val git: CloseableCoroutineDispatcher, private val pageSize: Int) {
    val path: String get() = repository.path

    var commits: List<Commit> by mutableStateOf(emptyList())
        private set

    var readAll: Boolean by mutableStateOf(false)
        private set

    private var reading = false

    /** Reads the next page of commits, unless one is being read or there are no more. */
    suspend fun more() {
        if (reading || readAll) return
        reading = true
        try {
            val (page, all) = withContext(git) { repository.nextCommits(pageSize) to repository.readAll }
            commits = commits + page
            readAll = all
        } finally {
            reading = false
        }
    }

    /** Commit [id]'s patch, read on the git thread. A caller cancelled first gets nothing; the read itself finishes there. */
    suspend fun patch(id: String): String = withContext(git) { repository.patch(id) }

    /** Frees the repository on its thread, then ends the thread. */
    fun close() {
        runBlocking(git) { repository.close() }
        git.close()
    }

    companion object {
        /** The history of the repository holding [path], on a thread of its own; null when there is none. */
        fun open(path: String, pageSize: Int = PageSize): History? {
            val git = newSingleThreadContext("git")
            val repository = runBlocking(git) { GitRepository.open(path) }
            if (repository == null) {
                git.close()
                return null
            }
            return History(repository, git, pageSize)
        }
    }
}

/** A row of the list: the short id, the summary, the author and the date. */
internal fun rowText(commit: Commit): String = "${commit.shortId}  ${commit.summary}"

internal fun byline(commit: Commit): String = "${commit.author} <${commit.email}>  ·  ${commit.date()}"

private val Selected = Color(0x553D7BFD)

/** The window's content for the repository holding [path], read [pageSize] commits at a time. */
@Composable
fun GitHistory(path: String, pageSize: Int = PageSize) {
    val history = remember(path) { History.open(path, pageSize) }
    DisposableEffect(history) { onDispose { history?.close() } }
    if (history == null) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Not a git repository", Modifier.testTag("message"), fontSize = 22.sp)
            Text("$path isn't in a git repository: give the folder of one as the argument.", Modifier.alpha(0.7f), softWrap = true)
        }
        return
    }
    val commits = history.commits
    val listState = rememberLazyListState()
    var selected by remember { mutableIntStateOf(-1) }
    // The first page at the start, then one more each time the list is scrolled to its end.
    val lastShown = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
    LaunchedEffect(lastShown, commits.size, history.readAll) {
        if (!history.readAll && (commits.isEmpty() || lastShown >= commits.size - 1)) history.more()
    }
    if (selected < 0 && commits.isNotEmpty()) selected = 0
    val commit = commits.getOrNull(selected)

    Column(Modifier.fillMaxSize()) {
        Text(
            "${history.path}  -  ${commits.size}${if (history.readAll) "" else "+"} commits",
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp).alpha(0.7f).testTag("repository"),
        )
        HorizontalSplitter(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(Modifier.weight(1f).fillMaxSize().testTag("commits"), state = listState) {
                itemsIndexed(commits, key = { _, it -> it.id }) { index, row ->
                    Surface(
                        Modifier.fillMaxWidth().clickable { selected = index }.testTag("commit.$index"),
                        color = if (index == selected) Selected else Color.Unspecified,
                    ) {
                        Column(Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                            Text(rowText(row))
                            Text("${row.author}  ·  ${row.date()}", Modifier.alpha(0.6f), fontSize = 12.sp)
                        }
                    }
                }
            }
            Column(Modifier.weight(2f).fillMaxSize()) {
                if (commit == null) {
                    Text(if (history.readAll) "No commits yet" else "Reading the history...", Modifier.padding(16.dp).testTag("empty"))
                } else {
                    CommitPane(history, commit)
                }
            }
        }
    }
}

/** The selected commit: its message, author and date over its changes, with Previous and Next change and the mode. */
@Composable
private fun ColumnScope.CommitPane(history: History, commit: Commit) {
    var patch by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var split by remember { mutableStateOf(false) }
    val diffState = rememberDiffViewState()
    // Read when it is selected; another selected first cancels this one, and its patch is dropped.
    LaunchedEffect(commit.id) {
        patch = null
        error = null
        try {
            patch = history.patch(commit.id)
        } catch (e: GitException) {
            error = e.message
        }
    }
    Column(Modifier.padding(12.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(commit.message, Modifier.testTag("message"), softWrap = true)
        Text(byline(commit), Modifier.alpha(0.65f).testTag("byline"), fontSize = 12.sp)
        Text(commit.id, Modifier.alpha(0.5f), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton({ diffState.previousChange() }, Modifier.testTag("previous")) { Text("Previous change") }
        OutlinedButton({ diffState.nextChange() }, Modifier.testTag("next")) { Text("Next change") }
        Switch(split, { split = it }, Modifier.testTag("split"))
        Text("Side by side")
        val changes = if (diffState.currentChange >= 0) "Change ${diffState.currentChange + 1} of ${diffState.changeCount}" else "${diffState.changeCount} changes"
        Text(if (patch == null) "" else changes, Modifier.weight(1f).alpha(0.6f).testTag("changes"))
    }
    val shown = patch
    when {
        error != null -> Text("The changes couldn't be read: $error", Modifier.padding(12.dp).testTag("error"), softWrap = true)
        shown == null -> Text("Reading the changes...", Modifier.padding(12.dp).alpha(0.6f).testTag("reading"))
        else -> DiffView(
            DiffContent.Patch(shown), Modifier.weight(1f).fillMaxWidth().testTag("diff"), diffState,
            mode = if (split) DiffMode.Split else DiffMode.Unified,
        )
    }
}
