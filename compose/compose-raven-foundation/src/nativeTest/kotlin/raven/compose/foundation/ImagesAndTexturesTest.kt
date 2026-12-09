package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.ULongVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.value
import platform.posix.getpid
import platform.posix.unlink
import raven.cinterop.R_TRUE
import raven.cinterop.Rfile_read
import raven.cinterop.Rmemory_free
import raven.cinterop.Rtexture_get_size
import raven.cinterop.Rtexture_is_valid
import raven.cinterop.Rtexture_uses_current_color
import raven.cinterop.Rtexture_wait
import raven.compose.foundation.layout.size
import raven.compose.ui.Modifier
import raven.compose.ui.geometry.Size
import raven.compose.ui.graphics.ImageBitmap
import raven.compose.ui.graphics.decodeImageInfo
import raven.compose.ui.graphics.decodeToImageBitmap
import raven.compose.ui.graphics.ImageInfo
import raven.compose.ui.graphics.painter.Painter
import raven.compose.ui.graphics.painter.decodeToSvgPainter
import raven.compose.ui.graphics.painter.rememberImagePainter
import raven.compose.ui.graphics.savePng
import raven.compose.ui.res.imageResource
import raven.compose.ui.res.painterResource
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.text.TextMeasurer
import raven.compose.ui.text.TextStyle
import raven.compose.ui.text.font.Font
import raven.compose.ui.text.font.FontFamily
import raven.compose.ui.text.rememberTextMeasurer
import raven.compose.ui.unit.dp
import raven.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Images and textures (0419): animated images, textures from bytes and SVG, PNG saving, text measured, font fallbacks. */
class ImagesAndTexturesTest {
    private val spinner = "$TEST_RESOURCES/spinner.gif"

    private fun fileBytes(path: String): ByteArray = memScoped {
        val size = alloc<ULongVar>()
        val data = assertNotNull(Rfile_read(path, size.ptr), "can't read $path")
        try {
            data.readBytes(size.value.toInt())
        } finally {
            Rmemory_free(data)
        }
    }

    private fun textureSize(painter: Painter): Pair<Int, Int> = memScoped {
        val w = alloc<IntVar>()
        val h = alloc<IntVar>()
        @OptIn(raven.compose.ui.InternalComposeRavenApi::class)
        Rtexture_get_size(painter.texture, w.ptr, h.ptr)
        w.value to h.value
    }

    /** Frames until [done], for a texture decoded on a worker. */
    private fun raven.compose.ui.test.RavenTestScope.framesUntil(done: () -> Boolean) {
        repeat(200) {
            if (done()) return
            mainClock.advanceTimeByFrame()
        }
        assertTrue(done(), "not reached in 200 frames")
    }

    private val circleSvg =
        """<svg xmlns="http://www.w3.org/2000/svg" width="24" height="24"><circle cx="12" cy="12" r="10" fill="currentColor"/></svg>"""

    @Test
    fun anImagesInfoIsReadWithoutRaven() {
        assertEquals(ImageInfo(96, 96, 12, 0), fileBytes(spinner).decodeImageInfo())
        assertTrue(fileBytes(spinner).decodeImageInfo()!!.isAnimated)
        val still = fileBytes("$TEST_RESOURCES/tray.png").decodeImageInfo()!!
        assertEquals(1, still.frameCount)
        assertFalse(still.isAnimated)
        assertNull(byteArrayOf(1, 2, 3).decodeImageInfo())
        assertNull(ByteArray(0).decodeImageInfo())
    }

    @Test
    fun aFrameOfAnAnimationDecodesToABitmap() = runRavenTest {
        setContent { }
        val bytes = fileBytes(spinner)
        val frame = bytes.decodeToImageBitmap(frame = 5)
        assertEquals(96, frame.width)
        assertEquals(96, frame.height)
        frame.close()
        assertFailsWith<IllegalArgumentException> { bytes.decodeToImageBitmap(frame = 12) }
    }

    @Test
    fun pixelsAreSavedAsAPng() = runRavenTest {
        setContent { }
        val path = "/tmp/raven-0419-${getpid()}.png"
        val rgba = ByteArray(3 * 2 * 4) { if (it % 4 == 3) -1 else (it * 10).toByte() }
        try {
            assertTrue(savePng(path, 3, 2, rgba))
            val read = fileBytes(path)
            val info = read.decodeImageInfo()!!
            assertEquals(Triple(3, 2, 1), Triple(info.width, info.height, info.frameCount))
            val bitmap: ImageBitmap = read.decodeToImageBitmap(frame = 0)
            assertEquals(3, bitmap.width)
        } finally {
            unlink(path)
        }
        assertFalse(savePng("/no/such/directory/x.png", 3, 2, rgba))
        assertEquals(listOf("Rimage_save_png: cannot write \"/no/such/directory/x.png\""), takeRavenErrors())
        assertFailsWith<IllegalArgumentException> { savePng(path, 3, 2, ByteArray(4)) }
    }

