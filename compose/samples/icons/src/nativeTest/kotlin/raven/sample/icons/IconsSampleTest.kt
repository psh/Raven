@file:OptIn(InternalComposeRavenApi::class)

package raven.sample.icons

import kotlinx.cinterop.toKString
import platform.posix.getenv
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.input.key.Key
import raven.compose.ui.input.key.KeyShortcut
import raven.compose.ui.test.renderPreview
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The icons gallery: search, the sets, style, size and right to left over the bundled core and extended icons. */
class IconsSampleTest {
    @Test
    fun theCatalogIsBothSets() {
        assertEquals(49, catalog.count { it.set == IconSet.Core })
        assertEquals(2083, catalog.count { it.set == IconSet.Extended })
        assertEquals(7, catalog.count { it.set == IconSet.Core && it.autoMirrored })
        assertEquals(138, catalog.count { it.set == IconSet.Extended && it.autoMirrored })
        assertEquals(catalog.size, catalog.map { it.name }.toSet().size, "no name twice, AddChart and Addchart apart")
        for (entry in catalog) {
            for (style in IconStyle.entries) {
                val icon = entry.icon(style)
                val prefix = if (entry.autoMirrored) "AutoMirrored." else ""
                assertEquals("$prefix${style.name}.${entry.name}", icon.name)
                assertEquals(entry.autoMirrored, icon.autoMirror)
            }
        }
    }

    @Test
    fun theSearchFieldHasFocusAndFindsByNameOrStem() = runRavenTest {
        setContent { IconGallery(initialSets = setOf(IconSet.Core)) }
        onNodeWithTag("search").assertIsFocused()
        onNodeWithTag("icon-AccountBox").assertExists()
        onNodeWithTag("search").performTextInput("ARROW")
        onNodeWithTag("icon-ArrowBack").assertExists()
        onNodeWithTag("icon-ArrowDropDown").assertExists()
        onNodeWithTag("icon-Search").assertDoesNotExist()
        onNodeWithTag("mirrored-heading").assertExists()
        onNodeWithTag("search").performTextReplacement("drop_down")
        onNodeWithTag("icon-ArrowDropDown").assertExists()
        onNodeWithTag("icon-ArrowBack").assertDoesNotExist()
        onNodeWithTag("mirrored-heading").assertDoesNotExist()
    }

    @Test
    fun noMatchSaysSoAndClearingOrEscapeShowsEverything() = runRavenTest {
        setContent { IconGallery() }
        onNodeWithTag("clear").assertDoesNotExist()
        onNodeWithTag("search").performTextInput("zebra")
        onNodeWithTag("no-match").assertTextEquals("No icons match 'zebra'")
        onNodeWithTag("clear").performClick()
        onNodeWithText("2132 of 2132 names, in the style and size chosen").assertExists()
        onNodeWithTag("search").performTextInput("zebra")
        onNodeWithTag("search").performKeyPress(KeyShortcut(Key.Escape))
        onNodeWithText("2132 of 2132 names, in the style and size chosen").assertExists()
        onNodeWithTag("clear").assertDoesNotExist()
    }

    @Test
    fun theSizeAppliesToEveryIcon() = runRavenTest {
        setContent { IconGallery(initialSize = 96.dp) }
        // The first icon of the grid, the lazy grid composing only what is in view.
        val first = catalog.first { it.autoMirrored }.name
        val rect = widgetRect(onNodeWithTag("icon-$first").fetchWidget())
        assertEquals(96f to 96f, rect.width to rect.height)
    }

    @Test
    fun rightToLeftLaysTheGridOutFromTheRight() = runRavenTest {
        setContent {
            Box(Modifier.fillMaxSize()) { IconGallery(initialQuery = "arrow_", initialSets = setOf(IconSet.Core), initialRtl = true) }
        }
        val back = widgetRect(onNodeWithTag("icon-ArrowBack").fetchWidget())
        val forward = widgetRect(onNodeWithTag("icon-ArrowForward").fetchWidget())
        assertTrue(back.x > forward.x, "ArrowBack comes first, on the right: $back, $forward")
    }

