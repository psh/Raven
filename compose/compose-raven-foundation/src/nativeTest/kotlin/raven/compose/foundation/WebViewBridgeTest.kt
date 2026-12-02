@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.cinterop.cstr
import kotlinx.cinterop.invoke
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.coroutines.CompletableDeferred
import raven.cinterop.R_FALSE
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.compose.foundation.layout.size
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.RavenNode
import raven.compose.ui.callbackUserData
import raven.compose.ui.onWebViewCall
import raven.compose.ui.onWebViewNavigation
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** WebView's bridge to `window.raven.call`, onNavigate and nativeHandle, Raven's callbacks sent as Raven would. */
class WebViewBridgeTest {
    private val replies = mutableListOf<Triple<ULong, String?, String?>>()

    init {
        webCalls = object : WebCalls() {
            override fun reply(view: Rid, id: ULong, result: String?, error: String?) {
                replies += Triple(id, result, error)
            }
        }
    }

    @AfterTest
    fun restore() {
        webCalls = WebCalls()
    }

    private fun RavenTestScope.node(): RavenNode = onNodeWithTag("web").fetchNode()

    private fun RavenTestScope.call(id: ULong, name: String, value: String) {
        val node = node()
        memScoped { onWebViewCall.invoke(node.widget, id, name.cstr.ptr, value.cstr.ptr, node.callbackUserData) }
        waitForIdle()
    }

    private fun RavenTestScope.navigate(url: String, newWindow: Boolean): Int {
        val node = node()
        return memScoped { onWebViewNavigation.invoke(node.widget, url.cstr.ptr, if (newWindow) 1 else 0, node.callbackUserData) }
    }

    @Test
    fun callsAreAnsweredRejectedOrUnknown() = runRavenTest {
        var suffix by mutableStateOf("!")
        setContent {
            val bridge = rememberWebViewBridge {
                on("echo") { value -> value + suffix }
                on("fail") { throw IllegalStateException("no colour here") }
            }
            WebView(rememberWebViewState("about:blank"), Modifier.size(200.dp).testTag("web"), bridge = bridge)
        }
        call(1u, "echo", "hello")
        assertEquals(Triple(1uL, "hello!", null), replies.last())
        // The latest handlers.
        suffix = "?"
        waitForIdle()
        call(2u, "echo", "hello")
        assertEquals(Triple(2uL, "hello?", null), replies.last())
        call(3u, "fail", "")
        assertEquals(Triple(3uL, null, "no colour here"), replies.last())
        call(4u, "nothing", "")
        assertEquals(Triple(4uL, null, "no handler for nothing"), replies.last())
    }

    @Test
    fun aCallStillRunningIsCancelledWhenTheViewLeaves() = runRavenTest {
        var shown by mutableStateOf(true)
        val never = CompletableDeferred<String>()
        setContent {
            val bridge = rememberWebViewBridge { on("slow") { never.await() } }
            if (shown) WebView(rememberWebViewState("about:blank"), Modifier.size(200.dp).testTag("web"), bridge = bridge)
        }
        call(5u, "slow", "")
        assertEquals(emptyList(), replies)
        shown = false
        waitForIdle()
        // The view is gone: nothing to reply to (the page went with it).
        assertEquals(emptyList(), replies)
    }

    @Test
    fun navigationsAreAskedAndTheNativeHandleIsNullWithoutAnEngine() = runRavenTest {
        val asked = mutableListOf<WebNavigation>()
        val state = WebViewState("about:blank")
        setContent {
            WebView(state, Modifier.size(200.dp).testTag("web"), onNavigate = { asked += it; !it.url.startsWith("https://elsewhere") })
        }
        assertEquals(R_TRUE, navigate("https://raven.invalid/next", newWindow = false))
        assertEquals(R_FALSE, navigate("https://elsewhere.example/", newWindow = true))
        assertEquals(listOf(WebNavigation("https://raven.invalid/next", false), WebNavigation("https://elsewhere.example/", true)), asked)
        if (!WebView.isSupported) assertNull(state.nativeHandle)
    }
}
