package raven.compose.xml

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TranslatorTest {
    @Test
    fun theExampleOfXmlMdTranslatesToOneFile() {
        val window = el(
            "Window", "Title" to "Tool", "Width" to "800", "Height" to "500", line = 1,
            children = listOf(
                el("Shortcut", "Keys" to "Ctrl+S", "Action" to "file.save", line = 2),
                el(
                    "VBox", "Spacing" to "8", "Slot.Padding" to "12", line = 3,
                    children = listOf(
                        el("Label", "TextSize" to "18", text = "Settings", line = 4),
                        el(
                            "HBox", "Spacing" to "8", line = 5,
                            children = listOf(
                                el("TextInput", "Name" to "path", "Placeholder" to "Folder...", "Slot.Fill" to "1", line = 6),
                                el("Button", "Text" to "Save", "Style" to "Primary", "OnClicked" to "file.save", line = 7),
                            ),
                        ),
                        el("ListView", "Name" to "files", "Slot.Fill" to "1", line = 8),
                    ),
                ),
            ),
        )
        val translation = translate(window)
        assertEquals(
            """
            import androidx.compose.runtime.Composable
            import androidx.compose.runtime.getValue
            import androidx.compose.runtime.mutableStateOf
            import androidx.compose.runtime.remember
            import androidx.compose.runtime.setValue
            import raven.compose.foundation.Button
            import raven.compose.foundation.Text
            import raven.compose.foundation.TextField
            import raven.compose.foundation.layout.Arrangement
            import raven.compose.foundation.layout.Column
            import raven.compose.foundation.layout.Row
            import raven.compose.foundation.layout.fillMaxHeight
            import raven.compose.foundation.layout.fillMaxSize
            import raven.compose.foundation.layout.fillMaxWidth
            import raven.compose.foundation.layout.padding
            import raven.compose.ui.Modifier
            import raven.compose.ui.WindowState
            import raven.compose.ui.singleWindowApplication
            import raven.compose.ui.unit.DpSize
            import raven.compose.ui.unit.dp
            import raven.compose.ui.unit.sp

            @Composable
            fun TranslatedUi() {
                var path by remember { mutableStateOf("") }
                // TODO(raven-xml): <Shortcut> has no composable yet
                Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Settings", modifier = Modifier.fillMaxWidth(), fontSize = 18.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(
                            value = path,
                            onValueChange = { path = it },
                            modifier = Modifier.fillMaxHeight().weight(1f),
                            placeholder = "Folder...",
                        )
                        Button(onClick = { /* file.save */ }, modifier = Modifier.fillMaxHeight()) { Text("Save") }
                    }
                    // TODO(raven-xml): <ListView> has no composable yet
                }
            }

            fun main() = singleWindowApplication(state = WindowState(size = DpSize(800.dp, 500.dp)), title = "Tool") {
                TranslatedUi()
            }

            """.trimIndent(),
            translation.code,
        )
        assertEquals(
            listOf("line 2: <Shortcut> has no composable yet", "line 8: <ListView> has no composable yet"),
            translation.warnings.map { it.toString() },
        )
    }

    @Test
    fun namesAreMatchedWhateverTheirCaseAndThroughAliases() {
        val body = body(
            el(
                "verticalbox", "SPACING" to "4",
                children = listOf(el("TextBlock", "fontsize" to "12", text = "a"), el("CHECKBOX", "text" to "b", "checked" to "YES")),
            ),
        )
        assertEquals(
            """
            var checkbox1 by remember { mutableStateOf(true) }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("a", modifier = Modifier.fillMaxWidth(), fontSize = 12.sp)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = checkbox1, onCheckedChange = { checkbox1 = it })
                    Text("b")
                }
            }
            """.trimIndent(),
            body,
        )
    }

    @Test
    fun aButtonsStyleChoosesTheComposable() {
        val translation = translate(
            el(
                "HBox",
                children = listOf(
                    el("Button", "Text" to "a", "Slot.VAlign" to "Top"),
                    el("Button", "Text" to "b", "Style" to "Default", "Slot.VAlign" to "Top"),
                    el("Button", "Text" to "c", "Style" to "primary", "Slot.VAlign" to "Top"),
                    el("Button", "Text" to "d", "Style" to "Flat", "Enabled" to "false", "Slot.VAlign" to "Top"),
                    el("Button", "Text" to "e", "Style" to "Fancy", "Slot.VAlign" to "Top", line = 6),
                ),
            ),
        )
        assertEquals(
            """
            Row {
                OutlinedButton(onClick = {}, modifier = Modifier.align(Alignment.Top)) { Text("a") }
                OutlinedButton(onClick = {}, modifier = Modifier.align(Alignment.Top)) { Text("b") }
                Button(onClick = {}, modifier = Modifier.align(Alignment.Top)) { Text("c") }
                TextButton(onClick = {}, modifier = Modifier.align(Alignment.Top), enabled = false) { Text("d") }
                OutlinedButton(onClick = {}, modifier = Modifier.align(Alignment.Top)) { Text("e") } // raven-xml: Style="Fancy": not one of default, primary, flat left out
            }
            """.trimIndent(),
            body(translation),
        )
        assertEquals(listOf("line 6: Style=\"Fancy\": not one of default, primary, flat"), translation.warnings.map { it.toString() })
    }

    @Test
    fun togglesAreControlledByHoistedState() {
        assertEquals(
            """
            var radioGroup1 by remember { mutableStateOf(1) }
            var agree by remember { mutableStateOf(false) }
            var switch1 by remember { mutableStateOf(true) }
            Column {
                Checkbox(
                    checked = agree,
                    onCheckedChange = { agree = it /* settings.agree */ },
                    modifier = Modifier.fillMaxWidth(),
                )
                Switch(
                    checked = switch1,
                    onCheckedChange = { switch1 = it },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = radioGroup1 == 0, onClick = { radioGroup1 = 0 })
                    Text("Small")
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = radioGroup1 == 1, onClick = { radioGroup1 = 1 /* size.large */ })
                    Text("Large")
                }
            }
            """.trimIndent(),
            body(
                el(
                    "VBox",
                    children = listOf(
                        el("Checkbox", "Name" to "agree", "OnChanged" to "settings.agree"),
                        el("Checkbox", "Style" to "Switch", "Checked" to "1"),
                        el("Checkbox", "Style" to "Radio", "Text" to "Small"),
                        el("Checkbox", "Style" to "Radio", "Text" to "Large", "Checked" to "true", "Action" to "size.large"),
                    ),
                ),
            ),
        )
    }

    @Test
    fun inputsAndTheirInitialValues() {
        assertEquals(
            """
            var name by remember { mutableStateOf("Ada") }
            var notes by remember { mutableStateOf("line 1\nline 2 costs \$3 \"now\"") }
            var volume by remember { mutableStateOf(25f) }
            var slider1 by remember { mutableStateOf(0f) }
            Column {
                TextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = true,
                    placeholder = "Name",
                    spellCheck = true,
                    spellLanguage = "en_US",
                )
                CodeEditor(
                    value = notes,
                    onValueChange = { notes = it },
                    modifier = Modifier.fillMaxWidth(),
                    language = "Kotlin",
                    lineNumbers = false,
                    findBar = false,
                    folding = false,
                    spellCheck = true,
                )
                Slider(
                    value = volume,
                    onValueChange = { volume = it },
                    modifier = Modifier.fillMaxWidth(),
                    valueRange = 0f..100f,
                    steps = 19,
                )
                Slider(
                    value = slider1,
                    onValueChange = { slider1 = it },
                    modifier = Modifier.fillMaxWidth(),
                )
                LinearProgressIndicator(progress = 0.4f, modifier = Modifier.fillMaxWidth())
            }
            """.trimIndent(),
            body(
                el(
                    "VBox",
                    children = listOf(
                        el("TextInput", "Id" to "name", "Text" to "Ada", "Placeholder" to "Name", "ReadOnly" to "true", "SpellCheck" to "true", "SpellLanguage" to "en_US"),
                        el("TextArea", "Name" to "notes", "Language" to "Kotlin", "LineNumbers" to "false", "FindBar" to "false", "Folding" to "false", "SpellCheck" to "true", text = "line 1\nline 2 costs \$3 \"now\""),
                        el("Slider", "Name" to "volume", "Max" to "100", "Value" to "25", "Step" to "5"),
                        el("Slider"),
                        el("ProgressBar", "Value" to "0.4"),
                    ),
                ),
            ),
        )
    }

    @Test
    fun aTableWithColumnsAndStoredRows() {
        val translation = translate(
            el(
                "Table", "Name" to "people", "Selected" to "1", "SortColumn" to "0", "SortDescending" to "true", "GridLines" to "true",
                "FrozenColumns" to "1",
                children = listOf(
                    el("Column", "Header" to "Name", "Width" to "160"),
                    el("Column", "Header" to "Age", "Width" to "60", "Align" to "Right", "Sortable" to "false"),
                    el("Column", "Header" to "City", "Fill" to "1"),
                    el("Row", text = "Ada|36|London"),
                    el("Row", text = "Grace|85"),
                ),
            ),
        )
        assertEquals(
            """
            var people by remember { mutableStateOf(1) }
            val peopleRows = listOf(
                listOf("Ada", "36", "London"),
                listOf("Grace", "85", ""),
            )
            var peopleSort by remember { mutableStateOf<TableSort?>(TableSort(0, descending = true)) }
            val peopleShown = peopleSort?.let { sort ->
                val sorted = peopleRows.sortedWith(
                    compareBy<List<String>>(
                        { it[sort.column].toDoubleOrNull() == null },
                        { it[sort.column].toDoubleOrNull() },
                        { it[sort.column].lowercase() },
                    ),
                )
                if (sort.descending) sorted.reversed() else sorted
            } ?: peopleRows
            Table(
                peopleShown,
                people,
                { people = it },
                sort = peopleSort,
                onSortChange = { peopleSort = it },
                gridLines = true,
                frozenColumns = 1,
            ) {
                column("Name", width = 160.dp) { it[0] }
                column("Age", width = 60.dp, align = Alignment.End, sortable = false) { it[1] }
                column("City", fill = 1f) { it[2] }
            }
            """.trimIndent(),
            body(translation),
        )
        assertTrue("import raven.compose.foundation.TableSort" in translation.code)
        assertEquals(emptyList(), translation.warnings.map { it.message })
    }

    @Test
    fun aTableOfSeveralRowsEditedInPlace() {
        val translation = translate(
            el(
                "Table", "Name" to "tasks", "SelectionMode" to "Multiple", "Selected" to "0",
                children = listOf(
                    el("Column", "Header" to "Task", "Editable" to "true"),
                    el("Column", "Header" to "Done", "Kind" to "Check"),
                    el("Column", "Header" to "Progress", "Kind" to "Progress"),
                    el("Row", text = "Write|1|45%"),
                ),
            ),
        )
        val code = body(translation)
        assertTrue("var tasks by remember { mutableStateOf(setOf(0)) }" in code, code)
        assertTrue("val tasksRows = remember {\n    mutableStateListOf<List<String>>(\n        listOf(\"Write\", \"1\", \"45%\"),\n    )\n}" in code, code)
        assertTrue("column(\"Task\", editable = true) { it[0] }" in code, code)
        assertTrue("column(\"Done\", editable = true, kind = TableColumnKind.Check) { it[1] }" in code, code)
        assertTrue("column(\"Progress\", kind = TableColumnKind.Progress) { it[2] }" in code, code)
        assertTrue(
            "onCellEdit = { row, column, text -> val edited = tasksShown[row]; " +
                "tasksRows[tasksRows.indexOfFirst { it === edited }] = edited.toMutableList().also { it[column] = text }; true }" in code,
            code,
        )
        assertTrue("import raven.compose.foundation.TableColumnKind" in translation.code)
        assertTrue("import androidx.compose.runtime.mutableStateListOf" in translation.code)
        assertEquals(emptyList(), translation.warnings.map { it.message })
    }

    @Test
    fun aTableOfColumnsWrittenAsOneAttribute() {
        val code = body(translate(el("Table", "Columns" to "A|B", "ShowHeader" to "false", children = listOf(el("Row", text = "1|2")))))
        assertTrue("column(\"A\") { it[0] }" in code && "column(\"B\") { it[1] }" in code, code)
        assertTrue("headerVisible = false" in code && "mutableStateOf(-1)" in code && "mutableStateOf<TableSort?>(null)" in code, code)
    }

    @Test
    fun aTileViewsAttributesBecomeItsParameters() {
        val translation = translate(
            el("TileView", "Name" to "swatches", "TileWidth" to "124", "IconSize" to "96", "Spacing" to "12", "Layout" to "Rows", "EmptyText" to "None", "DragType" to "swatch"),
        )
        assertEquals(
            """
            var swatches by remember { mutableStateOf(emptySet<Any>()) }
            // TODO(raven-xml): <TileView>'s items are the app's to give
            TileView( // raven-xml: DragType="swatch" left out
                items = emptyList<String>(),
                key = { it },
                selection = swatches,
                onSelectionChange = { swatches = it },
                tileSize = DpSize(124.dp, 112.dp),
                iconSize = 96.dp,
                spacing = 12.dp,
                layout = TileLayout.Rows,
                emptyText = "None",
            ) { TileContent(it) }
            """.trimIndent(),
            body(translation),
        )
        assertEquals(listOf("DragType=\"swatch\" has no equivalent on TileView"), translation.warnings.map { it.message })
    }

    @Test
    fun aTreeViewsExpandedItemsAreTheInitialExpandedSet() {
        val translation = translate(
            el(
                "TreeView", "Name" to "library",
                children = listOf(
                    el("Item", "Text" to "Listen now"),
                    el(
                        "Item", "Text" to "Playlists", "Expanded" to "true",
                        children = listOf(el("Item", "Text" to "Favourites"), el("Item", "Text" to "Focus", "Icon" to "raven:folder")),
                    ),
                ),
            ),
        )
        assertEquals(
            """
            var library by remember { mutableStateOf(emptySet<Any>()) }
            var libraryExpanded by remember { mutableStateOf(setOf<Any>("1")) }
            val libraryTexts = mapOf(
                "0" to "Listen now",
                "1" to "Playlists",
                "1.0" to "Favourites",
                "1.1" to "Focus",
            )
            val libraryChildren = mapOf(
                "1" to listOf("1.0", "1.1"),
            )
            TreeView(
                listOf("0", "1"),
                { libraryChildren[it].orEmpty() },
                { libraryTexts.getValue(it) },
                { it },
                library,
                { library = it },
                libraryExpanded,
                { libraryExpanded = it },
            )
            """.trimIndent(),
            body(translation),
        )
        assertEquals(listOf("Icon: an icon is a painter given through itemIcon"), translation.warnings.map { it.message })
    }

    @Test
    fun aCarouselIsAPagerOfItsChildren() {
        val translation = translate(
            el(
                "Carousel", "Name" to "pages", "Page" to "1", "Loop" to "true", "Autoplay" to "5", "Arrows" to "false", "OnChanged" to "carousel.changed",
                children = listOf(el("Label", text = "One"), el("Label", text = "Two")),
            ),
        )
        assertEquals(
            """
            val pagesState = rememberPagerState(initialPage = 1) { 2 }
            HorizontalPager(pagesState, loop = true, arrows = false, autoplay = 5.seconds) { page -> // raven-xml: OnChanged: the page shown is pagesState.currentPage, which a LaunchedEffect can follow left out
                when (page) {
                    0 -> {
                        Text("One", modifier = Modifier.fillMaxSize())
                    }
                    1 -> {
                        Text("Two", modifier = Modifier.fillMaxSize())
                    }
                }
            }
            """.trimIndent(),
            body(translation),
        )
        assertTrue("import kotlin.time.Duration.Companion.seconds" in translation.code)
        assertTrue("VerticalPager(" in body(translate(el("Carousel", "Orientation" to "Vertical"))))
    }

    @Test
    fun aToastIsASnackbarHost() {
        val translation = translate(
            el("Toast", "Name" to "toast", "Queue" to "Stack", "MaxVisible" to "2", "Text" to "Saved", "Kind" to "Success", "ActionText" to "Undo"),
        )
        assertEquals(
            """
            val toastState = remember { SnackbarHostState() }
            // raven-xml: the app shows its messages with toastState.showSnackbar(message, actionLabel, kind)
            LaunchedEffect(toastState) { toastState.showSnackbar("Saved", actionLabel = "Undo", kind = SnackbarKind.Success, duration = SnackbarDuration.Short) }
            SnackbarHost(toastState, maxVisible = 2)
            """.trimIndent(),
            body(translation),
        )
        assertTrue("import androidx.compose.runtime.LaunchedEffect" in translation.code)
        val plain = translate(el("Toast", "Queue" to "Replace"))
        assertTrue("SnackbarHost(snackbarState)" in body(plain), body(plain))
        assertEquals(listOf("Queue: messages wait their turn; cancelling the earlier showSnackbar replaces it"), plain.warnings.map { it.message })
    }

    @Test
    fun aPlotWithSeriesAScatterAndADragLine() {
        val translation = translate(
            el(
                "Plot", "Name" to "readings", "Title" to "Readings", "XLabel" to "week", "YLabel" to "value", "Legend" to "TopLeft", "XFormat" to "%.0f",
                "Y2Label" to "temperature",
                children = listOf(
                    el("Series", "Name" to "Sensor A", "Marker" to "Circle", "LineWidth" to "2", "X" to "1 2 3", "Y" to "12.1 13.4 15.2"),
                    el("Scatter", "Name" to "Spot checks", "Marker" to "Diamond", "MarkerSize" to "5", "Points" to "2.5,14.8 4.2,18.9", "Axis" to "Y2"),
                    el("DragLine", "Axis" to "Y", "Value" to "25", "Label" to "limit", "Color" to "#E5484D"),
                ),
            ),
        )
        assertEquals(
            """
            val readingsY0 = remember { doubleArrayOf(12.1, 13.4, 15.2) }
            val readingsX0 = remember { doubleArrayOf(1.0, 2.0, 3.0) }
            val readingsY1 = remember { doubleArrayOf(14.8, 18.9) }
            val readingsX1 = remember { doubleArrayOf(2.5, 4.2) }
            var readingsLine0 by remember { mutableStateOf(25.0) }
            Plot(
                title = "Readings",
                xAxis = PlotAxis(label = "week", format = "%.0f"),
                yAxis = PlotAxis(label = "value"),
                y2Axis = PlotAxis(label = "temperature", grid = false),
                legend = PlotLegend.TopLeft,
            ) {
                series(0, readingsY0, x = readingsX0, name = "Sensor A", lineWidth = 2f, marker = PlotMarker.Circle)
                series(1, readingsY1, x = readingsX1, name = "Spot checks", line = PlotLine.None, marker = PlotMarker.Diamond, markerSize = 5f, axes = PlotAxes.XY2)
                dragLine("line0", PlotAxisId.Y, readingsLine0, { readingsLine0 = it }, label = "limit", color = Color(0xFFE5484D))
            }
            """.trimIndent(),
            body(translation),
        )
        assertEquals(emptyList(), translation.warnings)
        val empty = body(translate(el("Plot", "Name" to "stream", "YScale" to "SymLog", "YLinearThreshold" to "10")))
        assertTrue("yAxis = PlotAxis(scale = PlotScale.Symlog, linearThreshold = 10.0)" in empty, empty)
        assertTrue("// raven-xml: the app gives the plot its series and drag lines" in empty, empty)
    }

    @Test
    fun aNodeGraphWithTypesNodesPinsWidgetsAndLinks() {
        val translation = translate(
            el(
                "NodeGraph", "Name" to "graph", "Preset" to "Blueprint", "Flow" to "true",
                children = listOf(
                    el("Type", "Name" to "number", "Color" to "#30A46C", "Shape" to "Diamond"),
                    el(
                        "Node", "Name" to "noise", "Title" to "Noise", "X" to "40", "Y" to "60", "Color" to "#FF9F0A", "Selected" to "true",
                        children = listOf(
                            el("Input", "Name" to "scale", "Label" to "Scale", "Type" to "number"),
                            el("Output", "Name" to "value", "Label" to "Value", "Type" to "number"),
                            el("Slider", "Value" to "0.4"),
                        ),
                    ),
                    el(
                        "Node", "Name" to "blend", "Title" to "Blend", "X" to "320", "Y" to "90", "Badge" to "2",
                        children = listOf(el("Input", "Name" to "a", "Label" to "A", "Type" to "number", "Multiple" to "true")),
                    ),
                    el("Link", "From" to "noise.Value", "To" to "blend.a"),
                    el("Link", "From" to "noise.nothing", "To" to "blend.a"),
                ),
            ),
        )
        val body = body(translation)
        assertTrue(
            "var graphNodes by remember { mutableStateOf(listOf(GraphNode(\"noise\", \"Noise\", Offset(40f, 60f), inputs = listOf(GraphPin(\"scale\", \"Scale\", type = \"number\")), " +
                "outputs = listOf(GraphPin(\"value\", \"Value\", type = \"number\")), color = Color(0xFFFF9F0A)), " +
                "GraphNode(\"blend\", \"Blend\", Offset(320f, 90f), inputs = listOf(GraphPin(\"a\", \"A\", type = \"number\", multiple = true)), badge = \"2\"))) }" in body,
            body,
        )
        assertTrue("var graphLinks by remember { mutableStateOf(listOf(GraphLink(PinRef(\"noise\", \"value\"), PinRef(\"blend\", \"a\")))) }" in body, body)
        assertTrue("var graphSelection by remember { mutableStateOf(setOf<Any>(\"noise\")) }" in body, body)
        assertTrue("preset = NodeGraphPreset.Blueprint" in body, body)
        assertTrue("pinTypes = mapOf(\"number\" to PinType(color = Color(0xFF30A46C), shape = PinShape.Diamond))" in body, body)
        assertTrue("flow = true" in body, body)
        assertTrue("onNodeMove = { key, at -> graphNodes = graphNodes.map { if (it.key == key) it.copy(position = at) else it } }" in body, body)
        assertTrue(") { node ->\n    when (node.key) {\n        \"noise\" -> {\n            Slider(" in body, body)
        assertEquals(1, translation.warnings.size, translation.warnings.toString())
        assertTrue("noise.nothing" in translation.warnings.single().toString(), translation.warnings.toString())
    }

    @Test
    fun aTimelineWithTracksClipsKeysAndMarkers() {
        val translation = translate(
            el(
                "Timeline", "Name" to "sequence", "Duration" to "12", "FrameRate" to "24", "Time" to "2", "Loop" to "true", "HeaderWidth" to "120",
                children = listOf(
                    el(
                        "Track", "Name" to "Camera", "Color" to "#0A84FF",
                        children = listOf(el("Clip", "Start" to "0", "Length" to "3.5", "Label" to "Wide shot"), el("Clip", "Start" to "4", "End" to "6", "Label" to "Close up", "Color" to "#FF9F0A")),
                    ),
                    el("Track", "Name" to "Opacity", "Muted" to "true", children = listOf(el("Key", "Time" to "1"), el("Key", "Time" to "2.5", "Label" to "Land"))),
                    el("Marker", "Time" to "6", "Label" to "Drop", "Color" to "#FF9F0A"),
                ),
            ),
        )
        val body = body(translation)
        assertTrue(
            "var sequenceTracks by remember { mutableStateOf(listOf(TimelineTrack(0, \"Camera\", color = Color(0xFF0A84FF), items = listOf(" +
                "TimelineItem.Clip(\"item0\", 0.0, 3.5, label = \"Wide shot\"), TimelineItem.Clip(\"item1\", 4.0, 2.0, label = \"Close up\", color = Color(0xFFFF9F0A)))), " +
                "TimelineTrack(1, \"Opacity\", muted = true, items = listOf(TimelineItem.Key(\"item2\", 1.0), TimelineItem.Key(\"item3\", 2.5, label = \"Land\"))))) }" in body,
            body,
        )
        assertTrue("var sequenceMarkers by remember { mutableStateOf(listOf(TimelineMarker(\"item4\", 6.0, label = \"Drop\", color = Color(0xFFFF9F0A)))) }" in body, body)
        assertTrue("val sequenceState = rememberTimelineState(2.0)" in body, body)
        assertTrue("LaunchedEffect(sequenceState) { sequenceState.loop = true }" in body, body)
        assertTrue("duration = 12.0" in body && "frameRate = 24.0" in body && "headerWidth = 120.dp" in body, body)
        assertTrue("state = sequenceState" in body && "markers = sequenceMarkers" in body, body)
        assertEquals(emptyList(), translation.warnings)
    }

    @Test
    fun aBlockEditorWithKindsAndCategories() {
        val translation = translate(
            el(
                "BlockEditor", "Name" to "turtle", "Palette" to "false",
                children = listOf(
                    el("Kind", "Name" to "start", "Label" to "when started", "Shape" to "Hat", "Category" to "Events"),
                    el("Block", "Name" to "move", "Label" to "move %n{10}", "Category" to "Motion"),
                    el("Category", "Name" to "Motion", "Color" to "#4C97FF"),
                ),
            ),
        )
        val body = body(translation)
        assertTrue("var turtleProgram by remember { mutableStateOf(\"\") }" in body, body)
        assertTrue(
            "kinds = listOf(BlockKind(\"start\", \"when started\", shape = BlockShape.Hat, category = \"Events\"), BlockKind(\"move\", \"move %n{10}\", category = \"Motion\"))" in body,
            body,
        )
        assertTrue("categoryColors = mapOf(\"Motion\" to Color(0xFF4C97FF))" in body && "palette = false" in body, body)
        assertEquals(emptyList(), translation.warnings)
    }

    @Test
    fun aMapViewWithItsCameraMarkersAndTiles() {
        val translation = translate(
            el(
                "VBox",
                children = listOf(
                    el(
                        "MapView", "Name" to "map", "Latitude" to "25", "Longitude" to "10", "Zoom" to "2", "MinZoom" to "1", "MaxZoom" to "16",
                        "Attribution" to "Tiles drawn here",
                        children = listOf(
                            el("Marker", "Latitude" to "51.5074", "Longitude" to "-0.1278", "Label" to "London"),
                            el("Marker", "Latitude" to "-22.9068", "Longitude" to "-43.1729", "Label" to "Rio de Janeiro", "Color" to "#2E9E5B"),
                        ),
                    ),
                    el("TileMap", "TilePath" to "tiles/{z}/{x}/{y}.png", "TileSize" to "512"),
                ),
            ),
        )
        assertEquals(
            """
            val mapState = rememberMapViewState(25.0, 10.0, 2.0)
            val mapMarkers = remember {
                listOf(
                    MapMarker(0, 51.5074, -0.1278, "London"),
                    MapMarker(1, -22.9068, -43.1729, "Rio de Janeiro", color = Color(0xFF2E9E5B)),
                )
            }
            val mapState2 = rememberMapViewState(0.0, 0.0, 2.0)
            Column {
                // TODO(raven-xml): the map's tiles: a TileSource giving each z/x/y tile's PNG or JPEG bytes
                MapView(
                    remember { object : TileSource { override suspend fun tile(z: Int, x: Int, y: Int): ByteArray? = null } },
                    modifier = Modifier.fillMaxWidth(),
                    state = mapState,
                    markers = mapMarkers,
                    attribution = "Tiles drawn here",
                    zoomRange = 1.0..16.0,
                )
                MapView(
                    TileSource.files("tiles/{z}/{x}/{y}.png"),
                    modifier = Modifier.fillMaxWidth(),
                    state = mapState2,
                    tileSize = 512,
                )
            }
            """.trimIndent(),
            body(translation),
        )
        assertEquals(emptyList(), translation.warnings)
    }

    @Test
    fun vectorMapsFromFilesAndWithout() {
        val Q = "\"\"\""
        val translation = translate(
            el(
                "VBox",
                children = listOf(
                    el(
                        "VectorMap", "Name" to "city", "Style" to "styles/liberty.json", "Source" to "openmaptiles", "Sprite" to "styles/sprite",
                        "TilePath" to "tiles/{z}/{x}/{y}.pbf", "MinTileZoom" to "12", "MaxTileZoom" to "14",
                        "Latitude" to "41.88", "Longitude" to "-87.63", "Zoom" to "13", "MinZoom" to "3", "MaxZoom" to "17",
                        "Attribution" to "© OpenStreetMap", "Slot.Fill" to "1",
                        children = listOf(el("Marker", "Latitude" to "41.8781", "Longitude" to "-87.6298", "Label" to "Chicago", "Color" to "#E04040")),
                    ),
                    el("VectorMap", "TilePath" to "tiles/{z}/{x}/{y}.pbf"),
                ),
            ),
        )
        assertEquals(
            """
            val cityState = rememberVectorMapViewState(41.88, -87.63, 13.0)
            val cityStyle = remember { MapStyle.files("styles/liberty.json", source = "openmaptiles", sprite = "styles/sprite") }
            val cityMarkers = remember {
                listOf(
                    MapMarker(0, 41.8781, -87.6298, "Chicago", color = Color(0xFFE04040)),
                )
            }
            val mapState = rememberVectorMapViewState(0.0, 0.0, 2.0)
            val mapStyle = remember { MapStyle(${Q}{"version": 8, "sources": {}, "layers": []}${Q}) }
            Column {
                VectorMapView(
                    cityStyle,
                    TileSource.files("tiles/{z}/{x}/{y}.pbf", 12, 14),
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    state = cityState,
                    markers = cityMarkers,
                    attribution = "© OpenStreetMap",
                    zoomRange = 3.0..17.0,
                )
                // TODO(raven-xml): the map's style: MapStyle.files("style.json") or MapStyle(json), as Style names it in Raven
                VectorMapView(
                    mapStyle,
                    TileSource.files("tiles/{z}/{x}/{y}.pbf", 0, 14),
                    modifier = Modifier.fillMaxWidth(),
                    state = mapState,
                )
            }
            """.trimIndent(),
            body(translation),
        )
        assertEquals(listOf("a <VectorMap> without a Style draws nothing: its style is left to write"), translation.warnings.map { it.message })
    }

    @Test
    fun systemWebViewsFromAUrlAFileAndHtml() {
        val translation = translate(
            el(
                "VBox",
                children = listOf(
                    el("SystemWebView", "Url" to "https://example.org"),
                    el("SystemWebView", "Name" to "page", "Source" to "pages/welcome.html", "OnChanged" to "web.navigated"),
                    el("SystemWebView", "Html" to "<h1>Hello</h1>", "BaseUrl" to "file:///tmp/"),
                ),
            ),
        )
        assertEquals(
            """
            val webState = rememberWebViewState("https://example.org")
            val pageState = remember { WebViewState("about:blank").apply { loadFile("pages/welcome.html") } }
            val webState2 = rememberWebViewStateWithHtml("<h1>Hello</h1>", "file:///tmp/")
            Column {
                // raven-xml: what the page sends with window.raven.postMessage comes to onMessage
                WebView(webState, modifier = Modifier.fillMaxWidth())
                // raven-xml: what the page sends with window.raven.postMessage comes to onMessage
                WebView(pageState, modifier = Modifier.fillMaxWidth()) // raven-xml: OnChanged: the address is pageState.url, which the composition can follow left out
                // raven-xml: what the page sends with window.raven.postMessage comes to onMessage
                WebView(webState2, modifier = Modifier.fillMaxWidth())
            }
            """.trimIndent(),
            body(translation),
        )
        assertEquals(1, translation.warnings.size, "${translation.warnings}")
    }

    @Test
    fun diffViewsOfFilesTextsAndAPatch() {
        val translation = translate(
            el(
                "VBox",
                children = listOf(
                    el(
                        "DiffView", "Mode" to "Split", "LeftSource" to "old/main.c", "RightSource" to "new/main.c", "LeftName" to "v1",
                        "Context" to "All", "IgnoreWhitespace" to "Trailing",
                    ),
                    el(
                        "DiffView", "LeftName" to "Before", "RightName" to "After", "WordDiff" to "false", "Language" to "None",
                        children = listOf(el("Left", text = "\n    one\n    two\n"), el("Right", text = "\n    one\n    2\n")),
                    ),
                    el("DiffView", "Patch" to "--- a\n+++ b\n@@ -1 +1 @@\n-x\n+y\n", "IgnoreCase" to "true"),
                ),
            ),
        )
        assertEquals(
            """
            Column {
                DiffView(
                    DiffContent.Files("old/main.c", "new/main.c", leftName = "v1"),
                    modifier = Modifier.fillMaxWidth(),
                    mode = DiffMode.Split,
                    context = -1,
                    whitespace = DiffWhitespace.Trailing,
                )
                DiffView(
                    DiffContent.Texts("one\n    two", "one\n    2", leftName = "Before", rightName = "After"),
                    modifier = Modifier.fillMaxWidth(),
                    wordDiff = false,
                    language = "None",
                )
                DiffView(
                    DiffContent.Patch("--- a\n+++ b\n@@ -1 +1 @@\n-x\n+y\n"),
                    modifier = Modifier.fillMaxWidth(),
                    ignoreCase = true,
                )
            }
            """.trimIndent(),
            body(translation),
        )
        assertEquals(emptyList(), translation.warnings)
        val patchFile = translate(el("DiffView", "PatchSource" to "changes.patch"))
        assertEquals(1, patchFile.warnings.size)
        assertTrue("// TODO(raven-xml): PatchSource=\"changes.patch\": read the file into the patch" in body(patchFile), body(patchFile))
    }

    @Test
    fun aPdfViewWithItsPageFitAndPassword() {
        val translation = translate(
            el(
                "VBox",
                children = listOf(
                    el("PdfView", "Name" to "report", "Source" to "report.pdf", "Page" to "3", "Fit" to "Page", "Password" to "1234"),
                    el("PdfViewer", "Source" to "manual.pdf", "Zoom" to "1.5"),
                    el("PdfView", "Name" to "empty"),
                ),
            ),
        )
        assertEquals(
            """
            val reportState = rememberPdfViewState(initialPage = 2, fit = PdfFit.Page)
            val pdfState = rememberPdfViewState(fit = PdfFit.None, zoom = 1.5f)
            Column {
                PdfView(
                    PdfSource.File("report.pdf"),
                    modifier = Modifier.fillMaxWidth(),
                    state = reportState,
                    password = "1234",
                )
                PdfView(PdfSource.File("manual.pdf"), modifier = Modifier.fillMaxWidth(), state = pdfState)
                // raven-xml: the app gives the view its document
                PdfView(null, modifier = Modifier.fillMaxWidth())
            }
            """.trimIndent(),
            body(translation),
        )
        assertEquals(emptyList(), translation.warnings)
    }

    @Test
    fun chartsOfEachKind() {
        val translation = translate(
            el(
                "VBox",
                children = listOf(
                    el(
                        "Chart", "Name" to "browsers", "Kind" to "Donut", "Title" to "Sessions", "CenterCaption" to "sessions", "Selected" to "0",
                        children = listOf(el("Slice", "Label" to "Chrome", "Value" to "64.2"), el("Slice", "Label" to "Safari", "Value" to "19", "Color" to "#ff9f0a")),
                    ),
                    el(
                        "Chart", "Name" to "cpu", "Kind" to "Gauge", "Min" to "0", "Max" to "100", "Value" to "27.5", "Format" to "%.0f%%",
                        children = listOf(el("Band", "From" to "0", "To" to "60"), el("Band", "From" to "60", "To" to "100", "Color" to "#E5484D")),
                    ),
                    el(
                        "Chart", "Name" to "activity", "Kind" to "Heatmap", "ColumnLabels" to "am|pm",
                        children = listOf(el("Row", "Label" to "Mon", "Values" to "1 4"), el("Row", "Label" to "Tue", text = "2 0")),
                    ),
                    el("Chart", "Name" to "spark", "Kind" to "Sparkline", "Values" to "3 5 4.5", "Fill" to "false", "Color" to "#14B8A6"),
                ),
            ),
        )
        assertEquals(
            """
            val browsersSlices = remember { listOf(PieSlice("Chrome", 64.2), PieSlice("Safari", 19.0, Color(0xFFFF9F0A))) }
            var browsersSelected by remember { mutableStateOf<Int?>(0) }
            val cpuBands = remember { listOf(GaugeBand(0.0, 60.0), GaugeBand(60.0, 100.0, Color(0xFFE5484D))) }
            val activityValues = remember { listOf(doubleArrayOf(1.0, 4.0), doubleArrayOf(2.0, 0.0)) }
            val sparkValues = remember { doubleArrayOf(3.0, 5.0, 4.5) }
            Column {
                PieChart(
                    browsersSlices,
                    modifier = Modifier.fillMaxWidth(),
                    selectedSlice = browsersSelected,
                    onSelectedSliceChange = { browsersSelected = it },
                    hole = 0.62f,
                    centerCaption = "sessions",
                    title = "Sessions",
                )
                Gauge(27.5, modifier = Modifier.fillMaxWidth(), bands = cpuBands, format = "%.0f%%")
                Heatmap(
                    activityValues,
                    modifier = Modifier.fillMaxWidth(),
                    rowLabels = listOf("Mon", "Tue"),
                    columnLabels = listOf("am", "pm"),
                )
                Sparkline(
                    sparkValues,
                    modifier = Modifier.fillMaxWidth(),
                    lastPointMarker = true,
                    color = Color(0xFF14B8A6),
                )
            }
            """.trimIndent(),
            body(translation),
        )
        assertEquals(emptyList(), translation.warnings)
    }

    @Test
    fun aTextInputsPasswordMaxLengthAndActionAreTranslated() {
        val translation = translate(el("TextInput", "Password" to "true", "MaxLength" to "20", "OnCommitted" to "login.submit"))
        val code = translation.code
        assertTrue("visualTransformation = PasswordVisualTransformation()" in code, code)
        assertTrue("keyboardActions = KeyboardActions(onDone = { /* login.submit */ })" in code, code)
        assertTrue("maxLength = 20" in code, code)
        assertTrue("import raven.compose.ui.text.input.PasswordVisualTransformation" in code, code)
        assertTrue("import raven.compose.foundation.text.KeyboardActions" in code, code)
        assertEquals(emptyList(), translation.warnings.map { it.toString() }, "nothing left without an equivalent")
    }

    @Test
    fun anyActionNameOfATextInputIsItsEnter() {
        // Raven fires a text input's action on Enter, whichever name the XML gives it.
        for (name in listOf("Action", "OnChanged", "OnCommitted")) {
            val code = translate(el("TextInput", name to "go")).code
            assertTrue("keyboardActions = KeyboardActions(onDone = { /* go */ })" in code, code)
        }
    }

    @Test
    fun noPasswordAndNoLimitEmitNothing() {
        val code = translate(el("TextInput", "Password" to "false", "MaxLength" to "0")).code
        assertTrue("visualTransformation" !in code && "maxLength" !in code, code)
    }

    @Test
    fun aNegativeMaxLengthIsAWarning() {
        val translation = translate(el("TextInput", "MaxLength" to "-3", line = 5))
        assertTrue("maxLength" !in translation.code, translation.code)
        assertEquals(listOf("line 5: MaxLength=\"-3\": negative, so there is no limit"), translation.warnings.map { it.toString() })
    }

    @Test
    fun aSliderStepThatDoesntDivideTheRangeIsAWarning() {
        val translation = translate(el("Slider", "Max" to "10", "Step" to "3", line = 4))
        assertTrue("steps =" !in translation.code)
        assertEquals(
            listOf("line 4: Step=\"3\" doesn't divide the range into steps Slider can count; it slides freely"),
            translation.warnings.map { it.toString() },
        )
    }

    @Test
    fun whatXmlLeavesToFillIsFilledExplicitly() {
        assertEquals(
            """
            Box {
                Column(Modifier.fillMaxSize()) {
                    Text("fills across", modifier = Modifier.fillMaxWidth())
                    Text("centred", modifier = Modifier.align(Alignment.CenterHorizontally))
                    Spacer(Modifier.fillMaxWidth().weight(1f))
                }
                Row(Modifier.align(Alignment.BottomStart).fillMaxWidth()) {
                    Text("fills down", modifier = Modifier.fillMaxHeight())
                    Text("at the bottom", modifier = Modifier.align(Alignment.Bottom).weight(2f))
                }
                HorizontalSplitter(Modifier.align(Alignment.Center)) {
                    Text("pane")
                    Text("wider pane", modifier = Modifier.weight(3f))
                }
                VerticalScroll(Modifier.fillMaxSize()) {
                    Text("scrolls", modifier = Modifier.fillMaxWidth())
                }
            }
            """.trimIndent(),
            body(
                el(
                    "Overlay",
                    children = listOf(
                        el(
                            "VBox",
                            children = listOf(
                                el("Label", text = "fills across"),
                                el("Label", "Slot.HAlign" to "Center", text = "centred"),
                                el("Spacer", "Slot.Fill" to "1"),
                            ),
                        ),
                        el(
                            "HBox", "Slot.VAlign" to "Bottom",
                            children = listOf(
                                el("Label", text = "fills down"),
                                el("Label", "Slot.VAlign" to "Bottom", "Slot.Fill" to "2", text = "at the bottom"),
                            ),
                        ),
                        el(
                            "Splitter", "Slot.HAlign" to "Center", "Slot.VAlign" to "Center",
                            children = listOf(el("Label", text = "pane"), el("Label", "Slot.Fill" to "3", text = "wider pane")),
                        ),
                        // (a ScrollBox stacks its children each at its own size: Slot.Fill does nothing)
                        el("ScrollBox", children = listOf(el("Label", "Slot.Fill" to "1", text = "scrolls"))),
                    ),
                ),
            ),
        )
    }

    @Test
    fun windowContentThatDoesntFillIsAlignedInABox() {
        val code = translate(el("Window", children = listOf(el("Label", "Slot.HAlign" to "Center", "Slot.VAlign" to "Center", text = "Hi")))).code
        assertTrue(
            """
                Box(Modifier.fillMaxSize()) {
                    Text("Hi", modifier = Modifier.align(Alignment.Center))
                }
            """.trimIndent().prependIndent("    ") in code,
            code,
        )
        assertTrue("fun main() = singleWindowApplication {\n    TranslatedUi()\n}" in code, code)
    }

    @Test
    fun aWindowSizeBecomesItsStateAndASideLeftOutKeepsTheDefault() {
        val code = translate(el("Window", "Width" to "640", children = listOf(el("Label", text = "Hi")))).code
        assertTrue("fun main() = singleWindowApplication(state = WindowState(size = DpSize(640.dp, Dp.Unspecified))) {" in code, code)
        assertTrue("import raven.compose.ui.unit.Dp\nimport raven.compose.ui.unit.DpSize\n" in code, code)
    }

    @Test
    fun paddingSizesAndLimitsBecomeModifiers() {
        assertEquals(
            """
            Column {
                Text("a", modifier = Modifier.fillMaxWidth().padding(8.dp))
                Text("b", modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp))
                Text(
                    "c",
                    modifier = Modifier.fillMaxWidth().padding(start = 1.dp, top = 2.dp, end = 3.dp, bottom = 4.dp),
                )
                Text("d", modifier = Modifier.fillMaxWidth().size(120.dp, 0.5.dp))
                Text(
                    "e",
                    modifier = Modifier.fillMaxWidth().width(120.dp).widthIn(min = 40.dp, max = 300.dp),
                )
                Text("f", modifier = Modifier.fillMaxWidth().heightIn(min = 20.dp).tooltip("Help"))
            }
            """.trimIndent(),
            body(
                el(
                    "VBox",
                    children = listOf(
                        el("Label", "Slot.Padding" to "8", text = "a"),
                        el("Label", "Slot.Padding" to "8, 4", text = "b"),
                        el("Label", "Slot.Padding" to "1,2,3,4", text = "c"),
                        el("Label", "Width" to "120", "Height" to "0.5", text = "d"),
                        el("Label", "Width" to "120", "MinWidth" to "40", "MaxWidth" to "300", text = "e"),
                        el("Label", "MinHeight" to "20", "Tooltip" to "Help", text = "f"),
                    ),
                ),
            ),
        )
    }

    @Test
    fun stateNamesComeFromNameOrAreNumbered() {
        val body = body(
            el(
                "HBox",
                children = listOf(
                    el("TextInput", "Name" to "file-path"),
                    el("TextInput", "Name" to "file path"),
                    el("TextInput"),
                    el("TextInput"),
                    el("TextInput", "Name" to "class"),
                    el("TextInput", "Name" to "2nd"),
                ),
            ),
        )
        assertEquals(
            listOf("filePath", "filePath2", "textField1", "textField2", "`class`", "v2nd"),
            body.lines().filter { it.startsWith("var ") }.map { it.removePrefix("var ").substringBefore(" by") },
        )
    }

    @Test
    fun whatHasNoEquivalentIsKeptAsATodoOrAComment() {
        // (outside a <Widget> or a loop, braces are ordinary characters, as in Raven)
        val translation = translate(
            el(
                "VBox", line = 1,
                children = listOf(
                    el("ListView", "Items" to "A|B", line = 2, children = listOf(el("Item", line = 3))),
                    el("Label", "Wrap" to "true", "Color" to "#F00", text = "a", line = 4),
                    el("Label", "Text" to "{Title}", line = 5),
                    el("Include", "Source" to "part.xml", line = 6),
                    el("Box", line = 7),
                ),
            ),
        )
        assertEquals(
            """
            Column {
                // TODO(raven-xml): <ListView> has no composable yet
                Text("a", modifier = Modifier.fillMaxWidth()) // raven-xml: Wrap="true"; Color="#F00" left out
                Text("{Title}", modifier = Modifier.fillMaxWidth())
                // TODO(raven-xml): <Include Source="part.xml"> isn't translated: the file isn't read
                // TODO(raven-xml): <Box> has no composable yet
            }
            """.trimIndent(),
            body(translation),
        )
        assertEquals(
            listOf(
                "line 2: <ListView> has no composable yet",
                "line 4: Wrap=\"true\" has no equivalent on Text",
                "line 4: Color=\"#F00\" has no equivalent on Text",
                "line 6: <Include Source=\"part.xml\"> isn't translated: the file isn't read",
                "line 7: <Box> has no composable yet",
            ),
            translation.warnings.map { it.toString() },
        )
    }

    @Test
    fun anInvalidValueIsAWarning() {
        val translation = translate(el("VBox", children = listOf(el("Label", "Width" to "wide", "Slot.HAlign" to "Middle", text = "a", line = 3))))
        assertEquals(
            listOf(
                "line 3: Slot.HAlign=\"Middle\": not one of fill, left, center, right",
                "line 3: Width=\"wide\": not a number",
            ),
            translation.warnings.map { it.toString() },
        )
    }

    @Test
    fun commentsAreKept() {
        assertEquals(
            """
            Column {
                // the header
                // two lines
                Text("a", modifier = Modifier.fillMaxWidth())
            }
            """.trimIndent(),
            body(el("VBox", children = listOf(XmlElement("", text = " the header\n   two lines "), el("Label", text = "a")))),
        )
    }

    @Test
    fun aWidgetRootHasNoMainAndNoImplicitFill() {
        val translation = translate(el("HBox", "Slot.HAlign" to "Center", line = 1, children = listOf(el("Separator", "Orientation" to "Vertical"))))
        assertFalse("fun main" in translation.code)
        assertEquals(
            """
            Row {
                VerticalDivider(Modifier.fillMaxHeight())
            }
            """.trimIndent(),
            body(translation),
        )
        assertEquals(listOf("line 1: the root's slot has no parent to place it; Slot attributes are left out"), translation.warnings.map { it.toString() })
    }

    @Test
    fun onlyWhatIsUsedIsImported() {
        assertEquals(
            "import androidx.compose.runtime.Composable\nimport raven.compose.foundation.HorizontalDivider\n",
            translate(el("Separator")).code.substringBefore("\n@Composable"),
        )
    }

    private fun el(
        tag: String,
        vararg attributes: Pair<String, String>,
        text: String = "",
        line: Int = 0,
        children: List<XmlElement> = emptyList(),
    ) = XmlElement(tag, mapOf(*attributes), text, line, children)

    /** The body of `TranslatedUi()`, unindented. */
    private fun body(root: XmlElement): String = body(translate(root))

    private fun body(translation: Translation): String =
        translation.code.substringAfter("fun TranslatedUi() {\n").substringBefore("\n}\n").trimIndent()
}
