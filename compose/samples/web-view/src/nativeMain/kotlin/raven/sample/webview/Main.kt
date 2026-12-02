package raven.sample.webview

import raven.compose.ui.platform.LocalUriHandler
import raven.compose.foundation.layout.Box
import raven.compose.foundation.DropdownMenu
import raven.compose.foundation.Item
import raven.compose.foundation.rememberDropdownMenuState
import raven.compose.foundation.rememberWebViewBridge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import raven.compose.foundation.ColorPicker
import raven.compose.foundation.HorizontalDivider
import raven.compose.foundation.MarkdownText
import raven.compose.foundation.OutlinedButton
import raven.compose.foundation.Text
import raven.compose.foundation.TextButton
import raven.compose.foundation.TextField
import raven.compose.foundation.VerticalDivider
import raven.compose.foundation.WebView
import raven.compose.foundation.WebViewScriptException
import raven.compose.foundation.WebViewState
import raven.compose.foundation.layout.Arrangement
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.fillMaxHeight
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.foundation.layout.fillMaxWidth
import raven.compose.foundation.layout.padding
import raven.compose.foundation.layout.width
import raven.compose.foundation.text.KeyboardActions
import raven.compose.ui.Alignment
import raven.compose.ui.Modifier
import raven.compose.ui.Window
import raven.compose.ui.alpha
import raven.compose.ui.application
import raven.compose.ui.graphics.Color
import raven.compose.ui.rememberWindowState
import raven.compose.ui.testTag
import raven.compose.ui.theme.RavenTheme
import raven.compose.ui.unit.DpSize
import raven.compose.ui.unit.dp
import raven.compose.ui.unit.sp
import kotlin.math.roundToInt

// A port of Raven's examples/web_view: a web page shown by the system's engine (WebKit on macOS,
// WebView2 on Windows), with a toolbar and a panel drawn by Raven.
//
//   WebView(state, onMessage)        the page; the state loads it and follows it
//   state.evaluateJavaScript(...)    the app acts on the page, and reads its answer
//   window.raven.postMessage(v)      the page talks to the app
//   rememberWebViewBridge { on() }   the page asks the app (raven.call), and awaits its answer
//   WebView(onNavigate)              links to the web open in the browser, not in the view
//
// Where the system has no web view Raven can embed (Linux, headless), the view shows a message in
// place of the page, and the rest of the window is the same.

fun main() = application {
    RavenTheme(dark = true) {
        Window(
            onCloseRequest = ::exitApplication,
            state = rememberWindowState(size = DpSize(1120.dp, 720.dp)),
            title = "Raven - system web view",
        ) { WebViewSample() }
    }
}

/** The page the sample starts on, and Home: Raven's example's own. */
internal val Home = "$EXAMPLE_DIR/pages/welcome.html"

/** An address typed in the bar: one without a scheme is a web site. */
internal fun address(text: String): String = if ("://" in text || text.startsWith("about:")) text else "https://$text"

/** A colour as CSS writes it, `#RRGGBB`. */
internal fun Color.css(): String =
    "#" + listOf(red, green, blue).joinToString("") { (it * 255).roundToInt().coerceIn(0, 255).toString(16).padStart(2, '0').uppercase() }

/** The status under the title: the error, or the load, or that there is no engine. */
internal fun status(state: WebViewState, supported: Boolean): String = when {
    !supported -> "This system has no web view Raven can embed."
    state.error != null -> state.error!!
    state.isLoading -> "Loading..."
    else -> "Loaded"
}

internal const val AskForSize = "({ width: innerWidth, height: innerHeight, links: document.links.length, engine: navigator.vendor })"

