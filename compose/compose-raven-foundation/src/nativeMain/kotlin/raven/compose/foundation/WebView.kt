package raven.compose.foundation

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import raven.compose.ui.WebViewNavigation
import raven.compose.ui.WebViewCall
import raven.cinterop.Rsystem_web_view_get_native_handle
import raven.cinterop.Rsystem_web_view_reply
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.CPointed
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.staticCFunction
import kotlinx.cinterop.toCPointer
import kotlinx.cinterop.toLong
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import raven.cinterop.RSystemWebViewEvent
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_SYSTEM_WEB_VIEW
import raven.cinterop.Rid
import raven.cinterop.Rsystem_web_view_can_go_back
import raven.cinterop.Rsystem_web_view_can_go_forward
import raven.cinterop.Rsystem_web_view_get_error
import raven.cinterop.Rsystem_web_view_get_title
import raven.cinterop.Rsystem_web_view_get_url
import raven.cinterop.Rsystem_web_view_go_back
import raven.cinterop.Rsystem_web_view_go_forward
import raven.cinterop.Rsystem_web_view_is_loading
import raven.cinterop.Rsystem_web_view_is_supported
import raven.cinterop.Rsystem_web_view_load_file
import raven.cinterop.Rsystem_web_view_load_html
import raven.cinterop.Rsystem_web_view_load_url
import raven.cinterop.Rsystem_web_view_reload
import raven.cinterop.Rsystem_web_view_run_javascript
import raven.cinterop.Rsystem_web_view_stop
import raven.cinterop.Rwidget_is_valid
import raven.compose.ui.Modifier
import raven.compose.ui.RavenWidget
import raven.compose.ui.WebViewChanged
import raven.compose.ui.WebViewMessage
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.WidgetFollower
import raven.compose.ui.bind
import raven.native.toRavenString
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** A script run by [WebViewState.evaluateJavaScript] failed, or couldn't run: [message] says why, as the engine or Raven does. */
public class WebViewScriptException(message: String) : Exception(message)

/** A page to show, kept until the view is there. */
private sealed interface WebLoad {
    data class Url(val url: String) : WebLoad
    data class Html(val html: String, val baseUrl: String?) : WebLoad
    data class File(val path: String) : WebLoad
}

/**
 * A [WebView]'s page: [url], [title], [isLoading], [error] (null when all is well), [canGoBack] and
 * [canGoForward], read again on each of Raven's events; and the commands. The URL isn't a parameter
 * of the view: the state loads a page and follows it. Where the system has no engine (see
 * [WebView.isSupported]), [url] keeps what it was given, the commands do nothing and scripts throw.
 * Remember it with [rememberWebViewState] or [rememberWebViewStateWithHtml].
 */
@Stable
public class WebViewState private constructor(private var pending: WebLoad?) {
    public constructor(url: String) : this(WebLoad.Url(url))

    internal constructor(html: String, baseUrl: String?) : this(WebLoad.Html(html, baseUrl))

    /** The address of the page shown; where there is no engine, the one asked for. */
    public var url: String by mutableStateOf((pending as? WebLoad.Url)?.url ?: (pending as? WebLoad.Html)?.baseUrl ?: "")
        private set

    /** The title of the page; "" when it has none. */
    public var title: String by mutableStateOf("")
        private set

    public var isLoading: Boolean by mutableStateOf(false)
        private set

    /** Why the last page couldn't be shown; null when all is well. */
    public var error: String? by mutableStateOf(null)
        private set

    public var canGoBack: Boolean by mutableStateOf(false)
        private set

    public var canGoForward: Boolean by mutableStateOf(false)
        private set

    private var widget: Rid? = null

    // The scripts waiting for their answer, by the id Raven is given for each.
    private val scripts = HashMap<Long, CancellableContinuation<String>>()

    private fun view(): Rid? = widget?.takeIf { Rwidget_is_valid(it) == R_TRUE }

    /** Goes to [url] ("https://...", "file:///...", "about:blank"). */
    public fun loadUrl(url: String): Unit = load(WebLoad.Url(url))

    /** Shows [html], its relative addresses looked for at [baseUrl]. */
    public fun loadHtml(html: String, baseUrl: String? = null): Unit = load(WebLoad.Html(html, baseUrl))

    /** Shows the file at [path] (an .html file, and what it refers to in its folder). */
    public fun loadFile(path: String): Unit = load(WebLoad.File(path))

    public fun reload() {
        view()?.let { Rsystem_web_view_reload(it) }
    }

    public fun stop() {
        view()?.let { Rsystem_web_view_stop(it) }
    }

    public fun goBack() {
        view()?.let { Rsystem_web_view_go_back(it) }
    }

    /**
     * The system's view, to go further than this API: a `WKWebView*` on macOS, an `ICoreWebView2*` on
     * Windows (null until WebView2 has made it, a moment after); null without an engine or a view.
     */
    public val nativeHandle: COpaquePointer? get() = view()?.let { Rsystem_web_view_get_native_handle(it) }

