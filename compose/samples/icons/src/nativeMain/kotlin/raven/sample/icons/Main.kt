package raven.sample.icons

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import raven.compose.foundation.Button
import raven.compose.foundation.Checkbox
import raven.compose.foundation.ComboBox
import raven.compose.foundation.Icon
import raven.compose.foundation.Image
import raven.compose.foundation.Surface
import raven.compose.foundation.Switch
import raven.compose.foundation.Text
import raven.compose.foundation.TextField
import raven.compose.foundation.clickable
import raven.compose.foundation.layout.Arrangement
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.foundation.layout.fillMaxWidth
import raven.compose.foundation.layout.padding
import raven.compose.foundation.layout.size
import raven.compose.foundation.layout.width
import raven.compose.foundation.lazy.grid.GridCells
import raven.compose.foundation.lazy.grid.GridItemSpan
import raven.compose.foundation.lazy.grid.LazyVerticalGrid
import raven.compose.foundation.lazy.grid.items
import raven.compose.material.icons.Icons
import raven.compose.material.icons.filled.Add
import raven.compose.material.icons.filled.Clear
import raven.compose.material.icons.filled.Delete
import raven.compose.material.icons.filled.Favorite
import raven.compose.material.icons.filled.Search
import raven.compose.material.icons.filled.Star
import raven.compose.ui.Alignment
import raven.compose.ui.Modifier
import raven.compose.ui.Window
import raven.compose.ui.application
import raven.compose.ui.focus.FocusRequester
import raven.compose.ui.focus.focusRequester
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.RoundedCornerShape
import raven.compose.ui.graphics.vector.ImageVector
import raven.compose.ui.input.key.Key
import raven.compose.ui.input.key.KeyEventType
import raven.compose.ui.input.key.onKeyEvent
import raven.compose.ui.platform.LocalLayoutDirection
import raven.compose.ui.rememberWindowState
import raven.compose.ui.testTag
import raven.compose.ui.unit.Dp
import raven.compose.ui.unit.DpSize
import raven.compose.ui.unit.LayoutDirection
import raven.compose.ui.unit.dp
import raven.compose.ui.unit.sp
import raven.compose.ui.theme.RavenTheme
import raven.compose.ui.text.font.FontWeight
import raven.compose.ui.graphics.BorderStroke
import raven.compose.foundation.HorizontalDivider

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Material icons",
        state = rememberWindowState(size = DpSize(900.dp, 680.dp)),
    ) {
        IconGallery()
    }
}

/** The five styles the bundled icons come in. */
enum class IconStyle { Filled, Outlined, Rounded, Sharp, TwoTone }

/** The sizes the gallery shows icons at: Material's common ones, and a large one where blurring would show. */
val iconSizes: List<Dp> = listOf(18.dp, 24.dp, 36.dp, 48.dp, 96.dp)

/** The two bundled sets: compose-raven-material-icons-core's, and -extended's. */
enum class IconSet { Core, Extended }

/** Every icon of both sets, by name: what the gallery shows, from the generated catalog. */
internal val catalog: List<IconEntry> = (coreCatalog + extendedCatalog).sortedWith(compareBy({ it.name.lowercase() }, { it.name }))

/** One icon: its Kotlin name, its file stem, its set, whether it mirrors right to left, and its getter in each style. */
class IconEntry(val name: String, val stem: String, val set: IconSet, val autoMirrored: Boolean, private val getter: (IconStyle) -> ImageVector) {
    fun icon(style: IconStyle): ImageVector = getter(style)

    /** Whether [query] is part of the name or the stem, in any case: `arrow` and `arrow_back` both find ArrowBack. */
    fun matches(query: String): Boolean = query.isBlank() || name.contains(query.trim(), ignoreCase = true) || stem.contains(query.trim(), ignoreCase = true)
}

/**
 * The gallery: a search field, the sets shown, the style, the size and right to left over a grid
 * of every icon of the sets, the AutoMirrored ones first. The arguments are where it starts, for
 * previews and tests.
 */
