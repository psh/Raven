import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.w3c.dom.Element
import org.xml.sax.SAXException
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * `ravenIcons { }`: icon drawables, baked into Kotlin getters during the build. They are either a
 * folder of the module's own ([source]) or a git repository's, downloaded into the build folder as
 * a manifest lists them ([drawables]).
 */
abstract class RavenIconsExtension {
    /** The folder of drawables, one subfolder per style (`filled/search.xml`); by default `icons`. Unused with [drawables]. */
    abstract val source: DirectoryProperty

    /**
     * A manifest of drawables in a git repository (see [readManifest]), fetched by their blob ids by
     * `downloadRavenIcons` into `build/ravenIcons/drawables`, which is then what is baked. Unset by
     * default. `updateRavenIconsManifest` writes it from [artifact] and [repository], [commit] and [folder].
     */
    abstract val drawables: RegularFileProperty

    /** The icons artifact whose getters [drawables] lists, `group:name:version`: its sources jar names them. */
    abstract val artifact: Property<String>

    /** The git repository holding the drawables; androidx on GitHub by default. */
    abstract val repository: Property<String>

    /** The commit of [repository] the drawables are taken at. */
    abstract val commit: Property<String>

    /** The folder of [repository] holding `<style>/<stem>.xml`; androidx's `raw-icons` by default. */
    abstract val folder: Property<String>

    /** The package of the getters; each style is a subpackage (`<package>.filled`). */
    abstract val packageName: Property<String>

    /** The object the getters extend, fully qualified; by default `<packageName>.Icons`. */
    abstract val namespace: Property<String>
}

/**
 * Bakes every drawable under [source] into a getter of its own, in [outputDirectory], which it
 * owns: `<style>/<name>.xml` becomes `val <Namespace>.<Style>.<Name>: ImageVector`, a baked vector
 * whose SVG text is written here. An `autoMirrored` drawable becomes
 * `<Namespace>.AutoMirrored.<Style>.<Name>`, and also, as Compose's icons are, the deprecated
 * `<Namespace>.<Style>.<Name>` with mirroring off. Anything a baked vector can't hold fails the
 * build, naming the file.
 */
@CacheableTask
abstract class GenerateRavenIcons : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val source: DirectoryProperty

    @get:Input
    abstract val packageName: Property<String>

    @get:Input
    abstract val namespace: Property<String>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val out = outputDirectory.get().asFile
        out.deleteRecursively()
        out.mkdirs()
        for ((path, text) in iconSources(source.get().asFile, packageName.get(), namespace.get())) {
            File(out, path).apply { parentFile.mkdirs() }.writeText(text)
        }
    }
}

// ------------------------------------------------------------------------------------------------
// The drawing: what a drawable says, and what a baked vector holds.

/** One path of an icon: its SVG path data, its alpha (null for whole) and whether it fills even-odd. */
internal data class IconPath(val pathData: String, val alpha: String?, val evenOdd: Boolean)

/** An icon as the writer needs it: its sizes in dp and viewport units, and its paths, in order. */
internal data class IconDrawing(
    val width: String,
    val height: String,
    val viewportWidth: String,
    val viewportHeight: String,
    val autoMirrored: Boolean,
    val paths: List<IconPath>,
)

/** A drawable the generator can't bake: [file] and why. */
internal class IconException(val file: String, reason: String) : Exception("$file: $reason")

// ------------------------------------------------------------------------------------------------
// The reader: Android vector drawables, the Material subset.

private const val ANDROID = "http://schemas.android.com/apk/res/android"

private val vectorAttributes = setOf("width", "height", "viewportWidth", "viewportHeight", "tint", "autoMirrored")
// strokeAlpha with no stroke draws nothing: Material's TwoTone layers carry it, and it is ignored.
private val pathAttributes = setOf("pathData", "fillColor", "fillAlpha", "fillType", "strokeAlpha")
private val strokeAttributes = setOf("strokeColor", "strokeWidth", "strokeLineCap", "strokeLineJoin", "strokeMiterLimit")

