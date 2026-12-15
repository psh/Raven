import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

// ------------------------------------------------------------------------------------------------
// The manifest: which of Google's drawables a module bakes, at which commit, by their git blob ids.

/** One drawable of a manifest: `<style>/<stem>.xml` here, from [category] upstream, its content [blob]. */
internal data class UpstreamDrawable(val style: String, val stem: String, val category: String, val blob: String) {
    /** Where it goes under the download folder, which the generator reads: `filled/search.xml`. */
    val path: String get() = "$style/$stem.xml"

    /** Where it is in `google/material-design-icons`, from the repository's root. */
    val upstreamPath: String
        get() {
            val (folder, prefix) = materialStyles.getValue(style)
            return "android/$category/$stem/$folder/black/res/drawable/${prefix}_${stem}_24.xml"
        }
}

/** A manifest read: the commit its drawables come from, and the drawables, in the order written. */
internal data class DrawableManifest(val commit: String, val drawables: List<UpstreamDrawable>)

// Each style's folder and file prefix in google/material-design-icons' android/ tree.
private val materialStyles = mapOf(
    "filled" to ("materialicons" to "baseline"),
    "outlined" to ("materialiconsoutlined" to "outline"),
    "rounded" to ("materialiconsround" to "round"),
    "sharp" to ("materialiconssharp" to "sharp"),
    "twotone" to ("materialiconstwotone" to "twotone"),
)

private val objectId = Regex("[0-9a-f]{40}")
private val nameText = Regex("[a-z0-9_]+")

/**
 * Reads a manifest of [text], named [file] in what it throws: `#` comments and blank lines, one
 * `commit <id>` line, and one `<style>/<stem> <category> <blob id>` line per drawable, the blob id
 * being git's for the file at that commit (`git hash-object`). Every problem is listed before it fails.
 */
internal fun readManifest(file: String, text: String): DrawableManifest {
    var commit: String? = null
    val drawables = ArrayList<UpstreamDrawable>()
    val seen = HashSet<String>()
    val problems = ArrayList<String>()
    text.lines().forEachIndexed { index, raw ->
        val line = raw.substringBefore('#').trim()
        if (line.isEmpty()) return@forEachIndexed
        fun problem(reason: String) { problems += "$file:${index + 1}: $reason" }
        val words = line.split(Regex("\\s+"))
        if (words[0] == "commit") {
            when {
                words.size != 2 || !objectId.matches(words[1]) -> problem("\"commit\" takes one full commit id, 40 hex digits")
                commit != null -> problem("a second commit line")
                else -> commit = words[1]
            }
            return@forEachIndexed
        }
        if (words.size != 3) return@forEachIndexed problem("\"<style>/<stem> <category> <blob id>\" expected, not \"$line\"")
        val (name, category, blob) = words
        val style = name.substringBefore('/', "")
        val stem = name.substringAfter('/', "")
        when {
            style !in materialStyles -> problem("\"$style\" is no style: ${materialStyles.keys.joinToString()}")
            !nameText.matches(stem) -> problem("\"$stem\" is no drawable name")
            !nameText.matches(category) -> problem("\"$category\" is no category")
            !objectId.matches(blob) -> problem("\"$blob\" is no git blob id, 40 lowercase hex digits")
            !seen.add(name) -> problem("$name is listed twice")
            else -> drawables += UpstreamDrawable(style, stem, category, blob)
        }
    }
    if (commit == null) problems += "$file: no \"commit\" line"
    if (drawables.isEmpty() && problems.isEmpty()) problems += "$file: no drawables"
    if (problems.isNotEmpty()) throw GradleException("raven.compose-icons can't read its manifest:\n" + problems.joinToString("\n") { "  $it" })
    return DrawableManifest(commit!!, drawables)
}

/** Git's id for a file of [bytes], as `git hash-object` gives it: SHA-1 over `blob <size>\0` and the bytes. */
internal fun gitBlobId(bytes: ByteArray): String {
    val digest = MessageDigest.getInstance("SHA-1")
    digest.update("blob ${bytes.size}\u0000".toByteArray())
    return digest.digest(bytes).joinToString("") { "%02x".format(it) }
}

// ------------------------------------------------------------------------------------------------
// The download.

/**
 * Downloads every drawable of [manifest] from the git repository [upstream] into [outputDirectory],
 * which it owns, as `<style>/<stem>.xml`: the folder the generator reads.
 *
 * The files are fetched by their blob ids alone, in one `git fetch` into a bare repository of the
 * task's own: no commit, tree or checkout, so the 5 GB repository costs a few megabytes and a
 * second or two. Each file is then hashed again here before it is written. A file already there
 * with the right id is kept, so only what changed is fetched; any other file is removed. A blob that
 * can't be fetched fails the build, every one listed. The output is fixed by the manifest's ids, so
 * it is cacheable whatever [upstream] is. Needs `git` on the PATH.
 */
@CacheableTask
abstract class DownloadRavenIcons : DefaultTask() {
    /** The manifest; with none, there is nothing to download and the task is skipped. */
    @get:InputFile
    @get:Optional
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val manifest: RegularFileProperty

    /** The git repository to fetch from: a URL or a path. */
    @get:Internal
    abstract val upstream: Property<String>

    /** Whether Gradle runs offline, for the message when a download fails. */
    @get:Internal
    abstract val offline: Property<Boolean>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    init {
        onlyIf("a manifest is set") { manifest.isPresent }
    }

