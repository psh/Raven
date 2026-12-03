package raven.sample.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import raven.compose.foundation.Button
import raven.compose.foundation.OutlinedButton
import raven.compose.foundation.Text
import raven.compose.foundation.layout.Arrangement
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.padding
import raven.compose.ui.Modifier
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import raven.compose.ui.unit.sp

/** What every library's version of the app shows. */
data class Planet(val name: String, val fact: String)

val Planets: List<Planet> = listOf(
    Planet("Mercury", "A year is 88 days."),
    Planet("Venus", "A day is longer than its year."),
    Planet("Earth", "The only one with plate tectonics we know of."),
    Planet("Mars", "Home of Olympus Mons, the tallest volcano known."),
)

/** The list: a button for each planet, and a count of visits kept while the list is covered. */
@Composable
fun PlanetList(library: String, open: (Planet) -> Unit) {
    var visits by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Planets, with $library", fontSize = 17.sp)
        Text("Pages opened: $visits", Modifier.testTag("visits"))
        for (planet in Planets) {
            OutlinedButton({ visits++; open(planet) }, Modifier.testTag(planet.name)) { Text(planet.name) }
        }
    }
}

/** A planet's page. */
@Composable
fun PlanetPage(planet: Planet, back: () -> Unit) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(planet.name, Modifier.testTag("title"), fontSize = 17.sp)
        Text(planet.fact, Modifier.testTag("fact"))
        Button(back, Modifier.testTag("back")) { Text("Back") }
    }
}