/** The window's content: the toolbar, the page, and the panel beside it. */
@Composable
fun WebViewSample() {
    val state = remember { WebViewState("about:blank").apply { loadFile(Home) } }
    val scope = rememberCoroutineScope()
    var address by remember { mutableStateOf("") }
    var tint by remember { mutableStateOf(Color(0xFF7C5CFF)) }
    var log by remember { mutableStateOf("*Nothing yet: press a button of the page.*") }
    var messages by remember { mutableIntStateOf(0) }
    val uriHandler = LocalUriHandler.current
    val more = rememberDropdownMenuState()
    // The page's raven.call("pickColor") is answered with the colour of Raven's picker.
    val bridge = rememberWebViewBridge { on("pickColor") { tint.css() } }
    // The bar follows the page only when it goes elsewhere: what is typed stays while a page loads.
    LaunchedEffect(state.url) { address = state.url }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(state::goBack, Modifier.testTag("back"), enabled = state.canGoBack) { Text("Back") }
            TextButton(state::goForward, Modifier.testTag("forward"), enabled = state.canGoForward) { Text("Forward") }
            TextButton(state::reload, Modifier.testTag("reload")) { Text("Reload") }
            TextButton({ state.loadFile(Home) }, Modifier.testTag("home")) { Text("Home") }
            // A menu of Raven's crossing the page: what Raven draws over the page is cut out of it.
            Box {
                TextButton({ more.open() }, Modifier.testTag("more")) { Text("More") }
                DropdownMenu(more) {
                    Item("The bridge page", { state.loadHtml(BridgePage, "https://raven.invalid/bridge/") })
                    Item("Home", { state.loadFile(Home) })
                    Item("Reload", state::reload)
                }
            }
            TextField(
                address, { address = it }, Modifier.weight(1f).testTag("address"),
                placeholder = "Address: https://...",
                keyboardActions = KeyboardActions(onDone = { if (address.isNotEmpty()) state.loadUrl(address(address)) }),
            )
        }
        HorizontalDivider()
        Row(Modifier.weight(1f).fillMaxWidth()) {
            WebView(state, Modifier.weight(1f).fillMaxHeight().testTag("page"), bridge = bridge, onNavigate = { navigation ->
                // A link to the web opens in the browser; the pages of the computer stay here.
                val web = navigation.url.startsWith("http://") || navigation.url.startsWith("https://")
                if (web && !navigation.url.startsWith("https://raven.invalid/")) {
                    uriHandler.openUri(navigation.url)
                    false
                } else {
                    true
                }
            }) { message ->
                messages++
                log = "Message **$messages**:\n\n`${message.take(600)}`"
            }
            VerticalDivider()
            Column(Modifier.width(290.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(state.title, Modifier.testTag("title"), fontSize = 17.sp, softWrap = true)
                Text(status(state, WebView.isSupported), Modifier.alpha(0.6f).testTag("status"), softWrap = true)
                HorizontalDivider()
                Text("From Raven to the page", Modifier.alpha(0.6f))
                MarkdownText("This color picker is a widget of Raven. It sets a **CSS variable** of the page with `evaluateJavaScript`.")
                ColorPicker(
                    tint, { color ->
                        tint = color
                        scope.launch {
                            // (no answer is needed; where there is no page, nothing happens)
                            runCatching { state.evaluateJavaScript("document.documentElement.style.setProperty('--accent', '${color.css()}')") }
                        }
                    },
                    Modifier.testTag("tint"), alpha = false, compact = true,
                )
                OutlinedButton({
                    scope.launch {
                        log = try {
                            "The page answered:\n\n`${state.evaluateJavaScript(AskForSize).take(300)}`"
                        } catch (e: WebViewScriptException) {
                            "The script failed: ${e.message?.take(300)}"
                        }
                    }
                }, Modifier.testTag("ask")) { Text("Ask the page for its size") }
                HorizontalDivider()
                Text("From the page to Raven", Modifier.alpha(0.6f))
                MarkdownText(log, Modifier.testTag("log"))
            }
        }
    }
}

/** A page of the sample's own that asks the app for a colour, awaiting raven.call, and links to the web. */
internal const val BridgePage: String = """<!doctype html><html><head><title>The bridge</title>
<style>body { font: 15px system-ui; margin: 2em; } #swatch { width: 120px; height: 60px; border-radius: 8px; background: #ccc; }</style>
</head><body>
<h1>The bridge</h1>
<p><button id="pick">Pick a colour</button> asks the app with <code>raven.call("pickColor")</code> and awaits its answer.</p>
<div id="swatch"></div><p id="answer"></p>
<p><a href="https://example.com/">A page of the web</a> opens in the browser.</p>
<script>
document.getElementById('pick').onclick = async function () {
  try {
    var colour = await window.raven.call('pickColor');
    document.getElementById('swatch').style.background = colour;
    document.getElementById('answer').textContent = 'The app answered ' + colour;
  } catch (e) {
    document.getElementById('answer').textContent = 'The app refused: ' + e.message;
  }
};
</script></body></html>"""