    @TaskAction
    fun download() {
        val manifestFile = manifest.get().asFile
        val read = readManifest(manifestFile.name, manifestFile.readText())
        val out = outputDirectory.get().asFile
        val wanted = read.drawables.associateBy { File(out, it.path).canonicalFile }
        out.walkBottomUp().filter { it != out }.forEach { file ->
            if (file.isDirectory) { if (file.list().isNullOrEmpty()) file.delete() } else if (file.canonicalFile !in wanted) file.delete()
        }
        val missing = read.drawables.filter { drawable ->
            val file = File(out, drawable.path)
            !(file.isFile && gitBlobId(file.readBytes()) == drawable.blob)
        }
        if (missing.isEmpty()) return
        val blobs = missing.map { it.blob }.distinct()
        logger.lifecycle("Fetching ${missing.size} of ${read.drawables.size} drawable(s), ${blobs.size} blob(s), from ${upstream.get()}")
        val contents = fetchBlobs(blobs)
        val problems = ArrayList<String>()
        for (drawable in missing) {
            val bytes = contents[drawable.blob]
            if (bytes == null) {
                problems += "${drawable.path}: blob ${drawable.blob} isn't in ${upstream.get()}"
                continue
            }
            val target = File(out, drawable.path)
            target.parentFile.mkdirs()
            target.writeBytes(bytes)
        }
        if (problems.isNotEmpty()) {
            throw GradleException("raven.compose-icons can't download ${problems.size} drawable(s):\n" + problems.sorted().joinToString("\n") { "  $it" })
        }
    }

    /** [blobs] from [upstream], by id, each checked against its id; a blob upstream doesn't give is left out. */
    private fun fetchBlobs(blobs: List<String>): Map<String, ByteArray> {
        val repository = File(temporaryDir, "repository.git")
        repository.deleteRecursively()
        git(null, "init", "-q", "--bare", repository.path)
        val fetched = git(
            repository, "-c", "fetch.negotiationAlgorithm=noop", "fetch", "-q", "--no-tags", "--no-write-fetch-head",
            "--stdin", upstream.get(), input = blobs.joinToString("\n", postfix = "\n").toByteArray(), check = false,
        )
        if (fetched.exitCode != 0) {
            // A blob upstream lacks fails the whole fetch: fetch them one by one, to name each.
            if (blobs.size > 1 && "not our ref" in fetched.error) {
                return blobs.flatMap { blob -> runCatching { fetchOne(repository, blob) }.getOrNull().orEmpty().entries }
                    .associate { it.key to it.value }
            }
            val offlineHint = if (offline.getOrElse(false)) " (Gradle is offline: run once online to download them)" else ""
            throw GradleException("raven.compose-icons can't fetch from ${upstream.get()}$offlineHint: ${fetched.error.trim()}")
        }
        return readBlobs(repository, blobs)
    }

    private fun fetchOne(repository: File, blob: String): Map<String, ByteArray> {
        val fetched = git(
            repository, "-c", "fetch.negotiationAlgorithm=noop", "fetch", "-q", "--no-tags", "--no-write-fetch-head",
            upstream.get(), blob, check = false,
        )
        return if (fetched.exitCode == 0) readBlobs(repository, listOf(blob)) else emptyMap()
    }

    /** Reads [blobs] out of [repository] with `git cat-file --batch`, checking each against its id. */
    private fun readBlobs(repository: File, blobs: List<String>): Map<String, ByteArray> {
        val read = git(repository, "cat-file", "--batch", input = blobs.joinToString("\n", postfix = "\n").toByteArray())
        val stream = BufferedInputStream(read.output.inputStream())
        val result = HashMap<String, ByteArray>()
        for (blob in blobs) {
            val header = stream.readLine().split(' ')
            if (header.getOrNull(1) == "missing") continue
            if (header.size != 3 || header[0] != blob || header[1] != "blob") throw GradleException("git cat-file: unexpected \"${header.joinToString(" ")}\" for $blob")
            val bytes = stream.readNBytes(header[2].toInt())
            stream.read() // the newline after the content
            val actual = gitBlobId(bytes)
            if (actual != blob) throw GradleException("blob $blob from ${upstream.get()} hashes to $actual")
            result[blob] = bytes
        }
        return result
    }

    private class GitResult(val exitCode: Int, val output: ByteArray, val error: String)

    /** Runs git, in [gitDir] if given, with [input] on its stdin; a failure throws unless not [check]ed. */
    private fun git(gitDir: File?, vararg args: String, input: ByteArray? = null, check: Boolean = true): GitResult {
        val command = listOf("git") + (if (gitDir != null) listOf("--git-dir", gitDir.path) else emptyList()) + args
        val process = try {
            ProcessBuilder(command)
                .directory(temporaryDir)
                .apply { environment()["GIT_TERMINAL_PROMPT"] = "0" }
                .start()
        } catch (e: IOException) {
            throw GradleException("raven.compose-icons needs git on the PATH to download icons: ${e.message}")
        }
        var error = ""
        val errors = thread { error = process.errorStream.bufferedReader().readText() }
        val writer = thread {
            process.outputStream.use { if (input != null) it.write(input) }
        }
        val output = process.inputStream.readBytes()
        writer.join()
        errors.join()
        if (!process.waitFor(10, TimeUnit.MINUTES)) {
            process.destroyForcibly()
            throw GradleException("git ${args.first()} took over ten minutes")
        }
        val exit = process.exitValue()
        if (check && exit != 0) throw GradleException("git ${args.joinToString(" ")} failed: ${error.trim()}")
        return GitResult(exit, output, error)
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