// The fill Material's drawables carry, which the tint replaces: white, in any spelling.
private val whiteFills = setOf("@android:color/white", "#fff", "#ffffff", "#ffffffff")

/** Reads an Android vector drawable of [text], named [file] in what it throws. */
internal fun readDrawable(file: String, text: String): IconDrawing {
    val factory = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = true
        isExpandEntityReferences = false
        setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
    }
    val root = try {
        factory.newDocumentBuilder().parse(text.byteInputStream()).documentElement
    } catch (e: SAXException) {
        throw IconException(file, "not XML: ${e.message}")
    }
    if (root.localName != "vector") throw IconException(file, "a <vector> drawable expected, not <${root.tagName}>")
    checkAttributes(file, root, vectorAttributes)
    fun required(name: String) = root.getAttributeNS(ANDROID, name).ifEmpty { throw IconException(file, "<vector> has no android:$name") }
    val paths = ArrayList<IconPath>()
    val children = root.childNodes
    for (i in 0 until children.length) {
        val node = children.item(i)
        when (node.nodeType) {
            org.w3c.dom.Node.ELEMENT_NODE -> paths += readPath(file, node as Element)
            org.w3c.dom.Node.TEXT_NODE -> if (node.textContent.isNotBlank()) throw IconException(file, "text in <vector>")
            else -> Unit // comments
        }
    }
    if (paths.isEmpty()) throw IconException(file, "no <path>")
    return IconDrawing(
        width = dp(file, required("width")),
        height = dp(file, required("height")),
        viewportWidth = number(file, "viewportWidth", required("viewportWidth")),
        viewportHeight = number(file, "viewportHeight", required("viewportHeight")),
        autoMirrored = when (val mirrored = root.getAttributeNS(ANDROID, "autoMirrored")) {
            "", "false" -> false
            "true" -> true
            else -> throw IconException(file, "android:autoMirrored=\"$mirrored\" is neither true nor false")
        },
        paths = paths,
    )
}

private fun readPath(file: String, element: Element): IconPath {
    when (element.tagName) {
        "path" -> Unit
        "group" -> throw IconException(file, "<group> isn't supported: a baked icon is flat paths")
        "clip-path" -> throw IconException(file, "<clip-path> isn't supported: Raven's SVG reader doesn't clip")
        "aapt:attr" -> throw IconException(file, "an inline attribute (a gradient) isn't supported")
        else -> throw IconException(file, "<${element.tagName}> isn't supported")
    }
    val attributes = element.attributes
    for (i in 0 until attributes.length) {
        val attribute = attributes.item(i)
        if (attribute.namespaceURI == ANDROID && attribute.localName in strokeAttributes) {
            throw IconException(file, "android:${attribute.localName}: strokes aren't supported, only fills")
        }
    }
    checkAttributes(file, element, pathAttributes)
    if (element.hasChildNodes() && (0 until element.childNodes.length).any { element.childNodes.item(it).nodeType == org.w3c.dom.Node.ELEMENT_NODE }) {
        throw IconException(file, "an element inside <path> (a gradient) isn't supported")
    }
    val fill = element.getAttributeNS(ANDROID, "fillColor")
    if (fill.isNotEmpty() && fill.lowercase() !in whiteFills) {
        throw IconException(file, "android:fillColor=\"$fill\": a second colour; a baked icon is drawn in one")
    }
    val pathData = element.getAttributeNS(ANDROID, "pathData").trim().replace(Regex("\\s+"), " ")
    if (pathData.isEmpty()) throw IconException(file, "a <path> with no android:pathData")
    val alpha = element.getAttributeNS(ANDROID, "fillAlpha").takeIf { it.isNotEmpty() }?.let {
        val value = number(file, "fillAlpha", it)
        if (value.toFloat() !in 0f..1f) throw IconException(file, "android:fillAlpha=\"$it\" is outside 0 to 1")
        value.takeIf { v -> v.toFloat() != 1f }
    }
    val evenOdd = when (val type = element.getAttributeNS(ANDROID, "fillType")) {
        "", "nonZero" -> false
        "evenOdd" -> true
        else -> throw IconException(file, "android:fillType=\"$type\" is neither nonZero nor evenOdd")
    }
    return IconPath(pathData, alpha, evenOdd)
}

