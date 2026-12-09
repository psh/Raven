package raven.compose.xml

/** Generated compose-raven source, and what couldn't be translated faithfully. */
public data class Translation(val code: String, val warnings: List<TranslationWarning>)

/** One thing the translation left out or changed. [column] is 0 when only the line is known. */
public data class TranslationWarning(val line: Int, val message: String, val column: Int = 0) {
    override fun toString(): String = if (column > 0) "line $line, column $column: $message" else "line $line: $message"
}

/**
 * Translates a Raven XML text: parsed with [parseRavenXml] (Raven running, UI thread), then
 * [translate]d. A text that isn't well-formed gives no code and its parse error as the warning.
 */
public fun translate(xml: String): Translation {
    val root = try {
        parseRavenXml(xml)
    } catch (e: XmlParseException) {
        return Translation("", listOf(TranslationWarning(e.line, e.reason, e.column)))
    }
    return translate(root)
}

/**
 * Translates a Raven XML tree into one compose-raven file: its imports, a composable function for
 * each `<Widget>`, `@Composable fun TranslatedUi()` with the hoisted state at the top (none for a
 * `<Widgets>` root), then `main()` when the root is `<Window>`. Nothing is refused: what has no
 * equivalent becomes a TODO or a comment, and a warning.
 */
internal fun translate(root: XmlElement): Translation = Translator().run(root)

/** The tags of the phase 1 vocabulary, with the aliases of `docs/XML.md`. */
private enum class Tag(vararg val names: String) {
    Window("Window"),
    VBox("VBox", "VerticalBox"),
    HBox("HBox", "HorizontalBox"),
    Overlay("Overlay"),
    ScrollBox("ScrollBox"),
    Splitter("Splitter"),
    Label("Label", "Text", "TextBlock"),
    Button("Button"),
    Checkbox("Checkbox"),
    TextInput("TextInput", "TextBox", "EditableText"),
    TextEditor("TextEditor", "TextArea"),
    Slider("Slider"),
    ProgressBar("ProgressBar"),
    Separator("Separator"),
    Spacer("Spacer"),
    Table("Table"),
    TileView("TileView"),
    TreeView("TreeView"),
    Carousel("Carousel"),
    Toast("Toast"),
    Plot("Plot"),
    NodeGraph("NodeGraph"),
    Timeline("Timeline"),
    BlockEditor("BlockEditor"),
    Chart("Chart"),
    PdfView("PdfView", "PdfViewer"),
    DiffView("DiffView"),
    WebView("SystemWebView"),
    RasterMap("MapView", "Map", "TileMap"),
    VectorMap("VectorMap");

    companion object {
        // (SizeBox's alias Box is Raven's SizeBox, not Overlay: it isn't in the vocabulary)
        private val byName = entries.flatMap { tag -> tag.names.map { it.lowercase() to tag } }.toMap()

        fun of(name: String): Tag? = byName[name.lowercase()]
    }
}

/** Tags of the template language and of `<Window>`, which no `<Widget>` may take as its name. */
private val reservedTags = setOf(
    "window", "widget", "widgets", "children", "repeat", "foreach", "if", "include", "strings", "shortcut", "item", "separator",
)

/**
 * What the parent does with a child's slot, which decides the child's Modifier, and the scope a
 * slot lambda placed there gets. [Passed] is a `<Widget>`'s root, which the call places.
 */
internal enum class Parent(val scope: String?) {
    Column("ColumnScope"),
    Row("RowScope"),
    Box("BoxScope"),
    VerticalScroll("ColumnScope"),
    HorizontalScroll("RowScope"),
    Splitter("SplitterScope"),
    Window(null),
    Passed(null),
    None(null),
}

// The attributes that place an element, which a call to a <Widget> takes as its modifier.
private val layoutKeys = setOf(
    "slot.padding", "slot.halign", "slot.valign", "slot.fill", "slot.auto",
    "width", "height", "minwidth", "maxwidth", "minheight", "maxheight", "tooltip",
)

private val actionNames = arrayOf("Action", "OnClicked", "OnChanged", "OnCommitted", "OnActivated")

private val imports = mapOf(
    "Composable" to "androidx.compose.runtime",
    "getValue" to "androidx.compose.runtime",
    "setValue" to "androidx.compose.runtime",
    "mutableStateOf" to "androidx.compose.runtime",
    "remember" to "androidx.compose.runtime",
    "abs" to "kotlin.math",
    "ceil" to "kotlin.math",
    "floor" to "kotlin.math",
    "Button" to "raven.compose.foundation",
    "Checkbox" to "raven.compose.foundation",
    "CodeEditor" to "raven.compose.foundation",
    "HorizontalDivider" to "raven.compose.foundation",
    "LinearProgressIndicator" to "raven.compose.foundation",
    "OutlinedButton" to "raven.compose.foundation",
    "RadioButton" to "raven.compose.foundation",
    "Slider" to "raven.compose.foundation",
    "Table" to "raven.compose.foundation",
    "TableSort" to "raven.compose.foundation",
    "TableColumnKind" to "raven.compose.foundation",
    "mutableStateListOf" to "androidx.compose.runtime",
    "TileContent" to "raven.compose.foundation",
    "TileLayout" to "raven.compose.foundation",
    "TileView" to "raven.compose.foundation",
    "TreeView" to "raven.compose.foundation",
    "HorizontalPager" to "raven.compose.foundation.pager",
    "VerticalPager" to "raven.compose.foundation.pager",
    "rememberPagerState" to "raven.compose.foundation.pager",
    "seconds" to "kotlin.time.Duration.Companion",
    "SnackbarHost" to "raven.compose.foundation",
    "SnackbarHostState" to "raven.compose.foundation",
    "SnackbarKind" to "raven.compose.foundation",
    "SnackbarDuration" to "raven.compose.foundation",
    "LaunchedEffect" to "androidx.compose.runtime",
    "Plot" to "raven.compose.foundation",
    "NodeGraph" to "raven.compose.foundation",
    "Timeline" to "raven.compose.foundation",
    "BlockEditor" to "raven.compose.foundation",
    "BlockKind" to "raven.compose.foundation",
    "BlockShape" to "raven.compose.foundation",
    "TimelineTrack" to "raven.compose.foundation",
    "TimelineItem" to "raven.compose.foundation",
    "TimelineMarker" to "raven.compose.foundation",
    "TimelinePreset" to "raven.compose.foundation",
    "rememberTimelineState" to "raven.compose.foundation",
    "NodeGraphPreset" to "raven.compose.foundation",
    "GraphNode" to "raven.compose.foundation",
    "GraphPin" to "raven.compose.foundation",
    "GraphLink" to "raven.compose.foundation",
    "PinRef" to "raven.compose.foundation",
    "PinType" to "raven.compose.foundation",
    "PinShape" to "raven.compose.foundation",
    "Offset" to "raven.compose.ui.geometry",
    "PlotAxis" to "raven.compose.foundation",
    "PlotAxisId" to "raven.compose.foundation",
    "PlotAxes" to "raven.compose.foundation",
    "PlotScale" to "raven.compose.foundation",
    "PlotLine" to "raven.compose.foundation",
    "PlotMarker" to "raven.compose.foundation",
    "PlotLegend" to "raven.compose.foundation",
    "Color" to "raven.compose.ui.graphics",
    "PieChart" to "raven.compose.foundation",
    "PieSlice" to "raven.compose.foundation",
    "Gauge" to "raven.compose.foundation",
    "GaugeBand" to "raven.compose.foundation",
    "Heatmap" to "raven.compose.foundation",
    "Sparkline" to "raven.compose.foundation",
    "PdfView" to "raven.compose.foundation",
    "PdfSource" to "raven.compose.foundation",
    "PdfFit" to "raven.compose.foundation",
    "rememberPdfViewState" to "raven.compose.foundation",
    "DiffView" to "raven.compose.foundation",
    "DiffContent" to "raven.compose.foundation",
    "DiffMode" to "raven.compose.foundation",
    "DiffWhitespace" to "raven.compose.foundation",
    "WebView" to "raven.compose.foundation",
    "MapView" to "raven.compose.map",
    "MapMarker" to "raven.compose.map",
    "TileSource" to "raven.compose.map",
    "rememberMapViewState" to "raven.compose.map",
    "VectorMapView" to "raven.compose.map",
    "MapStyle" to "raven.compose.map",
    "rememberVectorMapViewState" to "raven.compose.map",
    "WebViewState" to "raven.compose.foundation",
    "rememberWebViewState" to "raven.compose.foundation",
    "rememberWebViewStateWithHtml" to "raven.compose.foundation",
    "Switch" to "raven.compose.foundation",
    "Text" to "raven.compose.foundation",
    "TextButton" to "raven.compose.foundation",
    "TextField" to "raven.compose.foundation",
    "KeyboardActions" to "raven.compose.foundation.text",
    "VerticalDivider" to "raven.compose.foundation",
    "Arrangement" to "raven.compose.foundation.layout",
    "Box" to "raven.compose.foundation.layout",
    "BoxScope" to "raven.compose.foundation.layout",
    "Column" to "raven.compose.foundation.layout",
    "ColumnScope" to "raven.compose.foundation.layout",
    "HorizontalScroll" to "raven.compose.foundation.layout",
    "HorizontalSplitter" to "raven.compose.foundation.layout",
    "Row" to "raven.compose.foundation.layout",
    "RowScope" to "raven.compose.foundation.layout",
    "Spacer" to "raven.compose.foundation.layout",
    "SplitterScope" to "raven.compose.foundation.layout",
    "VerticalScroll" to "raven.compose.foundation.layout",
    "VerticalSplitter" to "raven.compose.foundation.layout",
    "fillMaxHeight" to "raven.compose.foundation.layout",
    "fillMaxSize" to "raven.compose.foundation.layout",
    "fillMaxWidth" to "raven.compose.foundation.layout",
    "height" to "raven.compose.foundation.layout",
    "heightIn" to "raven.compose.foundation.layout",
    "padding" to "raven.compose.foundation.layout",
    "size" to "raven.compose.foundation.layout",
    "width" to "raven.compose.foundation.layout",
    "widthIn" to "raven.compose.foundation.layout",
    "Alignment" to "raven.compose.ui",
    "Modifier" to "raven.compose.ui",
    "WindowState" to "raven.compose.ui",
    "singleWindowApplication" to "raven.compose.ui",
    "tooltip" to "raven.compose.ui",
    "PasswordVisualTransformation" to "raven.compose.ui.text.input",
    "VisualTransformation" to "raven.compose.ui.text.input",
    "Dp" to "raven.compose.ui.unit",
    "DpSize" to "raven.compose.ui.unit",
    "dp" to "raven.compose.ui.unit",
    "sp" to "raven.compose.ui.unit",
)

/**
 * A `<Widget>` declaration, as a composable function; or, with no parameters or slots, the
 * composable a file's root element becomes, which an `<Include>` calls.
 */
internal class WidgetFunction(
    val xmlName: String,
    val name: String,
    val root: XmlElement,
    val params: List<Param>,
    /** By lowercased `<Children Name>`, `""` for the plain `<Children/>`; the content slot last. */
    val slots: Map<String, Slot>,
    /** The root's own placing attributes (expressions left out), by lowercased name, with a root's root's under them. */
    val rootLayout: Map<String, Pair<String, String>>,
    /** The package it is declared in, when that is another file's; null within one translation. */
    val packageName: String? = null,
)

internal class Param(val xmlName: String, val name: String, val type: KType, val default: String)

internal class Slot(val name: String, val parent: Parent)

/** The variables `{...}` can name here; none outside a `<Widget>`, `<Repeat>` or `<ForEach>`. */
private class Scope(val parent: Scope?, val vars: Map<String, Variable>, private val function: WidgetFunction? = null) {
    val widget: WidgetFunction? get() = function ?: parent?.widget

    fun find(name: String): Variable? = vars[name.lowercase()] ?: parent?.find(name)

    fun inside(function: WidgetFunction): Boolean = this.function === function || parent?.inside(function) == true
}

/** Where state is declared: the top of a function, or of a loop's body. */
private class Holder {
    val state = mutableListOf<String>()
}

/** A radio button's place: the name of its group's state, and its index in the group. */
private class RadioChoice(val group: String, val index: Int)

/** A number read from an attribute: its value when it is written out, and its Kotlin code. */
private class Num(val constant: Float?, val expr: KExpr)

/** A truth read from an attribute: its value when it is written out, and its Kotlin code. */
private class Truth(val constant: Boolean?, val code: String)

/** An attribute value: written out, or computed. */
private sealed interface Value {
    class Literal(val text: String) : Value
    class Code(val expr: KExpr) : Value
}

/**
 * What a file translated among others knows: its package, the composable its root becomes, whether
 * it has `main()`, the declarations of the files it includes, and what each `<Include>` names.
 */
internal class FileContext(
    val packageName: String,
    /** The composable's name, before any clash with this file's own declarations is resolved. */
    val composableName: String,
    val main: Boolean,
    /** By lowercased tag. */
    val included: Map<String, WidgetFunction>,
    val include: (source: String) -> IncludeTarget,
)

/** What an `<Include Source>` names. */
internal sealed interface IncludeTarget {
    /** A file translated before this one: the call to its composable, or null for declarations only. */
    class File(val composable: WidgetFunction?, val rootTag: String) : IncludeTarget
    /** No such file, or one that couldn't be read: the reason. */
    class Missing(val reason: String) : IncludeTarget
    /** An include cycle, reported as an error by the caller. */
    data object Cycle : IncludeTarget
}

/** One run of the translator: the functions, state, imports and warnings it collects. */
internal class Translator(private val context: FileContext? = null) {
    /** The `<Widget>` declarations of this file, once [run]. */
    val declared: List<WidgetFunction> get() = functions.values.filter { it.packageName == null }

    /** The composable the root became, once [run]; null for declarations only or a `<Window>`. */
    var composable: WidgetFunction? = null
        private set

    private val used = mutableSetOf<String>()
    private val imported = mutableSetOf<String>()
    private val warnings = mutableListOf<TranslationWarning>()
    private val functions = LinkedHashMap<String, WidgetFunction>()
    private var out = CodeWriter()
    private var holder = Holder()
    private var names = mutableSetOf<String>()
    private var scope: Scope? = null

    fun run(root: XmlElement): Translation {
        context?.let { functions.putAll(it.included) }
        declare(root)
        val sections = mutableListOf<String>()
        for (function in declared) sections += function(function)
        var main: String? = null
        if (!root.tag.equals("Widgets", ignoreCase = true) && !root.tag.equals("Widget", ignoreCase = true)) {
            use("Composable")
            begin(Holder(), mutableSetOf(), null)
            val name = rootName()
            if (Tag.of(root.tag) == Tag.Window) {
                main = window(root, name).takeIf { context?.main != false }
                sections += "@Composable\nfun $name() {\n" + body() + "}\n"
            } else if (context == null) {
                element(root, Parent.None)
                sections += "@Composable\nfun $name() {\n" + body() + "}\n"
            } else {
                // Placed by whoever includes it, as a <Widget>'s root is by its call.
                use("Modifier")
                val rootLayout = LinkedHashMap<String, Pair<String, String>>()
                for ((attribute, value) in root.attributes) {
                    if (attribute.lowercase() in layoutKeys && '{' !in value && '}' !in value) rootLayout[attribute.lowercase()] = attribute to value
                }
                composable = WidgetFunction("", name, root, emptyList(), emptyMap(), rootLayout, context.packageName)
                element(root, Parent.Passed)
                sections += "@Composable\nfun $name(modifier: Modifier = Modifier) {\n" + body() + "}\n"
            }
        }
        main?.let { sections += it }
        val code = buildString {
            val lines = used.map { "${imports.getValue(it)}.$it" } + imported
            for (import in lines.distinct().sorted()) append("import $import\n")
            if (sections.isNotEmpty()) append("\n" + sections.joinToString("\n"))
        }
        return Translation(code, warnings.toList())
    }

    /** `TranslatedUi` alone, else the file's name, kept clear of its declarations and the vocabulary. */
    private fun rootName(): String {
        var name = context?.composableName ?: return "TranslatedUi"
        while (name in imports || functions.values.any { it.name == name }) name += "Ui"
        return name
    }

    private fun begin(holder: Holder, names: MutableSet<String>, scope: Scope?) {
        out = CodeWriter()
        this.holder = holder
        this.names = names
        this.scope = scope
    }

    /** The state, then the code, one level in. */
    private fun body(): String = buildString {
        for (declaration in holder.state) declaration.lines().forEach { append("    $it\n") }
        for (line in out.lines) append(if (line.isBlank()) "\n" else "    $line\n")
    }

    // ---- <Widget> declarations ----

    /** Finds the `<Widget>` declarations, in document order: each can use the ones before it. */
    private fun declare(element: XmlElement) {
        if (element.isComment) return
        if (element.tag.equals("Widget", ignoreCase = true)) return register(element)
        element.children.forEach(::declare)
    }