    public fun goForward() {
        view()?.let { Rsystem_web_view_go_forward(it) }
    }

    /**
     * Runs [script] in the page and returns its last value as JSON ("42", "\"text\"", "null"), a
     * promise awaited. Throws [WebViewScriptException] with the engine's error, or Raven's where
     * there is no engine or no view. Cancelled before the answer, the answer is dropped.
     */
    public suspend fun evaluateJavaScript(script: String): String {
        val view = view() ?: throw WebViewScriptException("the web view isn't shown")
        return suspendCancellableCoroutine { continuation ->
            val id = nextScript++
            scripts[id] = continuation
            waiting[id] = this
            continuation.invokeOnCancellation {
                scripts.remove(id)
                waiting.remove(id)
            }
            Rsystem_web_view_run_javascript(view, script, onScriptResult, id.toCPointer<CPointed>())
        }
    }

    /** The answer to script [id]: its JSON, or null and why it failed. */
    internal fun answered(id: Long, result: String?, error: String?) {
        val continuation = scripts.remove(id) ?: return
        if (result != null) continuation.resume(result) else continuation.resumeWithException(WebViewScriptException(error ?: "the script failed"))
    }

    private fun load(page: WebLoad) {
        val view = view()
        if (view == null) {
            pending = page
            if (page is WebLoad.Url) url = page.url
            return
        }
        when (page) {
            is WebLoad.Url -> Rsystem_web_view_load_url(view, page.url)
            is WebLoad.Html -> Rsystem_web_view_load_html(view, page.html, page.baseUrl)
            is WebLoad.File -> Rsystem_web_view_load_file(view, page.path)
        }
        read(view)
    }

    internal fun attach(view: Rid): Boolean {
        if (widget != null && widget != view) {
            warnSecondScrollable("WebViewState")
            return false
        }
        widget = view
        pending?.let {
            pending = null
            load(it)
        }
        read(view)
        return true
    }

    internal fun detach(view: Rid) {
        if (widget != view) return
        widget = null
        // Raven forgets the scripts of a view that goes: they would wait for ever.
        val left = scripts.toMap()
        scripts.clear()
        left.forEach { (id, continuation) ->
            waiting.remove(id)
            continuation.resumeWithException(WebViewScriptException("the web view went away before the script answered"))
        }
    }

    /** What the page is now, as Raven has it: on each of its events, and after each load. */
    internal fun read(view: Rid) {
        Rsystem_web_view_get_url(view).toRavenString().let { if (it != url) url = it }
        Rsystem_web_view_get_title(view).toRavenString().let { if (it != title) title = it }
        (Rsystem_web_view_is_loading(view) == R_TRUE).let { if (it != isLoading) isLoading = it }
        Rsystem_web_view_get_error(view).toRavenString().ifEmpty { null }.let { if (it != error) error = it }
        (Rsystem_web_view_can_go_back(view) == R_TRUE).let { if (it != canGoBack) canGoBack = it }
        (Rsystem_web_view_can_go_forward(view) == R_TRUE).let { if (it != canGoForward) canGoForward = it }
    }

    internal companion object {
        // The states waiting for an answer, by script id: Raven is given the id, not a reference,
        // so an answer that comes after its state let go of the script finds nothing.
        val waiting = HashMap<Long, WebViewState>()
        var nextScript = 1L
    }
}

private val onScriptResult = staticCFunction { _: Rid, result: CPointer<ByteVar>?, error: CPointer<ByteVar>?, userData: COpaquePointer? ->
    val id = userData.toLong()
    // (nothing thrown crosses into C)
    runCatching { WebViewState.waiting.remove(id)?.answered(id, result?.toRavenString(), error?.toRavenString()) }
    Unit
}

/** A [WebViewState] going to [url] once its view is shown. */
@Composable
public fun rememberWebViewState(url: String): WebViewState = remember { WebViewState(url) }

/** A [WebViewState] showing [html] once its view is shown, its relative addresses looked for at [baseUrl]. */
@Composable
public fun rememberWebViewStateWithHtml(html: String, baseUrl: String? = null): WebViewState = remember { WebViewState(html, baseUrl) }

/** Points a [WebViewState] at its view while the view's node holds it. */
private class WebFollower : WidgetFollower {
    var widget: Rid? = null
        private set
    private var attached: WebViewState? = null

    var state: WebViewState? = null
        set(value) {
            if (value === field) return
            widget?.let { view ->
                attached?.detach(view)
                attached = value?.takeIf { it.attach(view) }
            }
            field = value
        }

    fun changed() {
        widget?.let { attached?.read(it) }
    }

    override fun attach(widget: Rid) {
        this.widget = widget
        attached = state?.takeIf { it.attach(widget) }
    }

    override fun follow(widget: Rid) = Unit

