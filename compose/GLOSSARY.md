# compose-raven

The layer that lets Kotlin/Native code describe a Raven user interface with the Compose runtime,
the way compose-ui does for Skia and Mosaic does for terminals.

## Language

**compose-raven**:
The family of Kotlin/Native modules that drives Raven's retained widgets from the Compose runtime, the way the Compose name covers runtime, ui, foundation and material.
_Avoid_: compose-ui (that is the Skia-bound JetBrains/Google layer), Raven bindings (those are the per-language C API wrappers in `bindings/`)

**Compose runtime**:
The tree-agnostic core of Compose (composition, recomposition, snapshot state), below UI, Foundation and Material.
_Avoid_: Compose (unqualified), Jetpack Compose

**Raven widget**:
An object in Raven's retained widget tree, addressed by a handle; Raven owns its layout and painting.
_Avoid_: control, view, component

**compose-raven-native**:
The lowest compose-raven module: Raven's C API as seen from Kotlin/Native, with no Compose in it. The modules above it wrap it, so apps never see it.
_Avoid_: compose-raven (that is the family), the binding (ambiguous with the generated bindings in `bindings/`)

**Node**:
What the Compose runtime's tree is made of: each node stands for exactly one Raven widget, and the tree of nodes mirrors the Raven widget tree under a window's root.
_Avoid_: element, view, layout node (that is compose-ui's measuring node)

**UI thread**:
The one thread that starts Raven and runs its event loop; every change to Raven widgets, and every recomposition, happens on it. Other threads reach it only by posting work to it.
_Avoid_: main thread (it is the main thread on macOS, but the term names the role, not the OS thread)

**Modifier**:
How a composable states its place in its parent (padding around it, its size, how it aligns, what share of free space it takes) the decoration any widget can have (its material, its tooltip), the input any widget can receive (clicks, pointer and key events, focus), and what it tells screen readers (its semantics). What one kind of widget is or shows, including its own colours, belongs to its parameters, not its Modifier.
_Avoid_: slot (Raven's word for the same settings, as seen from the parent), layout params

**Controlled input**:
An input composable whose shown value is always the value the app composed. A user's edit is only a proposal, which the app accepts by updating its state; otherwise the input goes back to the composed value.
_Avoid_: bound field, two-way binding

**Gesture**:
One user intent read from a run of pointer events, from a press to its release: a tap, a double tap, a long press, a drag. Several gestures can be waiting on the same press until one of them claims the pointer.
_Avoid_: event (one event is a single press, move or release), interaction

**Claim**:
What a gesture does once it is sure of itself, such as a drag that has moved past the touch slop or a long press that has fired. From then until the release, the pointer's events go only to the widget that claimed it, and every other gesture waiting on that press is cancelled.
_Avoid_: grab, lock; capture (the mechanism Raven uses for it, not the moment it happens)

**Transfer**:
Drag and drop: content handed from a drag source to a drop target by the user's drag, ending as a move, a copy, or nothing when it is dropped where nothing takes it or cancelled. A drag on its own is only the gesture.
_Avoid_: drag (that is the gesture alone), drop (that is only the transfer's end)

**Drag source**:
What a transfer starts from: the widget whose content the user picked up, which learns at the end whether the content was moved, copied or not taken.
_Avoid_: origin

**Drop target**:
A widget that may take a transfer. It is asked whether it wants the transfer when the pointer comes over it, and it decides whether to take it when the content is dropped. Content dropped from other applications comes to drop targets too.
_Avoid_: drop zone, receiver

**Popup**:
Content shown over the window next to a place in it, without blocking the rest. A click outside or Escape asks for it to go, and it goes only when the app stops showing it. A dialog blocks the window instead, and a menu is a list of commands with Raven's own look.
_Avoid_: overlay, flyout, dropdown (that is the menu opened from a button)

**Line**:
One row of a vertical lazy grid, or one column of a horizontal one: the items side by side across the scrolling direction. It is as long, along the scroll, as its longest item. An item's span is how many cells of its line it takes.
_Avoid_: row or column (each is right for one orientation only)

**Floating window**:
The window Raven makes for panels torn off a dock area, titled with the panel's title. Closing it puts its panels back. It isn't one of the app's windows: what the panels show still belongs to the window they were torn from, their home window.
_Avoid_: torn-off window, child window, Window (that is a window the app declares)

**Phase**:
A numbered stage of compose-raven's roadmap (phase 1, phase 2, ...): a set of capabilities built together, and the sample ports they unlock.
_Avoid_: v1, wave, release (a phase is a stage of planning, not a published version)

**Batch**:
A group of a phase's capabilities that are designed and ticketed together, proved by a sample port or a test app where one exists. A phase holds several batches.
_Avoid_: milestone (a roadmap section), wave, sprint

**Content node**:
The hidden container compose-raven puts inside a widget that takes only one child (a button, a surface, an expander), so that its content may hold any number of children. Modifiers, semantics and tests never see it.
_Avoid_: wrapper, inner box

**Decoration**:
The hidden widgets compose-raven puts around a composable's own widget to draw what its Modifier asks for (a background, a border, a shadow). Its Modifier decides them, but tests, semantics and screen readers never see them.
_Avoid_: wrapper, decorator box, Surface (that is a composable an app writes)

**Content colour**:
The colour text and icons are drawn in where they sit. Raven's own text colour there, which follows the theme, hover, pressing and being disabled, until an ancestor provides one of its own (a surface's or a button's content colour, or `LocalContentColor` given outright).
_Avoid_: tint (what one icon or image is drawn in), foreground colour

**Size layer**:
A hidden widget compose-raven puts around a composable's own widget to size or place it as its Modifier asks (`wrapContentSize`, `aspectRatio`), as a decoration does for drawing. Tests, semantics and screen readers never see it.
_Avoid_: wrapper, size box (Raven's widget that one kind is made of)

**Scroll layer**:
The hidden scrolling widget compose-raven puts around a composable's own widget for `verticalScroll` or `horizontalScroll`: the Modifier before it sizes what is seen, the rest goes on what scrolls inside. Like a size layer, tests and screen readers see the composable, not the layer.
_Avoid_: scroll container (that is `VerticalScroll {}`, a composable an app writes), viewport (the part of it that is seen)

**Layout layer**:
A hidden widget compose-raven puts around a composable's own widget to run the app's own measuring and placing (`Modifier.layout`) at that place in its Modifier. Like the other layers, tests and screen readers see the composable, not the layer.
_Avoid_: layout node, layout wrapper

**Host epoch**:
Which run of Raven an object belongs to. Raven starts and stops more than once in a process (every test does), and an object from an earlier run must never touch the current one.
_Avoid_: session, generation (Raven's own word for its handle counters)

**Resource root**:
The folder relative resource paths (images, fonts) resolve against: `resources/` beside the executable unless the application names another. Files embedded with `registerResource` are found before it.
_Avoid_: assets folder, working directory (the current directory plays no part)

**Port gap**:
A part of a C example that its sample port leaves out because the phase it ports in doesn't provide it yet. Every port gap names the later phase that completes it; there is no gap without one.
_Avoid_: missing feature, TODO (a TODO has no owner; a port gap always has a phase)

**Accessible**:
One thing a screen reader, a test or an agent sees in a Raven window: the window, a widget that means something (not one that only lays others out), or an item of a widget, such as a list row or a tab. What the user perceives, rather than how the UI is built.
_Avoid_: node (compose-raven's Compose node, above), element, control

**Selector**:
A short text that says which accessibles to find, by role, name, text or the widget's XML name (`role=button name="Save"`). Tests, previews' scripts and agents' tools all write the same selectors.
_Avoid_: locator, query, matcher (compose-raven's `NodeMatcher`, over Compose nodes)

**Idle**:
When a host has nothing left to do before the screen shows the app's state: no recomposition, snapshot apply or dispatched task pending. Running animations don't count, so an animation never keeps it from being idle. Tests and agents' tools both wait for it before they look at the screen.
_Avoid_: settled, stable, quiescent

**Preview**:
A piece of UI rendered to an image file with no window shown, for people and agents to look at: how a design idea, a variant of a screen or a change looks, without running the app.
_Avoid_: snapshot (Compose's word for its state), screenshot (a capture of the screen, which a preview never touches), mock-up

**Raven MCP**:
The part of Raven that lets an agent use a running app over the Model Context Protocol: the app publishes tools, and the agent lists and calls them.
_Avoid_: MCP middleware, MCP bridge, the MCP server (the server is only its listening end)

**Action**:
Raven's named event: a name a widget fires (`file.save`), answered by the function bound to it or by one of Raven's own. An action is Raven's; it reaches an agent only when it is published as a tool.
_Avoid_: command, tool

**Tool**:
Something an app publishes in Raven MCP's list for an agent to call: a name, a description, the arguments it takes, and the app's code that answers it.
_Avoid_: action (Raven's own word, see above), command, endpoint

**Call**:
One use of a tool by an agent, with its arguments. Every call gets exactly one reply, even one the agent has cancelled.
_Avoid_: request, invocation

**Reply**:
The app's answer to a call: a result the agent reads, or a failure it can react to.
_Avoid_: response (the protocol's word for its own messages), return value

**Baked vector**:
A vector picture whose drawing was written out as SVG text when the app was built, rather than described path by path while it runs. A baked icon, such as `Icons.Filled.Search`, is a baked vector that is an icon.
_Avoid_: precompiled icon, prebuilt icon

**Kotlin Multiplatform**:
Kotlin's way of building one codebase for several targets; for compose-raven, the Gradle setup and Kotlin/Native toolchain an app builds with. It says nothing about UI.
_Avoid_: KMP alone where it could be read as Compose Multiplatform, multiplatform Compose

**Compose Multiplatform**:
JetBrains' UI framework that brings compose-ui, foundation and Material, drawn with Skia, to desktop, iOS and the web. compose-raven sits beside it, sharing the Compose runtime but not its UI layers.
_Avoid_: CMP alone, Compose (unqualified), Kotlin Multiplatform
