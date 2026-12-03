package raven.compose.circuit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.slack.circuit.retained.LocalRetainedStateRegistry
import com.slack.circuit.retained.rememberRetainedStateRegistry
import com.slack.circuit.runtime.CircuitContext
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.runtime.screen.Screen
import raven.compose.foundation.Text
import raven.compose.ui.AppearTransition
import raven.compose.ui.Modifier

/**
 * A screen's UI, as `circuit-runtime-ui`'s `Ui`, taking compose-raven's [Modifier]: it draws the
 * state its presenter gives and sends the user's events back through it.
 */
@Stable
public interface Ui<UiState : CircuitUiState> {
    @Composable
    public fun Content(state: UiState, modifier: Modifier)

    /** Makes the [Ui] of a screen, or null when it doesn't know the screen. */
    @Stable
    public fun interface Factory {
        public fun create(screen: Screen, context: CircuitContext): Ui<*>?
    }
}

/** A [Ui] from a composable, as Circuit's `ui { state, modifier -> }`. */
public inline fun <UiState : CircuitUiState> ui(
    crossinline body: @Composable (state: UiState, modifier: Modifier) -> Unit,
): Ui<UiState> = object : Ui<UiState> {
    @Composable
    override fun Content(state: UiState, modifier: Modifier) {
        body(state, modifier)
    }
}

/**
 * The presenter and UI factories that turn screens into content, as `circuit-foundation`'s
 * `Circuit`: the first factory that knows a screen makes its presenter, or its UI.
 */
@Immutable
public class Circuit private constructor(builder: Builder) {
    private val presenterFactories = builder.presenterFactories.toList()
    private val uiFactories = builder.uiFactories.toList()

    /** What is shown for a screen no factory knows. */
    public val onUnavailableContent: @Composable (screen: Screen, modifier: Modifier) -> Unit = builder.onUnavailableContent

    public fun presenter(screen: Screen, navigator: Navigator, context: CircuitContext = CircuitContext.EMPTY): Presenter<*>? =
        presenterFactories.firstNotNullOfOrNull { it.create(screen, navigator, context) }

    public fun ui(screen: Screen, context: CircuitContext = CircuitContext.EMPTY): Ui<*>? =
        uiFactories.firstNotNullOfOrNull { it.create(screen, context) }

    public fun newBuilder(): Builder = Builder().also {
        it.presenterFactories += presenterFactories
        it.uiFactories += uiFactories
        it.onUnavailableContent = onUnavailableContent
    }

    public class Builder {
        internal val presenterFactories = mutableListOf<Presenter.Factory>()
        internal val uiFactories = mutableListOf<Ui.Factory>()
        internal var onUnavailableContent: @Composable (Screen, Modifier) -> Unit = { screen, modifier -> Text("No content for $screen", modifier) }

        public fun addPresenterFactory(vararg factory: Presenter.Factory): Builder = apply { presenterFactories += factory }

        public fun addUiFactory(vararg factory: Ui.Factory): Builder = apply { uiFactories += factory }

        /** A presenter and a UI for the screens of type [S], as Circuit's `addPresenter` and `addUi`. */
        public inline fun <reified S : Screen, UiState : CircuitUiState> addScreen(
            crossinline presenter: (screen: S, navigator: Navigator) -> Presenter<UiState>,
            ui: Ui<UiState>,
        ): Builder = apply {
            addPresenterFactory({ screen, navigator, _ -> if (screen is S) presenter(screen, navigator) else null })
            addUiFactory({ screen, _ -> if (screen is S) ui else null })
        }

        public fun setOnUnavailableContent(content: @Composable (screen: Screen, modifier: Modifier) -> Unit): Builder =
            apply { onUnavailableContent = content }

        public fun build(): Circuit = Circuit(this)
    }
}

/** The [Circuit] of the content, given by [CircuitCompositionLocals]. */
public val LocalCircuit: ProvidableCompositionLocal<Circuit?> = staticCompositionLocalOf { null }

/** Gives [content] [circuit] and a retained state registry, as Circuit's own `CircuitCompositionLocals`. */
@Composable
public fun CircuitCompositionLocals(circuit: Circuit, content: @Composable () -> Unit) {
    val registry = rememberRetainedStateRegistry(key = "raven.compose.circuit")
    CompositionLocalProvider(LocalCircuit provides circuit, LocalRetainedStateRegistry provides registry, content = content)
}

/**
 * Shows [screen]: its presenter presents a state, its UI draws it, as `circuit-foundation`'s
 * `CircuitContent`. [navigator] is what the presenter navigates with ([Navigator.NoOp] by default);
 * a screen no factory knows shows [Circuit.onUnavailableContent].
 */
@Composable
public fun CircuitContent(
    screen: Screen,
    modifier: Modifier = Modifier,
    navigator: Navigator = Navigator.NoOp,
    circuit: Circuit = requireNotNull(LocalCircuit.current) { "CircuitContent needs a Circuit: CircuitCompositionLocals" },
) {
    val context = CircuitContext.EMPTY
    val presenter = remember(screen, navigator, circuit) { circuit.presenter(screen, navigator, context) }
    val ui = remember(screen, circuit) { circuit.ui(screen, context) }
    if (presenter == null || ui == null) {
        circuit.onUnavailableContent(screen, modifier)
        return
    }
    @Suppress("UNCHECKED_CAST")
    Present(presenter as Presenter<CircuitUiState>, ui as Ui<CircuitUiState>, modifier)
}

@Composable
private fun Present(presenter: Presenter<CircuitUiState>, ui: Ui<CircuitUiState>, modifier: Modifier) {
    val state = presenter.present()
    ui.Content(state, modifier)
}

/**
 * How [NavigableCircuitContent]'s screens arrive: Raven's appear transition [push] for a screen gone
 * to, [pop] for one shown again by going back. Null is none.
 */
@Immutable
public data class ScreenTransition(val push: AppearTransition? = null, val pop: AppearTransition? = null)
