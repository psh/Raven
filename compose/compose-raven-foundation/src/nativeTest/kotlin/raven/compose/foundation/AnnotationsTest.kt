@file:OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)

package raven.compose.foundation

import androidx.compose.runtime.Composable
import raven.compose.animation.ExperimentalSharedTransitionApi
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.ExperimentalLayoutApi
import raven.compose.material.ExperimentalMaterialApi
import raven.compose.material3.ExperimentalMaterial3Api
import raven.compose.ui.ExperimentalComposeUiApi
import raven.compose.ui.InternalComposeUiApi
import raven.compose.ui.Modifier
import raven.compose.ui.res.ExperimentalResourceApi
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.tooling.preview.Preview
import raven.compose.ui.tooling.preview.PreviewParameter
import raven.compose.ui.tooling.preview.PreviewParameterProvider
import kotlin.test.Test
import kotlin.test.assertEquals

// Compose code's opt-in markers and preview annotations, accepted as they are written there. That
// this file compiles is most of the test.

@ExperimentalLayoutApi
private fun anExperimentalLayoutOfTheAppsOwn(): Int = 1

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterialApi::class, ExperimentalSharedTransitionApi::class, ExperimentalResourceApi::class, InternalComposeUiApi::class)
private fun optingIntoEach(): Int = 2

private class Names : PreviewParameterProvider<String> {
    override val values: Sequence<String> = sequenceOf("Ada", "Grace")
}

@Preview(name = "Light", widthDp = 320, showBackground = true)
@Preview(name = "Dark", uiMode = 0x20)
@Composable
private fun Greeting(@PreviewParameter(Names::class) name: String) {
    Box(Modifier.testTag(name)) {}
}

class AnnotationsTest {
    @OptIn(ExperimentalLayoutApi::class)
    @Test
    fun codeMarkedAndOptedInCompilesAndRuns() = runRavenTest {
        assertEquals(3, anExperimentalLayoutOfTheAppsOwn() + optingIntoEach())
        assertEquals(2, Names().count)
        setContent { Greeting("Ada") }
        onNodeWithTag("Ada").assertExists()
    }
}