private fun checkAttributes(file: String, element: Element, allowed: Set<String>) {
    val attributes = element.attributes
    for (i in 0 until attributes.length) {
        val attribute = attributes.item(i)
        if (attribute.nodeName.startsWith("xmlns")) continue
        if (attribute.namespaceURI != ANDROID || attribute.localName !in allowed) {
            throw IconException(file, "<${element.tagName}> ${attribute.nodeName} isn't supported")
        }
    }
}

private fun dp(file: String, value: String): String {
    if (!value.endsWith("dp")) throw IconException(file, "a size in dp expected, not \"$value\"")
    return number(file, "size", value.removeSuffix("dp"))
}

/** [value] as a plain decimal, as written: `24`, `0.3`. */
private fun number(file: String, what: String, value: String): String {
    val parsed = value.trim().toFloatOrNull() ?: throw IconException(file, "$what \"$value\" is no number")
    val text = value.trim()
    return if (parsed == parsed.toInt().toFloat() && !text.contains('e', ignoreCase = true)) parsed.toInt().toString() else text
}

// ------------------------------------------------------------------------------------------------
// The writer: a baked vector's SVG text, and its Kotlin getter.

/** The SVG text a baked vector carries: every path in `currentColor`, its alpha and fill rule kept. */
internal fun bakedSvg(drawing: IconDrawing): String = buildString {
    append("<svg width=\"").append(drawing.width).append("\" height=\"").append(drawing.height)
    append("\" viewBox=\"0 0 ").append(drawing.viewportWidth).append(' ').append(drawing.viewportHeight).append("\">")
    for (path in drawing.paths) {
        append("<path d=\"").append(path.pathData).append("\" fill=\"currentColor\"")
        if (path.alpha != null) append(" fill-opacity=\"").append(path.alpha).append('"')
        if (path.evenOdd) append(" fill-rule=\"evenodd\"")
        append("/>")
    }
    append("</svg>")
}

/** The style folder's object: `filled` is `Filled`, `twotone` is `TwoTone`. */
internal fun styleName(folder: String): String = when (folder) {
    "twotone" -> "TwoTone"
    else -> pascal(folder)
}

/** A file stem's Kotlin name, as Compose's icons: `arrow_back` is `ArrowBack`, `3d_rotation` is `_3dRotation`. */
internal fun iconName(stem: String): String {
    val name = pascal(stem)
    return if (name.first().isDigit()) "_$name" else name
}

private fun pascal(snake: String): String =
    snake.split('_').filter { it.isNotEmpty() }.joinToString("") { it.replaceFirstChar(Char::uppercaseChar) }

/**
 * Every getter for the drawables under [root] (`<style>/<stem>.xml`), by the path of its Kotlin
 * file under the output folder, in a stable order. Every drawable that can't be baked is reported,
 * each naming its file, before the build fails.
 */
