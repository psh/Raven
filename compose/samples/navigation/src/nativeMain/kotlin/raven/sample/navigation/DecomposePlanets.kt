package raven.sample.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.router.stack.pushNew
import com.arkivanov.decompose.value.Value
import kotlinx.serialization.Serializable
import raven.compose.decompose.Children
import raven.compose.decompose.StackTransition
import raven.compose.decompose.rememberRootComponentContext
import raven.compose.decompose.subscribeAsState
import raven.compose.ui.AppearTransition

// Decompose: the navigation lives in components, made outside Compose; Compose only shows them.

@Serializable
sealed interface PlanetConfig {
    @Serializable
    data object List : PlanetConfig

    @Serializable
    data class Page(val name: String) : PlanetConfig
}

class PlanetsComponent(context: ComponentContext) : ComponentContext by context {
    private val navigation = StackNavigation<PlanetConfig>()

    val stack: Value<ChildStack<PlanetConfig, PlanetConfig>> = childStack(
        source = navigation,
        serializer = PlanetConfig.serializer(),
        initialConfiguration = PlanetConfig.List,
        handleBackButton = true,
        childFactory = { config, _ -> config },
    )

    fun open(planet: Planet) = navigation.pushNew(PlanetConfig.Page(planet.name))

    fun back() = navigation.pop()
}

@Composable
fun DecomposePlanets() {
    val context = rememberRootComponentContext()
    val planets = remember(context) { PlanetsComponent(context) }
    val stack by planets.stack.subscribeAsState()
    Children(stack, transition = StackTransition(push = AppearTransition.FlyUp, pop = AppearTransition.Fade)) { child ->
        when (val config = child.instance) {
            PlanetConfig.List -> PlanetList("Decompose", planets::open)
            is PlanetConfig.Page -> PlanetPage(Planets.first { it.name == config.name }, planets::back)
        }
    }
}
