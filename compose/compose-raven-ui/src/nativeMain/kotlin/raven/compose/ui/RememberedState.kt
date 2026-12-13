package raven.compose.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SnapshotMutationPolicy
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.structuralEqualityPolicy
import raven.cinterop.R_TRUE
import raven.cinterop.Rapp_get_id
import raven.cinterop.Rapp_set_id
import raven.cinterop.Rstate_clear
import raven.cinterop.Rstate_get_path
import raven.cinterop.Rstate_get_string
import raven.cinterop.Rstate_save
import raven.cinterop.Rstate_set_path
import raven.cinterop.Rstate_set_save_delay
import raven.cinterop.Rstate_set_string
import raven.native.toRavenString

/**
 * What Raven keeps of the app between launches, in one file: the windows given a `remember` key
 * (`Window(remember)`), and the app's own values ([setString], [rememberStoredString]). The file is
 * written once a change has settled ([saveDelay]), when a window closes and when the app ends;
 * one that can't be read is reported and ignored.
 */
public object RememberedState {
    /**
     * The app's id, a reverse domain name ("com.example.notes"): the folder of its file. It can be
     * set before the app starts, as `application(appId)` does; without one, Raven's ("raven").
     */
    public var appId: String
        get() = Rapp_get_id().toRavenString()
        set(value) = Rapp_set_id(value)

    /**
     * The file: by default `state.ini` in a folder named after [appId], in the platform's place for
     * an app's state (`~/Library/Application Support` on macOS, `%APPDATA%`, `$XDG_STATE_HOME`), or in
     * `RAVEN_STATE_DIR` when that is set. "" when nothing is written: a run driven by the
     * environment (headless, scripted) keeps it in memory unless a path is given. Setting null goes
     * back to the default.
     */
    public var path: String?
        get() = Rstate_get_path().toRavenString()
        set(value) = Rstate_set_path(value)

    /** Seconds a change has to settle before it is written (1 by default). */
    public var saveDelay: Double = 1.0
        set(value) {
            field = value
            Rstate_set_save_delay(value)
        }

    /** The value kept under [key], or [fallback]. */
    // (Raven gives the fallback's own pointer back: the C copy of a Kotlin string is gone by then.)
    public fun getString(key: String, fallback: String? = null): String? = Rstate_get_string(key, null)?.toRavenString() ?: fallback

    /** Keeps [value] under [key], written with the rest; null removes it. */
    public fun setString(key: String, value: String?): Unit = Rstate_set_string(key, value)

    /**
     * Forgets everything kept (windows and values); the file is emptied at the next save. A window
     * still remembered is saved again when it changes or closes.
     */
    public fun clear(): Unit = Rstate_clear()

    /** Writes what changed now; false when the file can't be written. */
    public fun save(): Boolean = Rstate_save() == R_TRUE
}

/**
 * A string kept under [key] between launches ([RememberedState]): [default] the first time, then
 * what was last written to it, at this launch or an earlier one. A change is written once it has
 * settled, as a window's is.
 */
@Composable
public fun rememberStoredString(key: String, default: String): MutableState<String> =
    remember(key) { StoredString(key, RememberedState.getString(key, default) ?: default) }

/** A [MutableState] that writes its value to [RememberedState] under [key] as it changes. */
private class StoredString(private val key: String, initial: String) : MutableState<String> {
    private val state = mutableStateOf(initial, structuralEqualityPolicy<String>() as SnapshotMutationPolicy<String>)

    override var value: String
        get() = state.value
        set(value) {
            if (value == state.value) return
            state.value = value
            RememberedState.setString(key, value)
        }

    override fun component1(): String = value

    override fun component2(): (String) -> Unit = { value = it }
}
