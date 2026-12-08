@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import raven.cinterop.Rblock_editor_set_block_deletable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.RBlockShape
import raven.cinterop.R_BLOCK_BOOLEAN
import raven.cinterop.R_BLOCK_C
import raven.cinterop.R_BLOCK_CAP
import raven.cinterop.R_BLOCK_HAT
import raven.cinterop.R_BLOCK_REPORTER
import raven.cinterop.R_BLOCK_STATEMENT
import raven.cinterop.R_FALSE
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_BLOCK_EDITOR
import raven.cinterop.Rblock_editor_add_kind
import raven.cinterop.Rblock_editor_get_body
import raven.cinterop.Rblock_editor_get_input
import raven.cinterop.Rblock_editor_get_kind
import raven.cinterop.Rblock_editor_get_mouth_count
import raven.cinterop.Rblock_editor_get_next
import raven.cinterop.Rblock_editor_get_script
import raven.cinterop.Rblock_editor_get_script_count
import raven.cinterop.Rblock_editor_get_slot_count
import raven.cinterop.Rblock_editor_get_value
import raven.cinterop.Rblock_editor_get_view
import raven.cinterop.Rblock_editor_select
import raven.cinterop.Rblock_editor_set_block_glow
import raven.cinterop.Rblock_editor_set_category_color
import raven.cinterop.Rblock_editor_set_kind_label
import raven.cinterop.Rblock_editor_set_kind_visible
import raven.cinterop.Rblock_editor_set_palette_visible
import raven.cinterop.Rblock_editor_set_slot_options
import raven.cinterop.Rblock_editor_set_view
import raven.cinterop.Rid
import raven.cinterop.Rwidget_is_valid
import raven.compose.ui.BlockEditorChanged
import raven.compose.ui.BlockEditorContext
import raven.compose.ui.BlockEditorProgram
import raven.compose.ui.BlockEditorScriptClicked
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.Property
import raven.compose.ui.RavenWidget
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.WidgetFollower
import raven.compose.ui.bind
import raven.compose.ui.geometry.Offset
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.isSpecified
import raven.compose.ui.layoutWarningSink
import raven.native.toRavenString

private val BlockEditorWidget = WidgetDescriptor(
    "BlockEditor", R_WIDGET_BLOCK_EDITOR,
    events = listOf(BlockEditorChanged, BlockEditorScriptClicked, BlockEditorContext),
)

/** The shape of a [BlockKind]'s blocks, which says where they snap. */
public enum class BlockShape(internal val raven: RBlockShape) {
    /** A step: snaps under another one, others snap under it. */
    Statement(R_BLOCK_STATEMENT),

    /** Starts a script ("when the game starts"): nothing goes above it. */
    Hat(R_BLOCK_HAT),

    /** Ends a script ("stop"): nothing goes under it. */
    Cap(R_BLOCK_CAP),

    /** Wraps stacks in its mouths ("repeat", "if ... else"). */
    C(R_BLOCK_C),

    /** A rounded value that goes into a slot. */
    Reporter(R_BLOCK_REPORTER),

    /** A hexagonal condition that goes into a `%b` slot (or a `%r` one). */
    Boolean(R_BLOCK_BOOLEAN),
}

/**
 * A kind of block of a [BlockEditor], known by its [name], with its block in the palette under its
 * [category]. Its [label] is words and slots: `%n` a number, `%s` a text, `%b` a condition, `%r`
 * any value, `%m` a choice from [slotOptions] (by slot, from 0); `{text}` right after a slot is its
 * default; `|` separates the sections of a C block, each followed by a mouth (`"repeat %n{10}"`,
 * `"if %b then|else"`). One not [visible] leaves the palette, its blocks staying where they are.
 * A changed label relabels the kind's blocks, which keep the values of the slots still there; its
 * shape and category are Raven's from its first composition.
 */
@Immutable
public data class BlockKind(
    val name: String,
    val label: String,
    val shape: BlockShape = BlockShape.Statement,
    val category: String = "",
    val slotOptions: Map<Int, List<String>> = emptyMap(),
    val visible: Boolean = true,
)

/**
 * A block of a [BlockEditor]'s scripts, read from Raven: its [id] (for [BlockEditorState.glow]), its
 * [kind]'s name, the typed [values] of its slots, the value blocks in its slots ([inputs], null
 * where a slot holds a typed value), the block under it ([next]), and the first block in each mouth
 * of a C block ([bodies]).
 */
@Immutable
public data class Block(
    val id: Int,
    val kind: String,
    val values: List<String>,
    val inputs: List<Block?>,
    val next: Block?,
    val bodies: List<Block?>,
)

/** What a [BlockEditor] shows: the canvas point at its top left, and the zoom. */
@Immutable
public data class BlockEditorView(val origin: Offset, val zoom: Float)