    @Test
    fun anSvgInMemoryBecomesAPainter() = runRavenTest {
        setContent { }
        val painter = circleSvg.encodeToByteArray().decodeToSvgPainter(scale = 2f)
        assertEquals(48 to 48, textureSize(painter), "two pixels a unit")
        @OptIn(raven.compose.ui.InternalComposeRavenApi::class)
        assertEquals(R_TRUE, Rtexture_uses_current_color(painter.texture), "painted in currentColor: tinted by the widgets")
        assertFailsWith<IllegalArgumentException> { "not an svg".encodeToByteArray().decodeToSvgPainter() }
        assertEquals(listOf("Rtexture_create_from_svg: not an SVG image"), takeRavenErrors())
    }

    @Test
    fun imageBytesAreDecodedOnAWorkerAndFreedWithThePainter() = runRavenTest {
        var shown by mutableStateOf(true)
        var painter: Painter? = null
        val bytes = fileBytes("$TEST_RESOURCES/tray.png")
        setContent {
            if (shown) {
                val decoded = rememberImagePainter(bytes)
                painter = decoded
                Image(decoded, null, Modifier.size(32.dp).testTag("image"))
            }
        }
        @OptIn(raven.compose.ui.InternalComposeRavenApi::class)
        val texture = painter!!.texture
        Rtexture_wait(texture)
        val (width, _) = textureSize(painter!!)
        assertTrue(width > 0)
        shown = false
        waitForIdle()
        assertFalse(Rtexture_is_valid(texture) == R_TRUE, "freed when it left the composition")
    }

    @Test
    fun imageResourceDecodesAFileAtOnce() = runRavenTest {
        var bitmap: ImageBitmap? = null
        setContent { bitmap = imageResource(spinner) }
        assertEquals(96, bitmap!!.width)
    }

    @Test
    fun imageResourceRefusesAFileItCantRead() = runRavenTest {
        assertFailsWith<IllegalArgumentException> { setContent { imageResource("$TEST_RESOURCES/no-such-image.png") } }
        takeRavenErrors()
    }

    @Test
    fun textIsMeasuredInItsFont() = runRavenTest {
        var measurer: TextMeasurer? = null
        setContent { measurer = rememberTextMeasurer() }
        val m = measurer!!
        val short = m.measure("Hello")
        val long = m.measure("Hello, world")
        assertTrue(short.width > 0f && short.height > 0f, "$short")
        assertTrue(long.width > short.width)
        assertEquals(short.height, long.height)
        val large = m.measure("Hello", TextStyle(fontSize = 32.sp))
        assertTrue(large.width > short.width * 1.5f, "$large against $short")
        assertTrue(m.measure("Hello\nworld").height > short.height * 1.5f, "two lines")
        assertEquals(Size(0f, m.measure("").height).width, m.measure("").width)
    }

    @Test
    fun aFallbackDrawsWhatTheFontLacks() = runRavenTest {
        // The Instrument Sans subset has no ± or ½, which the JetBrains Mono subset has. (What no
        // font in a chain has, Raven draws in Roboto by itself.)
        val subset = Font(fontFile("InstrumentSans-Regular-subset.ttf"))
        val mono = FontFamily(Font(fontFile("JetBrainsMono-Regular-subset.ttf")))
        var measurer: TextMeasurer? = null
        setContent { measurer = rememberTextMeasurer() }
        fun width(text: String, family: FontFamily) = measurer!!.measure(text, TextStyle(fontFamily = family)).width
        val missing = "±±±½½½"
        val chained = FontFamily(subset, fallback = mono)
        assertEquals(width(missing, mono), width(missing, chained), "drawn in the fallback")
        assertTrue(width(missing, FontFamily(subset)) != width(missing, chained), "and not without it")
        assertEquals(width("Wide", FontFamily(subset)), width("Wide", chained), "what the font has stays its own")
    }

    @Test
    fun anAnimationIsPlayedPausedAndSought() = runRavenTest {
        val state = AnimatedImageState()
        setContent { Image(painterResource(spinner), null, Modifier.size(96.dp).testTag("image"), animationState = state) }
        framesUntil { state.frameCount == 12 }
        state.pause()
        assertFalse(state.isPlaying)
        state.showFrame(5)
        assertEquals(5, state.frame)
        state.play()
        assertTrue(state.isPlaying)
        state.stop()
        assertFalse(state.isPlaying)
        assertEquals(0, state.frame)
        AnimatedImageState().play() // no image: nothing
    }

    @Test
    fun aCountedAnimationFinishes() = runRavenTest {
        var finished = 0
        val state = AnimatedImageState()
        setContent {
            Image(
                painterResource(spinner), null, Modifier.size(96.dp), animationState = state,
                animationLoops = 1, onAnimationFinished = { finished++ },
            )
        }
        framesUntil { state.frameCount == 12 }
        state.play()
        mainClock.advanceTimeBy(5_000)
        waitForIdle()
        assertEquals(1, finished)
        assertFalse(state.isPlaying)
    }

    @Test
    fun aNegativeLoopCountIsRefused() = runRavenTest {
        assertFailsWith<IllegalArgumentException> {
            setContent { Image(painterResource(spinner), null, animationLoops = -1) }
        }
    }
}
