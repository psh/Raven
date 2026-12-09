package raven.compose.foundation.text

import kotlinx.cinterop.IntVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.R_TRUE
import raven.cinterop.Ris_ui_thread
import raven.cinterop.Rspell_check
import raven.cinterop.Rspell_get_language
import raven.cinterop.Rspell_get_language_at
import raven.cinterop.Rspell_get_language_count
import raven.cinterop.Rspell_get_misspelling
import raven.cinterop.Rspell_get_suggestion
import raven.cinterop.Rspell_ignore
import raven.cinterop.Rspell_is_supported
import raven.cinterop.Rspell_learn
import raven.cinterop.Rspell_set_language
import raven.cinterop.Rspell_suggest
import raven.native.toRavenString

/**
 * The system's spell checker, for an app's own text; `TextField` and `CodeEditor` underline
 * misspelled words themselves with `spellCheck`. It is NSSpellChecker on macOS, Windows' checker,
 * and Enchant or Hunspell on Linux. Where there is none ([isSupported] false) nothing is ever
 * misspelled and nothing is suggested.
 *
 * A language is a code such as "en", "en_US" or "fr-FR"; one the checker doesn't have exactly
 * falls back to one of the same language. Null is the [defaultLanguage].
 *
 * Raven's checker is valid only inside the composition, on Raven's UI thread.
 */
public object SpellChecker {
    /** Whether the system has a spell checker Raven can use. */
    public val isSupported: Boolean get() = onUiThread { Rspell_is_supported() == R_TRUE }

    /** The languages the checker has dictionaries for. */
    public val languages: List<String>
        get() = onUiThread { List(Rspell_get_language_count()) { Rspell_get_language_at(it).toRavenString() } }

    /** The language used when a field, an editor or a call gives none, as the checker names it; "" without a checker. */
    public val defaultLanguage: String get() = onUiThread { Rspell_get_language().toRavenString() }

    /**
     * Makes [language] the [defaultLanguage]; null follows the app's locale again. False when the
     * checker has no dictionary for it: the system's default is then used.
     */
    public fun setDefaultLanguage(language: String?): Boolean = onUiThread { Rspell_set_language(language) == R_TRUE }

    /** The misspelled words of [text], as ranges of its characters, in order. */
    public fun check(text: String, language: String? = null): List<IntRange> = onUiThread {
        val count = Rspell_check(text, language)
        if (count == 0) return@onUiThread emptyList()
        val chars = Utf8Index(text)
        memScoped {
            val start = alloc<IntVar>()
            val end = alloc<IntVar>()
            List(count) { index ->
                Rspell_get_misspelling(index, start.ptr, end.ptr)
                chars.charIndex(start.value) until chars.charIndex(end.value)
            }
        }
    }

    /** Corrections for [word], the best first; none when it is spelled right or nothing comes close. */
    public fun suggestions(word: String, language: String? = null): List<String> = onUiThread {
        List(Rspell_suggest(word, language)) { Rspell_get_suggestion(it).toRavenString() }
    }

    /** Adds [word] to the user's dictionary, which the system keeps (Hunspell alone: for this run). */
    public fun learn(word: String, language: String? = null): Unit = onUiThread { Rspell_learn(word, language) }

    /** [word] is no longer a misspelling, in every language, until the app quits. */
    public fun ignore(word: String): Unit = onUiThread { Rspell_ignore(word) }

    private inline fun <T> onUiThread(block: () -> T): T {
        check(Ris_ui_thread() == R_TRUE) { "SpellChecker is valid only inside the composition, on Raven's UI thread" }
        return block()
    }
}

/** Turns offsets in [text]'s UTF-8 bytes into indices of its characters (UTF-16 units). */
private class Utf8Index(private val text: String) {
    private var byte = 0
    private var char = 0

    /** Offsets asked for in increasing order walk the text once. */
    fun charIndex(byteOffset: Int): Int {
        if (byteOffset < byte) {
            byte = 0
            char = 0
        }
        while (byte < byteOffset && char < text.length) {
            val unit = text[char]
            byte += when {
                unit.code < 0x80 -> 1
                unit.code < 0x800 -> 2
                unit.isHighSurrogate() -> 4.also { char++ }
                else -> 3
            }
            char++
        }
        return char
    }
}