    private fun register(declaration: XmlElement) {
        val attributes = declaration.attributes.entries
        val xmlName = attributes.firstOrNull { it.key.equals("Name", ignoreCase = true) }?.value.orEmpty()
        if (!Regex("[A-Za-z_][A-Za-z0-9_.-]*").matches(xmlName)) {
            return warn(declaration, if (xmlName.isEmpty()) "<Widget> needs a Name: the tag it declares" else "<Widget Name=\"$xmlName\">: this can't be the name of a tag")
        }
        if (xmlName.lowercase() in reservedTags || Tag.of(xmlName) != null) return warn(declaration, "<Widget Name=\"$xmlName\">: this tag already exists")
        val body = declaration.children.filter { !it.isComment }
        val root = body.firstOrNull() ?: return warn(declaration, "<Widget Name=\"$xmlName\"> is empty: it needs the element it stands for")
        if (body.size > 1) warn(body[1], "a <Widget> stands for exactly one element; only <${root.tag}> is translated")

        var name = pascalCase(xmlName)
        if (name in imports || functions.values.any { it.name == name } || name == "TranslatedUi") name += "Widget"
        val taken = mutableSetOf("modifier", "content")
        val params = attributes.filter { !it.key.equals("Name", ignoreCase = true) }.map { (attribute, default) ->
            val type = when {
                default.equals("true", ignoreCase = true) || default.equals("false", ignoreCase = true) -> KType.Bool
                '.' in default && default.toFloatOrNull() != null -> KType.Float
                default.toIntOrNull() != null -> KType.Int
                else -> KType.Str
            }
            val code = when (type) {
                KType.Bool -> default.lowercase()
                KType.Float -> float(default.toFloat())
                KType.Int -> default.toInt().toString()
                KType.Str -> kotlinString(default)
            }
            Param(attribute, unique(identifier(attribute), taken), type, code)
        }
        val slots = LinkedHashMap<String, Slot>()
        findSlots(root, Parent.None, slots, taken)
        // The content slot goes last, so a call can give it as a trailing lambda.
        slots.remove("")?.let { slots[""] = it }
        val rootLayout = LinkedHashMap<String, Pair<String, String>>()
        functions[root.tag.lowercase()]?.let { rootLayout.putAll(it.rootLayout) }
        for ((attribute, value) in root.attributes) {
            if (attribute.lowercase() in layoutKeys && '{' !in value && '}' !in value) rootLayout[attribute.lowercase()] = attribute to value
        }
        functions[xmlName.lowercase()] = WidgetFunction(xmlName, name, root, params, slots, rootLayout)
    }

    /** The `<Children>` of a declaration, with the parent that places what they stand for. */
    private fun findSlots(element: XmlElement, parent: Parent, slots: MutableMap<String, Slot>, taken: MutableSet<String>) {
        if (element.isComment) return
        val tag = element.tag.lowercase()
        when {
            tag == "children" -> {
                val xmlName = element.attributes.entries.firstOrNull { it.key.equals("Name", ignoreCase = true) }?.value.orEmpty()
                slots.getOrPut(xmlName.lowercase()) {
                    Slot(if (xmlName.isEmpty()) "content" else unique(identifier(xmlName), taken), parent)
                }
            }
            tag == "if" || tag == "repeat" || tag == "foreach" || tag == "widgets" ->
                element.children.forEach { findSlots(it, parent, slots, taken) }
            tag == "widget" -> Unit
            Tag.of(tag) != null -> element.children.forEach { findSlots(it, childParent(element), slots, taken) }
            else -> functions[tag]?.let { function ->
                for (child in element.children) {
                    val into = child.attributes.entries.firstOrNull { it.key.equals("Into", ignoreCase = true) }?.value.orEmpty()
                    findSlots(child, function.slots[into.lowercase()]?.parent ?: Parent.None, slots, taken)
                }
            }
        }
    }

    /** What a container tag places its children as, read from its written attributes. */
    private fun childParent(element: XmlElement): Parent {
        val orientation = element.attributes.entries.firstOrNull { it.key.equals("Orientation", ignoreCase = true) }?.value?.lowercase()
        return when (Tag.of(element.tag)) {
            Tag.VBox -> Parent.Column
            Tag.HBox -> Parent.Row
            Tag.Overlay -> Parent.Box
            Tag.ScrollBox -> if (orientation == "horizontal") Parent.HorizontalScroll else Parent.VerticalScroll
            Tag.Splitter -> Parent.Splitter
            else -> Parent.None
        }
    }

    /** `@Composable fun Name(modifier, params..., slots...)` and its body. */
    private fun function(function: WidgetFunction): String {
        use("Composable", "Modifier")
        val vars = function.params.associate { it.xmlName.lowercase() to Variable(it.name, it.type) }
        val taken = (function.params.map { it.name } + function.slots.values.map { it.name } + "modifier").toMutableSet()
        begin(Holder(), taken, Scope(null, vars, function))
        element(function.root, Parent.Passed)
        val parameters = listOf("modifier: Modifier = Modifier") +
            function.params.map { "${it.name}: ${kotlinType(it.type)} = ${it.default}" } +
            function.slots.values.map { slot ->
                slot.parent.scope?.let { use(it) }
                "${slot.name}: @Composable ${slot.parent.scope?.let { "$it." } ?: ""}() -> Unit = {}"
            }
        val oneLine = "fun ${function.name}(${parameters.joinToString(", ")}) {"
        val header = if (oneLine.length <= 100) oneLine else "fun ${function.name}(\n" + parameters.joinToString("") { "    $it,\n" } + ") {"
        return "@Composable\n$header\n" + body() + "}\n"
    }

    private fun kotlinType(type: KType) = when (type) {
        KType.Bool -> "Boolean"
        KType.Int -> "Int"
        KType.Float -> "Float"
        KType.Str -> "String"
    }

    // ---- the window ----

    /** Emits the window's content, and returns `main()`. */
    private fun window(window: XmlElement, name: String): String {
        val attrs = Attrs(window)
        val args = listOfNotNull(
            windowState(attrs.num("Width")?.constant, attrs.num("Height")?.constant)?.let { "state = $it" },
            attrs.raw("Title")?.let { "title = ${kotlinString(it)}" },
        )
        attrs.reportUnused("singleWindowApplication")
        var content = false
        for (child in window.children) {
            when {
                child.isComment -> comment(child)
                child.tag.equals("Widget", ignoreCase = true) -> Unit
                child.tag.equals("Shortcut", ignoreCase = true) || child.tag.equals("Island", ignoreCase = true) ->
                    todo(child, "<${child.tag}> has no composable yet")
                // An included file of declarations, or of an <Island>, isn't the window's content.
                child.tag.equals("Include", ignoreCase = true) && !includesContent(child) -> include(child, Attrs(child), Parent.Window)
                content -> todo(child, "a window has one content widget; <${child.tag}> is a second one")
                else -> {
                    content = true
                    element(child, Parent.Window)
                }
            }
        }
        use("singleWindowApplication")
        val call = if (args.isEmpty()) "singleWindowApplication" else "singleWindowApplication(${args.joinToString(", ")})"
        return "fun main() = $call {\n    $name()\n}\n"
    }

    /** The window's size as a `WindowState`, or null without one; a side left out keeps the default. */
    private fun windowState(width: Float?, height: Float?): String? {
        if (width == null && height == null) return null
        use("WindowState", "DpSize")
        fun side(value: Float?) = if (value == null) "Dp.Unspecified".also { use("Dp") } else "${value.toInt()}.dp".also { use("dp") }
        return "WindowState(size = DpSize(${side(width)}, ${side(height)}))"
    }

    // ---- elements ----

    /** Emits [element] as the child of [parent]; [radio] is its place when it is a radio button. */
    private fun element(element: XmlElement, parent: Parent, radio: RadioChoice? = null) {
        if (element.isComment) return comment(element)
        val attrs = Attrs(element)
        val mark = out.lines.size
        val depth = out.depth
        // If="..." on any element but <If>, which has Test.
        val condition = if (element.tag.equals("If", ignoreCase = true)) null else attrs.condition("If")
        when {
            condition == null -> placed(element, attrs, parent, radio)
            condition.constant == false -> out.line("// raven-xml: <${element.tag}> left out by If=\"${attrs.peek("If")}\"")
            condition.constant == true -> placed(element, attrs, parent, radio)
            else -> out.block("if (${condition.code})") { placed(element, attrs, parent, radio) }
        }
        // An expression that failed to parse leaves a TODO in the element's place.
        out.insert(mark, depth, attrs.todos)
    }

    private fun placed(element: XmlElement, attrs: Attrs, parent: Parent, radio: RadioChoice?) {
        val tag = element.tag.lowercase()
        when {
            tag == "widget" -> Unit
            tag == "widgets" -> children(element.children, parent)
            tag == "children" -> slot(element, attrs)
            tag == "if" -> ifTest(element, attrs, parent)
            tag == "repeat" -> repeat(element, attrs, parent)
            tag == "foreach" -> forEach(element, attrs, parent)
            tag == "include" -> include(element, attrs, parent)
            tag == "window" -> todo(element, "<Window> is only a root")
            Tag.of(tag) != null || functions[tag] != null -> {
                val function = functions[tag]
                if (parent == Parent.Window && !windowContentFills(attrs, function)) {
                    // The window places its content by alignment, which needs a BoxScope.
                    use("Box", "Modifier", "fillMaxSize")
                    out.block("Box(Modifier.fillMaxSize())") { emit(element, attrs, Parent.Box, radio, function) }
                } else {
                    emit(element, attrs, parent, radio, function)
                }
            }
            else -> todo(element, "<${element.tag}> has no composable yet")
        }
    }

    private fun emit(element: XmlElement, attrs: Attrs, parent: Parent, radio: RadioChoice?, function: WidgetFunction?) {
        if (function != null) call(element, attrs, function, parent) else widget(element, Tag.of(element.tag)!!, attrs, parent, radio)
    }

    /** Emits [children] into [parent], giving the radio buttons among them one shared state. */
    private fun children(children: List<XmlElement>, parent: Parent) {
        val radios = children.withIndex().filter { (_, child) -> isRadio(child) }.map { it.index }
        val group = if (radios.isEmpty()) null else radioGroup(radios.map { children[it] })
        children.forEachIndexed { index, child ->
            val place = radios.indexOf(index)
            element(child, parent, if (group != null && place >= 0) RadioChoice(group, place) else null)
        }
    }

    private fun widget(element: XmlElement, tag: Tag, attrs: Attrs, parent: Parent, radio: RadioChoice?) {
        val modifier = modifier(attrs, parent)
        when (tag) {
            Tag.VBox -> container(element, attrs, "Column", modifier, spacing(attrs, "verticalArrangement"), Parent.Column)
            Tag.HBox -> container(element, attrs, "Row", modifier, spacing(attrs, "horizontalArrangement"), Parent.Row)
            Tag.Overlay -> container(element, attrs, "Box", modifier, null, Parent.Box)
            Tag.ScrollBox -> {
                val horizontal = orientation(attrs, vertical = true) == "horizontal"
                if (attrs.truth("ScrollBoth")?.constant == true) warn(element, "ScrollBoth: scrolling both ways has no equivalent; it scrolls one way")
                if (horizontal) {
                    container(element, attrs, "HorizontalScroll", modifier, spacing(attrs, "horizontalArrangement"), Parent.HorizontalScroll)
                } else {
                    container(element, attrs, "VerticalScroll", modifier, spacing(attrs, "verticalArrangement"), Parent.VerticalScroll)
                }
            }
            Tag.Splitter -> {
                val name = if (orientation(attrs, vertical = false) == "vertical") "VerticalSplitter" else "HorizontalSplitter"
                container(element, attrs, name, modifier, null, Parent.Splitter)
            }
            Tag.Label -> {
                val args = mutableListOf(attrs.text())
                modifier?.let { args += "modifier = $it" }
                attrs.num("TextSize", "FontSize")?.let { args += "fontSize = ${sp(it)}" }
                leaf(element, attrs, "Text", args)
            }
            Tag.Button -> button(element, attrs, modifier)
            Tag.Checkbox -> checkbox(element, attrs, modifier, radio)
            Tag.TextInput -> {
                val name = state(attrs, "textField", attrs.text())
                val args = mutableListOf("value = $name", "onValueChange = { $name = it }")
                modifier?.let { args += "modifier = $it" }
                enabled(attrs)?.let { args += it }
                attrs.truth("ReadOnly")?.let { flag("readOnly", it, unless = false)?.let { args += it } }
                attrs.str("Placeholder")?.let { args += "placeholder = $it" }
                attrs.truth("Password")?.let { password ->
                    when (password.constant) {
                        false -> {}
                        true -> args += "visualTransformation = PasswordVisualTransformation()".also { use("PasswordVisualTransformation") }
                        null -> args += "visualTransformation = if (${password.code}) PasswordVisualTransformation() else VisualTransformation.None"
                            .also { use("PasswordVisualTransformation", "VisualTransformation") }
                    }
                }
                // A text input fires its action on Enter only, whichever of the action names it has.
                action(attrs)?.let { args += "keyboardActions = KeyboardActions(onDone = ${stub(it)})".also { use("KeyboardActions") } }
                attrs.num("MaxLength")?.let { max ->
                    val limit = max.constant
                    when {
                        // 0 is Raven's "no limit", which is compose-raven's null too.
                        limit == null -> args += "maxLength = ${max.expr.to(KType.Int).parenthesized}.takeIf { it > 0 }"
                        limit < 0f -> warn(element, "MaxLength=\"${attrs.peek("MaxLength")}\": negative, so there is no limit")
                        limit >= 1f -> args += "maxLength = ${limit.toInt()}"
                    }
                }
                attrs.truth("SpellCheck")?.let { flag("spellCheck", it, unless = false)?.let { args += it } }
                attrs.str("SpellLanguage")?.let { args += "spellLanguage = $it" }
                leaf(element, attrs, "TextField", args)
            }
            Tag.TextEditor -> {
                val name = state(attrs, "codeEditor", attrs.text())
                val args = mutableListOf("value = $name", "onValueChange = { $name = it }")
                modifier?.let { args += "modifier = $it" }
                val language = attrs.value("Language")
                if (language !is Value.Literal || !language.text.equals("None", ignoreCase = true)) {
                    attrs.str(language)?.let { args += "language = $it" }
                }
                attrs.truth("ReadOnly")?.let { flag("readOnly", it, unless = false)?.let { args += it } }
                attrs.truth("LineNumbers")?.let { flag("lineNumbers", it, unless = true)?.let { args += it } }
                attrs.truth("FindBar")?.let { flag("findBar", it, unless = true)?.let { args += it } }
                attrs.truth("Folding")?.let { flag("folding", it, unless = true)?.let { args += it } }
                attrs.truth("SpellCheck")?.let { flag("spellCheck", it, unless = false)?.let { args += it } }
                attrs.str("SpellLanguage")?.let { args += "spellLanguage = $it" }
                leaf(element, attrs, "CodeEditor", args)
            }
            Tag.Slider -> slider(element, attrs, modifier)
            Tag.ProgressBar -> {
                val args = mutableListOf("progress = ${attrs.num("Value")?.let(::kotlinFloat) ?: "0f"}")
                modifier?.let { args += "modifier = $it" }
                leaf(element, attrs, "LinearProgressIndicator", args)
            }
            Tag.Separator -> {
                val name = if (orientation(attrs, vertical = false) == "vertical") "VerticalDivider" else "HorizontalDivider"
                leaf(element, attrs, name, listOfNotNull(modifier))
            }
            Tag.Spacer -> leaf(element, attrs, "Spacer", listOf(modifier ?: "Modifier".also { use("Modifier") }))
            Tag.Table -> table(element, attrs, modifier)
            Tag.TileView -> tileView(element, attrs, modifier)
            Tag.TreeView -> treeView(element, attrs, modifier)
            Tag.Carousel -> carousel(element, attrs, modifier)
            Tag.Toast -> toast(element, attrs, modifier)
            Tag.Plot -> plot(element, attrs, modifier)
            Tag.NodeGraph -> nodeGraph(element, attrs, modifier)
            Tag.Timeline -> timeline(element, attrs, modifier)
            Tag.BlockEditor -> blockEditor(element, attrs, modifier)
            Tag.Chart -> chart(element, attrs, modifier)
            Tag.PdfView -> pdfView(element, attrs, modifier)
            Tag.DiffView -> diffView(element, attrs, modifier)
            Tag.WebView -> webView(element, attrs, modifier)
            Tag.RasterMap -> mapView(element, attrs, modifier)
            Tag.VectorMap -> vectorMap(element, attrs, modifier)
            Tag.Window -> error("handled by the caller")
        }
    }

    private fun container(element: XmlElement, attrs: Attrs, name: String, modifier: String?, arrangement: String?, inside: Parent) {
        val args = listOfNotNull(modifier, arrangement)
        val comment = attrs.reportUnused(name)
        use(name)
        out.block(if (args.isEmpty()) name else call(name, args), comment) { children(element.children, inside) }
    }

    private fun leaf(element: XmlElement, attrs: Attrs, name: String, args: List<String>, trailing: String? = null) {
        val comment = attrs.reportUnused(name)
        if (element.children.any { !it.isComment }) warn(element, "the children of <${element.tag}> have no equivalent and are left out")
        use(name)
        out.line(call(name, args) + (trailing?.let { " $it" } ?: ""), comment)
    }

    private fun button(element: XmlElement, attrs: Attrs, modifier: String?) {
        val style = attrs.choice("Style", "default", "primary", "flat")
        val name = when (style) {
            "primary" -> "Button"
            "flat" -> "TextButton"
            else -> "OutlinedButton"
        }
        val args = mutableListOf("onClick = ${stub(action(attrs))}")
        modifier?.let { args += "modifier = $it" }
        enabled(attrs)?.let { args += it }
        use("Text")
        leaf(element, attrs, name, args, trailing = "{ Text(${attrs.text()}) }")
    }