@Composable
fun IconGallery(
    initialQuery: String = "",
    initialSets: Set<IconSet> = IconSet.entries.toSet(),
    initialStyle: IconStyle = IconStyle.Filled,
    initialSize: Dp = 24.dp,
    initialRtl: Boolean = false,
) {
    var query by remember { mutableStateOf(initialQuery) }
    var sets by remember { mutableStateOf(initialSets) }
    var style by remember { mutableStateOf(initialStyle) }
    var size by remember { mutableStateOf(initialSize) }
    var rtl by remember { mutableStateOf(initialRtl) }
    val search = remember { FocusRequester() }
    LaunchedEffect(Unit) { search.requestFocus() }

    val inSets = catalog.filter { it.set in sets }
    val shown = inSets.filter { it.matches(query) }
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InUse()
        HorizontalDivider()
        Heading("All icons", "${shown.size} of ${inSets.size} names, in the style and size chosen", Modifier.testTag("all-heading"))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextField(
                query,
                { query = it },
                Modifier.width(260.dp).testTag("search").focusRequester(search).onKeyEvent {
                    if (it.type == KeyEventType.KeyDown && it.key == Key.Escape && query.isNotEmpty()) {
                        query = ""
                        true
                    } else {
                        false
                    }
                },
                placeholder = "Search icons",
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = if (query.isEmpty()) {
                    null
                } else {
                    { Icon(Icons.Filled.Clear, "Clear the search", Modifier.testTag("clear").clickable { query = "" }) }
                },
            )
            for (set in IconSet.entries) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Checkbox(set in sets, { sets = if (it) sets + set else sets - set }, Modifier.testTag("set-${set.name.lowercase()}"))
                    Text("${set.name} (${catalog.count { it.set == set }})")
                }
            }
            ComboBox(IconStyle.entries.map { it.name }, style.ordinal, { style = IconStyle.entries[it] }, Modifier.testTag("style"))
            ComboBox(iconSizes.map { "${it.value.toInt()} dp" }, iconSizes.indexOf(size), { size = iconSizes[it] }, Modifier.testTag("size"))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Switch(rtl, { rtl = it }, Modifier.testTag("rtl"))
                Text("Right to left")
            }
        }
        CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            IconGrid(shown, style, size, query, sets)
        }
    }
}

/** A section's title, and a line under it saying what the section is. */
@Composable
private fun Heading(title: String, caption: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text(caption, color = RavenTheme.colors.textPlaceholder)
    }
}

/**
 * Icons as apps use them, in a panel of their own apart from the gallery: tinted, following a
 * surface's content colour, in buttons, and as an image in its own black, each captioned.
 */
@Composable
private fun InUse() {
    Surface(
        Modifier.fillMaxWidth().testTag("in-use"),
        shape = RoundedCornerShape(8.dp),
        color = RavenTheme.colors.panel,
        border = BorderStroke(1.dp, RavenTheme.colors.border),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Heading("Icons in use", "The same icons as an app shows them: each example says what it shows")
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Example("Tinted red") {
                    Icon(Icons.Filled.Star, "A red star", Modifier.testTag("tinted"), tint = Color(0xFFE53935))
                }
                Example("A surface's content colour") {
                    Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFF283593), contentColor = Color(0xFFFFF59D)) {
                        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Favorite, null, Modifier.testTag("content-colour"))
                            Text("Liked")
                        }
                    }
                }
                Example("In a button") {
                    Button(onClick = {}, Modifier.testTag("add")) {
                        Icon(Icons.Filled.Add, null)
                        Text("Add")
                    }
                }
                Example("In a disabled button") {
                    Button(onClick = {}, Modifier.testTag("delete"), enabled = false) {
                        Icon(Icons.Filled.Delete, null)
                        Text("Delete")
                    }
                }
                Example("As an Image, its own black") {
                    Image(Icons.Filled.Star, "A black star", Modifier.testTag("image"))
                }
            }
        }
    }
}

/** One example of [InUse], its [caption] under it. */
@Composable
private fun Example(caption: String, content: @Composable () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        content()
        Text(caption, color = RavenTheme.colors.textPlaceholder)
    }
}

@Composable
private fun IconGrid(shown: List<IconEntry>, style: IconStyle, size: Dp, query: String, sets: Set<IconSet>) {
    if (sets.isEmpty()) {
        Text("Choose Core or Extended to show their icons", Modifier.testTag("no-sets"))
        return
    }
    if (shown.isEmpty()) {
        Text("No icons match '${query.trim()}'", Modifier.testTag("no-match"))
        return
    }
    val (mirrored, others) = shown.partition { it.autoMirrored }
    LazyVerticalGrid(
        GridCells.Adaptive(size + 96.dp),
        Modifier.fillMaxSize().testTag("grid"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (mirrored.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) { Text("AutoMirrored.${style.name}", Modifier.testTag("mirrored-heading")) }
            items(mirrored, key = { "mirrored-${it.name}" }) { IconCell(it, style, size) }
        }
        if (others.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) { Text(style.name) }
            items(others, key = { it.name }) { IconCell(it, style, size) }
        }
    }
}

@Composable
private fun IconCell(entry: IconEntry, style: IconStyle, size: Dp) {
    Column(Modifier.fillMaxWidth().padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(entry.icon(style), entry.name, Modifier.size(size).testTag("icon-${entry.name}"))
        Text(entry.name)
    }
}
