@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.cinterop.cstr
import kotlinx.cinterop.invoke
import kotlinx.cinterop.memScoped
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import raven.cinterop.R_SYSTEM_WEB_VIEW_NAVIGATED
import raven.cinterop.R_SYSTEM_WEB_VIEW_TITLE
import raven.cinterop.Rsystem_web_view_load_url
import raven.compose.foundation.layout.size
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.callbackUserData
import raven.compose.ui.onWebViewEvent
import raven.compose.ui.onWebViewMessage
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * WebView over Raven's SystemWebView. Headless, Raven has no engine to embed, so these are the
 * unsupported path, and Raven's events and messages sent as its callbacks.
 */
class WebViewTest {
    @Test
    fun withoutAnEngineTheUrlIsKeptAndTheCommandsDoNothing() = runRavenTest {
        assertFalse(WebView.isSupported, "no engine headless")
        val state = WebViewState("https://example.org/")
        setContent { WebView(state, Modifier.size(400.dp, 300.dp).testTag("web")) }
        assertEquals("https://example.org/", state.url)
        assertEquals("", state.title)
        assertFalse(state.isLoading)
        assertFalse(state.canGoBack)
        assertFalse(state.canGoForward)
        state.loadUrl("https://raven.example/docs")
        assertEquals("https://raven.example/docs", state.url)
        state.reload()
        state.goBack()
        state.stop()
        state.loadHtml("<h1>Hello</h1>", "https://raven.example/")
        assertEquals("https://raven.example/", state.url, "the base URL where nothing shows the page")
    }

    @Test
    fun aPageGivenBeforeTheViewIsLoadedOnceItIsThere() = runRavenTest {
        val state = WebViewState("about:blank")
        state.loadUrl("https://example.org/later")
        assertEquals("https://example.org/later", state.url)
        var shown by mutableStateOf(false)
        setContent { if (shown) WebView(state, Modifier.size(400.dp, 300.dp)) }
        shown = true
        waitForIdle()
        assertEquals("https://example.org/later", state.url)
    }

    @Test
    fun aScriptThrowsWithoutAnEngineOrAView() = runRavenTest {
        val state = WebViewState("about:blank")
        try {
            runBlocking { state.evaluateJavaScript("1 + 1") }
            fail("no view: it throws")
        } catch (e: WebViewScriptException) {
            assertEquals("the web view isn't shown", e.message)
        }
        var outcome: Result<String>? = null
        setContent {
            WebView(state, Modifier.size(400.dp, 300.dp))
            LaunchedEffect(Unit) { outcome = runCatching { state.evaluateJavaScript("1 + 1") } }
        }
        waitForIdle()
        frame()
        val error = outcome?.exceptionOrNull()
        assertTrue(error is WebViewScriptException, "$outcome")
        assertEquals("the system web view is not available", error.message, "Raven's error")
    }

    @Test
    fun aScriptCancelledBeforeItsAnswerDropsIt() = runRavenTest {
        val state = WebViewState("about:blank")
        var job: Job? = null
        var answered = false
        setContent {
            WebView(state, Modifier.size(400.dp, 300.dp))
            LaunchedEffect(Unit) {
                job = launch(start = CoroutineStart.UNDISPATCHED) {
                    state.evaluateJavaScript("1 + 1")
                    answered = true
                }
                job?.cancel()
            }
        }
        waitForIdle()
        frame()
        assertTrue(job?.isCancelled == true)
        assertFalse(answered)
        assertTrue(WebViewState.waiting.isEmpty(), "Raven's later answer finds nothing")
    }

    @Test
    fun eachOfRavensEventsReadsThePageAgainAndAMessageIsDelivered() = runRavenTest {
        val state = WebViewState("https://example.org/")
        val messages = mutableListOf<String>()
        setContent { WebView(state, Modifier.size(400.dp, 300.dp).testTag("web")) { messages += it } }
        val node = onNodeWithTag("web").fetchNode()
        // The page went elsewhere on its own: Raven's address changes, then it says so.
        Rsystem_web_view_load_url(node.widget, "https://example.org/next")
        assertEquals("https://example.org/", state.url, "not read before the event")
        onWebViewEvent.invoke(node.widget, R_SYSTEM_WEB_VIEW_NAVIGATED, node.callbackUserData)
        waitForIdle()
        assertEquals("https://example.org/next", state.url)
        onWebViewEvent.invoke(node.widget, R_SYSTEM_WEB_VIEW_TITLE, node.callbackUserData)
        assertEquals("", state.title)
        assertNull(state.error)

        memScoped { onWebViewMessage.invoke(node.widget, "{\"size\":[800,600]}".cstr.ptr, node.callbackUserData) }
        waitForIdle()
        assertEquals(listOf("{\"size\":[800,600]}"), messages)
    }
}
