package raven.sample.navigation

import raven.compose.ui.input.key.Key
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import kotlin.test.Test

class NavigationSampleTest {
    /** Opens two pages and comes back by the page's button and by the window's back key, on the tab shown. */
    private fun RavenTestScope.goesThereAndBack(library: String) {
        onNodeWithText("Planets, with $library").assertExists()
        onNodeWithTag("Mars").performClick()
        waitForIdle()
        onNodeWithTag("title").assertTextEquals("Mars")
        onNodeWithTag("back").performClick()
        waitForIdle()
        onNodeWithTag("visits").assertTextEquals("Pages opened: 1")
        onNodeWithTag("Venus").performClick()
        waitForIdle()
        onNodeWithTag("title").assertTextEquals("Venus")
        pressKey(Key.LeftBracket, meta = true)
        waitForIdle()
        onNodeWithTag("visits").assertTextEquals("Pages opened: 2")
    }

    @Test
    fun decompose() = runRavenTest {
        setContent { NavigationSample() }
        goesThereAndBack("Decompose")
    }

    @Test
    fun circuit() = runRavenTest {
        setContent { NavigationSample(initialTab = 1) }
        goesThereAndBack("Circuit")
    }
}
