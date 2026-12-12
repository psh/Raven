package raven.compose.ui.res

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import kotlinx.cinterop.convert
import raven.cinterop.Rlocale_load_csv_from_memory
import raven.cinterop.Rtr
import raven.cinterop.Rtr_plural
import raven.compose.ui.RavenHost
import raven.compose.ui.RavenLocale
import raven.compose.ui.InternalComposeRavenApi
import raven.native.toRavenString

/** A string of `composeResources/values/strings.xml`: `Res.string.<name>`. */
@Immutable
public class StringResource(internal val key: String) {
    override fun equals(other: Any?): Boolean = other is StringResource && other.key == key
    override fun hashCode(): Int = key.hashCode()
    override fun toString(): String = "StringResource($key)"
}

/** The plural forms of a string of strings.xml (`<plurals>`): `Res.plurals.<name>`. */
@Immutable
public class PluralStringResource(internal val key: String) {
    override fun equals(other: Any?): Boolean = other is PluralStringResource && other.key == key
    override fun hashCode(): Int = key.hashCode()
    override fun toString(): String = "PluralStringResource($key)"
}

/** The string tables `Res` registered, loaded into Raven each time a host starts. */
@OptIn(InternalComposeRavenApi::class)
internal object StringTables {
    private val tables = LinkedHashSet<String>()

    fun register(csv: String) {
        if (!tables.add(csv)) return
        if (RavenHost.running != null) load(csv)
    }

    /** Loads every table: Raven forgets them when it shuts down. */
    fun loadAll() = tables.forEach(::load)

    private fun load(csv: String) {
        val bytes = csv.encodeToByteArray()
        Rlocale_load_csv_from_memory(csv, bytes.size.convert())
    }
}

/** Registers the strings of every language of `Res` (Raven's CSV), the first time one is used. For the generated `Res`. */
@InternalComposeRavenApi
public fun registerStringTable(csv: String): Unit = StringTables.register(csv)

/**
 * The text of [resource] in the current language (`Rtr`), or the default language's when it has
 * none, its `{0}` … (`%1$s` in strings.xml) replaced by [formatArgs]. Recomposes when the language
 * changes.
 */
@Composable
public fun stringResource(resource: StringResource, vararg formatArgs: Any): String {
    // Read: a change of language recomposes.
    RavenLocale.language
    return formatRavenText(Rtr(resource.key).toRavenString(), formatArgs)
}

/** The plural form of [resource] for [quantity] in the current language (`Rtr_plural`), formatted as [stringResource]. */
@Composable
public fun pluralStringResource(resource: PluralStringResource, quantity: Int, vararg formatArgs: Any): String {
    RavenLocale.language
    return formatRavenText(Rtr_plural(resource.key, quantity).toRavenString(), formatArgs)
}

/**
 * The text of [resource] in the current language, outside composition, as Compose's: what
 * [stringResource] gives, from a coroutine (a view model's, a `LaunchedEffect`'s). Call it while a
 * host runs, on its thread.
 */
@Suppress("RedundantSuspendModifier")
public suspend fun getString(resource: StringResource, vararg formatArgs: Any): String =
    formatRavenText(Rtr(resource.key).toRavenString(), formatArgs)

/** The plural form of [resource] for [quantity] in the current language, outside composition, as Compose's. */
@Suppress("RedundantSuspendModifier")
public suspend fun getPluralString(resource: PluralStringResource, quantity: Int, vararg formatArgs: Any): String =
    formatRavenText(Rtr_plural(resource.key, quantity).toRavenString(), formatArgs)

/** [text] with `{i}` replaced by the [i]th of [args] and `{{` by a brace. */
internal fun formatRavenText(text: String, args: Array<out Any>): String = buildString {
    var i = 0
    while (i < text.length) {
        val c = text[i]
        if (c == '{' && i + 1 < text.length && text[i + 1] == '{') {
            append('{')
            i += 2
            continue
        }
        if (c == '{') {
            val close = text.indexOf('}', i)
            val index = if (close > i) text.substring(i + 1, close).toIntOrNull() else null
            if (index != null) {
                append(args.getOrNull(index)?.toString() ?: text.substring(i, close + 1))
                i = close + 1
                continue
            }
        }
        append(c)
        i++
    }
}
