@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui

import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.staticCFunction
import raven.cinterop.Rblock_editor_load
import raven.cinterop.Rblock_editor_save
import raven.cinterop.Rblock_editor_set_changed_callback
import raven.cinterop.Rblock_editor_set_clicked_callback
import raven.cinterop.Rblock_editor_set_context_callback
import raven.cinterop.Rid
import raven.native.toRavenString

// The block editor's controlled program and event kinds.

/** A block editor's program, as Raven saves it: a program different from the one shown is loaded. */
@InternalComposeRavenApi
public val BlockEditorProgram: ControlledValue<String> = ControlledValue(
    read = { editor -> Rblock_editor_save(editor).toRavenString() },
    write = { editor, program -> Rblock_editor_load(editor, program) },
)

/** The user changed the program (a block dropped, a value typed, a deletion): its new text. */
@InternalComposeRavenApi
public val BlockEditorChanged: Event<(program: String) -> Unit> = Event(marks = BlockEditorProgram) { widget, userData ->
    Rblock_editor_set_changed_callback(widget, onBlockEditorChanged, userData)
}

/** A script was clicked: its top block. */
@InternalComposeRavenApi
public val BlockEditorScriptClicked: Event<(topBlock: Int) -> Unit> = Event { widget, userData ->
    Rblock_editor_set_clicked_callback(widget, onBlockEditorClicked, userData)
}

/** A right click on a block, or 0 on the canvas, at a point of the widget. */
@InternalComposeRavenApi
public val BlockEditorContext: Event<(block: Int, x: Float, y: Float) -> Unit> = Event { widget, userData ->
    Rblock_editor_set_context_callback(widget, onBlockEditorContext, userData)
}

private val onBlockEditorChanged = staticCFunction { editor: Rid, _: Int, userData: COpaquePointer? ->
    dispatchEvent(userData, BlockEditorChanged) { it(Rblock_editor_save(editor).toRavenString()) }
}

private val onBlockEditorClicked = staticCFunction { _: Rid, block: Int, userData: COpaquePointer? ->
    dispatchEvent(userData, BlockEditorScriptClicked) { it(block) }
}

private val onBlockEditorContext = staticCFunction { _: Rid, block: Int, x: Float, y: Float, userData: COpaquePointer? ->
    dispatchEvent(userData, BlockEditorContext) { it(block, x, y) }
}