/**
 * A [BlockEditor]'s blocks as they are, for an app that runs the program: [scripts], a snapshot of
 * the tree; [glow] for the running blocks; the selection; the view, which stays Raven's, read when
 * asked. Block ids hold until the program is loaded again (a refused change, a new program). What
 * is asked before the editor is shown is done once it is.
 */
@Stable
public class BlockEditorState {
    internal var editor: Rid? = null
    private val pending = ArrayList<(Rid) -> Unit>()

    private val shown: Rid? get() = editor?.takeIf { Rwidget_is_valid(it) == R_TRUE }

    /** Every script, from its top block down; none before the editor is shown. */
    public fun scripts(): List<Block> {
        val editor = shown ?: return emptyList()
        return List(Rblock_editor_get_script_count(editor)) { blockOf(editor, Rblock_editor_get_script(editor, it)) }.filterNotNull()
    }

    private fun blockOf(editor: Rid, id: Int, depth: Int = 0): Block? {
        if (id == 0 || depth > MAX_DEPTH) return null
        val slots = Rblock_editor_get_slot_count(editor, id)
        return Block(
            id = id,
            kind = Rblock_editor_get_kind(editor, id).toRavenString(),
            values = List(slots) { Rblock_editor_get_value(editor, id, it).toRavenString() },
            inputs = List(slots) { blockOf(editor, Rblock_editor_get_input(editor, id, it), depth + 1) },
            next = blockOf(editor, Rblock_editor_get_next(editor, id), depth + 1),
            bodies = List(Rblock_editor_get_mouth_count(editor, id)) { blockOf(editor, Rblock_editor_get_body(editor, id, it), depth + 1) },
        )
    }

    /** A halo breathes around [block] while [on]: it is running. */
    public fun glow(block: Int, on: Boolean): Unit = run { Rblock_editor_set_block_glow(it, block, if (on) R_TRUE else R_FALSE) }

    /** Selects [block], alone or, with [add], with the ones already selected. */
    public fun select(block: Int, add: Boolean = false): Unit = run { Rblock_editor_select(it, block, if (add) R_TRUE else R_FALSE) }

    public fun clearSelection(): Unit = run { Rblock_editor_select(it, 0, R_FALSE) }

    /** Shows the canvas from [x], [y] at its top left, at [zoom]. */
    public fun setView(x: Float, y: Float, zoom: Float): Unit = run { Rblock_editor_set_view(it, x, y, zoom) }

    /** The view as it is now; the origin at zoom 1 before the editor is shown. */
    public fun view(): BlockEditorView {
        val editor = shown ?: return BlockEditorView(Offset.Zero, 1f)
        return memScoped {
            val x = alloc<FloatVar>()
            val y = alloc<FloatVar>()
            val zoom = alloc<FloatVar>()
            Rblock_editor_get_view(editor, x.ptr, y.ptr, zoom.ptr)
            BlockEditorView(Offset(x.value, y.value), zoom.value)
        }
    }

    private fun run(command: (Rid) -> Unit) {
        val editor = shown
        if (editor == null) pending += command else command(editor)
    }

    internal fun attached(editor: Rid) {
        this.editor = editor
        pending.forEach { it(editor) }
        pending.clear()
    }

    private companion object {
        /** Deeper than any program is written: a guard against a loop. */
        const val MAX_DEPTH = 10_000
    }
}

/** A [BlockEditorState]. */
@Composable
public fun rememberBlockEditorState(): BlockEditorState = remember { BlockEditorState() }

/** Points a [BlockEditorState] at its editor while the editor's node holds it. */
private class BlockEditorFollower : WidgetFollower {
    private var widget: Rid? = null

    var state: BlockEditorState? = null
        set(value) {
            if (value === field) return
            widget?.let { editor ->
                if (field?.editor == editor) field?.editor = null
                value?.attachTo(editor)
            }
            field = value
        }

    private fun BlockEditorState.attachTo(editor: Rid) {
        if (this.editor != null && this.editor != editor) warnSecondScrollable("BlockEditorState") else attached(editor)
    }

    override fun attach(widget: Rid) {
        this.widget = widget
        state?.attachTo(widget)
    }

    override fun follow(widget: Rid) = Unit

    override fun detach(widget: Rid) {
        if (state?.editor == widget) state?.editor = null
        this.widget = null
    }
}

/** Raven's kinds by name as the last composition left them: Raven adds kinds and never removes one. */
private class KindMirror {
    private val kinds = LinkedHashMap<String, BlockKind>()
    private var colors: Map<String, Color> = emptyMap()

