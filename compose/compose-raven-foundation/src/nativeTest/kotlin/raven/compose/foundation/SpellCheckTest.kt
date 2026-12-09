package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.cinterop.R_FALSE
import raven.cinterop.R_TRUE
import raven.cinterop.Rtext_editor_get_spell_check
import raven.cinterop.Rtext_input_get_spell_check
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.foundation.text.SpellChecker
import raven.compose.ui.Modifier
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.OsFamily
import kotlin.native.Platform
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Spell checking in TextField and CodeEditor, and SpellChecker (0418). The checker's half needs the
 * system's checker (NSSpellChecker on macOS) and is skipped without one. `learn` isn't run: it
 * writes to the user's own dictionary.
 */
class SpellCheckTest {
    @Test
    fun aTextFieldChecksSpellingWhenAsked() = runRavenTest {
        var checked by mutableStateOf(false)
        setContent { TextField("helo", {}, Modifier.testTag("field"), spellCheck = checked, spellLanguage = "en_US") }
        val field = onNodeWithTag("field").fetchWidget()
        assertEquals(R_FALSE, Rtext_input_get_spell_check(field), "off by default")
        checked = true
        waitForIdle()
        assertEquals(R_TRUE, Rtext_input_get_spell_check(field))
        checked = false
        waitForIdle()
        assertEquals(R_FALSE, Rtext_input_get_spell_check(field))
    }

    @Test
    fun aCodeEditorChecksSpellingWhenAsked() = runRavenTest {
        var checked by mutableStateOf(false)
        setContent { CodeEditor("helo", modifier = Modifier.fillMaxSize().testTag("editor"), spellCheck = checked, spellLanguage = "fr") }
        val editor = onNodeWithTag("editor").fetchWidget()
        assertEquals(R_FALSE, Rtext_editor_get_spell_check(editor))
        checked = true
        waitForIdle()
        assertEquals(R_TRUE, Rtext_editor_get_spell_check(editor))
    }

    @Test
    fun theCheckerFindsMisspellingsAsCharacterRanges() = runRavenTest {
        setContent { }
        if (!checkerExpected()) return@runRavenTest
        // Accents and an emoji before the words: Raven's byte offsets become character indices.
        val text = "Café 🎉 is a sentnce with a mistaek"
        val found = SpellChecker.check(text, "en_US").map { text.substring(it) }
        assertEquals(listOf("sentnce", "mistaek"), found)
        assertEquals(emptyList(), SpellChecker.check("A sentence spelled right.", "en_US"))
        assertTrue("sentence" in SpellChecker.suggestions("sentnce", "en_US"))
        assertEquals(emptyList(), SpellChecker.suggestions("", "en_US"))
    }

    @Test
    fun anIgnoredWordIsNoLongerMisspelled() = runRavenTest {
        setContent { }
        if (!checkerExpected()) return@runRavenTest
        assertEquals(1, SpellChecker.check("zorbulate", "en_US").size)
        SpellChecker.ignore("zorbulate")
        assertEquals(emptyList(), SpellChecker.check("zorbulate", "en_US"))
    }

    @Test
    fun theDefaultLanguageCanBeChosen() = runRavenTest {
        setContent { }
        if (!checkerExpected()) return@runRavenTest
        assertTrue(SpellChecker.languages.isNotEmpty())
        assertTrue(SpellChecker.setDefaultLanguage("en"))
        assertTrue(SpellChecker.defaultLanguage.startsWith("en"), SpellChecker.defaultLanguage)
        assertFalse(SpellChecker.setDefaultLanguage("xx_NOPE"))
        assertTrue(SpellChecker.setDefaultLanguage(null))
        assertTrue(SpellChecker.defaultLanguage.isNotEmpty())
    }

    /** macOS always has NSSpellChecker; elsewhere the checker's half runs only with one. */
    @OptIn(ExperimentalNativeApi::class)
    private fun checkerExpected(): Boolean {
        if (Platform.osFamily == OsFamily.MACOSX) assertTrue(SpellChecker.isSupported, "NSSpellChecker")
        return SpellChecker.isSupported
    }

    @Test
    fun theCheckerIsOnlyForRavensUiThread() {
        assertFailsWith<IllegalStateException> { SpellChecker.check("word") }
    }
}
