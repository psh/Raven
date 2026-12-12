@file:OptIn(InternalComposeRavenApi::class)

package raven.sample.resources

import raven.compose.ui.testTag
import raven.compose.ui.Modifier
import raven.compose.foundation.layout.Column
import raven.compose.foundation.Text
import raven.compose.ui.res.pluralStringResource
import raven.compose.ui.res.stringResource
import raven.compose.ui.RavenLocale
import kotlinx.coroutines.runBlocking
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.res.DrawableResource
import raven.compose.ui.res.FontResource
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import compose_raven.samples.resources.generated.resources.Res
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** composeResources/ through the generated Res, read from the folder copied beside the test executable. */
class ResourcesTest {
    @Test
    fun resIsGeneratedByComposesRules() {
        assertEquals(DrawableResource("drawable/ic-arrow back.svg"), Res.drawable.ic_arrow_back, "a hyphen and a space become _")
        assertEquals(DrawableResource("drawable/badge.svg"), Res.drawable.badge)
        assertEquals(FontResource("font/Roboto-Regular-subset.ttf"), Res.font.Roboto_Regular_subset)
    }

    @Test
    fun eachResourceLoadsFromTheCopiedFolder() = runRavenTest {
        setContent { ResourcesScreen() }
        waitForIdle()
        onNodeWithTag("notes").assertTextEquals("Read from composeResources/files/ through Res.readBytes.")
        // The images are ready, sized by their SVGs: the icon at Icon's 24 dp, the badge at its 32.
        assertEquals(24f, widgetRect(onNodeWithTag("icon").fetchWidget()).width)
        assertEquals(32f, widgetRect(onNodeWithTag("badge").fetchWidget()).width)
        // Decoded at once, its SVG drawn at the display's density: 32 x 32 at 1x, 64 x 64 at 2x.
        val pixels = Regex("The badge as a bitmap: (\\d+) x (\\d+) pixels").matchEntire(onNodeWithTag("bitmap").fetchText())
        val (width, height) = pixels!!.destructured
        assertEquals(width, height)
        assertTrue(width.toInt() >= 32 && width.toInt() % 32 == 0, "$width pixels")
    }

    @Test
    fun theFilesAreThere() = runBlocking {
        assertTrue(Res.readBytes("font/Roboto-Regular-subset.ttf").size > 10_000, "the font file")
        assertTrue(Res.readBytes("files/LICENSE-Roboto.txt").decodeToString().contains("Apache License"))
        assertFailsWith<IllegalStateException> { Res.readBytes("files/no-such-file.txt") }
        Unit
    }

    @Test
    fun stringsFollowTheLanguage() = runRavenTest {
        setContent {
            Column {
                Text(stringResource(Res.string.title), Modifier.testTag("title"))
                Text(stringResource(Res.string.greeting, "Ada"), Modifier.testTag("greeting"))
                Text(stringResource(Res.string.only_english), Modifier.testTag("only"))
                Text(pluralStringResource(Res.plurals.notes, 1, 1), Modifier.testTag("one"))
                Text(pluralStringResource(Res.plurals.notes, 3, 3), Modifier.testTag("three"))
            }
        }
        RavenLocale.language = "en"
        waitForIdle()
        assertEquals(listOf("en", "fr"), RavenLocale.availableLanguages)
        onNodeWithTag("title").assertTextEquals("Resources")
        onNodeWithTag("greeting").assertTextEquals("Hello, Ada!")
        onNodeWithTag("one").assertTextEquals("1 note")
        onNodeWithTag("three").assertTextEquals("3 notes")
        // A change of language recomposes the strings; what French lacks falls back to English.
        RavenLocale.language = "fr"
        waitForIdle()
        assertEquals("fr", RavenLocale.language)
        onNodeWithTag("title").assertTextEquals("Ressources")
        onNodeWithTag("greeting").assertTextEquals("Bonjour, Ada !")
        onNodeWithTag("only").assertTextEquals("Only in English")
        onNodeWithTag("three").assertTextEquals("3 notes en tout")
    }

    @Test
    fun getStringReadsOutsideCompositionInTheCurrentLanguage() = runRavenTest {
        setContent { Text("page") }
        RavenLocale.language = "en"
        waitForIdle()
        assertEquals("Hello, Ada!", kotlinx.coroutines.runBlocking { raven.compose.ui.res.getString(Res.string.greeting, "Ada") })
        assertEquals("3 notes", kotlinx.coroutines.runBlocking { raven.compose.ui.res.getPluralString(Res.plurals.notes, 3, 3) })
        RavenLocale.language = "fr"
        waitForIdle()
        assertEquals("Bonjour, Ada !", kotlinx.coroutines.runBlocking { raven.compose.ui.res.getString(Res.string.greeting, "Ada") })
        assertEquals("Only in English", kotlinx.coroutines.runBlocking { raven.compose.ui.res.getString(Res.string.only_english) })
        assertEquals("3 notes en tout", kotlinx.coroutines.runBlocking { raven.compose.ui.res.getPluralString(Res.plurals.notes, 3, 3) })
        RavenLocale.language = "en"
    }
}
