package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.cinterop.RColorRole
import raven.cinterop.R_COLOR_CONTROL
import raven.cinterop.R_COLOR_TEXT
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_MATERIAL_FROSTED_GLASS
import raven.cinterop.R_METRIC_CORNER_RADIUS
import raven.cinterop.Rid
import raven.cinterop.Rtheme_get_color
import raven.cinterop.Rtheme_get_wallpaper
import raven.cinterop.Rwidget_get_class
import raven.cinterop.Rwidget_get_color
import raven.cinterop.Rwidget_get_material
import raven.cinterop.Rwidget_get_metric
import raven.compose.foundation.layout.Column
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.Window
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.ImageBitmap
import raven.compose.ui.graphics.Material
import raven.compose.ui.graphics.painter.BitmapPainter
import raven.compose.ui.graphics.ravenColor
import raven.compose.ui.styleClass
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.theme.ColorRole
import raven.compose.ui.theme.Look
import raven.compose.ui.theme.RavenTheme
import raven.compose.ui.theme.ThemeMetric
import raven.compose.ui.theme.ThemeStyle
import raven.native.toRavenString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

/** Theme styles, style classes and the wallpaper (0421). */
class ThemeStylesTest {
    private val red = Color(0xFFD03030)
    private val green = Color(0xFF30A050)
    private val blue = Color(0xFF3060D0)

    private fun colorOf(widget: Rid, role: RColorRole) = ravenColor { r, g, b, a -> Rwidget_get_color(widget, role, r, g, b, a) }

    private fun themeColor(role: RColorRole) = ravenColor { r, g, b, a -> Rtheme_get_color(role, r, g, b, a) }

    private fun RavenTestScope.widget(tag: String) = onNodeWithTag(tag).fetchWidget()

    @Test
    fun styleClassesAddUpAndGoWithTheModifier() = runRavenTest {
        var classed by mutableStateOf(true)
        setContent {
            val modifier = if (classed) Modifier.styleClass("danger").styleClass("large", "wide") else Modifier
            Button(onClick = {}, modifier.testTag("button")) { Text("A") }
        }
        assertEquals("danger large wide", Rwidget_get_class(widget("button")).toRavenString())
        classed = false
        waitForIdle()
        assertEquals("", Rwidget_get_class(widget("button")).toRavenString())
        assertFailsWith<IllegalArgumentException> { Modifier.styleClass("two words") }
    }

    @Test
    fun stylesColourWidgetsByTypeAndClass() = runRavenTest {
        var styles by mutableStateOf(
            listOf(
                ThemeStyle(widgetType = "Button", colors = mapOf(ColorRole.Control to blue)),
                ThemeStyle(styleClass = "danger", colors = mapOf(ColorRole.Control to red), metrics = mapOf(ThemeMetric.CornerRadius to 11f)),
                ThemeStyle(widgetType = "Button", styleClass = "done", colors = mapOf(ColorRole.Control to green), material = Material.FrostedGlass),
            ),
        )
        setApplicationContent {
            RavenTheme(styles = styles) {
                Window(onCloseRequest = {}, title = "Test") {
                Column {
                    Button(onClick = {}, Modifier.testTag("plain")) { Text("A") }
                    Button(onClick = {}, Modifier.testTag("danger").styleClass("danger")) { Text("B") }
                    Button(onClick = {}, Modifier.testTag("done").styleClass("danger", "done")) { Text("C") }
                    Text("label", Modifier.testTag("label").styleClass("danger"))
                }
                }
            }
        }
        assertEquals(blue, colorOf(widget("plain"), R_COLOR_CONTROL), "by type")
        assertEquals(red, colorOf(widget("danger"), R_COLOR_CONTROL), "a class wins over a type")
        assertEquals(green, colorOf(widget("done"), R_COLOR_CONTROL), "a type and a class win over a class")
        assertEquals(R_MATERIAL_FROSTED_GLASS, Rwidget_get_material(widget("done")))
        assertEquals(11f, Rwidget_get_metric(widget("label"), R_METRIC_CORNER_RADIUS), "a class on any type")

        styles = emptyList()
        waitForIdle()
        assertEquals(themeColor(R_COLOR_CONTROL), colorOf(widget("danger"), R_COLOR_CONTROL), "cleared")
    }

    @Test
    fun stylesOutliveALookChange() = runRavenTest {
        var look by mutableStateOf(Look.Raven)
        setApplicationContent {
            RavenTheme(look = look, styles = listOf(ThemeStyle(styleClass = "note", colors = mapOf(ColorRole.Text to red)))) {
                Window(onCloseRequest = {}, title = "Test") { Text("note", Modifier.testTag("note").styleClass("note")) }
            }
        }
        assertEquals(red, colorOf(widget("note"), R_COLOR_TEXT))
        look = Look.Gnome
        waitForIdle()
        assertEquals(red, colorOf(widget("note"), R_COLOR_TEXT), "set again after the look cleared them")
    }

    @OptIn(InternalComposeRavenApi::class)
    @Test
    fun theWallpaperIsSetAndTheLooksComesBack() = runRavenTest {
        var wallpaper by mutableStateOf(false)
        var painter: BitmapPainter? = null
        setApplicationContent {
            val image = if (wallpaper) BitmapPainter(ImageBitmap(2, 2, ByteArray(16) { -1 })).also { painter = it } else null
            RavenTheme(look = Look.Glass, wallpaper = image) { Window(onCloseRequest = {}, title = "Test") { Text("x") } }
        }
        val looks = Rtheme_get_wallpaper()
        wallpaper = true
        waitForIdle()
        assertEquals(painter!!.texture, Rtheme_get_wallpaper())
        wallpaper = false
        waitForIdle()
        val back = Rtheme_get_wallpaper()
        assertNotEquals(painter!!.texture, back, "the painter's is gone")
        assertEquals(looks == R_INVALID_ID, back == R_INVALID_ID, "and the look's is back")
    }

    @Test
    fun aStyleNeedsATypeOrAClass() {
        assertFailsWith<IllegalArgumentException> { ThemeStyle(colors = mapOf(ColorRole.Text to red)) }
        assertFailsWith<IllegalArgumentException> { ThemeStyle(styleClass = "two words") }
    }
}