    @Test
    fun theIconsInUseIncludeADisabledButton() = runRavenTest {
        setContent { IconGallery() }
        onNodeWithTag("in-use").assertExists()
        onNodeWithText("Icons in use").assertExists()
        onNodeWithTag("all-heading").assertExists()
        onNodeWithText("2132 of 2132 names, in the style and size chosen").assertExists()
        onNodeWithTag("delete").assertIsNotEnabled()
        onNodeWithTag("add").assertIsEnabled()
        onNodeWithContentDescription("A black star").assertExists()
        onNodeWithContentDescription("A red star").assertExists()
    }

    @Test
    fun theSetsFilterTheGridAndTheCount() = runRavenTest {
        setContent { IconGallery(initialQuery = "visibility") }
        onNodeWithTag("icon-Visibility").assertExists()
        onNodeWithText("Core (49)").assertExists()
        onNodeWithText("Extended (2083)").assertExists()
        onNodeWithTag("set-extended").performClick()
        onNodeWithTag("set-extended").assertIsOff()
        onNodeWithTag("no-match").assertTextEquals("No icons match 'visibility'")
        onNodeWithTag("search").performTextReplacement("")
        onNodeWithText("49 of 49 names, in the style and size chosen").assertExists()
        onNodeWithTag("icon-AccountBox").assertExists()
        onNodeWithTag("set-core").performClick()
        onNodeWithTag("no-sets").assertTextEquals("Choose Core or Extended to show their icons")
        onNodeWithText("0 of 0 names, in the style and size chosen").assertExists()
        onNodeWithTag("set-extended").performClick()
        onNodeWithText("2083 of 2083 names, in the style and size chosen").assertExists()
        onNodeWithTag("icon-AccountBox").assertDoesNotExist()
    }

    @Test
    fun anExtendedIconIsFoundByItsStemAsCoreOnesAre() = runRavenTest {
        setContent { IconGallery(initialQuery = "add_chart") }
        onNodeWithTag("icon-AddChart").assertExists()
        onNodeWithTag("icon-Addchart").assertDoesNotExist()
        onNodeWithTag("search").performTextReplacement("addchart")
        onNodeWithTag("icon-AddChart").assertExists()
        onNodeWithTag("icon-Addchart").assertExists()
    }

    // Pictures of the gallery, to judge by eye: written to build/previews/ (or $ICONS_PREVIEWS);
    // without Vulkan nothing is written.
    private val out = getenv("ICONS_PREVIEWS")?.toKString() ?: "build/previews"

    private fun preview(name: String, content: @androidx.compose.runtime.Composable () -> Unit) {
        renderPreview("$out/icons-$name.png", width = 900.dp, height = 680.dp, scale = 2f, content = content)
    }

    @Test
    fun previewFilled() = preview("filled") { IconGallery(initialStyle = IconStyle.Filled) }

    @Test
    fun previewOutlined() = preview("outlined") { IconGallery(initialStyle = IconStyle.Outlined) }

    @Test
    fun previewRounded() = preview("rounded") { IconGallery(initialStyle = IconStyle.Rounded) }

    @Test
    fun previewSharp() = preview("sharp") { IconGallery(initialStyle = IconStyle.Sharp) }

    @Test
    fun previewTwoTone() = preview("twotone") { IconGallery(initialStyle = IconStyle.TwoTone) }

    @Test
    fun previewRightToLeft() = preview("rtl") { IconGallery(initialRtl = true) }

    @Test
    fun previewSearchArrow() = preview("search-arrow") { IconGallery(initialQuery = "arrow") }

    @Test
    fun previewExtendedOnly() = preview("extended") { IconGallery(initialSets = setOf(IconSet.Extended)) }

    @Test
    fun previewAt96Dp() = preview("96dp") { IconGallery(initialSize = 96.dp) }
}