    private fun checkbox(element: XmlElement, attrs: Attrs, modifier: String?, choice: RadioChoice?) {
        val text = attrs.text()
        val style = attrs.choice("Style", "check", "switch", "radio")
        val action = action(attrs)
        val args = mutableListOf<String>()
        val name: String
        // (a radio with no panel around it, the root, is a group of its own)
        val radio = choice ?: if (style == "radio") RadioChoice(radioGroup(listOf(element)), 0) else null
        if (radio != null) {
            name = "RadioButton"
            args += "selected = ${radio.group} == ${radio.index}"
            args += "onClick = { ${radio.group} = ${radio.index}${action?.let { " /* $it */" } ?: ""} }"
            // The group's state holds which one is checked, from the written Checked values.
            attrs.value("Checked")?.let { if (it is Value.Code) attrs.note("Checked", "a radio button's Checked from an expression isn't translated") }
        } else {
            name = if (style == "switch") "Switch" else "Checkbox"
            val checked = attrs.truth("Checked")
            val variable = state(attrs, if (name == "Switch") "switch" else "checkbox", checked?.code ?: "false")
            args += "checked = $variable"
            args += "onCheckedChange = { $variable = it${action?.let { " /* $it */" } ?: ""} }"
        }
        enabled(attrs)?.let { args += it }
        if (text == "\"\"") {
            modifier?.let { args += "modifier = $it" }
            return leaf(element, attrs, name, args)
        }
        // Raven draws the text beside the box; Compose's toggles have none, so a Row holds both.
        val comment = attrs.reportUnused(name)
        use("Row", "Alignment", name, "Text")
        val rowArgs = listOfNotNull(modifier, "verticalAlignment = Alignment.CenterVertically")
        out.block(call("Row", rowArgs), comment) {
            out.line(call(name, args))
            out.line("Text($text)")
        }
    }

    private fun slider(element: XmlElement, attrs: Attrs, modifier: String?) {
        val min = attrs.num("Min")
        val max = attrs.num("Max")
        val value = attrs.num("Value")
        val low = min?.constant ?: 0f
        val high = max?.constant ?: 1f
        val initial = when {
            value == null -> min?.let(::kotlinFloat) ?: "0f"
            value.constant != null && (min == null || min.constant != null) && (max == null || max.constant != null) ->
                float(value.constant.coerceIn(minOf(low, high), maxOf(low, high)))
            else -> kotlinFloat(value)
        }
        val name = state(attrs, "slider", initial)
        val args = mutableListOf("value = $name", "onValueChange = { $name = it${action(attrs)?.let { " /* $it */" } ?: ""} }")
        modifier?.let { args += "modifier = $it" }
        enabled(attrs)?.let { args += it }
        if (min?.constant != 0f && min != null || max?.constant != 1f && max != null) {
            args += "valueRange = ${min?.let(::kotlinFloat) ?: "0f"}..${max?.let(::kotlinFloat) ?: "1f"}"
        }
        attrs.num("Step")?.let { step ->
            val constant = step.constant
            if (constant != null && constant <= 0f) return@let
            // Compose counts the values between the ends; Raven gives the distance between two.
            val positions = if (constant != null && (min == null || min.constant != null) && (max == null || max.constant != null)) (high - low) / constant else null
            val count = positions?.let { kotlin.math.round(it) }
            if (positions != null && count != null && count >= 2f && kotlin.math.abs(positions - count) < 1e-4f) {
                args += "steps = ${count.toInt() - 1}"
            } else {
                warn(element, "Step=\"${attrs.peek("Step")}\" doesn't divide the range into steps Slider can count; it slides freely")
            }
        }
        if (orientation(attrs, vertical = false) == "vertical") warn(element, "Slider is horizontal only")
        leaf(element, attrs, "Slider", args)
    }

    /**
     * `<Table>` with `<Column>`s (or `Columns="A|B"`) and stored `<Row>a|b</Row>`s: the rows become
     * a `listOf` of each row's texts, and the selection and the sort hoisted state. Raven sorts
     * stored rows itself; Table leaves it to the app, so the translation sorts them as Raven does,
     * numbers first by value, then texts without regard to case.
     */
    private fun table(element: XmlElement, attrs: Attrs, modifier: String?) {
        val columnElements = element.children.filter { it.tag.equals("Column", ignoreCase = true) }
        val rowElements = element.children.filter { it.tag.equals("Row", ignoreCase = true) }
        for (child in element.children) {
            if (!child.isComment && child !in columnElements && child !in rowElements) warn(child, "<${child.tag}> in a <Table> has no equivalent and is left out")
        }
        val columns = mutableListOf<Pair<String, String?>>()
        var editing = false
        val written = attrs.raw("Columns")
        if (columnElements.isEmpty()) {
            written?.split('|')?.forEach { header -> columns += "column(${kotlinString(header)})" to null }
        } else {
            if (written != null) warn(element, "Columns=\"$written\": the <Column> children are used")
            for (column in columnElements) {
                val columnAttrs = Attrs(column)
                val args = mutableListOf(columnAttrs.str("Header") ?: "\"\"")
                columnAttrs.num("Width")?.let { args += "width = ${dp(it)}" }
                columnAttrs.num("Fill")?.let { if (it.constant != 0f) args += "fill = ${kotlinFloat(it)}" }
                when (columnAttrs.choice("Align", "left", "start", "center", "right", "end")) {
                    "center" -> args += "align = Alignment.CenterHorizontally".also { use("Alignment") }
                    "right", "end" -> args += "align = Alignment.End".also { use("Alignment") }
                }
                columnAttrs.truth("Sortable")?.let { flag("sortable", it, unless = true)?.let { args += it } }
                val kind = columnAttrs.choice("Kind", "text", "check", "progress")
                // Raven makes a check column editable unless it says otherwise; Table's columns aren't, by default.
                val editable = columnAttrs.truth("Editable")
                val editableArg = if (editable != null) flag("editable", editable, unless = false) else if (kind == "check") "editable = true" else null
                editableArg?.let { args += it; editing = true }
                when (kind) {
                    "check" -> args += "kind = TableColumnKind.Check".also { use("TableColumnKind") }
                    "progress" -> args += "kind = TableColumnKind.Progress".also { use("TableColumnKind") }
                }
                columns += "column(${args.joinToString(", ")})" to columnAttrs.reportUnused("column")
            }
        }
        if (columns.isEmpty()) warn(element, "a <Table> with no columns shows nothing")

        val rows = rowElements.map { row -> row.text.trim().split('|').let { cells -> List(columns.size) { cells.getOrElse(it) { "" } } } }
        val mode = attrs.choice("SelectionMode", "single", "multiple", "none")
        if (mode == "none") attrs.note("SelectionMode", "Table's rows are always selectable")
        val multiple = mode == "multiple" || attrs.truth("MultiSelect")?.constant == true
        val selected = attrs.num("Selected")
        val selectedCode = selected?.let { it.constant?.toInt()?.toString() ?: it.expr.to(KType.Int).code }
        val name = state(
            attrs, "table",
            if (multiple) selectedCode?.let { "setOf($it)" } ?: "emptySet<Int>()" else selectedCode ?: "-1",
        )
        val rowsName = unique("${name}Rows", names)
        val listed = rows.joinToString("") { row -> "    listOf(${row.joinToString(", ") { kotlinString(it) }}),\n" }
        holder.state += when {
            // Edited cells are kept in the rows, which are then state.
            editing -> "val $rowsName = remember {\n    mutableStateListOf<List<String>>(\n" +
                listed.lines().filter { it.isNotEmpty() }.joinToString("") { "    $it\n" } + "    )\n}"
            rows.isEmpty() -> "val $rowsName = emptyList<List<String>>()"
            else -> "val $rowsName = listOf(\n$listed)"
        }
        if (editing) use("mutableStateListOf", "remember")
        val sortColumn = attrs.num("SortColumn")?.constant?.toInt()?.takeIf { it >= 0 }
        val descending = attrs.truth("SortDescending")?.constant == true
        val sortName = unique("${name}Sort", names)
        holder.state += "var $sortName by remember { mutableStateOf<TableSort?>(${sortColumn?.let { "TableSort($it${if (descending) ", descending = true" else ""})" } ?: "null"}) }"
        use("TableSort", "getValue", "setValue", "mutableStateOf", "remember")


        val shown = unique("${name}Shown", names)
        out.line(
            "val $shown = $sortName?.let { sort ->\n" +
                "    val sorted = $rowsName.sortedWith(\n" +
                "        compareBy<List<String>>(\n" +
                "            { it[sort.column].toDoubleOrNull() == null },\n" +
                "            { it[sort.column].toDoubleOrNull() },\n" +
                "            { it[sort.column].lowercase() },\n" +
                "        ),\n" +
                "    )\n" +
                "    if (sort.descending) sorted.reversed() else sorted\n" +
                "} ?: $rowsName",
        )
        val args = mutableListOf(shown, name, "{ $name = it }")
        modifier?.let { args += "modifier = $it" }
        args += "sort = $sortName"
        args += "onSortChange = { $sortName = it${action(attrs)?.let { " /* $it */" } ?: ""} }"
        attrs.truth("ShowHeader")?.let { flag("headerVisible", it, unless = true)?.let { args += it } }
        attrs.truth("GridLines")?.let { flag("gridLines", it, unless = false)?.let { args += it } }
        attrs.truth("Striped")?.let { flag("striped", it, unless = false)?.let { args += it } }
        if (editing) {
            args += "onCellEdit = { row, column, text -> val edited = $shown[row]; " +
                "$rowsName[$rowsName.indexOfFirst { it === edited }] = edited.toMutableList().also { it[column] = text }; true }"
        }
        attrs.num("FrozenColumns")?.let { frozen ->
            val code = frozen.constant?.toInt()?.toString() ?: frozen.expr.to(KType.Int).code
            if (code != "0") args += "frozenColumns = $code"
        }
        val comment = attrs.reportUnused("Table")
        use("Table")
        out.block(call("Table", args), comment) {
            columns.forEachIndexed { i, (column, note) -> out.line("$column { it[$i] }", note) }
        }
    }

    /**
     * `<TileView>`: its attributes become the parameters, and its selection hoisted state. Raven's
     * XML gives no tiles, the app does, so the items are an empty list to fill.
     */
    private fun tileView(element: XmlElement, attrs: Attrs, modifier: String?) {
        val name = state(attrs, "tiles", "emptySet<Any>()")
        val args = mutableListOf("items = emptyList<String>()", "key = { it }", "selection = $name", "onSelectionChange = { $name = it }")
        modifier?.let { args += "modifier = $it" }
        val width = attrs.num("TileWidth")
        val height = attrs.num("TileHeight")
        if (width != null || height != null) {
            val default = Num(112f, KExpr("112", KType.Int, atomic = true))
            args += "tileSize = DpSize(${dp(width ?: default)}, ${dp(height ?: default)})".also { use("DpSize") }
        }
        attrs.num("IconSize")?.let { args += "iconSize = ${dp(it)}" }
        attrs.num("Spacing")?.let { args += "spacing = ${dp(it)}" }
        when (attrs.choice("Layout", "tiles", "rows")) {
            "rows" -> args += "layout = TileLayout.Rows".also { use("TileLayout") }
        }
        attrs.str("EmptyText")?.let { args += "emptyText = $it" }
        action(attrs)?.let { args += "onActivate = ${stub(it)}" }
        out.line("// TODO(raven-xml): <TileView>'s items are the app's to give")
        use("TileContent")
        leaf(element, attrs, "TileView", args, trailing = "{ TileContent(it) }")
    }

    /**
     * `<TreeView>` and its nested `<Item Text>`s: each item is known by its place ("0", "0.1"), with
     * maps of the texts and of the children, and the items written `Expanded="true"` are the
     * initial `expanded` set. The selection and the expansion are hoisted state.
     */
    private fun treeView(element: XmlElement, attrs: Attrs, modifier: String?) {
        val texts = mutableListOf<Pair<String, String>>()
        val children = mutableListOf<Pair<String, List<String>>>()
        val open = mutableListOf<String>()
        fun items(parent: XmlElement, path: String): List<String> {
            val keys = mutableListOf<String>()
            for (child in parent.children) {
                if (child.isComment) continue
                if (!child.tag.equals("Item", ignoreCase = true)) {
                    warn(child, "<${child.tag}> in a <TreeView> has no equivalent and is left out")
                    continue
                }
                val key = if (path.isEmpty()) "${keys.size}" else "$path.${keys.size}"
                keys += key
                val itemAttrs = Attrs(child)
                texts += key to (itemAttrs.str("Text") ?: itemAttrs.str(itemAttrs.parse("Text", child.text.trim())) ?: "\"\"")
                if (itemAttrs.truth("Expanded")?.constant == true) open += key
                itemAttrs.raw("Icon")?.let { itemAttrs.note("Icon", "an icon is a painter given through itemIcon") }
                itemAttrs.reportUnused("an item")
                val below = items(child, key)
                if (below.isNotEmpty()) children += key to below
            }
            return keys
        }
        val roots = items(element, "")
        val name = state(attrs, "tree", "emptySet<Any>()")
        val expandedName = unique("${name}Expanded", names)
        holder.state += "var $expandedName by remember { mutableStateOf(${if (open.isEmpty()) "emptySet<Any>()" else "setOf<Any>(${open.joinToString(", ") { kotlinString(it) }})"}) }"
        val textsName = unique("${name}Texts", names)
        holder.state += if (texts.isEmpty()) {
            "val $textsName = emptyMap<String, String>()"
        } else {
            "val $textsName = mapOf(\n" + texts.joinToString("") { (key, text) -> "    ${kotlinString(key)} to $text,\n" } + ")"
        }
        val childrenName = unique("${name}Children", names)
        holder.state += if (children.isEmpty()) {
            "val $childrenName = emptyMap<String, List<String>>()"
        } else {
            "val $childrenName = mapOf(\n" + children.joinToString("") { (key, below) ->
                "    ${kotlinString(key)} to listOf(${below.joinToString(", ") { kotlinString(it) }}),\n"
            } + ")"
        }
        val rootList = if (roots.isEmpty()) "emptyList<String>()" else "listOf(${roots.joinToString(", ") { kotlinString(it) }})"
        val args = mutableListOf(
            rootList, "{ $childrenName[it].orEmpty() }", "{ $textsName.getValue(it) }", "{ it }",
            name, "{ $name = it }", expandedName, "{ $expandedName = it }",
        )
        attrs.truth("MultiSelect")?.let { flag("multiSelect", it, unless = false)?.let { args += it } }
        action(attrs)?.let { args += "onActivate = ${stub(it)}" }
        modifier?.let { args += "modifier = $it" }
        out.line(call("TreeView", args), attrs.reportUnused("TreeView"))
        use("TreeView")
    }

    /**
     * `<Carousel>`: a `HorizontalPager` or `VerticalPager` by its `Orientation`, over a hoisted
     * `rememberPagerState` with `Page` as its initial page; each child element is a page, chosen by
     * a `when (page)`.
     */
    private fun carousel(element: XmlElement, attrs: Attrs, modifier: String?) {
        val pages = element.children.filter { !it.isComment }
        val vertical = orientation(attrs, vertical = false) == "vertical"
        val written = attrs.raw("Name", "Id")
        val name = unique((written?.let(::identifier) ?: "pager") + "State", names)
        val initial = attrs.num("Page")?.let { page ->
            page.constant?.let { it.toInt().coerceIn(0, (pages.size - 1).coerceAtLeast(0)).takeIf { it > 0 }?.toString() } ?: page.expr.to(KType.Int).code
        }
        holder.state += "val $name = rememberPagerState(${initial?.let { "initialPage = $it" } ?: ""}) { ${pages.size} }"
        use("rememberPagerState")
        val args = mutableListOf(name)
        modifier?.let { args += "modifier = $it" }
        attrs.truth("Loop")?.let { flag("loop", it, unless = false)?.let { args += it } }
        attrs.truth("Indicators")?.let { flag("indicators", it, unless = true)?.let { args += it } }
        attrs.truth("Arrows")?.let { flag("arrows", it, unless = true)?.let { args += it } }
        attrs.num("Autoplay")?.let { every ->
            if (every.constant == null || every.constant > 0f) args += "autoplay = ${every.constant?.let(::number) ?: every.expr.parenthesized}.seconds".also { use("seconds") }
        }
        action(attrs)?.let { attrs.note("OnChanged", "the page shown is $name.currentPage, which a LaunchedEffect can follow") }
        val composable = if (vertical) "VerticalPager" else "HorizontalPager"
        use(composable)
        val comment = attrs.reportUnused(composable)
        out.line(call(composable, args) + " { page ->", comment)
        out.depth++
        out.block("when (page)") {
            pages.forEachIndexed { index, page -> out.block("$index ->") { element(page, Parent.Box) } }
        }
        out.depth--
        out.line("}")
    }

