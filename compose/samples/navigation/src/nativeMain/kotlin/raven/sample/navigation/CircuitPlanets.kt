package raven.sample.navigation

import androidx.compose.runtime.Composable
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.runtime.screen.Screen
import raven.compose.circuit.Circuit
import raven.compose.circuit.CircuitCompositionLocals
import raven.compose.circuit.NavigableCircuitContent
import raven.compose.circuit.ScreenTransition
import raven.compose.circuit.rememberCircuitBackStack
import raven.compose.circuit.rememberCircuitNavigator
import raven.compose.circuit.ui
import raven.compose.ui.AppearTransition

// Circuit: each screen a presenter (state and events) and a UI drawing the state.

data object PlanetListScreen : Screen

data class PlanetScreen(val name: String) : Screen

data class PlanetListState(val open: (Planet) -> Unit) : CircuitUiState

data class PlanetState(val planet: Planet, val back: () -> Unit) : CircuitUiState

val PlanetCircuit: Circuit = Circuit.Builder()
    .addScreen<PlanetListScreen, PlanetListState>(
        { _, navigator -> ListPresenter(navigator) },
        ui { state, _ -> PlanetList("Circuit", state.open) },
    )
    .addScreen<PlanetScreen, PlanetState>(
        { screen, navigator -> PagePresenter(screen, navigator) },
        ui { state, _ -> PlanetPage(state.planet, state.back) },
    )
    .build()

class ListPresenter(private val navigator: Navigator) : Presenter<PlanetListState> {
    @Composable
    override fun present(): PlanetListState = PlanetListState { navigator.goTo(PlanetScreen(it.name)) }
}

class PagePresenter(private val screen: PlanetScreen, private val navigator: Navigator) : Presenter<PlanetState> {
    @Composable
    override fun present(): PlanetState = PlanetState(Planets.first { it.name == screen.name }) { navigator.pop() }
}

@Composable
fun CircuitPlanets() {
    CircuitCompositionLocals(PlanetCircuit) {
        val backStack = rememberCircuitBackStack(PlanetListScreen)
        val navigator = rememberCircuitNavigator(backStack)
        NavigableCircuitContent(navigator, backStack, transition = ScreenTransition(push = AppearTransition.FlyUp, pop = AppearTransition.Fade))
    }
}
