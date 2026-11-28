@file:OptIn(ExperimentalForeignApi::class, InternalComposeRavenApi::class)

package raven.sample.githistory

import cnames.structs.git_commit
import cnames.structs.git_index
import cnames.structs.git_repository
import cnames.structs.git_tree
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.CPointerVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.set
import kotlinx.cinterop.toKString
import kotlinx.cinterop.value
import kotlinx.coroutines.runBlocking
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fputs
import platform.posix.mkdir
import platform.posix.mkdtemp
import platform.posix.nftw
import raven.cinterop.R_DIFF_ROW_FILE
import raven.cinterop.Rdiff_view_get_row
import raven.cinterop.Rdiff_view_get_row_count
import raven.cinterop.Rlabel_get_text
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.native.toRavenString
import raven.sample.githistory.git2.git_commit_create
import raven.sample.githistory.git2.git_commit_free
import raven.sample.githistory.git2.git_commit_lookup
import raven.sample.githistory.git2.git_index_add_bypath
import raven.sample.githistory.git2.git_index_free
import raven.sample.githistory.git2.git_index_write
import raven.sample.githistory.git2.git_index_write_tree
import raven.sample.githistory.git2.git_libgit2_init
import raven.sample.githistory.git2.git_oid
import raven.sample.githistory.git2.git_repository_free
import raven.sample.githistory.git2.git_repository_index
import raven.sample.githistory.git2.git_repository_init
import raven.sample.githistory.git2.git_signature
import raven.sample.githistory.git2.git_signature_free
import raven.sample.githistory.git2.git_signature_new
import raven.sample.githistory.git2.git_tree_free
import raven.sample.githistory.git2.git_tree_lookup
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * The git history sample over a small repository the test makes in a temporary folder, through
 * libgit2 too (no git command): five commits, the third touching two files.
 */
class GitHistoryTest {
    private val directory = memScoped {
        checkNotNull(mkdtemp("/tmp/compose-raven-git-XXXXXX".cstr.getPointer(this))) { "no temporary directory" }.toKString()
    }
    private val repoPath = "$directory/repo"
    private val emptyPath = "$directory/empty"

    @AfterTest
    fun removeFiles() {
        // (depth first: the files, then their folders)
        nftw(directory, kotlinx.cinterop.staticCFunction { path, _, _, _ -> platform.posix.remove(path!!.toKString()) }, 16, platform.posix.FTW_DEPTH or platform.posix.FTW_PHYS)
    }

    private fun write(path: String, text: String) {
        val file = checkNotNull(fopen(path, "w")) { "can't write $path" }
        try {
            fputs(text, file)
        } finally {
            fclose(file)
        }
    }

    private fun ok(result: Int, what: String) {
        if (result < 0) fail("$what failed: $result")
    }

    /** The test's repository: each commit writes its files, an hour after the one before. */
    private fun makeRepository() {
        git_libgit2_init()
        mkdir(repoPath, 0x1EDu)
        val commits = listOf(
            "Start the notes" to mapOf("README.md" to "# Notes\n"),
            "Add the first idea" to mapOf("ideas.txt" to "one\n"),
            "Rename the heading and add a second idea\n\nTwo files in one commit." to mapOf("README.md" to "# My notes\n", "ideas.txt" to "one\ntwo\n"),
            "Add a todo list" to mapOf("todo.txt" to "- write tests\n"),
            "Tick the todo" to mapOf("todo.txt" to "- [x] write tests\n"),
        )
        memScoped {
            val repo = alloc<CPointerVar<git_repository>>()
            ok(git_repository_init(repo.ptr, repoPath, 0u), "init")
            val index = alloc<CPointerVar<git_index>>()
            ok(git_repository_index(index.ptr, repo.value), "index")
            var parent: git_oid? = null
            commits.forEachIndexed { i, (message, files) ->
                files.forEach { (name, text) ->
                    write("$repoPath/$name", text)
                    ok(git_index_add_bypath(index.value, name), "add $name")
                }
                ok(git_index_write(index.value), "write the index")
                val treeId = alloc<git_oid>()
                ok(git_index_write_tree(treeId.ptr, index.value), "write the tree")
                val tree = alloc<CPointerVar<git_tree>>()
                ok(git_tree_lookup(tree.ptr, repo.value, treeId.ptr), "the tree")
                val signature = alloc<CPointerVar<git_signature>>()
                ok(git_signature_new(signature.ptr, "Ada Lovelace", "ada@example.org", 1_764_000_000L + i * 3600L, 0), "the signature")
                val parents = allocArray<CPointerVar<git_commit>>(1)
                var count = 0uL
                var parentCommit: CPointer<git_commit>? = null
                parent?.let {
                    val commit = alloc<CPointerVar<git_commit>>()
                    ok(git_commit_lookup(commit.ptr, repo.value, it.ptr), "the parent")
                    parentCommit = commit.value
                    parents[0] = parentCommit
                    count = 1uL
                }
                val id = alloc<git_oid>()
                ok(git_commit_create(id.ptr, repo.value, "HEAD", signature.value, signature.value, null, message, tree.value, count, parents), "commit $i")
                parent = id
                parentCommit?.let { git_commit_free(it) }
                git_signature_free(signature.value)
                git_tree_free(tree.value)
            }
            git_index_free(index.value)
            git_repository_free(repo.value)
        }
    }

