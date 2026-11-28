@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui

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
