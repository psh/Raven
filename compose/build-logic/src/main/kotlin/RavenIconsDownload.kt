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

// ------------------------------------------------------------------------------------------------
// The manifest: which drawables a module bakes, where they come from, and their git blob ids.

/** One drawable of a manifest: `<style>/<stem>.xml` here, its content the git blob [blob]. */
internal data class ManifestDrawable(val style: String, val stem: String, val blob: String) {
    /** Where it goes under the download folder, which the generator reads, and under the source folder: `filled/search.xml`. */
    val path: String get() = "$style/$stem.xml"
}

/**
 * Where a manifest's drawables come from: the git [repository] (a URL or a path), the [commit] and
 * the [folder] in it holding `<style>/<stem>.xml`, and the Maven [artifact] whose getters they are,
 * if the manifest was made from one.
 */
internal data class ManifestSource(val repository: String, val commit: String, val folder: String, val artifact: String?)

/** A manifest read: its source, and its drawables in the order written. */
internal data class DrawableManifest(val source: ManifestSource, val drawables: List<ManifestDrawable>)

internal val iconStyles = listOf("filled", "outlined", "rounded", "sharp", "twotone")

private val objectId = Regex("[0-9a-f]{40}")
private val nameText = Regex("[a-z0-9_]+")

/**
 * Reads a manifest of [text], named [file] in what it throws: `#` comments and blank lines, an
 * optional `artifact <group:name:version>` line, one `source <repository> <commit> <folder>` line,
 * and one `<style>/<stem> <blob id>` line per drawable, the blob id being git's for the file
 * `<folder>/<style>/<stem>.xml` at the commit. Every problem is listed before it fails.
 */
internal fun readManifest(file: String, text: String): DrawableManifest {
    var source: ManifestSource? = null
    var artifact: String? = null
    val drawables = ArrayList<ManifestDrawable>()
    val seen = HashSet<String>()
    val problems = ArrayList<String>()
    text.lines().forEachIndexed { index, raw ->
        val line = raw.substringBefore('#').trim()
        if (line.isEmpty()) return@forEachIndexed
        fun problem(reason: String) { problems += "$file:${index + 1}: $reason" }
        val words = line.split(Regex("\\s+"))
        when (words[0]) {
            "source" -> when {
                words.size != 4 || !objectId.matches(words[2]) -> problem("\"source <repository> <commit id, 40 hex digits> <folder>\" expected")
                source != null -> problem("a second source line")
                else -> source = ManifestSource(words[1], words[2], words[3], null)
            }
            "artifact" -> when {
                words.size != 2 || words[1].split(':').size != 3 -> problem("\"artifact <group>:<name>:<version>\" expected")
                artifact != null -> problem("a second artifact line")
                else -> artifact = words[1]
            }
            else -> {
                if (words.size != 2) return@forEachIndexed problem("\"<style>/<stem> <blob id>\" expected, not \"$line\"")
                val (name, blob) = words
                val style = name.substringBefore('/', "")
                val stem = name.substringAfter('/', "")
                when {
                    style !in iconStyles -> problem("\"$style\" is no style: ${iconStyles.joinToString()}")
                    !nameText.matches(stem) -> problem("\"$stem\" is no drawable name")
                    !objectId.matches(blob) -> problem("\"$blob\" is no git blob id, 40 lowercase hex digits")
                    !seen.add(name) -> problem("$name is listed twice")
                    else -> drawables += ManifestDrawable(style, stem, blob)
                }
            }
        }
    }
    if (source == null) problems += "$file: no \"source\" line"
    if (drawables.isEmpty() && problems.isEmpty()) problems += "$file: no drawables"
    if (problems.isNotEmpty()) throw GradleException("raven.compose-icons can't read its manifest:\n" + problems.joinToString("\n") { "  $it" })
    return DrawableManifest(source!!.copy(artifact = artifact), drawables)
}

/** A manifest's text: its header, then [drawables] sorted. The reverse of [readManifest]. */
internal fun writeManifest(header: String, source: ManifestSource, drawables: List<ManifestDrawable>): String = buildString {
    header.lines().forEach { appendLine(if (it.isEmpty()) "#" else "# $it") }
    appendLine()
    if (source.artifact != null) appendLine("artifact ${source.artifact}")
    appendLine("source ${source.repository} ${source.commit} ${source.folder}")
    appendLine()
    for (drawable in drawables.sortedWith(compareBy({ it.style }, { it.stem }))) appendLine("${drawable.style}/${drawable.stem} ${drawable.blob}")
}

// ------------------------------------------------------------------------------------------------
// The download.

/**
 * Downloads every drawable of [manifest] from its source repository into [outputDirectory], which
 * it owns, as `<style>/<stem>.xml`: the folder the generator reads.
 *
 * The files are fetched by their blob ids alone, in one `git fetch` into a bare repository of the
 * task's own: no commit, tree or checkout, so a large repository costs a few megabytes and a second
 * or two. Each file is hashed again before it is written. A file already there with the right id
 * is kept, so only what changed is fetched; any other file is removed. A blob that can't be
 * fetched fails the build, every one listed. The output is fixed by the manifest's ids, so it is
 * cacheable. Needs `git` on the PATH.
 */
@CacheableTask
abstract class DownloadRavenIcons : DefaultTask() {
    /** The manifest; with none, there is nothing to download and the task is skipped. */
    @get:InputFile
    @get:Optional
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val manifest: RegularFileProperty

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
        val repository = read.source.repository
        val blobs = missing.map { it.blob }.distinct()
        logger.lifecycle("Fetching ${missing.size} of ${read.drawables.size} drawable(s), ${blobs.size} blob(s), from $repository")
        val contents = try {
            IconsGit(temporaryDir, repository).fetchBlobs(blobs)
        } catch (e: GradleException) {
            val hint = if (offline.getOrElse(false)) " (Gradle is offline: run once online to download them)" else ""
            throw GradleException("raven.compose-icons can't download its drawables$hint: ${e.message}", e)
        }
        val problems = ArrayList<String>()
        for (drawable in missing) {
            val bytes = contents[drawable.blob]
            if (bytes == null) {
                problems += "${drawable.path}: blob ${drawable.blob} isn't in $repository"
                continue
            }
            File(out, drawable.path).apply { parentFile.mkdirs() }.writeBytes(bytes)
        }
        if (problems.isNotEmpty()) {
            throw GradleException("raven.compose-icons can't download ${problems.size} drawable(s):\n" + problems.sorted().joinToString("\n") { "  $it" })
        }
    }
}