    fun sync(editor: Rid, wanted: List<BlockKind>) {
        val names = wanted.map { it.name }
        require(names.size == names.toSet().size) { "two kinds of a BlockEditor have the same name: names must be unique" }
        for (kind in wanted) {
            val before = kinds[kind.name]
            if (before == null) {
                if (Rblock_editor_add_kind(editor, kind.name, kind.label, kind.shape.raven, kind.category) < 0) {
                    layoutWarningSink("BlockEditor: the kind ${kind.name} can't be made, so it is left out")
                    continue
                }
            } else {
                if (kind.label != before.label) Rblock_editor_set_kind_label(editor, kind.name, kind.label)
                if (kind.shape != before.shape || kind.category != before.category) {
                    layoutWarningSink("BlockEditor: a kind's shape and category are Raven's once it is made, so ${kind.name}'s new ones are ignored")
                }
            }
            val shownBefore = before?.visible ?: true
            if (kind.visible != shownBefore) Rblock_editor_set_kind_visible(editor, kind.name, if (kind.visible) R_TRUE else R_FALSE)
            val options = before?.slotOptions.orEmpty()
            for (slot in (options.keys + kind.slotOptions.keys)) {
                val now = kind.slotOptions[slot].orEmpty()
                if (now != options[slot].orEmpty()) Rblock_editor_set_slot_options(editor, kind.name, slot, now.joinToString("\n"))
            }
            kinds[kind.name] = kind.copy(shape = before?.shape ?: kind.shape, category = before?.category ?: kind.category)
        }
        // A kind left out leaves the palette; its blocks stay.
        for ((name, kind) in kinds.entries.toList()) {
            if (name !in names && kind.visible) {
                Rblock_editor_set_kind_visible(editor, name, R_FALSE)
                kinds[name] = kind.copy(visible = false)
            }
        }
    }

    private var undeletable: Set<Int> = emptySet()

    /** Makes [ids] undeletable, and the blocks no longer among them deletable again. */
    fun syncUndeletable(editor: Rid, ids: Set<Int>) {
        for (id in undeletable) if (id !in ids) Rblock_editor_set_block_deletable(editor, id, R_TRUE)
        for (id in ids) Rblock_editor_set_block_deletable(editor, id, R_FALSE)
        undeletable = ids
    }

    fun syncColors(editor: Rid, wanted: Map<String, Color>) {
        // (Raven can't take a category's colour back: one left out keeps it)
        for ((category, color) in wanted) if (color.isSpecified && colors[category] != color) Rblock_editor_set_category_color(editor, category, color.red, color.green, color.blue)
        colors = wanted
    }
}

private val Palette = Property<Boolean> { widget, shown -> Rblock_editor_set_palette_visible(widget, if (shown) R_TRUE else R_FALSE) }

/**
 * Raven's block editor: programs of blocks that snap into each other, in the style of Scratch,
 * with a [palette] of one block of each of the [kinds] by category, coloured by [categoryColors]
 * (or from the category's name), and the scripts on a canvas the user pans and zooms.
 *
 * The [program] is controlled as text, Raven's saved form, as a `CodeEditor`'s is: each change the
 * user makes (a block dropped or deleted, a value typed or picked) calls [onProgramChange] with the
 * new text, and a [program] different from the one shown is loaded, so a change the app doesn't
 * take goes back. A click on a script calls [onScriptClick] with its top block (to run it);
 * [onContextMenu] is a right click on a block, or the canvas (null), at a point of the widget.
 * [state] reads the tree, makes running blocks glow and moves the view. The blocks of [undeletable],
 * by their ids as [Block.id] gives them, can't be deleted by the user (a function's entry); Raven
 * doesn't save that, so it is set again each time the program is.
 */
@Composable
public fun BlockEditor(
    program: String,
    onProgramChange: (String) -> Unit,
    kinds: List<BlockKind>,
    modifier: Modifier = Modifier,
    state: BlockEditorState = rememberBlockEditorState(),
    categoryColors: Map<String, Color> = emptyMap(),
    palette: Boolean = true,
    onScriptClick: (topBlock: Int) -> Unit = {},
    onContextMenu: (block: Int?, position: Offset) -> Unit = { _, _ -> },
    undeletable: Set<Int> = emptySet(),
) {
    val mirror = remember { KindMirror() }
    val follower = remember { BlockEditorFollower() }
    RavenWidget(BlockEditorWidget, modifier, {
        // The kinds before the program, whose blocks are of them.
        set(kinds) { mirror.sync(widget, it) }
        set(categoryColors) { mirror.syncColors(widget, it) }
        bind(palette, Palette)
        bind(program, BlockEditorProgram)
        // After the program, whose blocks they are; again when it changes, as a program loaded forgets them.
        set(program to undeletable) { (_, ids) -> mirror.syncUndeletable(widget, ids) }
        bind(onProgramChange, BlockEditorChanged)
        bind(onScriptClick, BlockEditorScriptClicked)
        bind({ block: Int, x: Float, y: Float -> onContextMenu(block.takeIf { it != 0 }, Offset(x, y)) }, BlockEditorContext)
        bind(follower)
        set(state) { follower.state = it }
    })
}
