@file:OptIn(ExperimentalForeignApi::class)

package raven.sample.githistory

import kotlinx.cinterop.CPointer
import kotlinx.cinterop.CPointerVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.interpretCPointer
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.pointed
import kotlinx.cinterop.ptr
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.toKString
import kotlinx.cinterop.value
import raven.sample.githistory.git2.GIT_DIFF_FORMAT_PATCH
import raven.sample.githistory.git2.GIT_SORT_TIME
import raven.sample.githistory.git2.git_buf
import raven.sample.githistory.git2.git_buf_dispose
import cnames.structs.git_commit
import raven.sample.githistory.git2.git_commit_author
import raven.sample.githistory.git2.git_commit_free
import raven.sample.githistory.git2.git_commit_id
import raven.sample.githistory.git2.git_commit_lookup
import raven.sample.githistory.git2.git_commit_message
import raven.sample.githistory.git2.git_commit_parent
import raven.sample.githistory.git2.git_commit_parentcount
import raven.sample.githistory.git2.git_commit_summary
import raven.sample.githistory.git2.git_commit_tree
import cnames.structs.git_diff
import raven.sample.githistory.git2.git_diff_free
import raven.sample.githistory.git2.git_diff_to_buf
import raven.sample.githistory.git2.git_diff_tree_to_tree
import raven.sample.githistory.git2.git_error_last
import raven.sample.githistory.git2.git_libgit2_init
import raven.sample.githistory.git2.git_oid
import raven.sample.githistory.git2.git_oid_fromstr
import raven.sample.githistory.git2.git_oid_tostr_s
import cnames.structs.git_repository
import raven.sample.githistory.git2.git_repository_free
import raven.sample.githistory.git2.git_repository_open_ext
import raven.sample.githistory.git2.git_repository_workdir
import cnames.structs.git_revwalk
import raven.sample.githistory.git2.git_revwalk_free
import raven.sample.githistory.git2.git_revwalk_new
import raven.sample.githistory.git2.git_revwalk_next
import raven.sample.githistory.git2.git_revwalk_push_head
import raven.sample.githistory.git2.git_revwalk_sorting
import cnames.structs.git_tree
import raven.sample.githistory.git2.git_tree_free

/** A commit as the list and the header show it: its id, its message, its author and when. */
data class Commit(
    val id: String,
    val summary: String,
    val message: String,
    val author: String,
    val email: String,
    /** Seconds since 1970, UTC. */
    val time: Long,
    /** The author's offset from UTC, in minutes. */
    val offset: Int,
) {
    val shortId: String get() = id.take(7)
}

/** A git error: libgit2's message, or what failed. */
class GitException(message: String) : Exception(message)

private fun check(result: Int, what: String) {
    if (result < 0) throw GitException(git_error_last()?.pointed?.message?.toKString() ?: "$what failed ($result)")
}

/** libgit2 once for the program: it is never shut down, as the program ends with it. */
private val initialized: Unit by lazy { git_libgit2_init(); Unit }

/**
 * A repository and the walk of its history from HEAD, newest first. Not thread-safe: one thread
 * owns it (the sample's [GitThread]), and [close] frees it there.
 */
class GitRepository private constructor(private val repo: CPointer<git_repository>, val path: String) {
    private var walk: CPointer<git_revwalk>? = null
    private var exhausted = false

    /** Whether every commit of HEAD has been read. */
    val readAll: Boolean get() = exhausted

    /** The next [count] commits of HEAD's history, newest first; fewer at its end, none for a repository without commits. */
    fun nextCommits(count: Int): List<Commit> {
        if (exhausted) return emptyList()
        val walk = walk ?: memScoped {
            val out = alloc<CPointerVar<git_revwalk>>()
            check(git_revwalk_new(out.ptr, repo), "the revision walk")
            val made = out.value!!
            git_revwalk_sorting(made, GIT_SORT_TIME)
            // (an unborn HEAD, no commit yet: an empty history)
            if (git_revwalk_push_head(made) < 0) {
                exhausted = true
                git_revwalk_free(made)
                return emptyList()
            }
            made.also { walk = it }
        }
        val commits = ArrayList<Commit>(count)
        memScoped {
            val oid = alloc<git_oid>()
            while (commits.size < count) {
                if (git_revwalk_next(oid.ptr, walk) != 0) {
                    exhausted = true
                    break
                }
                commits += withCommit(oid.ptr) { it.toCommit() }
            }
        }
        return commits
    }

