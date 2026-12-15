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
import java.io.File
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.security.MessageDigest
import java.time.Duration
import java.util.concurrent.Callable
import java.util.concurrent.Executors

// ------------------------------------------------------------------------------------------------
// The manifest: which of Google's drawables a module bakes, at which commit, with their SHA-256s.

/** One drawable of a manifest: `<style>/<stem>.xml` here, from [category] upstream, with its SHA-256. */
internal data class UpstreamDrawable(val style: String, val stem: String, val category: String, val sha256: String) {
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

private val sha256Text = Regex("[0-9a-f]{64}")
private val commitText = Regex("[0-9a-f]{40}")
private val nameText = Regex("[a-z0-9_]+")

/**
 * Reads a manifest of [text], named [file] in what it throws: `#` comments and blank lines, one
 * `commit <sha1>` line, and one `<style>/<stem> <category> <sha256>` line per drawable. Every
 * problem is listed before it fails.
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
                words.size != 2 || !commitText.matches(words[1]) -> problem("\"commit\" takes one full commit id, 40 hex digits")
                commit != null -> problem("a second commit line")
                else -> commit = words[1]
            }
            return@forEachIndexed
        }
        if (words.size != 3) return@forEachIndexed problem("\"<style>/<stem> <category> <sha256>\" expected, not \"$line\"")
        val (name, category, sha256) = words
        val style = name.substringBefore('/', "")
        val stem = name.substringAfter('/', "")
        when {
            style !in materialStyles -> problem("\"$style\" is no style: ${materialStyles.keys.joinToString()}")
            !nameText.matches(stem) -> problem("\"$stem\" is no drawable name")
            !nameText.matches(category) -> problem("\"$category\" is no category")
            !sha256Text.matches(sha256) -> problem("\"$sha256\" is no SHA-256, 64 lowercase hex digits")
            !seen.add(name) -> problem("$name is listed twice")
            else -> drawables += UpstreamDrawable(style, stem, category, sha256)
        }
    }
    if (commit == null) problems += "$file: no \"commit\" line"
    if (drawables.isEmpty() && problems.isEmpty()) problems += "$file: no drawables"
    if (problems.isNotEmpty()) throw GradleException("raven.compose-icons can't read its manifest:\n" + problems.joinToString("\n") { "  $it" })
    return DrawableManifest(commit!!, drawables)
}

internal fun sha256(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

// ------------------------------------------------------------------------------------------------
// The download.

/**
 * Downloads every drawable of [manifest] from [upstream] at the manifest's commit into
 * [outputDirectory], which it owns, as `<style>/<stem>.xml`: the folder the generator reads. A file
 * already there with the right SHA-256 is kept, so only what changed is fetched; any other file is
 * removed. A file that can't be fetched, or doesn't match its SHA-256, fails the build, every one
 * listed. The output is fixed by the manifest's hashes, so it is cacheable whatever [upstream] is.
 */
@CacheableTask
abstract class DownloadRavenIcons : DefaultTask() {
    /** The manifest; with none, there is nothing to download and the task is skipped. */
    @get:InputFile
    @get:Optional
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val manifest: RegularFileProperty

    /** The repository's raw-file root, to which `<commit>/<path>` is added. */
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
            !(file.isFile && sha256(file.readBytes()) == drawable.sha256)
        }
        if (missing.isEmpty()) return
        val root = upstream.get().trimEnd('/') + "/" + read.commit + "/"
        logger.lifecycle("Downloading ${missing.size} of ${read.drawables.size} drawable(s) from $root")
        val client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(30)).build()
        val pool = Executors.newFixedThreadPool(16)
        val problems = try {
            pool.invokeAll(missing.map { drawable -> Callable { fetch(client, root, drawable, File(out, drawable.path)) } }).mapNotNull { it.get() }
        } finally {
            pool.shutdownNow()
        }
        if (problems.isNotEmpty()) {
            val offline = if (offline.getOrElse(false)) " (Gradle is offline: run once online to download them)" else ""
            throw GradleException(
                "raven.compose-icons can't download ${problems.size} drawable(s)$offline:\n" + problems.sorted().joinToString("\n") { "  $it" },
            )
        }
    }

    /** Fetches [drawable] into [target], trying twice; what went wrong, or null. */
    private fun fetch(client: HttpClient, root: String, drawable: UpstreamDrawable, target: File): String? {
        val url = root + drawable.upstreamPath
        val request = HttpRequest.newBuilder(URI(url)).timeout(Duration.ofSeconds(60)).GET().build()
        var failure = ""
        repeat(2) {
            val response = try {
                client.send(request, HttpResponse.BodyHandlers.ofByteArray())
            } catch (e: IOException) {
                failure = "${drawable.path} from $url: ${e.message ?: e.javaClass.simpleName}"
                return@repeat
            }
            if (response.statusCode() != 200) {
                failure = "${drawable.path} from $url: HTTP ${response.statusCode()}"
                if (response.statusCode() in 400..499) return failure
                return@repeat
            }
            val bytes = response.body()
            val actual = sha256(bytes)
            if (actual != drawable.sha256) return "${drawable.path} from $url: SHA-256 $actual, expected ${drawable.sha256}"
            target.parentFile.mkdirs()
            val partial = File(target.parentFile, target.name + ".part")
            partial.writeBytes(bytes)
            if (!partial.renameTo(target)) {
                target.delete()
                if (!partial.renameTo(target)) return "${drawable.path}: can't write ${target.path}"
            }
            return null
        }
        return failure
    }
}
