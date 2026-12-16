import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import java.util.zip.ZipFile

/**
 * The getters of an icons artifact, read from its sources jar: each `<style>.<Name>` drawing (a
 * plain getter), and which of them are also `AutoMirrored`.
 */
internal data class ArtifactIcons(val drawings: Set<String>, val autoMirrored: Set<String>)

private val getterFile = Regex("(?:^|/)androidx/compose/material/icons/(automirrored/)?(filled|outlined|rounded|sharp|twotone)/([A-Za-z_][A-Za-z0-9_]*)\\.kt$")

/** The getters in a sources jar of Compose's material icons, by their files: `.../icons/[automirrored/]<style>/<Name>.kt`. */
internal fun artifactIcons(entries: Sequence<String>): ArtifactIcons {
    val drawings = HashSet<String>()
    val mirrored = HashSet<String>()
    for (entry in entries) {
        val match = getterFile.find(entry) ?: continue
        val (automirrored, style, name) = match.destructured
        val key = "$style.$name"
        if (automirrored.isEmpty()) drawings += key else mirrored += key
    }
    // Upstream keeps a deprecated plain twin of every AutoMirrored getter, so each is a drawing too.
    return ArtifactIcons(drawings + mirrored, mirrored)
}

/** What matching an artifact's getters to a source folder's files found. */
internal data class ManifestMatch(val drawables: List<ManifestDrawable>, val problems: List<String>, val unused: Int)

/**
 * Matches [icons]' drawings to the files of a source folder, [files] (`<style>/<stem>.xml` to its
 * blob id), by the name the generator gives a stem ([iconName]). A drawing with no file, or with
 * two, is a problem; files no getter wants are counted.
 */
internal fun matchIcons(icons: ArtifactIcons, files: Map<String, String>): ManifestMatch {
    val byName = HashMap<String, MutableList<ManifestDrawable>>()
    for ((path, blob) in files) {
        val style = path.substringBefore('/', "")
        val file = path.substringAfter('/', "")
        if (style !in iconStyles || !file.endsWith(".xml") || '/' in file) continue
        val stem = file.removeSuffix(".xml")
        byName.getOrPut("$style.${iconName(stem)}") { ArrayList() } += ManifestDrawable(style, stem, blob)
    }
    val drawables = ArrayList<ManifestDrawable>()
    val problems = ArrayList<String>()
    for (drawing in icons.drawings.sorted()) {
        val found = byName[drawing].orEmpty()
        when (found.size) {
            0 -> problems += "$drawing: no file in the source folder"
            1 -> drawables += found.single()
            else -> problems += "$drawing: several files, ${found.map { it.path }.sorted().joinToString()}"
        }
    }
    val unused = byName.values.sumOf { it.size } - drawables.size - problems.count { "several files" in it }
    return ManifestMatch(drawables, problems, unused)
}

/**
 * Writes [manifest] from an icons artifact and a git source: the getters of [artifact]'s sources
 * jar ([sourcesJar]), matched by name to the `<style>/<stem>.xml` files under [folder] of
 * [repository] at [commit], by their blob ids. It then fetches the matched files and checks that
 * the drawables upstream mirrors are the ones `autoMirrored` in their XML. Every name it can't
 * match fails it, listed. Run it by hand when the pin changes: the build reads the manifest it
 * writes, and never runs this.
 */
@DisableCachingByDefault(because = "it writes a checked-in file from the network")
abstract class UpdateRavenIconsManifest : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val sourcesJar: ConfigurableFileCollection

    @get:Input
    @get:Optional
    abstract val artifact: Property<String>

    @get:Input
    @get:Optional
    abstract val repository: Property<String>

    @get:Input
    @get:Optional
    abstract val commit: Property<String>

    @get:Input
    @get:Optional
    abstract val folder: Property<String>

    /** The manifest written; the module's `ravenIcons.drawables`. */
    @get:Internal
    abstract val manifest: RegularFileProperty

    init {
        outputs.upToDateWhen { false }
    }

    @TaskAction
    fun update() {
        fun required(property: Property<String>, name: String) =
            property.orNull ?: throw GradleException("updateRavenIconsManifest needs ravenIcons.$name")
        val artifact = required(artifact, "artifact")
        val source = ManifestSource(required(repository, "repository"), required(commit, "commit"), required(folder, "folder"), artifact)
        val target = manifest.orNull?.asFile ?: throw GradleException("updateRavenIconsManifest needs ravenIcons.drawables, the manifest it writes")
        val jar = sourcesJar.files.singleOrNull() ?: throw GradleException("$artifact: one sources jar expected, not ${sourcesJar.files}")
        val icons = ZipFile(jar).use { zip -> artifactIcons(zip.entries().asSequence().map { it.name }.toList().asSequence()) }
        if (icons.drawings.isEmpty()) throw GradleException("$artifact's sources jar has no icon getters")

        val git = IconsGit(temporaryDir, source.repository)
        val files = git.listFolder(source.commit, source.folder)
        val match = matchIcons(icons, files)
        val problems = ArrayList(match.problems)
        if (problems.isEmpty()) {
            val contents = git.fetchBlobs(match.drawables.map { it.blob })
            for (drawable in match.drawables) {
                val key = "${drawable.style}.${iconName(drawable.stem)}"
                val text = contents[drawable.blob]?.toString(Charsets.UTF_8)
                if (text == null) { problems += "${drawable.path}: blob ${drawable.blob} can't be fetched"; continue }
                val mirrored = Regex("android:autoMirrored\\s*=\\s*\"true\"").containsMatchIn(text)
                if (mirrored != (key in icons.autoMirrored)) {
                    problems += "${drawable.path}: autoMirrored is $mirrored in the file, but $artifact ${if (mirrored) "doesn't mirror" else "mirrors"} $key"
                }
            }
        }
        if (problems.isNotEmpty()) {
            throw GradleException(
                "raven.compose-icons can't make a manifest of $artifact from ${source.repository} at ${source.commit}, " +
                    "${problems.size} problem(s):\n" + problems.sorted().joinToString("\n") { "  $it" },
            )
        }
        val header = """
            The drawables of $artifact, by their git blob ids at the commit and
            in the folder below. downloadRavenIcons fetches them into build/ravenIcons/drawables, and
            generateRavenIcons bakes them. Written by updateRavenIconsManifest: don't edit it, change
            the pin in build.gradle.kts and run that (see compose/docs/material-icons.md).
        """.trimIndent()
        target.parentFile.mkdirs()
        target.writeText(writeManifest(header, source, match.drawables))
        logger.lifecycle(
            "Wrote ${target.name}: ${match.drawables.size} drawables for ${icons.drawings.size + icons.autoMirrored.size} getters of $artifact " +
                "(${match.unused} file(s) in the folder no getter of it wants)",
        )
    }
}