internal fun iconSources(root: File, packageName: String, namespace: String): List<Pair<String, String>> {
    val styles = root.listFiles()?.filter { it.isDirectory && !it.isHidden }?.sortedBy { it.name }.orEmpty()
    val sources = ArrayList<Pair<String, String>>()
    // Paths in lower case: two names differing only in case (upstream's AddChart and Addchart) must
    // not share a file on a case-insensitive disk, so the later one's file takes its stem too.
    val used = HashSet<String>()
    val problems = ArrayList<String>()
    for (style in styles) {
        val files = style.listFiles()?.filter { it.isFile && it.extension == "xml" }?.sortedBy { it.name }.orEmpty()
        for (file in files) {
            val relative = file.relativeTo(root).invariantSeparatorsPath
            try {
                val drawing = readDrawable(relative, file.readText())
                for ((path, text) in iconFiles(relative, styleName(style.name), iconName(file.nameWithoutExtension), drawing, packageName, namespace)) {
                    val unique = if (used.add(path.lowercase())) path else path.removeSuffix(".kt") + "_" + file.nameWithoutExtension + ".kt"
                    if (unique != path && !used.add(unique.lowercase())) throw IconException(relative, "its getter's file $unique is taken")
                    sources += unique to text
                }
            } catch (e: IconException) {
                problems += e.message!!
            }
        }
    }
    if (problems.isNotEmpty()) {
        throw GradleException("raven.compose-icons can't bake ${problems.size} drawable(s):\n" + problems.joinToString("\n") { "  $it" })
    }
    return sources
}

private fun iconFiles(
    source: String,
    style: String,
    name: String,
    drawing: IconDrawing,
    packageName: String,
    namespace: String,
): List<Pair<String, String>> {
    val styleFolder = style.lowercase()
    val plain = packageName.replace('.', '/') + "/$styleFolder/$name.kt"
    if (!drawing.autoMirrored) {
        return listOf(plain to getterSource(source, "$packageName.$styleFolder", style, name, drawing, namespace, mirrored = false, deprecatedFor = null))
    }
    val mirroredPackage = "$packageName.automirrored.$styleFolder"
    val mirrored = packageName.replace('.', '/') + "/automirrored/$styleFolder/$name.kt"
    return listOf(
        mirrored to getterSource(source, mirroredPackage, "AutoMirrored.$style", name, drawing, namespace, mirrored = true, deprecatedFor = null),
        plain to getterSource(source, "$packageName.$styleFolder", style, name, drawing, namespace, mirrored = false, deprecatedFor = mirroredPackage),
    )
}

/**
 * One getter's file: `val <Namespace>.<receiver>.<name>`, cached once made. [deprecatedFor] is the
 * AutoMirrored getter's package, which a deprecated plain twin points to.
 */
private fun getterSource(
    source: String,
    pkg: String,
    receiver: String,
    name: String,
    drawing: IconDrawing,
    namespace: String,
    mirrored: Boolean,
    deprecatedFor: String?,
): String = buildString {
    val icons = namespace.substringAfterLast('.')
    val cache = "_" + name.replaceFirstChar(Char::lowercaseChar)
    appendLine("// Generated by the raven.compose-icons plugin from $source. Don't edit.")
    appendLine("@file:OptIn(raven.compose.ui.InternalComposeRavenApi::class)")
    appendLine()
    appendLine("package $pkg")
    appendLine()
    appendLine("import $namespace")
    appendLine("import raven.compose.ui.graphics.Color")
    appendLine("import raven.compose.ui.graphics.vector.ImageVector")
    appendLine("import raven.compose.ui.unit.dp")
    appendLine()
    if (deprecatedFor != null) {
        val replacement = "$icons.AutoMirrored.$receiver.$name"
        appendLine("@Deprecated(")
        appendLine("    \"Use the AutoMirrored version at $replacement\",")
        appendLine("    ReplaceWith(\"$replacement\", \"$deprecatedFor.$name\"),")
        appendLine(")")
    }
    appendLine("public val $icons.$receiver.$name: ImageVector")
    appendLine("    get() {")
    appendLine("        $cache?.let { return it }")
    appendLine("        return ImageVector.baked(")
    appendLine("            \"$receiver.$name\", ${drawing.width}.dp, ${drawing.height}.dp, ${drawing.viewportWidth}f, ${drawing.viewportHeight}f,")
    appendLine("            SVG, Color.Black, autoMirror = $mirrored,")
    appendLine("        ).also { $cache = it }")
    appendLine("    }")
    appendLine()
    appendLine("private var $cache: ImageVector? = null")
    appendLine()
    appendLine("private const val SVG: String = ${kotlinTextLiteral(bakedSvg(drawing))}")
}
