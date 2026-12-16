import org.gradle.api.GradleException
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** Git's id for a file of [bytes], as `git hash-object` gives it: SHA-1 over `blob <size>\0` and the bytes. */
internal fun gitBlobId(bytes: ByteArray): String {
    val digest = MessageDigest.getInstance("SHA-1")
    digest.update("blob ${bytes.size}\u0000".toByteArray())
    return digest.digest(bytes).joinToString("") { "%02x".format(it) }
}

/**
 * A bare repository of a task's own in [directory], made afresh, with [remote] as its `origin`,
 * from which it takes only what it is asked for: a folder's listing at a commit (trees fetched
 * lazily, no blobs) or blobs by id (no commit or tree). Needs `git` on the PATH.
 */
internal class IconsGit(directory: File, private val remote: String) {
    private val gitDir = File(directory, "repository.git")
    private val workDir = directory

    init {
        gitDir.deleteRecursively()
        directory.mkdirs()
        run(null, "init", "-q", "--bare", gitDir.path)
        run(gitDir, "remote", "add", "origin", remote)
    }

    /** Every file under [path] at [commit], by its path from [path], to its blob id. */
    fun listFolder(commit: String, path: String): Map<String, String> {
        // Only the commit, with no trees or blobs; ls-tree then fetches the trees on its way, a few each.
        val fetched = run(gitDir, "fetch", "-q", "--depth", "1", "--filter=tree:0", "--no-tags", "origin", commit, check = false)
        if (fetched.exitCode != 0) throw GradleException("can't fetch commit $commit from $remote: ${fetched.error.trim()}")
        val listed = run(gitDir, "ls-tree", "-r", "$commit:${path.trim('/')}", check = false)
        if (listed.exitCode != 0) throw GradleException("$remote at $commit has no folder $path: ${listed.error.trim()}")
        return String(listed.output).lines().filter { it.isNotBlank() }.mapNotNull { line ->
            val (meta, name) = line.split('\t', limit = 2)
            val (_, type, id) = meta.split(' ')
            if (type == "blob") name to id else null
        }.toMap()
    }

    /** [blobs] by id, each checked against its id; a blob [remote] doesn't have is left out. */
    fun fetchBlobs(blobs: Collection<String>): Map<String, ByteArray> {
        val ids = blobs.distinct()
        if (ids.isEmpty()) return emptyMap()
        val fetched = fetch(ids)
        if (fetched.exitCode == 0) return readBlobs(ids)
        // A blob the remote lacks fails the whole fetch: fetch them one by one, to find which.
        if (ids.size > 1 && "not our ref" in fetched.error) {
            return ids.filter { fetch(listOf(it)).exitCode == 0 }.let(::readBlobs)
        }
        if ("not our ref" in fetched.error) return emptyMap()
        throw GradleException("can't fetch from $remote: ${fetched.error.trim()}")
    }

    private fun fetch(ids: List<String>) = run(
        gitDir, "-c", "fetch.negotiationAlgorithm=noop", "fetch", "-q", "--no-tags", "--no-write-fetch-head", "--stdin", "origin",
        input = ids.joinToString("\n", postfix = "\n").toByteArray(), check = false,
    )

    /** Reads [blobs] with `git cat-file --batch`, checking each against its id. */
    private fun readBlobs(blobs: List<String>): Map<String, ByteArray> {
        if (blobs.isEmpty()) return emptyMap()
        val read = run(gitDir, "cat-file", "--batch", input = blobs.joinToString("\n", postfix = "\n").toByteArray())
        val stream = BufferedInputStream(read.output.inputStream())
        val result = HashMap<String, ByteArray>()
        for (blob in blobs) {
            val header = stream.readLine().split(' ')
            if (header.getOrNull(1) == "missing") continue
            if (header.size != 3 || header[0] != blob || header[1] != "blob") throw GradleException("git cat-file: unexpected \"${header.joinToString(" ")}\" for $blob")
            val bytes = stream.readNBytes(header[2].toInt())
            stream.read() // the newline after the content
            val actual = gitBlobId(bytes)
            if (actual != blob) throw GradleException("blob $blob from $remote hashes to $actual")
            result[blob] = bytes
        }
        return result
    }

    private class Result(val exitCode: Int, val output: ByteArray, val error: String)

    /** Runs git, in [gitDir] if given, with [input] on its stdin; a failure throws unless not [check]ed. */
    private fun run(gitDir: File?, vararg args: String, input: ByteArray? = null, check: Boolean = true): Result {
        val command = listOf("git") + (if (gitDir != null) listOf("--git-dir", gitDir.path) else emptyList()) + args
        val process = try {
            ProcessBuilder(command).directory(workDir).apply { environment()["GIT_TERMINAL_PROMPT"] = "0" }.start()
        } catch (e: IOException) {
            throw GradleException("raven.compose-icons needs git on the PATH: ${e.message}")
        }
        var error = ""
        val errors = thread { error = process.errorStream.bufferedReader().readText() }
        val writer = thread { process.outputStream.use { if (input != null) it.write(input) } }
        val output = process.inputStream.readBytes()
        writer.join()
        errors.join()
        if (!process.waitFor(10, TimeUnit.MINUTES)) {
            process.destroyForcibly()
            throw GradleException("git ${args.first()} took over ten minutes")
        }
        val exit = process.exitValue()
        if (check && exit != 0) throw GradleException("git ${args.joinToString(" ")} failed: ${error.trim()}")
        return Result(exit, output, error)
    }
}

private fun InputStream.readLine(): String {
    val line = ByteArrayOutputStream()
    while (true) {
        val b = read()
        if (b == -1) throw EOFException("git cat-file ended early")
        if (b == '\n'.code) return line.toString(Charsets.UTF_8)
        line.write(b)
    }
}