    /**
     * `<Toast>`: a `SnackbarHost` at its place, over a remembered `SnackbarHostState`, and a comment
     * where the app shows its messages. A `Text` written in the XML, shown when the window opens,
     * becomes a `LaunchedEffect` showing it, with its `Kind`, `ActionText` and `Duration`.
     */
    private fun toast(element: XmlElement, attrs: Attrs, modifier: String?) {
        val written = attrs.raw("Name", "Id")
        val name = unique((written?.let(::identifier) ?: "snackbar") + "State", names)
        holder.state += "val $name = remember { SnackbarHostState() }"
        use("SnackbarHost", "SnackbarHostState", "remember")
        val args = mutableListOf(name)
        modifier?.let { args += "modifier = $it" }
        when (attrs.choice("Queue", "replace", "sequence", "stack")) {
            "stack" -> args += "maxVisible = ${attrs.num("MaxVisible")?.constant?.toInt()?.coerceAtLeast(1) ?: 3}"
            "replace", null -> {
                attrs.raw("MaxVisible")
                if (attrs.peek("Queue") != null) attrs.note("Queue", "messages wait their turn; cancelling the earlier showSnackbar replaces it")
            }
            else -> attrs.raw("MaxVisible")
        }
        val text = attrs.str("Text")
        val kind = attrs.choice("Kind", "info", "success", "warning", "error")
        val action = attrs.str("ActionText")?.takeIf { it != "\"\"" }
        val duration = attrs.num("Duration")?.constant?.let { seconds ->
            when (seconds) {
                4f -> null
                10f -> "SnackbarDuration.Long"
                0f -> "SnackbarDuration.Indefinite"
                else -> null.also { attrs.note("Duration", "a snackbar stays 4 s, 10 s or until its button") }
            }
        }
        out.line("// raven-xml: the app shows its messages with $name.showSnackbar(message, actionLabel, kind)")
        if (text != null) {
            val show = mutableListOf(text)
            action?.let { show += "actionLabel = $it" }
            kind?.takeIf { it != "info" }?.let { show += "kind = SnackbarKind.${it.replaceFirstChar(Char::uppercase)}".also { use("SnackbarKind") } }
            // (Raven shows it for its Duration, 4 s by default, button or not; showSnackbar's default with a button is Indefinite)
            (duration ?: if (action != null) "SnackbarDuration.Short" else null)?.let { show += "duration = $it".also { use("SnackbarDuration") } }
            use("LaunchedEffect")
            out.line("LaunchedEffect($name) { $name.showSnackbar(${show.joinToString(", ")}) }")
        } else if (kind != null || action != null) {
            attrs.note(if (action != null) "ActionText" else "Kind", "each showSnackbar call gives its own")
        }
        leaf(element, attrs, "SnackbarHost", args)
    }

    /**
     * `<Plot>` with `<Series>`, `<Line>`, `<Scatter>` and `<DragLine>` children: `Plot { }`, each axis's
     * attributes (`XLabel`, `YScale`, `Y2Format`...) a `PlotAxis`, each series' points remembered
     * arrays (given to Raven once), each drag line's value hoisted state.
     */
    private fun plot(element: XmlElement, attrs: Attrs, modifier: String?) {
        val written = attrs.raw("Name", "Id")
        val base = written?.let(::identifier) ?: "plot"
        val args = mutableListOf<String>()
        modifier?.let { args += "modifier = $it" }
        attrs.str("Title")?.let { args += "title = $it" }
        for ((prefix, parameter) in listOf("X" to "xAxis", "Y" to "yAxis", "X2" to "x2Axis", "Y2" to "y2Axis")) {
            plotAxis(attrs, prefix)?.let { args += "$parameter = $it" }
        }
        attrs.choice("Legend", *plotLegends.keys.toTypedArray())?.takeIf { it != "topright" }?.let { args += "legend = PlotLegend.${plotLegends.getValue(it)}".also { use("PlotLegend") } }
        attrs.truth("Crosshair")?.let { flag("crosshair", it, unless = false)?.let { args += it } }
        (attrs.truth("MouseText") ?: attrs.truth("ShowCoordinates"))?.let { flag("mouseText", it, unless = true)?.let { args += it } }
        attrs.truth("Tooltips")?.let { flag("tooltips", it, unless = true)?.let { args += it } }
        attrs.truth("Grid")?.takeIf { it.constant == false }?.let { attrs.note("Grid", "give xAxis and yAxis grid = false") }
        val lines = mutableListOf<String>()
        var seriesCount = 0
        var lineCount = 0
        for (child in element.children) {
            if (child.isComment) continue
            val tag = child.tag.lowercase()
            val childAttrs = Attrs(child)
            when (tag) {
                "series", "line", "scatter" -> {
                    val index = seriesCount++
                    val (xs, ys) = plotPoints(child, childAttrs) ?: continue
                    val yName = unique("${base}Y$index", names)
                    holder.state += "val $yName = remember { ${doubleArray(ys)} }"
                    val call = mutableListOf("$index", yName)
                    if (xs != null) {
                        val xName = unique("${base}X$index", names)
                        holder.state += "val $xName = remember { ${doubleArray(xs)} }"
                        call += "x = $xName"
                    }
                    use("remember")
                    childAttrs.str("Name")?.let { call += "name = $it" }
                    childAttrs.raw("Color")?.let { color -> kotlinColor(color)?.let { call += "color = $it" } ?: childAttrs.invalid("Color", color, "not a #RRGGBB colour") }
                    val scatter = tag == "scatter"
                    val line = childAttrs.choice("Line", *plotLines.keys.toTypedArray())?.let(plotLines::getValue) ?: if (scatter) "None" else null
                    line?.takeIf { it != "Solid" }?.let { call += "line = PlotLine.$it".also { use("PlotLine") } }
                    childAttrs.num("LineWidth")?.constant?.let { call += "lineWidth = ${float(it)}" }
                    val marker = childAttrs.choice("Marker", *plotMarkers.keys.toTypedArray())?.let(plotMarkers::getValue) ?: if (scatter) "Circle" else null
                    marker?.takeIf { it != "None" }?.let { call += "marker = PlotMarker.$it".also { use("PlotMarker") } }
                    childAttrs.num("MarkerSize")?.constant?.let { call += "markerSize = ${float(it)}" }
                    childAttrs.truth("MarkerFilled")?.let { flag("markerFilled", it, unless = true)?.let { call += it } }
                    childAttrs.truth("Step")?.let { flag("step", it, unless = false)?.let { call += it } }
                    childAttrs.raw("Fill")?.let { fill ->
                        val opacity = when (fill.trim().lowercase()) {
                            in trueWords -> 0.25f
                            in falseWords -> 0f
                            else -> fill.trim().toFloatOrNull()
                        }
                        if (opacity == null) childAttrs.invalid("Fill", fill, "not a number or a boolean") else if (opacity > 0f) call += "fillOpacity = ${float(opacity)}"
                    }
                    val y2 = (childAttrs.raw("Axis") ?: childAttrs.raw("YAxis"))?.equals("Y2", ignoreCase = true) == true
                    val x2 = childAttrs.raw("XAxis")?.equals("X2", ignoreCase = true) == true
                    if (x2 || y2) call += "axes = PlotAxes.${if (x2) "X2" else "X"}${if (y2) "Y2" else "Y"}".also { use("PlotAxes") }
                    childAttrs.raw("Visible")
                    childAttrs.raw("X", "Y", "Points")
                    lines += "series(${call.joinToString(", ")})" + (childAttrs.reportUnused("series")?.let { " // $it" } ?: "")
                }
                "dragline" -> {
                    val index = lineCount++
                    val axis = childAttrs.choice("Axis", "x", "y", "x2", "y2")?.uppercase() ?: "X"
                    val value = childAttrs.num("Value")?.let(::kotlinDouble) ?: "0.0"
                    val name = unique("${base}Line$index", names)
                    holder.state += "var $name by remember { mutableStateOf($value) }"
                    use("getValue", "setValue", "mutableStateOf", "remember", "PlotAxisId")
                    val call = mutableListOf("\"line$index\"", "PlotAxisId.$axis", name, "{ $name = it }")
                    (childAttrs.str("Label") ?: child.text.trim().takeIf { it.isNotEmpty() }?.let(::kotlinString))?.let { call += "label = $it" }
                    childAttrs.raw("Color")?.let { color -> kotlinColor(color)?.let { call += "color = $it" } ?: childAttrs.invalid("Color", color, "not a #RRGGBB colour") }
                    lines += "dragLine(${call.joinToString(", ")})" + (childAttrs.reportUnused("dragLine")?.let { " // $it" } ?: "")
                }
                else -> warn(child, "<${child.tag}> in a <Plot> has no equivalent and is left out")
            }
        }
        use("Plot")
        val comment = attrs.reportUnused("Plot")
        val header = call("Plot", args)
        if (lines.isEmpty()) {
            out.line("$header {}", comment)
            out.line("// raven-xml: the app gives the plot its series and drag lines")
        } else {
            out.block(header, comment) { lines.forEach { out.line(it) } }
        }
    }

    /**
     * `<NodeGraph>` with `<Type>`, `<Node>` (its `<Input>`s, `<Output>`s and widgets) and `<Link>`
     * children: hoisted lists of `GraphNode` and `GraphLink`, keyed by name, which the user's moves
     * and links change, a hoisted selection, the types' `pinTypes`, and the nodes' widgets composed
     * in `content` by node key.
     */
    private fun nodeGraph(element: XmlElement, attrs: Attrs, modifier: String?) {
        val written = attrs.raw("Name", "Id")
        val base = written?.let(::identifier) ?: "graph"
        data class XmlPin(val key: String, val label: String, val call: String)
        class XmlNode(val key: String, val call: String, val pins: List<XmlPin>, val widgets: List<XmlElement>)
        val types = mutableListOf<String>()
        val nodes = mutableListOf<XmlNode>()
        val linkElements = mutableListOf<XmlElement>()
        val selected = mutableListOf<String>()
        for (child in element.children) {
            if (child.isComment) continue
            val childAttrs = Attrs(child)
            when (child.tag.lowercase()) {
                "type" -> {
                    val name = childAttrs.raw("Name") ?: continue.also { warn(child, "a <Type> without a Name is left out") }
                    val args = mutableListOf<String>()
                    childAttrs.raw("Color")?.let { color -> kotlinColor(color)?.let { args += "color = $it".also { use("Color") } } ?: childAttrs.invalid("Color", color, "not a #RRGGBB colour") }
                    childAttrs.raw("Shape")?.let { shape ->
                        PinShape.entries.firstOrNull { it.equals(shape.trim(), ignoreCase = true) }?.takeIf { it != "Circle" }?.let { args += "shape = PinShape.$it".also { use("PinShape") } }
                            ?: if (!shape.trim().equals("Circle", ignoreCase = true)) childAttrs.invalid("Shape", shape, "not one of ${PinShape.entries.joinToString()}") else Unit
                    }
                    childAttrs.reportUnused("PinType")?.let { warn(child, it) }
                    types += "${kotlinString(name)} to PinType(${args.joinToString(", ")})"
                    use("PinType")
                }
                "node" -> {
                    val index = nodes.size
                    val title = childAttrs.raw("Title")
                    val key = childAttrs.raw("Name") ?: title ?: "node$index"
                    val x = childAttrs.raw("X")?.trim()?.toFloatOrNull() ?: 0f
                    val y = childAttrs.raw("Y")?.trim()?.toFloatOrNull() ?: 0f
                    val args = mutableListOf(kotlinString(key), kotlinString(title ?: key), "Offset(${float(x)}, ${float(y)})")
                    val pins = mutableListOf<XmlPin>()
                    val widgets = mutableListOf<XmlElement>()
                    val inputs = mutableListOf<String>()
                    val outputs = mutableListOf<String>()
                    for (pin in child.children) {
                        if (pin.isComment) continue
                        val output = pin.tag.equals("Output", ignoreCase = true)
                        if (!output && !pin.tag.equals("Input", ignoreCase = true)) {
                            widgets += pin
                            continue
                        }
                        val pinAttrs = Attrs(pin)
                        val label = pinAttrs.raw("Label") ?: ""
                        val pinKey = pinAttrs.raw("Name") ?: label.ifEmpty { "${if (output) "out" else "in"}${(if (output) outputs else inputs).size}" }
                        val pinArgs = mutableListOf(kotlinString(pinKey))
                        if (label.isNotEmpty()) pinArgs += kotlinString(label)
                        pinAttrs.raw("Type")?.takeIf { it.isNotEmpty() }?.let { pinArgs += "type = ${kotlinString(it)}" }
                        pinAttrs.truth("Multiple")?.let { flag("multiple", it, unless = false)?.let { pinArgs += it } }
                        pinAttrs.reportUnused("GraphPin")?.let { warn(pin, it) }
                        val call = "GraphPin(${pinArgs.joinToString(", ")})"
                        pins += XmlPin(pinKey, label, call)
                        (if (output) outputs else inputs) += call
                    }
                    if (inputs.isNotEmpty()) args += "inputs = listOf(${inputs.joinToString(", ")})"
                    if (outputs.isNotEmpty()) args += "outputs = listOf(${outputs.joinToString(", ")})"
                    childAttrs.raw("Color")?.let { color -> kotlinColor(color)?.let { args += "color = $it".also { use("Color") } } ?: childAttrs.invalid("Color", color, "not a #RRGGBB colour") }
                    childAttrs.str("Badge")?.let { args += "badge = $it" }
                    childAttrs.truth("Active")?.let { flag("active", it, unless = false)?.let { args += it } }
                    childAttrs.truth("Deletable")?.let { flag("deletable", it, unless = true)?.let { args += it } }
                    if (childAttrs.truth("Selected")?.constant == true) selected += key
                    childAttrs.reportUnused("GraphNode")?.let { warn(child, "$it (a node's look is the theme's: <Style Widget=\"NodeGraph\">)") }
                    nodes += XmlNode(key, "GraphNode(${args.joinToString(", ")})", pins, widgets)
                }
                "link" -> linkElements += child
                else -> warn(child, "<${child.tag}> in a <NodeGraph> has no equivalent and is left out")
            }
        }
        // "node.pin", the pin by its name or its label.
        fun pinRef(text: String?, link: XmlElement, end: String): String? {
            val parts = text?.split('.', limit = 2)
            val node = parts?.takeIf { it.size == 2 }?.let { (name, _) -> nodes.firstOrNull { it.key == name } }
            val pin = node?.pins?.firstOrNull { it.key == parts[1] } ?: node?.pins?.firstOrNull { it.label == parts[1] }
            if (pin == null) warn(link, "<Link $end=\"${text.orEmpty()}\">: no such pin, so the link is left out")
            return if (node == null || pin == null) null else "PinRef(${kotlinString(node.key)}, ${kotlinString(pin.key)})"
        }
        val links = linkElements.mapNotNull { link ->
            val linkAttrs = Attrs(link)
            val from = pinRef(linkAttrs.raw("From"), link, "From") ?: return@mapNotNull null
            val to = pinRef(linkAttrs.raw("To"), link, "To") ?: return@mapNotNull null
            linkAttrs.reportUnused("GraphLink")?.let { warn(link, it) }
            "GraphLink($from, $to)"
        }
        use("getValue", "setValue", "mutableStateOf", "remember", "GraphNode", "GraphLink", "NodeGraph", "Offset")
        if (nodes.any { it.call.contains("GraphPin(") }) use("GraphPin")
        if (links.isNotEmpty()) use("PinRef")
        val nodesName = unique("${base}Nodes", names)
        val linksName = unique("${base}Links", names)
        val selectionName = unique("${base}Selection", names)
        holder.state += "var $nodesName by remember { mutableStateOf(listOf(${nodes.joinToString(", ") { it.call }})) }"
        holder.state += "var $linksName by remember { mutableStateOf(${if (links.isEmpty()) "emptyList<GraphLink>()" else "listOf(${links.joinToString(", ")})"}) }"
        holder.state += "var $selectionName by remember { mutableStateOf(${if (selected.isEmpty()) "emptySet<Any>()" else "setOf<Any>(${selected.joinToString(", ") { kotlinString(it) }})"}) }"
        val args = mutableListOf(nodesName, linksName)
        modifier?.let { args += "modifier = $it" }
        args += "selection = $selectionName"
        args += "onSelectionChange = { $selectionName = it }"
        args += "onNodeMove = { key, at -> $nodesName = $nodesName.map { if (it.key == key) it.copy(position = at) else it } }"
        args += "onLink = { from, to -> $linksName = $linksName + GraphLink(from, to) }"
        args += "onUnlink = { $linksName = $linksName - it }"
        attrs.raw("Preset")?.let { preset ->
            val name = listOf("Auto", "Modern", "Blueprint", "Blender", "Neon").firstOrNull { it.equals(preset.trim(), ignoreCase = true) }
            if (name == null) attrs.invalid("Preset", preset, "not one of Auto, Modern, Blueprint, Blender, Neon") else if (name != "Auto") args += "preset = NodeGraphPreset.$name".also { use("NodeGraphPreset") }
        }
        if (types.isNotEmpty()) args += "pinTypes = mapOf(${types.joinToString(", ")})"
        attrs.truth("ReadOnly")?.let { flag("readOnly", it, unless = false)?.let { args += it } }
        attrs.truth("Grid")?.let { flag("grid", it, unless = true)?.let { args += it } }
        attrs.raw("Flow")?.let { flow ->
            when (flow.trim().lowercase()) {
                "auto" -> Unit
                in trueWords -> args += "flow = true"
                in falseWords -> args += "flow = false"
                else -> attrs.invalid("Flow", flow, "not Auto or a boolean")
            }
        }
        for (view in listOf("Zoom", "CenterX", "CenterY", "FrameAll")) if (attrs.raw(view) != null) attrs.note(view, "the view is a NodeGraphState's: setView or frameAll")
        val comment = attrs.reportUnused("NodeGraph")
        val header = call("NodeGraph", args)
        val withWidgets = nodes.filter { it.widgets.isNotEmpty() }
        if (withWidgets.isEmpty()) {
            out.line(header, comment)
            return
        }
        out.line("$header { node ->", comment)
        out.depth++
        run {
            out.block("when (node.key)") {
                for (node in withWidgets) {
                    if (node.widgets.size == 1) {
                        out.block("${kotlinString(node.key)} ->") { children(node.widgets, Parent.Box) }
                    } else {
                        use("Column")
                        out.block("${kotlinString(node.key)} -> Column") { children(node.widgets, Parent.Column) }
                    }
                }
                out.line("else -> {}")
            }
        }
        out.depth--
        out.line("}")
    }

