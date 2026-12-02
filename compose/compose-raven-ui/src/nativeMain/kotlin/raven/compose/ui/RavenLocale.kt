package raven.compose.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.cinterop.R_DIRECTION_AUTO
import raven.cinterop.R_DIRECTION_LTR
import raven.cinterop.R_DIRECTION_RTL
import raven.cinterop.Rlocale_get_language
import raven.cinterop.Rlocale_get_language_at
import raven.cinterop.Rlocale_get_language_count
import raven.cinterop.Rlocale_get_system_language
import raven.cinterop.Rlocale_set_language
import raven.cinterop.Rset_layout_direction
import raven.native.toRavenString

/** The direction of the windows, as `RavenLocale.layoutDirection` sets it. */
public enum class LocaleDirection { Auto, Ltr, Rtl }

/**
 * Raven's locale: the language the strings are shown in, the languages there are, and the windows'
 * direction. Valid while the app runs.
 */
@OptIn(InternalComposeRavenApi::class)
public object RavenLocale {
    private var current by mutableStateOf("")

    /**
     * The language the strings are shown in ("fr", "pt-BR"), as snapshot state: `stringResource`
     * recomposes when it changes. Set, it is Raven's (`Rlocale_set_language`), the windows'
     * direction following it under [LocaleDirection.Auto].
     */
    public var language: String
        get() = current
        set(value) {
            Rlocale_set_language(value)
            refresh()
        }

    /** The language of the user, from the system ("fr-FR"). */
    public val systemLanguage: String get() = Rlocale_get_system_language().toRavenString()

    /** The languages of the strings, the default first. */
    public val availableLanguages: List<String>
        get() = List(Rlocale_get_language_count()) { Rlocale_get_language_at(it).toRavenString() }

    /**
     * The direction of every window: [LocaleDirection.Auto] (the language's, the default),
     * left to right or right to left (`Rset_layout_direction`). `LocalLayoutDirection` follows it.
     */
    public var layoutDirection: LocaleDirection = LocaleDirection.Auto
        set(value) {
            field = value
            Rset_layout_direction(
                when (value) {
                    LocaleDirection.Auto -> R_DIRECTION_AUTO
                    LocaleDirection.Ltr -> R_DIRECTION_LTR
                    LocaleDirection.Rtl -> R_DIRECTION_RTL
                },
            )
            RavenHost.running?.refreshLayoutDirection()
        }

    /** Reads Raven's language and direction again: at start, and when Raven tells they changed. */
    internal fun refresh() {
        val now = Rlocale_get_language().toRavenString()
        if (now != current) current = now
        RavenHost.running?.refreshLayoutDirection()
    }
}