    override fun detach(widget: Rid) {
        attached?.detach(widget)
        attached = null
        this.widget = null
    }
}

private val WebWidget = WidgetDescriptor("WebView", R_WIDGET_SYSTEM_WEB_VIEW, events = listOf(WebViewChanged, WebViewMessage, WebViewCall, WebViewNavigation))

/** A navigation the page starts: where to, and whether it asks for a new window (target="_blank", window.open). */
public data class WebNavigation(val url: String, val isNewWindow: Boolean)

/** What a [rememberWebViewBridge] block declares: a handler for each name a page calls. */
public class WebViewBridgeScope internal constructor() {
    internal val handlers = LinkedHashMap<String, suspend (String) -> String>()

    /** Answers the page's `raven.call(name, value)` with what [handler] returns; a throw rejects it with its message. */
    public fun on(name: String, handler: suspend (value: String) -> String) {
        handlers[name] = handler
    }
}

/** The handlers a page's `window.raven.call` reaches, given to [WebView]. */
@Stable
public class WebViewBridge internal constructor() {
    internal var handlers: Map<String, suspend (String) -> String> = emptyMap()
}

/**
 * The handlers of a page's `raven.call(name, value)`, declared with `on(name) { value -> reply }`,
 * the latest of each composition used. Strings both ways.
 */
@Composable
public fun rememberWebViewBridge(handlers: WebViewBridgeScope.() -> Unit): WebViewBridge {
    val bridge = remember { WebViewBridge() }
    bridge.handlers = WebViewBridgeScope().apply(handlers).handlers
    return bridge
}

/** How a call is answered; the tests replace [webCalls] to see the replies. */
internal open class WebCalls {
    open fun reply(view: Rid, id: ULong, result: String?, error: String?) = Rsystem_web_view_reply(view, id, result, error)
}

internal var webCalls: WebCalls = WebCalls()

/**
 * Web pages shown by the system's engine (WebKit on macOS, WebView2 on Windows) over Raven's
 * SystemWebView: a native view of its own kept over the widget, following its place, size and
 * visibility, so Raven can't draw over it (menus and popups that cross it go under it). [state]
 * loads the pages and follows them; [onMessage] receives what a page sends with
 * `window.raven.postMessage(value)`: a string as it was sent, anything else as JSON. Every page the
 * view shows can send one: check it as any input. Where there is no engine (see [isSupported]) the
 * same view shows Raven's message. What Raven paints over it (menus, popups, tooltips) is cut out of it.
 *
 * A page's `window.raven.call(name, value)` returns a promise [bridge] settles: its handler for
 * the name runs in this composition's scope, its result resolving the promise, a throw rejecting it
 * with its message, and the view leaving cancelling it (the call rejected); a name without a
 * handler is rejected with "no handler for name". [onNavigate] is asked before a navigation the
 * page starts (a link, a redirect, a new window): false cancels it; the app's own loads aren't asked
 * about.
 */
@Composable
public fun WebView(
    state: WebViewState,
    modifier: Modifier = Modifier,
    bridge: WebViewBridge? = null,
    onNavigate: (WebNavigation) -> Boolean = { true },
    onMessage: (String) -> Unit = {},
) {
    val follower = remember { WebFollower() }
    val scope = rememberCoroutineScope()
    val latestBridge by rememberUpdatedState(bridge)
    RavenWidget(WebWidget, modifier, {
        bind(follower)
        set(state) { follower.state = it }
        bind({ _: RSystemWebViewEvent -> follower.changed() }, WebViewChanged)
        bind(onMessage, WebViewMessage)
        bind({ url: String, newWindow: Boolean -> onNavigate(WebNavigation(url, newWindow)) }, WebViewNavigation)
        bind({ id: ULong, name: String, value: String ->
            val view = follower.widget
            val handler = latestBridge?.handlers?.get(name)
            if (view == null) {
                Unit
            } else if (handler == null) {
                webCalls.reply(view, id, null, "no handler for $name")
            } else {
                scope.launch {
                    val answer = try {
                        Result.success(handler(value))
                    } catch (e: CancellationException) {
                        // (the view is leaving: the page goes with it, or hears the rejection)
                        if (Rwidget_is_valid(view) == R_TRUE) webCalls.reply(view, id, null, "cancelled")
                        throw e
                    } catch (t: Throwable) {
                        Result.failure(t)
                    }
                    if (Rwidget_is_valid(view) != R_TRUE) return@launch
                    answer.fold(
                        { webCalls.reply(view, id, it, null) },
                        { webCalls.reply(view, id, null, it.message ?: it.toString()) },
                    )
                }
            }
        }, WebViewCall)
    })
}

/** Where [WebView] shows pages. */
public object WebView {
    /** Whether the system has an engine Raven can embed, with a window system: false on Linux, headless, and Windows without WebView2. */
    public val isSupported: Boolean get() = Rsystem_web_view_is_supported() == R_TRUE
}