    /**
     * `<Timeline>` with `<Track>`s of `<Clip>`s and `<Key>`s, and `<Marker>`s: hoisted lists of
     * `TimelineTrack` and `TimelineMarker`, keyed by their order, which the user's moves change, a
     * hoisted selection, and a `TimelineState` for `Time`, `Loop`, `Playing` and the view.
     */
    private fun timeline(element: XmlElement, attrs: Attrs, modifier: String?) {
        val written = attrs.raw("Name", "Id")
        val base = written?.let(::identifier) ?: "timeline"
        fun seconds(a: Attrs, name: String): String? = a.raw(name)?.let { text ->
            text.trim().toDoubleOrNull()?.let(::kotlinDoubleLiteral) ?: null.also { a.invalid(name, text, "not a number") }
        }
        fun color(a: Attrs): String? = a.raw("Color")?.let { color -> kotlinColor(color)?.also { use("Color") } ?: null.also { a.invalid("Color", color, "not a #RRGGBB colour") } }
        val tracks = mutableListOf<String>()
        val markers = mutableListOf<String>()
        val selected = mutableListOf<String>()
        var itemCount = 0
        for (child in element.children) {
            if (child.isComment) continue
            val childAttrs = Attrs(child)
            when (child.tag.lowercase()) {
                "track" -> {
                    val index = tracks.size
                    val name = childAttrs.raw("Name") ?: ""
                    val args = mutableListOf("$index", kotlinString(name))
                    color(childAttrs)?.let { args += "color = $it" }
                    childAttrs.raw("Height")?.trim()?.toFloatOrNull()?.let { args += "height = ${float(it)}" }
                    childAttrs.truth("Locked")?.let { flag("locked", it, unless = false)?.let { args += it } }
                    childAttrs.truth("Muted")?.let { flag("muted", it, unless = false)?.let { args += it } }
                    val items = mutableListOf<String>()
                    for (item in child.children) {
                        if (item.isComment) continue
                        val itemAttrs = Attrs(item)
                        val key = "\"item${itemCount++}\""
                        when (item.tag.lowercase()) {
                            "clip" -> {
                                val start = itemAttrs.raw("Start")?.trim()?.toDoubleOrNull() ?: 0.0
                                val end = itemAttrs.raw("End")?.trim()?.toDoubleOrNull()
                                val length = itemAttrs.raw("Length")?.trim()?.toDoubleOrNull() ?: end?.let { it - start } ?: 1.0
                                val clip = mutableListOf(key, kotlinDoubleLiteral(start), kotlinDoubleLiteral(length))
                                itemAttrs.raw("Label")?.let { clip += "label = ${kotlinString(it)}" }
                                color(itemAttrs)?.let { clip += "color = $it" }
                                items += "TimelineItem.Clip(${clip.joinToString(", ")})"
                            }
                            "key" -> {
                                val keyArgs = mutableListOf(key, seconds(itemAttrs, "Time") ?: "0.0")
                                itemAttrs.raw("Label")?.let { keyArgs += "label = ${kotlinString(it)}" }
                                color(itemAttrs)?.let { keyArgs += "color = $it" }
                                items += "TimelineItem.Key(${keyArgs.joinToString(", ")})"
                            }
                            else -> {
                                warn(item, "<${item.tag}> in a <Track> has no equivalent and is left out")
                                continue
                            }
                        }
                        if (itemAttrs.truth("Selected")?.constant == true) selected += key
                        itemAttrs.reportUnused("TimelineItem")?.let { warn(item, "$it (an item's look is the theme's: <Style Widget=\"Timeline\">)") }
                    }
                    if (items.isNotEmpty()) args += "items = listOf(${items.joinToString(", ")})".also { use("TimelineItem") }
                    childAttrs.reportUnused("TimelineTrack")?.let { warn(child, "$it (a track's look is the theme's: <Style Widget=\"Timeline\">)") }
                    tracks += "TimelineTrack(${args.joinToString(", ")})"
                }
                "marker" -> {
                    val key = "\"item${itemCount++}\""
                    val args = mutableListOf(key, seconds(childAttrs, "Time") ?: "0.0")
                    childAttrs.raw("Label")?.let { args += "label = ${kotlinString(it)}" }
                    color(childAttrs)?.let { args += "color = $it" }
                    if (childAttrs.truth("Selected")?.constant == true) selected += key
                    childAttrs.reportUnused("TimelineMarker")?.let { warn(child, it) }
                    markers += "TimelineMarker(${args.joinToString(", ")})"
                    use("TimelineMarker")
                }
                else -> warn(child, "<${child.tag}> in a <Timeline> has no equivalent and is left out")
            }
        }
        use("getValue", "setValue", "mutableStateOf", "remember", "Timeline", "TimelineTrack")
        val tracksName = unique("${base}Tracks", names)
        val selectionName = unique("${base}Selection", names)
        holder.state += "var $tracksName by remember { mutableStateOf(${if (tracks.isEmpty()) "emptyList<TimelineTrack>()" else "listOf(${tracks.joinToString(", ")})"}) }"
        val markersName = if (markers.isEmpty()) null else unique("${base}Markers", names).also {
            holder.state += "var $it by remember { mutableStateOf(listOf(${markers.joinToString(", ")})) }"
        }
        holder.state += "var $selectionName by remember { mutableStateOf(${if (selected.isEmpty()) "emptySet<Any>()" else "setOf<Any>(${selected.joinToString(", ")})"}) }"
        val time = seconds(attrs, "Time")
        val loop = attrs.truth("Loop")?.constant == true
        val playing = attrs.truth("Playing")?.constant == true
        val viewStart = seconds(attrs, "ViewStart")
        val viewEnd = seconds(attrs, "ViewEnd")
        val stateName = if (time != null || loop || playing || (viewStart != null && viewEnd != null)) unique("${base}State", names).also { name ->
            use("rememberTimelineState")
            holder.state += "val $name = rememberTimelineState(${time.orEmpty()})"
            val setup = listOfNotNull(
                "$name.loop = true".takeIf { loop },
                if (viewStart != null && viewEnd != null) "$name.setView($viewStart, $viewEnd)" else null,
                "$name.play()".takeIf { playing },
            )
            if (setup.isNotEmpty()) {
                use("LaunchedEffect")
                holder.state += "LaunchedEffect($name) { ${setup.joinToString("; ")} }"
            }
        } else null
        val args = mutableListOf(tracksName)
        modifier?.let { args += "modifier = $it" }
        stateName?.let { args += "state = $it" }
        markersName?.let { args += "markers = $it" }
        args += "selection = $selectionName"
        args += "onSelectionChange = { $selectionName = it }"
        val moveMarkers = markersName?.let { " else $it = $it.map { m -> if (m.key == key) m.copy(time = start) else m }" }.orEmpty()
        args += "onItemChange = { key, track, start, length -> if (track != null) $tracksName = $tracksName.map { t -> " +
            "val item = $tracksName.flatMap { it.items }.first { it.key == key }.let { if (it is TimelineItem.Clip) it.copy(start = start, length = length) else TimelineItem.Key(key, start) }; " +
            "t.copy(items = t.items.filter { it.key != key } + if (t.key == track) listOf(item) else emptyList()) }$moveMarkers }"
        use("TimelineItem")
        args += "duration = ${seconds(attrs, "Duration") ?: "10.0"}"
        args += "frameRate = ${(attrs.raw("FrameRate", "Fps"))?.trim()?.toDoubleOrNull()?.let(::kotlinDoubleLiteral) ?: "0.0"}"
        (attrs.truth("Snapping") ?: attrs.truth("Snap"))?.let { flag("snapping", it, unless = true)?.let { args += it } }
        attrs.raw("Preset")?.let { preset ->
            val name = listOf("Auto", "Modern", "Blueprint", "Blender", "Neon").firstOrNull { it.equals(preset.trim(), ignoreCase = true) }
            if (name == null) attrs.invalid("Preset", preset, "not one of Auto, Modern, Blueprint, Blender, Neon") else if (name != "Auto") args += "preset = TimelinePreset.$name".also { use("TimelinePreset") }
        }
        for ((attr, param) in listOf("HeaderWidth" to "headerWidth", "RulerHeight" to "rulerHeight", "TrackHeight" to "trackHeight")) {
            attrs.raw(attr)?.trim()?.toFloatOrNull()?.takeIf { it > 0f }?.let { args += "$param = ${number(it)}.dp".also { use("dp") } }
        }
        out.line(call("Timeline", args), attrs.reportUnused("Timeline"))
    }

    /**
     * `<BlockEditor>` with `<Kind>` (or `<Block>`) and `<Category>` children: `kinds` and
     * `categoryColors`, and the program as hoisted text, empty to start with.
     */
    private fun blockEditor(element: XmlElement, attrs: Attrs, modifier: String?) {
        val written = attrs.raw("Name", "Id")
        val base = written?.let(::identifier) ?: "blocks"
        val kinds = mutableListOf<String>()
        val colors = mutableListOf<String>()
        for (child in element.children) {
            if (child.isComment) continue
            val childAttrs = Attrs(child)
            when (child.tag.lowercase()) {
                "kind", "block" -> {
                    val args = mutableListOf(kotlinString(childAttrs.raw("Name") ?: ""), kotlinString(childAttrs.raw("Label") ?: ""))
                    val shape = when (childAttrs.raw("Shape")?.trim()?.lowercase()) {
                        null, "statement" -> null
                        "hat" -> "Hat"
                        "cap" -> "Cap"
                        "c", "wrap" -> "C"
                        "reporter", "value" -> "Reporter"
                        "boolean", "condition" -> "Boolean"
                        else -> null.also { childAttrs.invalid("Shape", childAttrs.peek("Shape").orEmpty(), "not one of Statement, Hat, Cap, C, Reporter, Boolean") }
                    }
                    shape?.let { args += "shape = BlockShape.$it".also { use("BlockShape") } }
                    childAttrs.raw("Category")?.let { args += "category = ${kotlinString(it)}" }
                    childAttrs.reportUnused("BlockKind")?.let { warn(child, it) }
                    kinds += "BlockKind(${args.joinToString(", ")})"
                }
                "category" -> {
                    val name = childAttrs.raw("Name") ?: ""
                    childAttrs.raw("Color")?.let { color ->
                        kotlinColor(color)?.let { colors += "${kotlinString(name)} to $it".also { use("Color") } } ?: childAttrs.invalid("Color", color, "not a #RRGGBB colour")
                    }
                    childAttrs.reportUnused("categoryColors")?.let { warn(child, it) }
                }
                else -> warn(child, "<${child.tag}> in a <BlockEditor> has no equivalent and is left out")
            }
        }
        use("getValue", "setValue", "mutableStateOf", "remember", "BlockEditor", "BlockKind")
        val programName = unique("${base}Program", names)
        holder.state += "var $programName by remember { mutableStateOf(\"\") }"
        val args = mutableListOf(programName, "{ $programName = it }", "kinds = listOf(${kinds.joinToString(", ")})")
        modifier?.let { args += "modifier = $it" }
        if (colors.isNotEmpty()) args += "categoryColors = mapOf(${colors.joinToString(", ")})"
        attrs.truth("Palette")?.let { flag("palette", it, unless = true)?.let { args += it } }
        if (attrs.raw("Zoom") != null) attrs.note("Zoom", "the view is a BlockEditorState's: setView")
        out.line(call("BlockEditor", args), attrs.reportUnused("BlockEditor"))
    }

    /** A `PlotAxis(...)` from the attributes of [prefix] (`XLabel`, `XScale`...), or null for Raven's defaults. */
    private fun plotAxis(attrs: Attrs, prefix: String): String? {
        val args = mutableListOf<String>()
        attrs.str("${prefix}Label")?.let { args += "label = $it" }
        attrs.choice("${prefix}Scale", "linear", "log", "symlog")?.takeIf { it != "linear" }?.let {
            args += "scale = PlotScale.${if (it == "log") "Log" else "Symlog"}".also { use("PlotScale") }
        }
        (attrs.num("${prefix}LinearThreshold") ?: attrs.num("${prefix}Threshold"))?.let { args += "linearThreshold = ${kotlinDouble(it)}" }
        attrs.str("${prefix}Format")?.let { args += "format = $it" }
        val min = attrs.num("${prefix}Min")
        val max = attrs.num("${prefix}Max")
        if (min != null && max != null) args += "range = ${kotlinDouble(min)}..${kotlinDouble(max)}"
        else if (min != null || max != null) attrs.note(if (min != null) "${prefix}Min" else "${prefix}Max", "a range needs both ends")
        val second = prefix.endsWith("2")
        attrs.truth("${prefix}Grid")?.let { flag("grid", it, unless = !second)?.let { args += it } }
        attrs.truth("${prefix}Inverted")?.let { flag("inverted", it, unless = false)?.let { args += it } }
        attrs.truth("${prefix}Locked")?.let { flag("locked", it, unless = false)?.let { args += it } }
        attrs.raw("${prefix}AutoFit", "${prefix}Visible", "${prefix}Range")
        if (args.isEmpty()) return null
        use("PlotAxis")
        // The second axes' grids are off by default, as Raven has them.
        if (second && args.none { it.startsWith("grid") }) args += "grid = false"
        return "PlotAxis(${args.joinToString(", ")})"
    }

    /** A series' points: `X` and `Y` lists, or `Points` (or the text) of "x,y" pairs; null when they don't parse. */
    private fun plotPoints(element: XmlElement, attrs: Attrs): Pair<List<Double>?, List<Double>>? {
        fun numbers(text: String) = text.split(Regex("[\\s,;]+")).filter { it.isNotEmpty() }.map { it.toDoubleOrNull() }
        val y = attrs.peek("Y")
        if (y != null) {
            val ys = numbers(y)
            val xs = attrs.peek("X")?.let(::numbers)
            if (ys.any { it == null } || xs?.any { it == null } == true) return null.also { warn(element, "the points of <${element.tag}> aren't numbers") }
            return xs?.map { it!! } to ys.map { it!! }
        }
        val points = (attrs.peek("Points") ?: element.text).trim()
        if (points.isEmpty()) return null to emptyList()
        val pairs = points.split(Regex("\\s+")).map { pair -> pair.split(',').map { it.trim().toDoubleOrNull() } }
        if (pairs.any { it.size != 2 || it.any { n -> n == null } }) return null.also { warn(element, "the points of <${element.tag}> aren't x,y pairs") }
        return pairs.map { it[0]!! } to pairs.map { it[1]!! }
    }