    private fun RavenTestScope.label(tag: String): String = Rlabel_get_text(onNodeWithTag(tag).fetchWidget()).toRavenString()

    private fun RavenTestScope.waitUntil(what: String, done: () -> Boolean) {
        repeat(400) {
            if (done()) return
            frame()
            platform.posix.usleep(5_000u)
        }
        fail("timed out waiting for $what")
    }

    private fun RavenTestScope.hasNode(tag: String): Boolean = findNodes { it.testTag == tag }.isNotEmpty()

    @Test
    fun theHistoryIsReadAPageAtATimeAndAPatchByItsCommit() {
        makeRepository()
        assertNull(History.open("/"), "the root isn't a repository")
        val history = checkNotNull(History.open("$repoPath/", pageSize = 2))
        try {
            runBlocking {
                history.more()
                assertEquals(listOf("Tick the todo", "Add a todo list"), history.commits.map { it.summary }, "newest first, two a page")
                assertTrue(!history.readAll)
                history.more()
                history.more()
                assertEquals(5, history.commits.size)
                assertTrue(history.readAll)
                history.more()
                assertEquals(5, history.commits.size, "nothing more")
                val first = history.commits.last()
                assertEquals("Start the notes", first.summary)
                assertTrue("+++ b/README.md" in history.patch(first.id), "the first commit from nothing")
                val twoFiles = history.commits[2]
                assertEquals("Rename the heading and add a second idea\n\nTwo files in one commit.", twoFiles.message)
                val patch = history.patch(twoFiles.id)
                assertTrue("--- a/README.md" in patch && "--- a/ideas.txt" in patch && "+two" in patch, patch)
            }
        } finally {
            history.close()
        }
    }

    @Test
    fun theWindowListsTheCommitsAndShowsTheSelectedOnesChanges() = runRavenTest {
        makeRepository()
        setContent { GitHistory(repoPath, pageSize = 2) }
        // Two a page, all of them read as the short list ends in view.
        waitUntil("every commit read") { label("repository").endsWith("  -  5 commits") }
        val newest = History.open(repoPath)!!.let { h -> runBlocking { h.more() }; h.commits.first().also { h.close() } }
        onNodeWithText(rowText(newest)).assertExists()
        // The newest selected at the start.
        assertEquals("Tick the todo", label("message"))
        waitUntil("its changes") { hasNode("diff") }

        onNodeWithTag("commit.2").performClick()
        // (the message first, which waits for idle; then the diff, once its patch has been read)
        waitUntil("the two files' changes") {
            label("message").startsWith("Rename the heading") && hasNode("diff") &&
                findNodes { it.testTag == "diff" }.single().widget.let { diff ->
                    (0 until Rdiff_view_get_row_count(diff)).count { Rdiff_view_get_row(diff, it, null, null) == R_DIFF_ROW_FILE } == 2
                }
        }
        assertEquals("Ada Lovelace <ada@example.org>  ·  2025-11-24 18:00", label("byline"))
        onNodeWithTag("next").performClick()
        waitForIdle()
        frame()
        assertEquals("Change 1 of 2", label("changes"))
    }

    @Test
    fun aFolderOutsideARepositorySaysSo() = runRavenTest {
        mkdir(emptyPath, 0x1EDu)
        setContent { GitHistory(emptyPath) }
        assertEquals("Not a git repository", label("message"))
    }

    @Test
    fun datesAreWrittenInTheAuthorsTime() {
        fun at(time: Long, offset: Int) = Commit("0123456789abcdef", "", "", "", "", time, offset).date()
        assertEquals("1970-01-01 00:00", at(0, 0))
        assertEquals("2025-11-24 16:00", at(1_764_000_000, 0))
        assertEquals("2025-11-24 11:00", at(1_764_000_000, -300))
        assertEquals("2000-02-29 00:00", at(951_782_400, 0))
        assertEquals("0123456", Commit("0123456789abcdef", "", "", "", "", 0, 0).shortId)
    }
}