    /** The changes of commit [id] as a patch, from its first parent's tree to its own (from nothing for the first commit). */
    fun patch(id: String): String = memScoped {
        val oid = alloc<git_oid>()
        check(git_oid_fromstr(oid.ptr, id), "the id $id")
        withCommit(oid.ptr) { commit ->
            val tree = alloc<CPointerVar<git_tree>>()
            val parentTree = alloc<CPointerVar<git_tree>>()
            val diff = alloc<CPointerVar<git_diff>>()
            val buf = alloc<git_buf>()
            // (git_buf has a field named ptr, which hides cinterop's .ptr: its address taken by hand)
            val bufAddress = interpretCPointer<git_buf>(buf.rawPtr)!!
            try {
                check(git_commit_tree(tree.ptr, commit), "the commit's tree")
                if (git_commit_parentcount(commit) > 0u) {
                    val parent = alloc<CPointerVar<git_commit>>()
                    check(git_commit_parent(parent.ptr, commit, 0u), "the commit's parent")
                    try {
                        check(git_commit_tree(parentTree.ptr, parent.value), "the parent's tree")
                    } finally {
                        git_commit_free(parent.value)
                    }
                }
                check(git_diff_tree_to_tree(diff.ptr, repo, parentTree.value, tree.value, null), "the diff")
                check(git_diff_to_buf(bufAddress, diff.value, GIT_DIFF_FORMAT_PATCH), "the patch")
                buf.ptr?.readBytes(buf.size.toInt())?.decodeToString().orEmpty()
            } finally {
                git_buf_dispose(bufAddress)
                git_diff_free(diff.value)
                git_tree_free(parentTree.value)
                git_tree_free(tree.value)
            }
        }
    }

    fun close() {
        walk?.let { git_revwalk_free(it) }
        walk = null
        git_repository_free(repo)
    }

    private inline fun <T> withCommit(oid: CPointer<git_oid>, use: (CPointer<git_commit>) -> T): T = memScoped {
        val out = alloc<CPointerVar<git_commit>>()
        check(git_commit_lookup(out.ptr, repo, oid), "the commit")
        try {
            use(out.value!!)
        } finally {
            git_commit_free(out.value)
        }
    }

    private fun CPointer<git_commit>.toCommit(): Commit {
        val author = git_commit_author(this)?.pointed
        return Commit(
            id = git_oid_tostr_s(git_commit_id(this))?.toKString().orEmpty(),
            summary = git_commit_summary(this)?.toKString().orEmpty(),
            message = git_commit_message(this)?.toKString().orEmpty().trimEnd(),
            author = author?.name?.toKString().orEmpty(),
            email = author?.email?.toKString().orEmpty(),
            time = author?.`when`?.time ?: 0L,
            offset = author?.`when`?.offset ?: 0,
        )
    }

    companion object {
        /** The repository holding [path] (it or a folder above it); null when there is none. */
        fun open(path: String): GitRepository? {
            initialized
            return memScoped {
                val out = alloc<CPointerVar<git_repository>>()
                if (git_repository_open_ext(out.ptr, path, 0u, null) < 0) return null
                val repo = out.value!!
                GitRepository(repo, git_repository_workdir(repo)?.toKString()?.trimEnd('/') ?: path)
            }
        }
    }
}

/** A commit's date as the list writes it, in its author's time: "2026-11-28 14:03". */
fun Commit.date(): String {
    val local = time + offset * 60L
    val days = local.floorDiv(86_400L)
    val seconds = local.mod(86_400L)
    // Howard Hinnant's civil_from_days
    val z = days + 719_468
    val era = z.floorDiv(146_097L)
    val doe = z - era * 146_097
    val yoe = (doe - doe / 1460 + doe / 36_524 - doe / 146_096) / 365
    val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
    val mp = (5 * doy + 2) / 153
    val day = doy - (153 * mp + 2) / 5 + 1
    val month = if (mp < 10) mp + 3 else mp - 9
    val year = yoe + era * 400 + if (month <= 2) 1 else 0
    fun two(n: Long) = n.toString().padStart(2, '0')
    return "$year-${two(month)}-${two(day)} ${two(seconds / 3600)}:${two(seconds % 3600 / 60)}"
}