    /**
     * `<Chart Kind=...>`: `PieChart` (a `Donut` with its hole, 0.62 unless written), `Gauge`,
     * `Heatmap` or `Sparkline`. `<Slice>`, `<Band>` and `<Row>` children become remembered lists;
     * a pie's selection is hoisted state, so a click selects as it does in Raven.
     */
    private fun chart(element: XmlElement, attrs: Attrs, modifier: String?) {
        val written = attrs.raw("Name", "Id")
        val base = written?.let(::identifier) ?: "chart"
        val kindText = (attrs.raw("Kind", "Type") ?: "Pie").trim().lowercase()
        val kind = when (kindText) {
            "pie" -> "pie"
            "donut", "doughnut", "ring" -> "donut"
            "gauge", "meter" -> "gauge"
            "heatmap" -> "heatmap"
            "sparkline" -> "sparkline"
            else -> "pie".also { attrs.invalid("Kind", kindText, "not one of Pie, Donut, Gauge, Heatmap, Sparkline; a pie is made") }
        }
        val children = element.children.filter { !it.isComment }
        fun childrenOf(tag: String) = children.filter { it.tag.lowercase() == tag }
        val expected = when (kind) {
            "pie", "donut" -> "slice"
            "gauge" -> "band"
            "heatmap" -> "row"
            else -> null
        }
        children.filter { it.tag.lowercase() != expected }.forEach { warn(it, "<${it.tag}> in a ${kindText.replaceFirstChar(Char::uppercase)} <Chart> has no equivalent and is left out") }
        val args = mutableListOf<String>()
        val name: String
        when (kind) {
            "pie", "donut" -> {
                name = "PieChart"
                val slices = childrenOf("slice").mapNotNull { child ->
                    val childAttrs = Attrs(child)
                    val label = childAttrs.str("Label") ?: child.text.trim().takeIf { it.isNotEmpty() }?.let(::kotlinString) ?: "\"\""
                    val value = chartNumber(childAttrs, "Value") ?: "0.0"
                    val color = chartColor(childAttrs, "Color")
                    childAttrs.reportUnused("PieSlice")
                    "PieSlice($label, $value${color?.let { ", $it" } ?: ""})"
                }
                use("PieSlice", "remember")
                val slicesName = unique("${base}Slices", names)
                holder.state += "val $slicesName = remember { ${if (slices.isEmpty()) "emptyList<PieSlice>()" else "listOf(${slices.joinToString(", ")})"} }"
                args += slicesName
                modifier?.let { args += "modifier = $it" }
                val selected = attrs.num("Selected")?.let { it.constant?.toInt()?.takeIf { index -> index >= 0 }?.toString() ?: it.expr.to(KType.Int).code }
                val selectedName = unique("${base}Selected", names)
                holder.state += "var $selectedName by remember { mutableStateOf<Int?>(${selected ?: "null"}) }"
                use("getValue", "setValue", "mutableStateOf", "remember")
                args += "selectedSlice = $selectedName"
                args += "onSelectedSliceChange = { $selectedName = it }"
                if (kind == "donut") {
                    val hole = attrs.num("Hole")?.let { it.constant?.coerceIn(0.2f, 0.9f)?.let(::float) ?: it.expr.to(KType.Float).code } ?: "0.62f"
                    args += "hole = $hole"
                } else if (attrs.raw("Hole") != null) {
                    attrs.note("Hole", "only a donut has a hole")
                }
                attrs.str("CenterText")?.let { args += "centerText = $it" }
                attrs.str("CenterCaption")?.let { args += "centerCaption = $it" }
                attrs.str("Title")?.let { args += "title = $it" }
                attrs.str("Format")?.let { args += "format = $it" }
                attrs.truth("Legend")?.let { flag("legend", it, unless = true)?.let { args += it } }
            }
            "gauge" -> {
                name = "Gauge"
                args += chartNumber(attrs, "Value") ?: "0.0"
                modifier?.let { args += "modifier = $it" }
                chartRange(attrs, default = "0.0" to "100.0")?.let { args += "range = $it" }
                val bands = childrenOf("band").map { child ->
                    val childAttrs = Attrs(child)
                    val from = chartNumber(childAttrs, "From") ?: "0.0"
                    val to = chartNumber(childAttrs, "To") ?: "0.0"
                    val color = chartColor(childAttrs, "Color")
                    childAttrs.reportUnused("GaugeBand")
                    "GaugeBand($from, $to${color?.let { ", $it" } ?: ""})"
                }
                if (bands.isNotEmpty()) {
                    use("GaugeBand", "remember")
                    val bandsName = unique("${base}Bands", names)
                    holder.state += "val $bandsName = remember { listOf(${bands.joinToString(", ")}) }"
                    args += "bands = $bandsName"
                }
                attrs.str("Title")?.let { args += "title = $it" }
                attrs.str("Format")?.let { args += "format = $it" }
                chartColor(attrs, "Color")?.let { args += "color = $it" }
            }
            "heatmap" -> {
                name = "Heatmap"
                val rows = childrenOf("row").map { child ->
                    val childAttrs = Attrs(child)
                    val label = childAttrs.raw("Label")
                    val numbers = chartNumbers(child, childAttrs.raw("Values") ?: child.text) ?: emptyList()
                    childAttrs.reportUnused("a row of a Heatmap")
                    label to numbers
                }
                use("remember")
                val valuesName = unique("${base}Values", names)
                holder.state += "val $valuesName = remember { ${if (rows.isEmpty()) "emptyList<DoubleArray>()" else "listOf(${rows.joinToString(", ") { doubleArray(it.second) }})"} }"
                args += valuesName
                modifier?.let { args += "modifier = $it" }
                if (rows.isEmpty()) out.line("// raven-xml: the app gives the heatmap its rows")
                val rowLabels = attrs.raw("RowLabels")?.split('|') ?: rows.map { it.first }.takeIf { labels -> labels.any { it != null } }?.map { it.orEmpty() }
                rowLabels?.let { args += "rowLabels = listOf(${it.joinToString(", ") { label -> kotlinString(label) }})" }
                attrs.raw("ColumnLabels")?.split('|')?.let { args += "columnLabels = listOf(${it.joinToString(", ") { label -> kotlinString(label) }})" }
                val low = chartColor(attrs, "LowColor")
                val high = chartColor(attrs, "HighColor")
                if (low != null && high != null) args += "colorScale = $low to $high"
                else if (low != null || high != null) attrs.note(if (low != null) "LowColor" else "HighColor", "a colour scale needs LowColor and HighColor")
                chartRange(attrs, default = null)?.let { args += "range = $it" }
                attrs.str("Title")?.let { args += "title = $it" }
                attrs.str("Format")?.let { args += "format = $it" }
            }
            else -> {
                name = "Sparkline"
                val values = attrs.raw("Values")?.let { chartNumbers(element, it) } ?: emptyList()
                use("remember")
                val valuesName = unique("${base}Values", names)
                holder.state += "val $valuesName = remember { ${doubleArray(values)} }"
                args += valuesName
                modifier?.let { args += "modifier = $it" }
                chartRange(attrs, default = null)?.let { args += "range = $it" }
                // Raven shades the area and marks the last value unless told not to; Compose's defaults are off.
                (attrs.truth("Fill") ?: Truth(true, "true")).let { flag("fill", it, unless = false)?.let { args += it } }
                (attrs.truth("Marker") ?: Truth(true, "true")).let { flag("lastPointMarker", it, unless = false)?.let { args += it } }
                chartColor(attrs, "Color")?.let { args += "color = $it" }
                attrs.str("Format")?.let { args += "format = $it" }
            }
        }
        use(name)
        out.line(call(name, args), attrs.reportUnused(name))
    }

    /**
     * `<PdfView Source Fit Zoom Page Password>`: `PdfView(PdfSource.File(...))` with a remembered
     * `PdfViewState` for the page (counted from 1 in the XML, from 0 in the state), the fit and the
     * zoom; a `Zoom` makes the fit `None`, as Raven has it.
     */
    private fun pdfView(element: XmlElement, attrs: Attrs, modifier: String?) {
        val written = attrs.raw("Name", "Id")
        val args = mutableListOf(attrs.str("Source", "File", "Path")?.let { "PdfSource.File($it)".also { use("PdfSource") } } ?: "null")
        if (args[0] == "null") out.line("// raven-xml: the app gives the view its document")
        modifier?.let { args += "modifier = $it" }
        val state = mutableListOf<String>()
        attrs.num("Page")?.let { page ->
            page.constant?.let { (it.toInt() - 1).takeIf { index -> index > 0 }?.let { index -> state += "initialPage = $index" } }
                ?: run { state += "initialPage = (${page.expr.to(KType.Int).code} - 1).coerceAtLeast(0)" }
        }
        val zoom = attrs.num("Zoom")
        val fit = attrs.choice("Fit", "width", "page", "none")
        when {
            zoom != null -> {
                state += "fit = PdfFit.None"
                state += "zoom = ${zoom.constant?.let(::float) ?: zoom.expr.to(KType.Float).code}"
                use("PdfFit")
                if (fit != null && fit != "none") attrs.note("Fit", "a Zoom makes the fit None, as Raven has it")
            }
            fit != null && fit != "width" -> state += "fit = PdfFit.${fit.replaceFirstChar(Char::uppercase)}".also { use("PdfFit") }
        }
        if (state.isNotEmpty()) {
            val name = unique((written?.let(::identifier) ?: "pdf") + "State", names)
            holder.state += "val $name = rememberPdfViewState(${state.joinToString(", ")})"
            use("rememberPdfViewState")
            args += "state = $name"
        }
        attrs.str("Password")?.let { args += "password = $it" }
        leaf(element, attrs, "PdfView", args)
    }

