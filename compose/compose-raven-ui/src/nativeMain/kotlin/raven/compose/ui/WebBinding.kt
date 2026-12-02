@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui

import raven.cinterop.R_FALSE
import raven.cinterop.R_TRUE
import raven.cinterop.Rsystem_web_view_set_navigation_callback
import raven.cinterop.Rsystem_web_view_set_call_callback
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.staticCFunction
import raven.cinterop.RSystemWebViewEvent
import raven.cinterop.Rid
import raven.cinterop.Rsystem_web_view_set_event_callback
import raven.cinterop.Rsystem_web_view_set_message_callback
import raven.native.toRavenString

// The system web view's event kinds.

/** Something happened in the page: another address, a title, a load starting, ending or failing. */
@InternalComposeRavenApi
public val WebViewChanged: Event<(event: RSystemWebViewEvent) -> Unit> = Event { widget, userData ->
    Rsystem_web_view_set_event_callback(widget, onWebViewEvent, userData)
}

/** The page sent a message with `window.raven.postMessage(value)`: a string as sent, anything else as JSON. */
@InternalComposeRavenApi
public val WebViewMessage: Event<(message: String) -> Unit> = Event { widget, userData ->
    Rsystem_web_view_set_message_callback(widget, onWebViewMessage, userData)
}

/** The page called `window.raven.call(name, value)`: Raven's id of the call, its name and its value. */
@InternalComposeRavenApi
public val WebViewCall: Event<(id: ULong, name: String, value: String) -> Unit> = Event { widget, userData ->
    Rsystem_web_view_set_call_callback(widget, onWebViewCall, userData)
}

/** The page starts a navigation: its address and whether it asks for a new window; false cancels it. */
@InternalComposeRavenApi
public val WebViewNavigation: Event<(url: String, newWindow: Boolean) -> Boolean> = Event { widget, userData ->
    Rsystem_web_view_set_navigation_callback(widget, onWebViewNavigation, userData)
}

/** Raven's call callback, for a test that sends a call as Raven would. */
@InternalComposeRavenApi
public val onWebViewCall: kotlinx.cinterop.CPointer<kotlinx.cinterop.CFunction<(Rid, ULong, CPointer<ByteVar>?, CPointer<ByteVar>?, COpaquePointer?) -> Unit>> =
    staticCFunction { _: Rid, id: ULong, name: CPointer<ByteVar>?, value: CPointer<ByteVar>?, userData: COpaquePointer? ->
        dispatchEvent(userData, WebViewCall) { it(id, name.toRavenString(), value.toRavenString()) }
    }

/** Raven's navigation callback, for a test that asks as Raven would. */
@InternalComposeRavenApi
public val onWebViewNavigation: kotlinx.cinterop.CPointer<kotlinx.cinterop.CFunction<(Rid, CPointer<ByteVar>?, Int, COpaquePointer?) -> Int>> =
    staticCFunction { _: Rid, url: CPointer<ByteVar>?, newWindow: Int, userData: COpaquePointer? ->
        var allowed = true
        dispatchEvent(userData, WebViewNavigation) { allowed = it(url.toRavenString(), newWindow != 0) }
        if (allowed) R_TRUE else R_FALSE
    }

/** Raven's event callback, for a test that sends an event as Raven would. */
@InternalComposeRavenApi
public val onWebViewEvent: kotlinx.cinterop.CPointer<kotlinx.cinterop.CFunction<(Rid, RSystemWebViewEvent, COpaquePointer?) -> Unit>> =
    staticCFunction { _: Rid, event: RSystemWebViewEvent, userData: COpaquePointer? ->
        dispatchEvent(userData, WebViewChanged) { it(event) }
    }

/** Raven's message callback, for a test that sends a message as Raven would. */
@InternalComposeRavenApi
public val onWebViewMessage: kotlinx.cinterop.CPointer<kotlinx.cinterop.CFunction<(Rid, CPointer<ByteVar>?, COpaquePointer?) -> Unit>> =
    staticCFunction { _: Rid, message: CPointer<ByteVar>?, userData: COpaquePointer? ->
        dispatchEvent(userData, WebViewMessage) { it(message.toRavenString()) }
    }

/** What Raven's callbacks are given for this node, for a test that calls one as Raven would. */
@InternalComposeRavenApi
public val RavenNode.callbackUserData: COpaquePointer get() = userData
