@file:OptIn(InternalComposeRavenApi::class)

package raven.sample.webview

import kotlinx.cinterop.cstr
import kotlinx.cinterop.invoke
import kotlinx.cinterop.memScoped
import raven.cinterop.R_FALSE
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rlabel_get_text
import raven.cinterop.Rtext_input_get_text
import raven.cinterop.Rwidget_is_enabled
import raven.compose.foundation.WebView
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.callbackUserData
import raven.compose.ui.graphics.Color
import raven.compose.ui.input.key.Key
import raven.compose.ui.onWebViewMessage
import raven.compose.ui.onWebViewNavigation
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.native.toRavenString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The web view sample, headless: Raven has no engine there, so each control on the unsupported path. */
class WebViewSampleTest {
    private fun RavenTestScope.label(tag: String): String = Rlabel_get_text(onNodeWithTag(tag).fetchWidget()).toRavenString()

    private fun RavenTestScope.address(): String = Rtext_input_get_text(onNodeWithTag("address").fetchWidget()).toRavenString()

    private fun RavenTestScope.enabled(tag: String): Boolean = Rwidget_is_enabled(onNodeWithTag(tag).fetchWidget()) == R_TRUE

    @Test
    fun theWelcomePageIsAskedForAndTheViewSaysThereIsNoEngine() = runRavenTest {
        assertFalse(WebView.isSupported)
        setContent { WebViewSample() }
        assertEquals("This system has no web view Raven can embed.", label("status"))
        assertTrue(address().startsWith("file://") && address().endsWith("/examples/web_view/pages/welcome.html"), address())
        assertFalse(enabled("back"))
        assertFalse(enabled("forward"))
        assertTrue(enabled("reload") && enabled("home"))
        assertEquals("*Nothing yet: press a button of the page.*", label("log"))
    }

    @Test
    fun theAddressLoadsOnEnterAndHomeGoesBack() = runRavenTest {
        setContent { WebViewSample() }
        val home = address()
        onNodeWithTag("address").performTextReplacement("example.org/docs")
        pressKey(Key.Enter)
        waitForIdle()
        assertEquals("https://example.org/docs", address(), "a site without a scheme")
        onNodeWithTag("address").performTextReplacement("about:blank")
        pressKey(Key.Enter)
        waitForIdle()
        assertEquals("about:blank", address())
        onNodeWithTag("reload").performClick()
        onNodeWithTag("home").performClick()
        waitForIdle()
        assertEquals(home, address())
    }

    @Test
    fun askingThePageForItsSizeSaysTheScriptFailed() = runRavenTest {
        setContent { WebViewSample() }
        // (the tint's picker is compact, as the C example has it: the harness can't type a colour into it)
        onNodeWithTag("tint").assertExists()
        onNodeWithTag("ask").performClick()
        waitForIdle()
        frame()
        waitForIdle()
        assertEquals("The script failed: the system web view is not available", label("log"))
    }

    @Test
    fun aMessageOfThePageIsLogged() = runRavenTest {
        setContent { WebViewSample() }
        val page = onNodeWithTag("page").fetchNode()
        memScoped { onWebViewMessage.invoke(page.widget, "{\"clicked\":\"Say hello\"}".cstr.ptr, page.callbackUserData) }
        waitForIdle()
        assertEquals("Message **1**:\n\n`{\"clicked\":\"Say hello\"}`", label("log"))
        memScoped { onWebViewMessage.invoke(page.widget, "hello".cstr.ptr, page.callbackUserData) }
        waitForIdle()
        assertEquals("Message **2**:\n\n`hello`", label("log"))
    }

    @Test
    fun theHelpersWriteAddressesAndColours() {
        assertEquals("https://example.org", address("example.org"))
        assertEquals("file:///tmp/a.html", address("file:///tmp/a.html"))
        assertEquals("#7C5CFF", Color(0xFF7C5CFF).css())
    }

    @Test
    fun theMoreMenuLoadsTheBridgePageAndItsOwnPagesAreAllowed() = runRavenTest {
        setContent { WebViewSample() }
        onNodeWithTag("more").performClick()
        waitForIdle()
        assertEquals(1, openMenuCount())
        clickOpenMenuItem("The bridge page")
        waitForIdle()
        assertEquals("https://raven.invalid/bridge/", address())
        val node = onNodeWithTag("page").fetchNode()
        // The sample's own pages go on in the view; a page of the web would open in the browser.
        val allowed = memScoped { onWebViewNavigation.invoke(node.widget, "https://raven.invalid/bridge/#top".cstr.ptr, 0, node.callbackUserData) }
        assertEquals(R_TRUE, allowed)
        val file = memScoped { onWebViewNavigation.invoke(node.widget, "file:///tmp/page.html".cstr.ptr, 0, node.callbackUserData) }
        assertEquals(R_TRUE, file)
        assertTrue("raven.call('pickColor')" in BridgePage)
    }
}