    /**
     * `<DiffView>`: `LeftSource` and `RightSource` as `DiffContent.Files`, `Left` and `Right` (or
     * `<Left>` and `<Right>` children) as `.Texts` with `LeftName` and `RightName`, `Patch` (or a
     * `<Patch>` child) as `.Patch`; `PatchSource` is a file the app reads. The options are parameters.
     */
    private fun diffView(element: XmlElement, attrs: Attrs, modifier: String?) {
        val children = element.children.filter { !it.isComment }
        // (the text as Raven reads it: its spaces at both ends gone, the lines inside as written)
        fun child(tag: String) = children.firstOrNull { it.tag.equals(tag, ignoreCase = true) }?.text?.trim()
        children.filter { it.tag.lowercase() !in setOf("left", "right", "patch") }.forEach { warn(it, "<${it.tag}> in a <DiffView> has no equivalent and is left out") }
        use("DiffContent")
        val leftSource = attrs.str("LeftSource")
        val rightSource = attrs.str("RightSource")
        val left = attrs.str("Left") ?: child("Left")?.let(::kotlinString)
        val right = attrs.str("Right") ?: child("Right")?.let(::kotlinString)
        val patch = attrs.str("Patch") ?: child("Patch")?.let(::kotlinString)
        val leftName = attrs.str("LeftName")
        val rightName = attrs.str("RightName")
        val content = when {
            leftSource != null || rightSource != null -> {
                val names = listOfNotNull(leftName?.let { "leftName = $it" }, rightName?.let { "rightName = $it" })
                "DiffContent.Files(${(listOf(leftSource ?: "\"\"", rightSource ?: "\"\"") + names).joinToString(", ")})"
            }
            patch != null -> "DiffContent.Patch($patch)"
            attrs.raw("PatchSource") != null -> {
                val path = attrs.raw("PatchSource")!!
                out.line("// TODO(raven-xml): PatchSource=\"$path\": read the file into the patch")
                warn(element, "PatchSource=\"$path\": the app reads the patch, as DiffContent.Patch takes its text")
                "DiffContent.Patch(\"\")"
            }
            else -> {
                val names = listOfNotNull(leftName?.let { "leftName = $it" }, rightName?.let { "rightName = $it" })
                if (left == null && right == null) out.line("// raven-xml: the app gives the view its texts")
                "DiffContent.Texts(${(listOf(left ?: "\"\"", right ?: "\"\"") + names).joinToString(", ")})"
            }
        }
        val args = mutableListOf(content)
        modifier?.let { args += "modifier = $it" }
        attrs.choice("Mode", "unified", "inline", "split", "sidebyside")?.takeIf { it == "split" || it == "sidebyside" }?.let { args += "mode = DiffMode.Split".also { use("DiffMode") } }
        attrs.raw("Context")?.let { text ->
            val lines = if (text.trim().equals("All", ignoreCase = true)) -1 else text.trim().toIntOrNull()
            if (lines == null) attrs.invalid("Context", text, "not a number or All") else if (lines != 3) args += "context = $lines"
        }
        attrs.raw("IgnoreWhitespace")?.let { text ->
            when (text.trim().lowercase()) {
                "trailing" -> args += "whitespace = DiffWhitespace.Trailing".also { use("DiffWhitespace") }
                "all", "true" -> args += "whitespace = DiffWhitespace.All".also { use("DiffWhitespace") }
                "none", "false" -> Unit
                else -> attrs.invalid("IgnoreWhitespace", text, "not one of None, Trailing, All")
            }
        }
        attrs.truth("IgnoreCase")?.let { flag("ignoreCase", it, unless = false)?.let { args += it } }
        attrs.truth("WordDiff")?.let { flag("wordDiff", it, unless = true)?.let { args += it } }
        attrs.truth("LineNumbers")?.let { flag("lineNumbers", it, unless = true)?.let { args += it } }
        attrs.str("Language")?.let { args += "language = $it" }
        leaf(element.copy(children = emptyList()), attrs, "DiffView", args)
    }

    /**
     * `<SystemWebView Url Source Html BaseUrl>`: `WebView(state)` over a remembered `WebViewState`
     * going to the URL, showing the HTML, or loading the file (`Source`) once its view is there.
     */
    private fun webView(element: XmlElement, attrs: Attrs, modifier: String?) {
        val written = attrs.raw("Name", "Id")
        val name = unique((written?.let(::identifier) ?: "web") + "State", names)
        val url = attrs.str("Url")
        val source = attrs.str("Source")
        val html = attrs.str("Html")
        val baseUrl = attrs.str("BaseUrl")
        holder.state += when {
            html != null -> "val $name = rememberWebViewStateWithHtml($html${baseUrl?.let { ", $it" } ?: ""})".also { use("rememberWebViewStateWithHtml") }
            source != null -> "val $name = remember { WebViewState(\"about:blank\").apply { loadFile($source) } }".also { use("WebViewState", "remember") }
            else -> "val $name = rememberWebViewState(${url ?: "\"about:blank\""})".also { use("rememberWebViewState") }
        }
        if (html == null && baseUrl != null) attrs.note("BaseUrl", "only HTML given as text has a base URL")
        listOfNotNull(if (html != null || source != null) url?.let { "Url" } else null, if (html != null) source?.let { "Source" } else null).forEach {
            attrs.note(it, "the view shows one page: the ${if (html != null) "Html" else "Source"} is used")
        }
        action(attrs)?.let { attrs.note("OnChanged", "the address is $name.url, which the composition can follow") }
        out.line("// raven-xml: what the page sends with window.raven.postMessage comes to onMessage")
        val args = mutableListOf(name)
        modifier?.let { args += "modifier = $it" }
        leaf(element, attrs, "WebView", args)
    }

    /**
     * `<MapView>` (`<Map>`, `<TileMap>`) with `<Marker>` children: compose-raven-map's `MapView`, its
     * camera a remembered `MapViewState`, its markers a remembered list keyed by their order, its
     * tiles Raven's files (`TilePath`) or, without one, a source the app writes.
     */
    private fun mapView(element: XmlElement, attrs: Attrs, modifier: String?) {
        val written = attrs.raw("Name", "Id")
        val base = written?.let(::identifier) ?: "map"
        val latitude = chartNumber(attrs, "Latitude") ?: chartNumber(attrs, "Lat") ?: "0.0"
        val longitude = chartNumber(attrs, "Longitude") ?: chartNumber(attrs, "Lon") ?: chartNumber(attrs, "Lng") ?: "0.0"
        val zoom = chartNumber(attrs, "Zoom") ?: "2.0"
        val stateName = unique("${base}State", names)
        holder.state += "val $stateName = rememberMapViewState($latitude, $longitude, $zoom)"
        use("rememberMapViewState")
        val tiles = attrs.str("TilePath")?.let { "TileSource.files($it)" } ?: run {
            out.line("// TODO(raven-xml): the map's tiles: a TileSource giving each z/x/y tile's PNG or JPEG bytes")
            "remember { object : TileSource { override suspend fun tile(z: Int, x: Int, y: Int): ByteArray? = null } }".also { use("remember") }
        }
        use("TileSource")
        val args = mutableListOf(tiles)
        modifier?.let { args += "modifier = $it" }
        args += "state = $stateName"
        mapMarkers(element, base)?.let { args += "markers = $it" }
        attrs.str("Attribution")?.let { args += "attribution = $it" }
        val min = chartNumber(attrs, "MinZoom")
        val max = chartNumber(attrs, "MaxZoom")
        if (min != null || max != null) args += "zoomRange = ${min ?: "0.0"}..${max ?: "19.0"}"
        attrs.num("TileSize")?.let { size -> if (size.constant != 256f) args += "tileSize = ${size.constant?.toInt() ?: size.expr.to(KType.Int).code}" }
        action(attrs)?.let { attrs.note("OnChanged", "the camera is $stateName's latitude, longitude and zoom, which the composition can follow") }
        use("MapView")
        out.line(call("MapView", args), attrs.reportUnused("MapView"))
    }

    /**
     * A map's `<Marker>` children (`Latitude`, `Longitude`, `Label`, `Color`) as a remembered list of
     * `MapMarker`s keyed by their order, named after [base]; null without any.
     */
    private fun mapMarkers(element: XmlElement, base: String): String? {
        val markers = element.children.filter { !it.isComment }.mapIndexedNotNull { index, child ->
            if (!child.tag.equals("Marker", ignoreCase = true)) {
                warn(child, "<${child.tag}> in a <${element.tag}> has no equivalent and is left out")
                return@mapIndexedNotNull null
            }
            val childAttrs = Attrs(child)
            val lat = chartNumber(childAttrs, "Latitude")
            val lon = chartNumber(childAttrs, "Longitude")
            if (lat == null || lon == null) {
                warn(child, "a <Marker> needs a Latitude and a Longitude, as Raven does: left out")
                return@mapIndexedNotNull null
            }
            val call = mutableListOf("$index", lat, lon)
            childAttrs.str("Label")?.let { call += it }
            chartColor(childAttrs, "Color")?.let { call += "color = $it" }
            childAttrs.reportUnused("MapMarker")
            "MapMarker(${call.joinToString(", ")})"
        }
        if (markers.isEmpty()) return null
        val markersName = unique("${base}Markers", names)
        holder.state += "val $markersName = remember {\n    listOf(\n${markers.joinToString("") { "        $it,\n" }}    )\n}"
        use("MapMarker", "remember")
        return markersName
    }

    /**
     * `<VectorMap>` with `<Marker>` children: compose-raven-map's `VectorMapView`, its style the
     * remembered `MapStyle.files` of `Style`, `Source` and `Sprite`, its camera a remembered
     * `VectorMapViewState`, its tiles Raven's files (`TilePath`, between `MinTileZoom` and
     * `MaxTileZoom`) or, without one, a source the app writes.
     */
    private fun vectorMap(element: XmlElement, attrs: Attrs, modifier: String?) {
        val written = attrs.raw("Name", "Id")
        val base = written?.let(::identifier) ?: "map"
        val latitude = chartNumber(attrs, "Latitude") ?: chartNumber(attrs, "Lat") ?: "0.0"
        val longitude = chartNumber(attrs, "Longitude") ?: chartNumber(attrs, "Lon") ?: chartNumber(attrs, "Lng") ?: "0.0"
        val zoom = chartNumber(attrs, "Zoom") ?: "2.0"
        val stateName = unique("${base}State", names)
        holder.state += "val $stateName = rememberVectorMapViewState($latitude, $longitude, $zoom)"
        use("rememberVectorMapViewState")
        val styleName = unique("${base}Style", names)
        val styleFile = attrs.str("Style")
        if (styleFile != null) {
            val call = mutableListOf(styleFile)
            attrs.str("Source")?.let { call += "source = $it" }
            attrs.str("Sprite")?.let { call += "sprite = $it" }
            holder.state += "val $styleName = remember { MapStyle.files(${call.joinToString(", ")}) }"
        } else {
            attrs.str("Source")
            attrs.str("Sprite")
            out.line("// TODO(raven-xml): the map's style: MapStyle.files(\"style.json\") or MapStyle(json), as Style names it in Raven")
            warn(element, "a <VectorMap> without a Style draws nothing: its style is left to write")
            holder.state += "val $styleName = remember { MapStyle(\"\"\"{\"version\": 8, \"sources\": {}, \"layers\": []}\"\"\") }"
        }
        use("MapStyle", "remember")
        val minTile = attrs.num("MinTileZoom")?.let { it.constant?.toInt()?.toString() ?: it.expr.to(KType.Int).code }
        val maxTile = attrs.num("MaxTileZoom")?.let { it.constant?.toInt()?.toString() ?: it.expr.to(KType.Int).code }
        val tiles = attrs.str("TilePath")?.let { "TileSource.files($it, ${minTile ?: "0"}, ${maxTile ?: "14"})" } ?: run {
            out.line("// TODO(raven-xml): the map's tiles: a TileSource giving each z/x/y tile's Mapbox Vector Tile bytes")
            "remember { object : TileSource { override suspend fun tile(z: Int, x: Int, y: Int): ByteArray? = null } }".also { use("remember") }
        }
        use("TileSource")
        val args = mutableListOf(styleName, tiles)
        modifier?.let { args += "modifier = $it" }
        args += "state = $stateName"
        mapMarkers(element, base)?.let { args += "markers = $it" }
        attrs.str("Attribution")?.let { args += "attribution = $it" }
        val min = chartNumber(attrs, "MinZoom")
        val max = chartNumber(attrs, "MaxZoom")
        if (min != null || max != null) args += "zoomRange = ${min ?: "2.0"}..${max ?: "18.0"}"
        action(attrs)?.let { attrs.note("OnChanged", "the camera is $stateName's latitude, longitude and zoom, which the composition can follow") }
        use("VectorMapView")
        out.line(call("VectorMapView", args), attrs.reportUnused("VectorMapView"))
    }

    /** A number of a chart, as written when it is a constant (no float rounding), or computed. */
    private fun chartNumber(attrs: Attrs, name: String): String? {
        if (attrs.computed(name)) return attrs.num(name)?.let(::kotlinDouble)
        val text = attrs.raw(name) ?: return null
        return text.trim().toDoubleOrNull()?.let(::kotlinDoubleLiteral) ?: null.also { attrs.invalid(name, text, "not a number") }
    }

    /** `Min..Max` of a chart; a missing end is [default]'s (Raven's own), or both are needed without one. */
    private fun chartRange(attrs: Attrs, default: Pair<String, String>?): String? {
        val min = chartNumber(attrs, "Min")
        val max = chartNumber(attrs, "Max")
        if (min == null && max == null) return null
        if (default == null && (min == null || max == null)) return null.also { attrs.note(if (min != null) "Min" else "Max", "a range needs both ends") }
        val range = (min ?: default!!.first) to (max ?: default!!.second)
        return if (default != null && range == default) null else "${range.first}..${range.second}"
    }

    private fun chartColor(attrs: Attrs, name: String): String? =
        attrs.raw(name)?.let { color -> kotlinColor(color)?.also { use("Color") } ?: null.also { attrs.invalid(name, color, "not a #RRGGBB colour") } }

    /** Numbers separated by spaces or commas; null (with a warning) when one isn't a number. */
    private fun chartNumbers(element: XmlElement, text: String): List<Double>? {
        val numbers = text.split(Regex("[\\s,;]+")).filter { it.isNotEmpty() }.map { it.toDoubleOrNull() }
        if (numbers.any { it == null }) return null.also { warn(element, "the values of <${element.tag}> aren't numbers") }
        return numbers.map { it!! }
    }

    private fun doubleArray(values: List<Double>): String =
        if (values.isEmpty()) "doubleArrayOf()" else "doubleArrayOf(${values.joinToString(", ") { kotlinDoubleLiteral(it) }})"

    private fun kotlinDouble(value: Num): String = value.constant?.toDouble()?.let(::kotlinDoubleLiteral) ?: value.expr.to(KType.Float).code + ".toDouble()"

    // ---- templates ----

    /** A call to a `<Widget>`'s function: parameters, the modifier for its root, and its slots. */
    private fun call(element: XmlElement, attrs: Attrs, function: WidgetFunction, parent: Parent) {
        if (scope?.inside(function) == true) return todo(element, "<${element.tag}> uses itself, which a <Widget> can't")
        function.packageName?.let { if (it != context?.packageName) imported += "$it.${function.name}" }
        val args = mutableListOf<String>()
        val modifier = if (parent == Parent.Passed) {
            modifier(attrs, parent)
        } else {
            // The root's own placing attributes, overridden by those written here, placed in this parent.
            val merged = LinkedHashMap(function.rootLayout)
            for ((attribute, value) in element.attributes) {
                if (attribute.lowercase() in layoutKeys) merged[attribute.lowercase()] = attribute to value
            }
            val layout = Attrs(XmlElement(element.tag, merged.values.toMap(), line = element.line))
            modifier(layout, parent).also { attrs.absorb(layout, merged.keys) }
        }
        modifier?.let { args += "modifier = $it" }
        for (param in function.params) {
            val value = attrs.value(param.xmlName) ?: continue
            attrs.typed(param.xmlName, value, param.type)?.let { args += "${param.name} = $it" }
        }
        // <Card>some text</Card>: the text is the Text parameter.
        if (element.text.isNotEmpty() && attrs.peek("Text") == null) {
            val param = function.params.firstOrNull { it.xmlName.equals("Text", ignoreCase = true) }
            if (param != null) {
                attrs.typed("Text", attrs.parse("Text", element.text) ?: Value.Literal(""), param.type)?.let { args += "${param.name} = $it" }
            } else {
                attrs.note("Text", "the text inside <${element.tag}> has no parameter to go to")
            }
        }
        val comment = attrs.reportUnused(function.name)
        val groups = LinkedHashMap<String, MutableList<XmlElement>>()
        for (child in element.children) {
            val into = if (child.isComment) "" else child.attributes.entries.firstOrNull { it.key.equals("Into", ignoreCase = true) }?.value.orEmpty()
            if (function.slots[into.lowercase()] == null) {
                if (!child.isComment) warn(child, "<${function.xmlName}> has no ${if (into.isEmpty()) "<Children/>" else "<Children Name=\"$into\"/>"}; <${child.tag}> is left out")
                continue
            }
            groups.getOrPut(into.lowercase()) { mutableListOf() } += child
        }
        val named = groups.filterKeys { it.isNotEmpty() }
        val content = groups[""]
        if (named.isEmpty()) {
            val header = call(function.name, args)
            if (content == null) out.line(header, comment) else out.block(header, comment) { children(content, function.slots.getValue("").parent) }
            return
        }
        out.line("${function.name}(", comment)
        out.depth++
        args.forEach { out.line("$it,") }
        for ((key, kids) in named) {
            val slot = function.slots.getValue(key)
            out.line("${slot.name} = {")
            out.depth++
            children(kids, slot.parent)
            out.depth--
            out.line("},")
        }
        out.depth--
        if (content == null) out.line(")") else out.block(")") { children(content, function.slots.getValue("").parent) }
    }

    /** Whether [element], an `<Include>`, brings in an element a window takes as its content. */
    private fun includesContent(element: XmlElement): Boolean {
        val source = element.attributes.entries.firstOrNull { it.key.equals("Source", ignoreCase = true) }?.value ?: return true
        val target = context?.include?.invoke(source) as? IncludeTarget.File ?: return true
        return target.composable != null && !target.rootTag.equals("Island", ignoreCase = true)
    }

    /**
     * `<Include Source>`: a call to the included file's composable, in this parent. Its declarations
     * were known before this file was read; a file of declarations only leaves a comment.
     */
    private fun include(element: XmlElement, attrs: Attrs, parent: Parent) {
        val source = attrs.raw("Source") ?: return todo(element, "<Include> needs Source=\"...\"")
        val context = context ?: return todo(element, "<Include Source=\"$source\"> isn't translated: the file isn't read")
        if (element.children.any { !it.isComment }) warn(element, "the children of <Include> are left out")
        when (val target = context.include(source)) {
            IncludeTarget.Cycle -> out.line("// TODO(raven-xml): <Include Source=\"$source\"> is part of an include cycle")
            is IncludeTarget.Missing -> todo(element, "<Include Source=\"$source\">: ${target.reason}")
            is IncludeTarget.File -> {
                val function = target.composable
                when {
                    function != null && target.rootTag.equals("Island", ignoreCase = true) && parent == Parent.Window ->
                        todo(element, "<Include Source=\"$source\">: <Island> has no composable yet")
                    function != null -> {
                        // (what is inside an <Include> was warned about above)
                        val bare = element.copy(text = "", children = emptyList())
                        if (parent == Parent.Window && !windowContentFills(attrs, function)) {
                            use("Box", "Modifier", "fillMaxSize")
                            out.block("Box(Modifier.fillMaxSize())") { call(bare, attrs, function, Parent.Box) }
                        } else {
                            call(bare, attrs, function, parent)
                        }
                    }
                    target.rootTag.equals("Window", ignoreCase = true) -> todo(element, "<Include Source=\"$source\">: a <Window> can't be included")
                    else -> out.line("// raven-xml: <Include Source=\"$source\"/> brings in its declarations")
                }
            }
        }
    }

    /** `<Children/>` inside a `<Widget>`: a call to its slot. */
    private fun slot(element: XmlElement, attrs: Attrs) {
        val function = scope?.widget ?: return todo(element, "<Children/> only means something inside a <Widget>")
        val slot = function.slots[attrs.raw("Name").orEmpty().lowercase()] ?: return
        if (element.children.any { !it.isComment }) warn(element, "the default content of <Children> is left out")
        out.line("${slot.name}()")
    }

    /** `<If Test="...">`: its content, when the test is true. */
    private fun ifTest(element: XmlElement, attrs: Attrs, parent: Parent) {
        val test = attrs.condition("Test") ?: return todo(element, "<If> needs Test=\"...\"")
        when (test.constant) {
            true -> children(element.children, parent)
            false -> out.line("// raven-xml: <If> left out by Test=\"${attrs.peek("Test")}\"")
            null -> out.block("if (${test.code})") { children(element.children, parent) }
        }
    }

    /** `<Repeat Count="3" Var="i">`: `repeat(3) { i -> }`. */
    private fun repeat(element: XmlElement, attrs: Attrs, parent: Parent) {
        val count = attrs.num("Count") ?: return todo(element, "<Repeat> needs Count=\"...\"")
        val times = when {
            count.constant == null -> count.expr.to(KType.Int).code
            count.constant > 10000f -> "10000".also { warn(element, "<Repeat Count=\"${attrs.peek("Count")}\">: limited to 10000") }
            else -> count.constant.toInt().toString()
        }
        val variable = attrs.raw("Var").orEmpty().ifEmpty { "Index" }
        val name = unique(identifier(variable), names)
        loop(element, parent, "repeat($times) { $name ->", mapOf(variable.lowercase() to Variable(name, KType.Int)))
    }

    /** `<ForEach Items="a|b" Var="x" Index="n">`: `listOf("a", "b").forEachIndexed { n, x -> }`. */
    private fun forEach(element: XmlElement, attrs: Attrs, parent: Parent) {
        val separator = attrs.raw("Separator")?.firstOrNull() ?: '|'
        val items = when (val value = attrs.value("Items") ?: return todo(element, "<ForEach> needs Items=\"a|b|c\"")) {
            is Value.Literal -> {
                // As Raven splits them: an empty last item is no item.
                val list = mutableListOf<String>()
                var rest = value.text
                while (rest.isNotEmpty()) {
                    list += rest.substringBefore(separator)
                    rest = if (separator in rest) rest.substringAfter(separator) else ""
                }
                if (list.isEmpty()) "emptyList<String>()" else "listOf(${list.joinToString(", ") { kotlinString(it) }})"
            }
            is Value.Code -> "${value.expr.to(KType.Str).parenthesized}.split(${charLiteral(separator)})"
        }
        val itemVar = attrs.raw("Var").orEmpty().ifEmpty { "Item" }
        val indexVar = attrs.raw("Index").orEmpty().ifEmpty { "Index" }
        val item = unique(identifier(itemVar), names)
        val index = unique(identifier(indexVar), names)
        val vars = mapOf(itemVar.lowercase() to Variable(item, KType.Str), indexVar.lowercase() to Variable(index, KType.Int))
        loop(element, parent, "$items.forEachIndexed { $index, $item ->", vars)
    }

    /** A loop: its body has the loop's variables, and declares its own state, one per iteration. */
    private fun loop(element: XmlElement, parent: Parent, header: String, vars: Map<String, Variable>) {
        val outer = out
        val outerHolder = holder
        val outerScope = scope
        out = CodeWriter(outer.depth + 1)
        holder = Holder()
        scope = Scope(outerScope, vars)
        children(element.children, parent)
        val inner = out
        val innerHolder = holder
        out = outer
        holder = outerHolder
        scope = outerScope
        if (inner.lines.isEmpty() && innerHolder.state.isEmpty()) return out.line("$header }")
        out.line(header)
        out.addAll(innerHolder.state.flatMap { it.lines() }.map { "    ".repeat(out.depth + 1) + it })
        out.addAll(inner.lines)
        out.line("}")
    }

    // ---- layout ----

    /**
     * The Modifier for an element's slot and size in [parent], or null when it needs none. A
     * `<Widget>`'s root takes the call's `modifier` last, so what the call places wins.
     */
    private fun modifier(attrs: Attrs, parent: Parent): String? {
        val parts = mutableListOf<String>()
        if (parent == Parent.Passed) {
            // What is written out is placed by each call; only what depends on parameters is here.
            for (key in layoutKeys) {
                val raw = attrs.peek(key) ?: continue
                if ('{' !in raw && '}' !in raw) attrs.raw(key)
                else if (key.startsWith("slot.")) attrs.note(key, "a <Widget>'s root can't be placed by an expression").also { attrs.raw(key) }
            }
            sizes(attrs, parts, computedOnly = true)
            use("Modifier")
            return if (parts.isEmpty()) "modifier" else "Modifier.${parts.joinToString(".")}.then(modifier)"
        }
        val h = attrs.choice("Slot.HAlign", "fill", "left", "center", "right") ?: "fill"
        val v = attrs.choice("Slot.VAlign", "fill", "top", "center", "bottom") ?: "fill"
        val auto = attrs.truth("Slot.Auto")?.constant == true
        val fill = attrs.num("Slot.Fill")?.takeIf { !auto && (it.constant == null || it.constant > 0f) }
        when (parent) {
            Parent.Column, Parent.VerticalScroll -> {
                parts += horizontal(h)
                if (fill != null && parent == Parent.Column) parts += "weight(${kotlinFloat(fill)})"
            }
            Parent.Row, Parent.HorizontalScroll -> {
                parts += vertical(v)
                if (fill != null && parent == Parent.Row) parts += "weight(${kotlinFloat(fill)})"
            }
            Parent.Box, Parent.Window -> parts += both(h, v)
            Parent.Splitter -> if (fill != null) parts += "weight(${kotlinFloat(fill)})"
            Parent.None -> if (h != "fill" || v != "fill" || fill != null) {
                attrs.warn("the root's slot has no parent to place it; Slot attributes are left out")
            }
            Parent.Passed -> error("handled above")
        }
        attrs.margin("Slot.Padding")?.let { parts += padding(it) }
        sizes(attrs, parts)
        if (parts.isEmpty()) return null
        use("Modifier")
        return "Modifier." + parts.joinToString(".")
    }

    /** Size, limits and tooltip; inside a `<Widget>`'s root, only those computed from parameters. */
    private fun sizes(attrs: Attrs, parts: MutableList<String>, computedOnly: Boolean = false) {
        fun num(name: String) = if (computedOnly && !attrs.computed(name)) null else attrs.num(name)
        val width = num("Width")
        val height = num("Height")
        when {
            width != null && height != null -> parts += "size(${dp(width)}, ${dp(height)})".also { use("size") }
            width != null -> parts += "width(${dp(width)})".also { use("width") }
            height != null -> parts += "height(${dp(height)})".also { use("height") }
        }
        limits(::num, "MinWidth", "MaxWidth")?.let { parts += "widthIn($it)".also { use("widthIn") } }
        limits(::num, "MinHeight", "MaxHeight")?.let { parts += "heightIn($it)".also { use("heightIn") } }
        if (!computedOnly || attrs.computed("Tooltip")) attrs.str("Tooltip")?.let { parts += "tooltip($it)".also { use("tooltip") } }
    }

    /** Whether the window's content fills it both ways, so it needs no Box to be aligned in. */
    private fun windowContentFills(attrs: Attrs, function: WidgetFunction?): Boolean {
        fun align(key: String) = attrs.peek(key) ?: function?.rootLayout?.get(key.lowercase())?.second ?: "fill"
        return align("Slot.HAlign").equals("fill", ignoreCase = true) && align("Slot.VAlign").equals("fill", ignoreCase = true)
    }

    private fun horizontal(h: String): String = when (h) {
        "fill" -> "fillMaxWidth()".also { use("fillMaxWidth") }
        else -> "align(Alignment.${horizontalName(h)})".also { use("Alignment") }
    }

    private fun vertical(v: String): String = when (v) {
        "fill" -> "fillMaxHeight()".also { use("fillMaxHeight") }
        else -> "align(Alignment.${verticalName(v)})".also { use("Alignment") }
    }

    /** A Box child: align first, then fill, since the last element wins on each axis. */
    private fun both(h: String, v: String): List<String> {
        if (h == "fill" && v == "fill") return listOf("fillMaxSize()".also { use("fillMaxSize") })
        use("Alignment")
        val vName = when (v) { "center" -> "Center"; "bottom" -> "Bottom"; else -> "Top" }
        val hName = when (h) { "center" -> "Center"; "right" -> "End"; else -> "Start" }
        val alignment = if (vName == "Center" && hName == "Center") "Center" else vName + hName
        return listOfNotNull(
            "align(Alignment.$alignment)",
            "fillMaxWidth()".takeIf { h == "fill" }?.also { use("fillMaxWidth") },
            "fillMaxHeight()".takeIf { v == "fill" }?.also { use("fillMaxHeight") },
        )
    }

    private fun horizontalName(h: String) = when (h) { "left" -> "Start"; "center" -> "CenterHorizontally"; else -> "End" }

    private fun verticalName(v: String) = when (v) { "top" -> "Top"; "center" -> "CenterVertically"; else -> "Bottom" }

    private fun padding(margin: List<Num>): String {
        use("padding")
        return when (margin.size) {
            1 -> "padding(${dp(margin[0])})"
            2 -> "padding(horizontal = ${dp(margin[0])}, vertical = ${dp(margin[1])})"
            else -> "padding(start = ${dp(margin[0])}, top = ${dp(margin[1])}, end = ${dp(margin[2])}, bottom = ${dp(margin[3])})"
        }
    }

    private fun limits(num: (String) -> Num?, minName: String, maxName: String): String? {
        val min = num(minName)
        val max = num(maxName)
        return listOfNotNull(min?.let { "min = ${dp(it)}" }, max?.let { "max = ${dp(it)}" }).joinToString(", ").ifEmpty { null }
    }

    private fun spacing(attrs: Attrs, parameter: String): String? =
        attrs.num("Spacing")?.takeIf { it.constant != 0f }?.let {
            use("Arrangement")
            "$parameter = Arrangement.spacedBy(${dp(it)})"
        }

    private fun orientation(attrs: Attrs, vertical: Boolean): String =
        attrs.choice("Orientation", "horizontal", "vertical") ?: if (vertical) "vertical" else "horizontal"

    private fun dp(value: Num): String {
        use("dp")
        return value.constant?.let { "${number(it)}.dp" } ?: "${value.expr.parenthesized}.dp"
    }

    private fun sp(value: Num): String {
        use("sp")
        return value.constant?.let { "${number(it)}.sp" } ?: "${value.expr.parenthesized}.sp"
    }

    private fun kotlinFloat(value: Num): String = value.constant?.let(::float) ?: value.expr.to(KType.Float).code

    // ---- state and actions ----

    private fun isRadio(element: XmlElement) =
        Tag.of(element.tag) == Tag.Checkbox && element.attributes.entries.any { (name, value) ->
            name.equals("Style", ignoreCase = true) && value.equals("Radio", ignoreCase = true)
        }

    /**
     * One Int state for the radio buttons of one parent, which Raven keeps exclusive: the index of
     * the checked one, in document order, or -1. Returns its name.
     */
    private fun radioGroup(radios: List<XmlElement>): String {
        val checked = radios.indexOfFirst { radio ->
            radio.attributes.entries.any { (name, value) -> name.equals("Checked", ignoreCase = true) && ravenTruth(value) }
        }
        val name = unique("radioGroup", names, numbered = true)
        holder.state += "var $name by remember { mutableStateOf($checked) }"
        use("getValue", "setValue", "mutableStateOf", "remember")
        return name
    }

    private fun state(attrs: Attrs, base: String, initial: String): String {
        val written = attrs.raw("Name", "Id")
        val name = unique(written?.let(::identifier) ?: base, names, numbered = written == null)
        holder.state += "var $name by remember { mutableStateOf($initial) }"
        use("getValue", "setValue", "mutableStateOf", "remember")
        return name
    }

    private fun action(attrs: Attrs): String? = attrs.raw(*actionNames)

    private fun stub(action: String?): String = if (action == null) "{}" else "{ /* ${action.replace("*/", "* /")} */ }"

    private fun enabled(attrs: Attrs): String? = attrs.truth("Enabled")?.let { flag("enabled", it, unless = true) }

    /** `name = value`, or null when the value is Compose's default ([unless]). */
    private fun flag(name: String, value: Truth, unless: Boolean): String? = when (value.constant) {
        unless -> null
        null -> "$name = ${value.code}"
        else -> "$name = ${value.constant}"
    }

    // ---- output helpers ----

    private fun comment(element: XmlElement) {
        element.text.trim().lines().forEach { out.line("// ${it.trim()}".trimEnd()) }
    }

    private fun todo(element: XmlElement, message: String) {
        out.line("// TODO(raven-xml): $message")
        warn(element, message)
    }

    private fun warn(element: XmlElement, message: String) {
        warnings += TranslationWarning(element.line, message)
    }

    private fun use(vararg symbols: String) {
        used.addAll(symbols)
    }

    private fun call(name: String, args: List<String>): String {
        val oneLine = "$name(${args.joinToString(", ")})"
        if ((out.depth + 1) * 4 + oneLine.length <= 100) return oneLine
        return "$name(\n" + args.joinToString("") { "    $it,\n" } + ")"
    }

    // ---- attributes ----

    /**
     * The attributes of one element, by case-insensitive name. Each one read is used; [reportUnused]
     * warns about the rest. Inside a `<Widget>` or a loop, `{...}` is computed; elsewhere braces are
     * ordinary characters, as in Raven.
     */
    private inner class Attrs(private val element: XmlElement) {
        private val byName = element.attributes.entries.associateBy { it.key.lowercase() }
        private val read = mutableSetOf<String>()
        private val notes = mutableListOf<String>()
        private val scope = this@Translator.scope

        private val failed = mutableListOf<Pair<String, String>>()

        /** TODO lines for expressions that failed to parse, in the order of the attributes, to go in the element's place. */
        val todos: List<String>
            get() {
                val order = element.attributes.keys.map { it.lowercase() }
                return failed.sortedBy { (name, _) -> order.indexOf(name.lowercase()).let { if (it < 0) order.size else it } }.map { it.second }
            }

        fun peek(name: String): String? = byName[name.lowercase()]?.value

        /** Whether [name] is written with braces where they are computed. */
        fun computed(name: String): Boolean = scope != null && peek(name)?.let { '{' in it || '}' in it } == true

        /** The first of [names] that is written, as written, marking every one of them read. */
        fun raw(vararg names: String): String? {
            var found: String? = null
            for (name in names) {
                read += name.lowercase()
                if (found == null) found = byName[name.lowercase()]?.value
            }
            return found
        }

        /** The first of [names] that is written, computed. Null when absent, or when it couldn't be. */
        fun value(vararg names: String): Value? {
            val name = names.firstOrNull { byName.containsKey(it.lowercase()) } ?: return null.also { names.forEach { read += it.lowercase() } }
            return parse(byName.getValue(name.lowercase()).key, raw(*names)!!)
        }

        /** [text] read as the value of [name]. */
        fun parse(name: String, text: String): Value? {
            val scope = scope
            if (scope == null || ('{' !in text && '}' !in text)) return Value.Literal(text)
            return try {
                val pieces = segments(text)
                val compiled = pieces.map { piece ->
                    when (piece) {
                        is Segment.Text -> piece.text to null
                        is Segment.Expression -> null to compileExpression(piece.source, scope::find, scope.widget != null, ::use)
                    }
                }
                when {
                    compiled.all { it.second == null } -> Value.Literal(compiled.joinToString("") { it.first.orEmpty() })
                    compiled.size == 1 -> Value.Code(compiled.single().second!!)
                    else -> Value.Code(KExpr(stringTemplate(compiled), KType.Str, atomic = true))
                }
            } catch (e: ExpressionException) {
                failed += name to "// TODO(raven-xml): $name=\"$text\": ${e.message}"
                warn("$name=\"$text\": in an expression: ${e.message}")
                null
            } catch (e: InstanceException) {
                notes += "$name=\"$text\": {Instance} has no equivalent"
                null
            }
        }

        /** The text of the element: its Text attribute, or what is written inside it. */
        fun text(): String = str("Text") ?: str(parse("Text", element.text)) ?: "\"\""

        fun str(vararg names: String): String? = str(value(*names))

        fun str(value: Value?): String? = when (value) {
            null -> null
            is Value.Literal -> kotlinString(value.text)
            is Value.Code -> value.expr.to(KType.Str).code
        }

        fun num(vararg names: String): Num? = when (val value = value(*names)) {
            null -> null
            is Value.Literal -> value.text.trim().toFloatOrNull()?.let { constant ->
                val integral = '.' !in value.text && constant == kotlin.math.floor(constant)
                Num(constant, KExpr(if (integral) constant.toInt().toString() else float(constant), if (integral) KType.Int else KType.Float, atomic = true))
            } ?: null.also { invalid(names.first(), value.text, "not a number") }
            is Value.Code -> Num(null, value.expr.toNumber())
        }

        fun truth(name: String): Truth? = when (val value = value(name)) {
            null -> null
            is Value.Literal -> when (value.text.trim().lowercase()) {
                in trueWords -> Truth(true, "true")
                in falseWords -> Truth(false, "false")
                else -> null.also { invalid(name, value.text, "not a boolean") }
            }
            is Value.Code -> Truth(null, value.expr.toBool().code)
        }

        /** A condition, read as Raven reads If and Test: anything but "", 0 and false is true. */
        fun condition(name: String): Truth? = when (val value = value(name)) {
            null -> if (byName.containsKey(name.lowercase())) Truth(false, "false") else null
            is Value.Literal -> ravenTruth(value.text).let { Truth(it, it.toString()) }
            is Value.Code -> Truth(null, value.expr.toBool().code)
        }

        fun choice(name: String, vararg choices: String): String? = when (val value = value(name)) {
            null -> null
            is Value.Literal -> value.text.trim().lowercase().takeIf { it in choices }
                ?: null.also { invalid(name, value.text, "not one of ${choices.joinToString()}") }
            is Value.Code -> null.also { note(name, "an expression can't choose this; the default is used") }
        }

        fun margin(name: String): List<Num>? = when (val value = value(name)) {
            null -> null
            is Value.Literal -> {
                val parts = value.text.split(',').map { it.trim().toFloatOrNull() }
                if (parts.size in setOf(1, 2, 4) && parts.all { it != null }) {
                    parts.map { Num(it, KExpr(number(it!!), KType.Int, atomic = true)) }
                } else {
                    null.also { invalid(name, value.text, "not a margin") }
                }
            }
            is Value.Code -> if (value.expr.type == KType.Str) null.also { note(name, "a margin made of text and expressions isn't translated") } else listOf(Num(null, value.expr.toNumber()))
        }

        /** [value] as a parameter of [type]. */
        fun typed(name: String, value: Value, type: KType): String? = when (value) {
            is Value.Code -> value.expr.to(type).code
            is Value.Literal -> when (type) {
                KType.Str -> kotlinString(value.text)
                KType.Bool -> when (value.text.trim().lowercase()) {
                    in trueWords -> "true"
                    in falseWords -> "false"
                    else -> null.also { invalid(name, value.text, "not a boolean") }
                }
                KType.Int -> value.text.trim().toFloatOrNull()?.let { number ->
                    if (number != kotlin.math.floor(number)) warn("${byName[name.lowercase()]?.key ?: name}=\"${value.text}\": not an integer; ${number.toInt()} is used")
                    number.toInt().toString()
                } ?: null.also { invalid(name, value.text, "not a number") }
                KType.Float -> value.text.trim().toFloatOrNull()?.let(::float) ?: null.also { invalid(name, value.text, "not a number") }
            }
        }

        /** Takes the notes and TODOs of [other], an Attrs read for this element, and marks [keys] read. */
        fun absorb(other: Attrs, keys: Collection<String>) {
            notes += other.notes
            failed += other.failed
            read += keys
        }

        /** A value that can't be used: left out, with a warning. */
        fun invalid(name: String, value: String, why: String) {
            val shown = byName[name.lowercase()]?.key ?: name
            notes += "$shown=\"$value\": $why"
            warn("$shown=\"$value\": $why")
        }

        fun note(name: String, why: String) {
            val shown = byName[name.lowercase()]?.key ?: name
            notes += "$shown: $why"
            warn("$shown: $why")
        }

        fun warn(message: String) = this@Translator.warn(element, message)

        /** Warns about each attribute nothing read, and returns the trailing comment for all of them. */
        fun reportUnused(composable: String): String? {
            for ((name, value) in element.attributes) {
                val key = name.lowercase()
                if (key in read || key in quietKeys) continue
                read += key
                notes += "$name=\"$value\""
                warn("$name=\"$value\" has no equivalent on $composable")
            }
            return if (notes.isEmpty()) null else "raven-xml: " + notes.joinToString("; ") + " left out"
        }
    }
}

