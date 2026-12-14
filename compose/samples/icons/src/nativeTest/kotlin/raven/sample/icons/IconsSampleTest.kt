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

/** The icons gallery: search, style, size and right to left over the bundled core icons (Icons: gallery sample and proof). */
class IconsSampleTest {
    @Test
    fun theCatalogIsTheCoreSet() {
        assertEquals(49, catalog.size)
        assertEquals(7, catalog.count { it.autoMirrored })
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
        setContent { IconGallery() }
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
        onNodeWithTag("icon-AccountBox").assertExists()
        onNodeWithTag("search").performTextInput("zebra")
        onNodeWithTag("search").performKeyPress(KeyShortcut(Key.Escape))
        onNodeWithTag("icon-AccountBox").assertExists()
        onNodeWithTag("clear").assertDoesNotExist()
    }

    @Test
    fun theSizeAppliesToEveryIcon() = runRavenTest {
        setContent { IconGallery(initialSize = 96.dp) }
        // The first icon of the grid, the lazy grid composing only what is in view.
        val rect = widgetRect(onNodeWithTag("icon-ArrowBack").fetchWidget())
        assertEquals(96f to 96f, rect.width to rect.height)
    }

    @Test
    fun rightToLeftLaysTheGridOutFromTheRight() = runRavenTest {
        setContent {
            Box(Modifier.fillMaxSize()) { IconGallery(initialQuery = "arrow_", initialRtl = true) }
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
        onNodeWithText("49 of 49 names, in the style and size chosen").assertExists()
        onNodeWithTag("delete").assertIsNotEnabled()
        onNodeWithTag("add").assertIsEnabled()
        onNodeWithContentDescription("A black star").assertExists()
        onNodeWithContentDescription("A red star").assertExists()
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
    fun previewAt96Dp() = preview("96dp") { IconGallery(initialSize = 96.dp) }
}