// Read elsewhere (If, Into) or with no meaning in Compose (Name), or ignored by the parent in Raven too.
private val quietKeys = setOf("name", "id", "if", "into", "slot.halign", "slot.valign", "slot.fill", "slot.auto")

/** A double as Kotlin writes it: `2.0`, `0.25`, `1.0E-6`. */
private fun kotlinDoubleLiteral(value: Double): String = value.toString()

/** `#RGB`, `#RRGGBB` or `#RRGGBBAA` as a Kotlin `Color(0xAARRGGBB)`; null for anything else. */
private fun kotlinColor(text: String): String? {
    val hex = text.trim().removePrefix("#").takeIf { text.trim().startsWith("#") && it.all { c -> c.isDigit() || c.lowercaseChar() in 'a'..'f' } } ?: return null
    val rgba = when (hex.length) {
        3 -> hex.map { "$it$it" }.joinToString("") + "FF"
        6 -> hex + "FF"
        8 -> hex
        else -> return null
    }.uppercase()
    return "Color(0x${rgba.substring(6)}${rgba.substring(0, 6)})"
}

private val plotLegends = linkedMapOf(
    "hidden" to "Hidden", "topleft" to "TopLeft", "top" to "Top", "topright" to "TopRight", "right" to "Right",
    "bottomright" to "BottomRight", "bottom" to "Bottom", "bottomleft" to "BottomLeft", "left" to "Left", "outside" to "Outside",
)
private val plotLines = linkedMapOf("solid" to "Solid", "dashed" to "Dashed", "dotted" to "Dotted", "dashdot" to "DashDot", "none" to "None")
private val plotMarkers = linkedMapOf(
    "none" to "None", "circle" to "Circle", "square" to "Square", "diamond" to "Diamond", "triangleup" to "TriangleUp",
    "triangledown" to "TriangleDown", "cross" to "Cross", "plus" to "Plus", "asterisk" to "Asterisk",
)

/** The shapes of a node graph's pins, as `PinShape` names them. */
private object PinShape {
    val entries = listOf("Circle", "Ring", "Square", "Diamond", "Triangle", "Arrow")
}

private val trueWords = setOf("true", "yes", "1")
private val falseWords = setOf("false", "no", "0")

/** Raven's truth of a text: a number that isn't 0, or a text that isn't empty or "false". */
private fun ravenTruth(text: String): Boolean {
    text.takeIf { it.isNotEmpty() && it[0] != ' ' }?.toDoubleOrNull()?.let { return it != 0.0 }
    return text.isNotEmpty() && !text.equals("false", ignoreCase = true)
}

private fun charLiteral(c: Char): String = when (c) {
    '\\' -> "'\\\\'"
    '\'' -> "'\\''"
    else -> "'$c'"
}

/** [base], numbered when [numbered] or when it is taken already, and marked taken. */
private fun unique(base: String, taken: MutableSet<String>, numbered: Boolean = false): String {
    var n = 1
    var name = if (numbered) "$base$n" else base
    while (!taken.add(name)) name = "$base${++n}"
    return name
}
