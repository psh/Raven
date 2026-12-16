# compose-raven specification

**Status: phases 1, 2 and 3 complete.** Every decision below is settled. Both wayfinder maps,
[compose-raven spec](issues/maps/0001-compose-raven-spec.md) and
[compose-raven phase 3 spec](issues/maps/0023-compose-raven-phase-3-spec.md), are closed. What remains
is fog, listed on the phase 3 map and in [`roadmap.md`](roadmap.md), for a future phase 5 map. The vocabulary is in
[`compose/GLOSSARY.md`](../GLOSSARY.md).

## 1. Overview

compose-raven is a family of Kotlin/Native modules that drives Raven's retained widgets from the
Compose runtime. It works like a native-widgets binding. Each composable node owns exactly one
Raven widget. Raven lays the widgets out and paints them, and Compose only manages the tree. Mosaic
is the model for wiring the Compose runtime to a tree of its own.

Two standing preferences shape every section:

- **Compose conventions and ergonomics.** Names, parameter shapes, defaults and behaviour follow
  Compose. Where Raven differs, compose-raven adapts to Compose, and the
  [Differences from Compose](#12-differences-from-compose) table lists every place where the two
  still differ.
- **Keep it slim.** Phase 1 is the smallest spec that makes a real small tool. Everything else is on
  the [Roadmap](#13-roadmap).

An app looks like this:

```kotlin
fun main() = singleWindowApplication(title = "Hello", width = 800, height = 600) {
    var count by remember { mutableStateOf(0) }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Clicked $count times")
        Button(onClick = { count++ }) { Text("Add") }
    }
}
```

The app never calls Raven directly.

## 2. Modules and build

compose-raven is a standalone Gradle build rooted at `compose/`, with these modules:

| Module | Contents | Depends on |
|---|---|---|
| `compose-raven-native` | The cinterop over `Raven.h` (`raven.cinterop`) and the small public helpers in `raven.native` ([section 3](#3-compose-raven-native)). It contains no Compose code. | libraven |
| `compose-raven-ui` | The core, in `raven.compose.ui`: the host and windows, the Applier and node, the binding layer ([section 5](#5-node-model-and-applier)), `Modifier`, `Dp`, input, semantics, theming plumbing | `compose-raven-native` with `implementation`, so apps don't see it; `androidx.compose.runtime:runtime`; from phase 3, `androidx.lifecycle:lifecycle-runtime-compose` and `androidx.savedstate:savedstate-compose` with `api`, for the window owners |
| `compose-raven-foundation` | The composables, in `raven.compose.foundation`: thin declarations over the binding layer | `compose-raven-ui` with `api`; `compose-raven-native` with `implementation`; from phase 5, `kotlinx-datetime` with `api`, for the date and time pickers |
| `compose-raven-bom` (phase 4) | Version constraints for every module and `androidx.compose.runtime` | none |
| `compose-raven-navigation3` (phase 3, opt-in; in `compose/navigation/`) | Navigation 3's Scene layer and `NavDisplay`, adapted from AndroidX 1.2.1 (Apache-2.0, with NOTICE) ([section 8](#8-component-vocabulary)) | `compose-raven-foundation`, `androidx.navigation3:navigation3-runtime` |
| `compose-raven-decompose` (opt-in, in `compose/navigation/`) | Decompose over compose-raven, package `raven.compose.decompose`: `subscribeAsState`, `Children`, `rememberRootComponentContext` ([section 8](#decompose-compose-raven-decompose)) | `compose-raven-foundation`, Decompose |
| `compose-raven-circuit` (opt-in, in `compose/navigation/`) | Circuit over compose-raven, package `raven.compose.circuit`: `Ui`, `Circuit`, `CircuitContent`, `NavigableCircuitContent`, the back stack and navigators ([section 8](#circuit-compose-raven-circuit)) | `compose-raven-foundation`, Circuit's runtime |
| `compose-raven-voyager` (opt-in, in `compose/navigation/`, macOS only) | Voyager's back for compose-raven, package `raven.compose.voyager`: `VoyagerBackHandler`, `RavenNavigator` ([section 8](#voyager-compose-raven-voyager)) | `compose-raven-foundation`, Voyager |
| `compose-raven-xml` (phase 5; published in phase 4) | The XML translator as a library, package `raven.compose.xml`: the parse adapter, `translate()`, `translateFolder()` and `withHeadlessRaven` ([section 10](#compose-raven-xml-and-raven-xml2compose-phase-5-published-in-phase-4)). It generates source for `compose-raven-foundation` without depending on it | `compose-raven-native` (`implementation`) |
| `tools/raven-xml2compose` (phase 5; published in phase 4) | Command-line translator over a folder ([section 10](#compose-raven-xml-and-raven-xml2compose-phase-5-published-in-phase-4)) | `compose-raven-xml` |
| `compose-raven-ui-test` (Raven MCP) | The matchers (public, package `raven.compose.ui.test`), finding nodes and the actions on a host, headless or live (`@InternalComposeRavenApi`), with no `kotlin.test` ([section 9](#9-testing)) | `compose-raven-foundation` (`api`), `compose-raven-native` (`implementation`) |
| `compose-raven-mcp` (opt-in) | Raven MCP for apps, package `raven.compose.mcp`: `McpConfig` and the `mcp` overloads of `application`, `McpServer`, `McpTool`, `McpStatus`, and the UI tools over Compose semantics ([`mcp.md`](mcp.md#compose-raven-mcptool)) | `raven-mcp` (`api`, its klib), `compose-raven-foundation` (`api`), `kotlinx-serialization-json` (`api`), `compose-raven-ui-test` and `compose-raven-native` (`implementation`) |
| `compose-raven-test` | The public test harness, package `raven.compose.ui.test`: `runRavenTest`, finders, actions, assertions, `mainClock`, leak checks ([section 9](#9-testing)) | `compose-raven-ui-test` (`api`), `compose-raven-foundation` (`api`), `compose-raven-native` (`implementation`) |
| `compose-raven-vulkan` (phase 3, opt-in) | Cinterop over `raven_vulkan.h` (`raven.vulkan.cinterop`, public by design), `VulkanViewport`, Vulkan-backed textures, device access and sharing ([section 8](#8-component-vocabulary)) | `compose-raven-foundation` |
| `compose-raven-opengl` (phase 3, opt-in) | `OpenGLViewport` with a managed context (EGL on Linux, `NSOpenGLContext` on macOS), `OpenGLTexture` | `compose-raven-foundation` |
| `compose-raven-lottie` (phase 5, opt-in) | Lottie animations over ThorVG, package `raven.compose.lottie`: `rememberLottieComposition`, `animateLottieCompositionAsState` and `LottieAnimation` ([section 8](#lottie-animations-phase-5-compose-raven-lottie)). ThorVG is built from source and linked statically, so apps without the module don't link it | `compose-raven-foundation` |
| `compose-raven-material-icons-core` (opt-in) | Compose's core Material icons, package `raven.compose.material.icons`: `Icons` and its styles, the 280 getters baked at build time by `raven.compose-icons` from Google's drawables, downloaded into its build folder as `icons/drawables.txt` lists them, and `materialIcon` and `materialPath` ([section 6](#bundled-material-icons-compose-parity)) | `compose-raven-ui` (`api`) |
| `compose-raven-material-icons-extended` (opt-in) | Compose's extended Material icons, in the same packages: 11,105 getters on core's `Icons`, baked the same way from its own `icons/drawables.txt` ([section 6](#bundled-material-icons-compose-parity)) | `compose-raven-material-icons-core` (`api`) |
| `samples/hello`, `samples/xml-translator` | Executable samples ([section 10](#10-samples)) | `compose-raven-foundation`, plus `compose-raven-xml` for `xml-translator` from phase 5 |

The core and the composables are separate modules from the start: almost all of the complexity is
in `compose-raven-ui`, and the composables stay thin declarations over its binding layer. Apps
depend on `compose-raven-foundation`, which brings `compose-raven-ui` with it.

- **Toolchain**: Kotlin 2.4.21 with `kotlin("multiplatform")` and
  `org.jetbrains.kotlin.plugin.compose`. The dependency is `androidx.compose.runtime:runtime:1.12.1`
  from Google Maven; the JetBrains coordinates only redirect to it. Neither Compose UI nor the
  `org.jetbrains.compose` plugin is used. The window owners (phase 3) add
  `lifecycle-runtime-compose` and `savedstate-compose:1.4.0`, the versions
  `navigation3-runtime` 1.2.1 brings; they need only the Compose runtime. Lifecycle is 2.11.1 from
  phase 5 (2.10.0 before), with `lifecycle-viewmodel-compose` for the windows' ViewModel stores.
- **Targets**: `macosArm64` and `linuxX64`, plus `mingwX64` from phase 4. Each target builds and is
  tested on its own host, with no cross-compilation. On Windows, libraven is built with Raven's
  `mingw` CMake preset under MSYS2 MINGW64. The implementation first verifies that it links with
  Kotlin/Native's `mingwX64` toolchain, and the fallback is Kotlin/Native's own clang.
- **Building libraven**: a Gradle task runs CMake on the repo root into
  `compose/build/raven/<target>`. The build is always `Release`, with `RAVEN_BUILD_EXAMPLES`,
  `RAVEN_BUILD_TESTS`, `RAVEN_BUILD_TOOLS` and `RAVEN_BUILD_WEB` off. The cinterop task depends on
  it.
- **Linking**: static. `raven.def` bundles `libraven.a` (`staticLibraries` + `libraryPaths`).
  `linkerOpts` adds `-framework AppKit -framework QuartzCore -framework Metal -framework
  CoreFoundation` on macOS, `-lX11 -ldl -lpthread -lm` on Linux, and `-luser32 -lgdi32 -lshell32
  -lcomdlg32 -lole32 -lwinhttp` on Windows. A build check fails if these drift from
  `RAVEN_LIBRARIES` in `CMakeLists.txt`.
- **MoltenVK** is needed at run time only. Raven loads Vulkan dynamically, so nothing is linked.
  On macOS, users install it with `brew install molten-vk` or the Vulkan SDK.
- **Publishing** (phase 4): every library module is published to Maven Central under the group
  `io.github.psh`, at one shared version that follows its own semantic versioning (from 0.1.0).
  - Each target publishes from its own host: the macOS job publishes the root and metadata
    modules plus `macosarm64`, the Linux job publishes `linuxx64`, and the Windows job (phase 4)
    publishes `mingwx64`. A `compose-vX.Y.Z` tag triggers all of them, signed in CI.
  - Each release records the bundled Raven (fork commit and version, for example
    `0.2.1-psh.3`).
  - `raven-xml2compose` ships as per-host binaries on a GitHub release.
  - `compose-raven-bom` (`java-platform`) pins every module at the release version, plus
    `androidx.compose.runtime`. Apps use
    `implementation(project.dependencies.platform("io.github.psh:compose-raven-bom:X.Y.Z"))` and
    leave versions off the modules. It publishes from the macOS job.

Decided in: [Compose runtime on Kotlin/Native](issues/archive/0002-compose-runtime-on-kotlin-native.md),
[Kotlin/Native targets and build](issues/archive/0005-kotlin-native-targets-and-build.md),
[Layering over cinterop](issues/archive/0006-cinterop-layering.md),
[Port the Raven samples to Compose](issues/archive/0014-port-raven-samples.md),
[Packaging and publishing](issues/archive/0031-packaging-and-publishing.md),
[Windows (mingwX64) target](issues/archive/0032-windows-target.md).

## 3. compose-raven-native

- **`raven.def`**: `headers = Raven.h`, `compilerOpts = -I<repo>/include`,
  `package = raven.cinterop`. The `headerFilter` keeps only Raven's own headers, without
  `raven_backend.h` and `raven_vulkan.h`.
- **`raven.native`** is a small public layer that holds only what node code needs again and again:
  - **Callback registry**: one `StableRef` per widget, passed as the `user_data` of every callback
    and disposed from `Rwidget_set_destroy_callback`. The `Rid` the destroy callback receives is
    already dead. The reference is also the widget's Raven user handle, so a widget leads back to
    its node, and a widget can't be registered twice. The registry can report how many references
    are live, for the tests in [section 9](#9-testing).
  - **String conversion** at the C boundary.
  - **UI-thread check**.
- There are no handle value classes and no wrappers per widget. Nodes call `raven.cinterop`
  directly for everything else.
- **`RavenInfo.version`** (phase 3), in `compose-raven-ui`, is Raven's version (`Rget_version`),
  read-only ([The editor's run-time extras](issues/archive/0102-the-editors-run-time-extras.md)).
- No Raven type appears in the public API of `compose-raven-ui` or `compose-raven-foundation`. Raven enums get Kotlin
  counterparts (such as `TextAlign`) only where a composable needs them, and they are mapped
  internally.

Decided in: [Layering over cinterop](issues/archive/0006-cinterop-layering.md).

## 4. Application host

Entry points follow Compose Desktop, in `raven.compose.ui`:

```kotlin
fun main() = application {                        // this: ApplicationScope
    Window(onCloseRequest = ::exitApplication, title = "Notes") { ... }
    if (showPrefs) Window(onCloseRequest = { showPrefs = false }, title = "Preferences") { ... }
}
fun main() = singleWindowApplication(title = "Hello", width = 800, height = 600) { ... }
```

- **`application(followSystemAccessibility = true, liveReload = Platform.isDebugBinary) { }`** blocks, and it must be called from `main()` on the main thread, which
  becomes the **UI thread** (AppKit requires this). It ends when its content has no `Window` left,
  or when `ApplicationScope.exitApplication()` is called. `singleWindowApplication(title, width,
  height, ...)` is shorthand for `application { Window(onCloseRequest = ::exitApplication, ...) }`.
  At start, the host calls `Raccessibility_follow_system()` unless `followSystemAccessibility` is
  false, so text scale, contrast and reduced motion follow the OS. It follows them while the app
  runs too: when the app becomes active again (none of its windows was, and one is), it reads the
  system's settings (`Raccessibility_get_system_settings`) and applies only those whose system value
  changed since it last read them, so a setting the app changed itself stays until the system's
  does. Switching between the app's windows reads nothing, as reading the system is slow on Linux
  (`gsettings`). The screen reader is checked every 2 seconds, and its starting shows the focus
  always (`Raccessibility_set_focus_always_visible`), as `follow_system` does. A headless host
  follows nothing.
  - **`LocalAccessibilitySettings`** (in `raven.compose.ui.platform`), which `Window` provides, is an
    `AccessibilitySettings(reduceMotion, highContrast, textScale, isScreenReaderActive)` read from
    Raven once a frame (`Raccessibility_get_*`, the screen reader from its last check), so it is what
    the app runs with, the system's or the app's own. Its readers recompose when one changes;
    outside a window it is `AccessibilitySettings.Default`
    ([System accessibility settings](issues/archive/0198-system-accessibility-settings.md)).
  - **In phase 1**, `application`, `ApplicationScope.exitApplication()` and `Window(onCloseRequest,
    title, width, height) { }` are already public, so `samples/hello`'s Quit button can end the app.
    Phase 2 completes the single `Window`: `WindowState` and every parameter below but `icon`,
    `island`, `onKeyEvent` and `backKeys`, which arrive with phase 3 as windows that come and go,
    `Dialog` and the lifecycle owners do.
- **`Window(onCloseRequest, state: WindowState = rememberWindowState(), title, customHeader = false, transparent = false, undecorated = false, resizable = true, minimumSize: DpSize? = null, background: Color = Color.Unspecified, opacity: Float = 1f, onExternalDrop: ((DragData) -> Unit)? = null, onKeyEvent: (KeyEvent) -> Boolean = { false }, icon: Painter? = null, island: (@Composable () -> Unit)? = null, backKeys: BackKeys = BackKeys.Default) { }`**:
  - **Closing** is controlled: Raven's close callback always refuses and calls `onCloseRequest`,
    and the window is destroyed when the app removes `Window` from the composition.
  - **Window flags**: `customHeader` uses `R_WINDOW_CUSTOM_HEADER` (for a `HeaderBar`,
    [section 8](#8-component-vocabulary)), `transparent` uses `R_WINDOW_TRANSPARENT`, and
    `undecorated` uses `R_WINDOW_BORDERLESS`; on macOS a borderless window still takes the keyboard
    (upstream, 2026-11-12). `background` uses `Rwindow_set_clear_color`.
  - **`opacity`** (0 to 1, the frame included) uses `Rwindow_set_opacity`. When the window system
    refuses, a warning is logged and the window stays opaque; the app's value stays the source of
    truth (phase 2).
  - **`onExternalDrop`** takes files or text dropped from other applications where no widget takes
    them (`Rwindow_set_drop_callback`): `DragData.FilesList(paths)` or `DragData.Text(text)`, the
    names of Compose Desktop's `onExternalDrag`. A non-null handler accepts drops (Raven shows its
    "can drop here" cursor), a null one refuses them, and the handler runs only on the drop, not on
    enter, move or leave. The harness has `performExternalDrop(paths, text)` over
    `Rwindow_inject_drop` (phase 2). Drop targets on widgets and drags inside the app are phase 5,
    with the gestures.
  - **`LocalWindowInfo.current.isTransparent`** is true when the window system really gave a
    see-through window (`RNativeWindow.transparent`), which `transparent = true` asks for but
    doesn't guarantee (phase 2). The raw native handle stays with phase 3's `NativeViewport`.
  - **`LocalWindowInfo.current.frameStats(): FrameStats`** (phase 3) returns the window's last
    frame as Raven measured it (`Rwindow_get_frame_stats`): `layoutMs`, `paintMs`, `renderMs`,
    `widgetCount`, `primitiveCount`, `drawCallCount`, `backdropCount`, `paintJobCount` and
    `frameIndex`. It is a plain call, not snapshot state, since the numbers change every frame:
    an app samples it from its own loop ([The editor's run-time extras](issues/archive/0102-the-editors-run-time-extras.md)).
  - **`LocalClipboardManager`** provides a `ClipboardManager`, in `raven.compose.ui.platform`, with
    Compose's three members: `setText(text)`, `getText()` (null when the clipboard holds no text)
    and `hasText()`. They take a `String`, since compose-raven has no `AnnotatedString`. The host's
    uses `Rclipboard_set_text` and `Rclipboard_get_text`, the clipboard Raven's own fields and
    editors copy to and paste from; an app or a test provides its own
    ([Clipboard](issues/archive/0193-clipboard.md)). `hasText()` is `Rclipboard_has_text`, which
    doesn't read the clipboard (iOS asks the user before a read).
    - Raven's formats are members of their own, each with a default through the text, so an app's
      or a test's own manager need only give the text
      ([Coverage: clipboard](issues/archive/0426-coverage-clipboard.md)):
      `setHtml(text, html)` (`Rclipboard_set_html`), `setData(List<MimeData>): Boolean`,
      `getData(mimeType): ByteArray?` and `hasData(mimeType)` (`Rclipboard_*_data`), and
      `setImage(RgbaImage): Boolean`, `getImage(): RgbaImage?` and `hasImage()`
      (`Rclipboard_*_image`, a picture going as `image/png`). `MimeData` and `RgbaImage` are those
      of a drag out of the window. Compose's newer suspending `Clipboard` and `ClipEntry` aren't
      followed: Raven's clipboard calls return at once.
  - **`minimumSize`** uses `Rwindow_set_min_size`; `null` keeps Raven's default, and a change calls
    it again (phase 2, on `singleWindowApplication` too).
  - **`WindowState`** (phase 2) holds `size: DpSize` (as Compose Desktop's, replacing phase 1's
    `width` and `height`), `position`, `placement` (Floating or Maximized) and
    `isMinimized`. Writes call Raven's setters, and Raven's resize and move callbacks write back.
  - **Window operations** ([Window operations](issues/archive/0197-window-operations.md)):
    - `Window(visible = true)`, on `singleWindowApplication` too: false hides the window
      (`Rwindow_hide`) and keeps its composition, with its lifecycle CREATED; a window composed
      hidden is never shown until it is visible.
    - `WindowPosition.Aligned(alignment)`, made by `WindowPosition(alignment)`, centres the window on
      its monitor's work area with `Rwindow_center` when it opens or is asked again, then becomes
      the real position, as `PlatformDefault` does. Raven has no other placement and no monitor
      geometry, so another alignment centres with a warning.
    - `WindowPlacement.PictureInPicture`, a compose-raven extension, is
      `Rwindow_set_picture_in_picture`: small, above the other windows, in a corner. The state
      follows the user leaving it, and a refusal (Wayland) warns and gives the placement back.
    - `LocalWindowController.current`, beside `LocalWindowInfo`, has `toFront()` (`Rwindow_focus`,
      nothing for a hidden window) and `requestAttention(critical)` (`Rwindow_request_attention`).
      Compose Desktop does both through AWT's window.
    - `WindowDraggableArea(modifier) { }`, in `raven.compose.foundation.window`, is a `Box` whose
      widget drags its window and maximises it on a double click (`Rwidget_set_window_drag`), in
      a `customHeader` window; without one it warns once and does nothing. Compose Desktop's is an
      extension of `WindowScope`, which compose-raven doesn't have.
    - The headless window system centres on a 1920 by 1080 work area, focuses and does picture in
      picture, so the tests check those against Raven. It shows nothing for showing, hiding, asking
      for attention or dragging, so the tests record those calls (`WindowCalls`,
      `WindowDragCalls`).
  - **Composition**: a window emits no node into its parent. It has its own composition, with its
    own Overlay root and Applier, under the one Recomposer, linked with
    `rememberCompositionContext()`.
  - **Owners**: each window provides a `LifecycleOwner` and a `SavedStateRegistryOwner`. They
    persist nothing yet, but they are enough for lifecycle-aware libraries. Navigation 3 needs
    neither: its saveable-state decorator keeps each entry's state in a `SaveableStateHolder`, and
    `rememberSaveable` state comes back after leaving the composition only under a
    `LocalSaveableStateRegistry`, which a window doesn't provide ([verified](../spikes/README.md)). The
    lifecycle follows Compose Desktop: **RESUMED** while the window is shown and active (focused),
    **STARTED** while shown but not active, **CREATED** while minimised or hidden, and
    **DESTROYED** when the window leaves the composition. Raven reports no change of the active
    window, so each window reads `Rwindow_is_active` once a frame, as it reads its position. A
    window is hidden only until it first shows, since `Window` has no `visible` parameter.
  - **`WindowBackdrop(backdrop: Backdrop): Backdrop`** inside a window calls `Rwindow_set_backdrop`
    for that window. `Backdrop` is `None`, `Transparent`, `Blur`, `Acrylic` or `Mica`, and a warning
    is logged when the window isn't transparent or the system refuses. It returns the backdrop in
    effect, read with `Rwindow_get_backdrop` after each apply, as snapshot state: `None` until the
    first apply, then its readers recompose. `val obtained = WindowBackdrop(Backdrop.Mica)`.
- **`Dialog(onDismissRequest, properties: DialogProperties = DialogProperties()) { }`** is a
  Raven sheet over its window, centred over a scrim; its content draws its own background (a
  `Surface`).
  - Its content has its own composition, rooted in a panel given to `Rdialog_open`. When it leaves
    the composition, that composition is disposed, then `Rdialog_close` is called.
  - Escape calls `onDismissRequest`, through `Rdialog_set_dismiss_callback`
    ([fork change 4](#11-required-raven-changes)), and the app decides.
  - `DialogProperties` has `dismissOnBackPress` (Escape) and `dismissOnClickOutside` (a click on
    the veil around the sheet, `Rdialog_set_dismiss_on_click_outside`), both true by default as in
    Compose, so a click outside the sheet calls `onDismissRequest` and the app decides; Raven's
    dismiss callback tells the two apart by whether Escape is down. `usePlatformDefaultWidth` is
    taken and ignored ([Platform shims](#platform-shims-compose-parity)).
- **`Popup(alignment = Alignment.TopStart, offset = IntOffset.Zero, onDismissRequest, properties:
  PopupProperties = PopupProperties()) { }`** (phase 5) shows its content over the window next to
  its parent, without blocking the rest (`Rpopup_open`).
  - Placed as Compose's `AlignmentOffsetPositionProvider` places it: aligned inside the parent's
    rectangle, then moved by `offset`. `Popup(popupPositionProvider, onDismissRequest, properties)`
    takes a provider instead, given the anchor's bounds, the window size, the layout direction and
    the content's size. Raven keeps it inside the window.
  - Its content has its own composition, rooted in a panel as a `Dialog`'s is, and is measured
    (`Rwidget_get_desired_size`) before it opens. Once a frame, the parent's rectangle and the
    content's size are checked, and the popup is moved (`Rpopup_set_position`,
    [fork change 24](#11-required-raven-changes)) when either changed, so it follows a parent that
    moves or scrolls.
  - Controlled: it shows while it is composed. A click outside or Escape calls `onDismissRequest`
    through `Rpopup_set_dismiss_callback` ([fork change 23](#11-required-raven-changes)) and Raven
    is told to keep it; it goes when the app stops composing it. If Raven closes it without asking
    (a change of scale), it is opened again while it is still composed.
  - `PopupProperties(focusable = false, dismissOnBackPress = true, dismissOnClickOutside = true)`:
    `focusable` focuses the first focusable widget inside on open and gives the focus back on
    close; the flags go by the reason Raven gives. The click outside that dismisses a popup isn't
    passed on. `DropdownMenu` stays on Raven's Menu ([Popups and motion: Popup](issues/archive/0291-popups-and-motion-popup.md)).
  - As built ([Popups: Popup](issues/archive/0337-popups-popup.md)): in `raven.compose.ui`, with
    `PopupPositionProvider` (a `fun interface`), and `IntRect` and `LayoutDirection` in
    `raven.compose.ui.unit` (the direction read from Raven's for the parent). `offset` is in dp.
    The popup's place in its parent is a marker node kept out of the parent's widget, as a
    `DropdownMenu`'s is; its follower opens the popup once the parent is in a window and moves it
    after. A popup not yet where it should be keeps the host from idle. The finders and the UI
    tools see its content (`dialogRoots` includes popups).
- **Message boxes and file dialogs** are suspend functions: `messageBox(title, text, buttons):
  MessageResult`, `openFileDialog(filters, multiple): List<String>`, `saveFileDialog(...)` and
  `selectFolderDialog(...)`.
  - By default they are built on `Dialog` and `FileBrowser`, so they never block, run no nested
    frames, and work headless in tests.
  - `native = true` uses Raven's blocking calls (`Rmessage_box`, `Rfile_dialog_*`) as a task on
    `RavenDispatcher`. Raven runs frames while those wait, and Compose recomposes in them safely
    (the nested-frames check of the roadmap). The file dialogs are the OS's on Windows, and on
    Linux with zenity or kdialog; everywhere else, and for every message box, they are Raven's
    own, only blocking. Calls that wait at the same time return in reverse order: the first one
    opened resumes only once every later one has closed.
  - **Phased**: phase 2 shipped all four with their final signatures and built only `native =
    true`, for `samples/notepad`; phase 3 builds the default on `Dialog` and `FileBrowser` without
    changing the API. A default dialog shows over the active window (else the first), in that
    window's composition, until it is answered; cancelling the call takes it away, and a window
    that goes cancels the calls waiting on it. Escape answers a message box Cancel, or No when it
    has no Cancel button, and a file dialog none.

The setup lives in an internal `RavenHost` with the interface `start(content)`, `frame()` and
`close()`. `application` is `RavenHost` plus `while (Rwait_frame(-1.0))`. The test harness is
`RavenHost` plus frames it drives itself ([section 9](#9-testing)).

- **Start**: `Rinit`, then start the application composition. It emits no nodes. Each `Window`
  in it creates a Raven window, its fixed root ([section 5](#5-node-model-and-applier)) and its
  own composition.
- **Dispatcher**: an internal `RavenDispatcher : CoroutineDispatcher`. `isDispatchNeeded` is
  always `true`, so Applier work never runs re-entrantly inside a Raven callback. It isn't public
  and isn't `Dispatchers.Main`.
  - Blocks wait in a queue of its own, behind a lock. The first dispatch into an empty queue
    calls `Rtask_post` with one drain task, which runs the queue until it is empty, including
    blocks queued while it runs. Raven runs only the batch of tasks it took at the start of the
    frame, so with one task per block, a snapshot apply that resumes the Recomposer would only
    recompose a frame later.
  - A block can wait in nested frames (a `native = true` dialog) while the drain task still counts
    as posted, so what is dispatched meanwhile posts no task. Each drain that runs a block arms a
    guard, a one-shot Raven timer due at once: it keeps the nested loop from sleeping, and drains
    when it fires. A drain whose blocks all return destroys it unfired, so it costs no wake-up.
  - After shutdown it drops dispatches instead of calling Raven. The drain task still posted runs
    in `Rshutdown`'s last run of the task queue and finds nothing.
- **Frame clock**: a `BroadcastFrameClock`. Its `onNewAwaiters` calls `Rwake_up()`.
  compose-raven owns the single `Rset_frame_callback` slot outright, and the single
  `Rxml_set_reload_callback` slot too (see live reload below). The callback drains the
  dispatcher, calls `sendFrame((Rget_time() * 1e9).toLong())`, then drains again.
  - The Recomposer recomposes and applies inside `sendFrame`, and the frame callback runs after
    tasks and before layout, so a recomposition is laid out and painted in the same frame.
  - The drain before takes in what was dispatched after the frame's tasks ran (a timer's state
    write). The drain after lets the frame awaiters that `sendFrame` resumed (animations,
    `withFrameNanos` loops) take their step in this frame, so nothing is left queued after it.
- **Recomposer**: `runRecomposeAndApplyChanges()` in a scope of `RavenDispatcher` plus the clock.
- **Snapshot apply pump**: `Snapshot.registerGlobalWriteObserver` sets a flag. If the flag wasn't
  already set, it dispatches one `Snapshot.sendApplyNotifications()`. `Rtask_post` is thread-safe
  and wakes `Rwait_frame`, so a state write from any thread wakes the loop.
- **When the loop ends**: windows refuse Raven's close, so the user never ends `Rwait_frame`.
  When the content removes its last `Window`, Raven itself returns false, since it ends the loop
  once every window it had is gone. `exitApplication()` calls `Rquit()` directly.
- **Ownership rule**: some Raven containers take ownership of widgets and delete them
  (`Rwindow_set_content`, `Rdialog_open`, `Rwindow_set_island`, a window and everything in it). A
  composition is always **disposed before its Raven owner is destroyed**, so no node ever holds a
  widget that Raven deleted behind it:
  - **Removing a `Window`**: move its lifecycle to DESTROYED, so the content's observers see it go,
    then dispose its island, dialog and content compositions (innermost first), then
    `Rwindow_destroy`.
  - **Closing a `Dialog`**: dispose its composition, then `Rdialog_close`.
  - **Removing a window-level `Island`**: dispose its composition, then `Rwindow_set_island(window,
    R_INVALID_ID)`.
- **Shutdown**, when `Rwait_frame` returns false:
  1. Remove every remaining window as above, then dispose the application composition.
  2. Cancel the Recomposer, then its scope, and drain the dispatcher so the cancelled coroutines
     finish (the Recomposer unregisters its snapshot observer as it ends).
  3. Unregister the write observer.
  4. Clear every Raven-handle cache of the host and advance the host epoch (see below).
  5. Close the dispatcher, then `Rshutdown()`.
- **Handles and Raven instances**: Raven's handles carry only an 8-bit generation, and `Rinit`
  resets every pool. So after `Rshutdown` and a new `Rinit` (every test does this), an old `Rid`
  can name a **different, valid** object. Two invariants prevent that:
  - **Caches belong to the host.** Fonts, `painterResource` images, `ShaderEffect`s, theme colours
    and typography sizes are cached in the `RavenHost`, never in process-wide objects, and are
    cleared at shutdown.
  - **Every `Rid` kept outside a node carries the host epoch.** A counter advances with every
    `Rinit`. `ImageBitmap`, cached fonts and effects keep the epoch they were made in. Using one
    from an older epoch throws, and a `Cleaner` or `close()` from an older epoch does nothing.
- **Errors**: a `CoroutineExceptionHandler` on the scope, together with the C-boundary catch in
  [section 7](#7-events-and-state), records the first throwable and calls `Rquit()`. Callbacks
  that run on Raven's render thread (`VulkanViewport.onDraw`) catch too, record the throwable
  under a lock, and call `Rquit()`, which is thread-safe. After the normal shutdown, `application`
  rethrows the first throwable.
- **Exit**: `ApplicationScope.exitApplication()` calls `Rquit()`, which is thread-safe. The loop
  also ends when no `Window` is left.
- **Live reload** (phase 2): Raven reloads what it built from files when they change on disk (theme
  files, and the interface and locale files compose-raven doesn't use), through a native watcher
  thread that `Rshutdown` stops. `liveReload` defaults to `Platform.isDebugBinary`, so a debug
  executable follows its theme files and a release one never looks at them again; it calls
  `Rxml_set_live_reload` right after `Rinit`. When the `RAVEN_LIVE_RELOAD` environment variable is
  set, Raven's reading of it wins and `liveReload` is ignored. compose-raven owns
  `Rxml_set_reload_callback`, which Raven calls for a reloaded theme file too
  ([fork change 8](#11-required-raven-changes)), uses it only to refresh `RavenTheme.themeNames`
  and `RavenTheme.colors` ([section 8](#phase-2-theming)), and runs it inside the C-boundary catch;
  apps get no reload event. `singleWindowApplication` takes `liveReload` too.

Decided in: [Frame loop and threading](issues/archive/0008-frame-loop-and-threading.md),
[Testing strategy](issues/archive/0012-testing-strategy.md),
[Multiple windows, dialogs and popups](issues/archive/0024-multiple-windows.md).

### Platform shims (Compose parity)

- **`isSystemInDarkTheme()`** is snapshot state following the desktop's dark mode, which Raven
  now reads on macOS, Windows and GNOME and reports when it changes
  ([change 44](#11-required-raven-changes)); false where the desktop doesn't tell (X11 without a
  settings portal). `LocalSystemTheme` and `SystemTheme` (`Light`, `Dark`, `Unknown`) come with it.
  `RavenTheme(dark = isSystemInDarkTheme())` follows the system as Compose code expects.
- **Windows**: `rememberWindowState(placement, isMinimized, position, width, height)` and
  `WindowState(…, width, height)`, Compose's overloads beside the `size` ones;
  `singleWindowApplication(icon)`, as `Window(icon)`.
- **Dialogs**: `DialogProperties(dismissOnBackPress, dismissOnClickOutside, usePlatformDefaultWidth)`
  with Compose's defaults: a click on the scrim calls `onDismissRequest` while
  `dismissOnClickOutside` ([change 44](#11-required-raven-changes)); `usePlatformDefaultWidth` is
  taken and ignored, as a Raven sheet sizes to its content.
- *As built* ([Platform shims: dark theme, windows and dialogs](issues/archive/0477-platform-shims-dark-theme-windows-and-dialogs.md)):
  - **The system theme**: the host owns Raven's one system-dark callback, set at start and cleared
    at close, and keeps the answer as snapshot state (`SystemThemeState`). Each window provides
    it as `LocalSystemTheme`, and `isSystemInDarkTheme()` (in `foundation`) reads it.
  - **Dialogs**: `Dialog` sets `Rdialog_set_dismiss_on_click_outside` from its properties at each
    composition, and tells Escape from a veil click by `Rwindow_is_key_down(Escape)`. The library's
    message and file dialogs, which keep the default, answer Cancel (or No) on a veil click as on
    Escape.
  - **`WindowPlacement.Fullscreen`** maximises the window.
- **Strings outside composition**: `suspend fun getString(res, vararg args)` and
  `getPluralString(res, quantity, vararg args)` read the compiled strings `stringResource` reads, in
  the current `RavenLocale`. `Res.readBytes` already exists.
- **Clipboard**: `LocalClipboard` provides Compose's `Clipboard` (`suspend getClipEntry()`,
  `setClipEntry(entry)`); `ClipEntry` has Compose Multiplatform's common `ClipEntry.withPlainText`
  and `getPlainText()`, and compose-raven's HTML and MIME forms over Raven's formats.
  `ClipboardManager` stays, taking an `AnnotatedString` as plain text too.
- **`LocalSoftwareKeyboardController`** gives a controller whose `show()` and `hide()` do nothing,
  as desktop Compose's do.
- Not offered, each a section 12 row: `WindowPlacement.Fullscreen` (Raven has no fullscreen);
  `getStringArray`; `ClipEntry(Transferable)` and `asAwtTransferable` (AWT interop).

- *As built* ([Platform shims: strings, clipboard and keyboard](issues/archive/0478-platform-shims-strings-clipboard-and-keyboard.md)):
  - **Strings**: `getString` and `getPluralString` sit beside `stringResource`, suspending as
    Compose's, reading Raven's table in the current language as it reads.
  - **Clipboard**:
    - `Clipboard` is `ManagerClipboard` over the window's `ClipboardManager`, so it is the
      clipboard text fields copy to. `nativeClipboard` is that `ClipboardManager`.
    - `ClipEntry` holds `MimeData` (`withPlainText`, `withHtml`, or any formats). It goes as text,
      as text and HTML, or as Raven's formats.
    - `getClipEntry` gives the text with its HTML when there is some; `setClipEntry(null)` empties
      it.
  - **Keyboard**: `LocalSoftwareKeyboardController` defaults to a controller that does nothing.

Decided in: [Compose parity: platform shims](issues/archive/0443-compose-parity-platform-shims.md).

## 5. Node model and Applier

- **Node**: a single internal class `RavenNode` in `raven.compose.ui`. It holds:
  - the widget's `Rid`
  - one `StableRef` to itself
  - the Kotlin event lambdas ([section 7](#7-events-and-state))
  - its folded layout values ([section 6](#6-layout-and-modifiers))
  - a mirror list of its child nodes
  - the kind of children its widget takes: **none**, **single** or **many**. Raven keeps this in
    private flags, so each composable states it.

  Composables emit `ComposeNode<RavenNode, RavenApplier>` with a factory that creates the widget
  (`RavenNode(Rwidget_create(...), ...)`) and `Updater.set` setters.
- **Lifetime**: the factory creates the widget. `Applier.remove` only detaches it
  (`Rwidget_remove_child`), so `movableContentOf` can insert the same node again somewhere else.
  `RavenNode` implements `ComposeNodeLifecycleCallback`: `onRelease` calls `Rwidget_destroy`, and
  the destroy callback disposes the `StableRef`. Phase 1 has no node reuse (no `ReusableComposeNode`),
  so `onReuse` and `onDeactivate` do nothing.
- **Root**: the host creates an `R_WIDGET_OVERLAY`, sets it once with `Rwindow_set_content`, and
  wraps it as the Applier's root node. It stacks its children like `Box`, and the Applier never
  replaces it.
- **Inserts** are bottom-up, through `Rwidget_insert_child(parent, child, index)`. The Applier
  rejects an insert into a node that takes no children, in Kotlin, with a clear error.
- **Properties**: each `Updater.set` calls the cinterop setter directly. There is no batching in
  `onEndChanges`, because Raven lays out lazily later in the same frame and setters don't fire
  change callbacks.
- **Moves** use `Rwidget_move_child(parent, from, to)` ([section 11](#11-required-raven-changes)).
  The Applier calls it once for each of Compose's `count` items, following `AbstractApplier`'s
  own list move so Raven stays in step with the mirror list. Moving back, each item goes from
  `from + i` to `to + i`. Moving forward, the block's first item goes from `from` to
  `to - 1` each time. A single item next to its target is swapped, as `AbstractApplier` does.
  Within a single-child parent, a move only reorders the mirror list.
- **DockArea children**: Raven moves dock panels by itself (docking, tearing into floating
  windows), so the Applier makes no index-based Raven calls on a DockArea's children. Insert uses
  `Rdock_area_add_panel`, removal destroys the panel, and moves only reorder the mirror list.
- **Content of single-child widgets**: a composable over a single-child widget (Button, Border,
  Expander, ...) emits two nodes: the widget, plus an internal **content node** holding the
  composable's content. That node is a Row for buttons and a Box for the others. So content may
  emit any number of children. The content node is invisible plumbing: it has `R_ROLE_NONE`, takes
  no Modifier, and is never found by test finders.
- **Single-child parents** (Border, SizeBox, Button, Expander, BackgroundBlur) destroy their
  existing child when a second one is inserted. Before inserting into one, the Applier detaches
  the Raven child currently attached. That child stays alive in the mirror list. Removing a node
  that is no longer attached skips the Raven call.

### The binding layer

Most composables are the same few protocols over different Raven widgets, so those protocols are
one internal module in `compose-raven-ui`, written before any composable, and each composable is a
thin declaration over it:

- **Widget descriptor**: the Raven widget type, the kind of children (none, single, many), whether
  it has a content node and of which kind, and the default accessible role.
- **Property binding**: a typed setter per property, called by `Updater.set` only when the value
  changes.
- **Event binding**: the callback kinds a widget has, registered once per node, dispatching to the
  lambdas in the node's fields, with the C-boundary catch built in. Raven's single generic event
  callback is shared by all input modifiers of the node. An event kind can name the controlled
  value it changes, and the dispatch marks it before calling the lambda.
- **Content node**: `RavenWidget(descriptor, update) { content }` emits the widget and, for a
  descriptor with a content kind, the content node inside it.
- **`ControlledValue<T>(read, write, equals)`**: the controlled-input protocol of
  [section 7](#7-events-and-state) (remember the composed value, mark on a user change, check after
  the next applied frame, write back on difference). `Checkbox`, `Slider`, `TextField`,
  `ComboBox`, `SpinBox`, `CodeEditor`, `Expander`, `TabView`, `Island`, `ListView`, `TreeView`
  and `CheckboxItem` all use it.

Decided in: [How Mosaic is built](issues/archive/0003-how-mosaic-is-built.md),
[Raven widget tree API for an Applier](issues/archive/0004-raven-widget-tree-api.md),
[Node model and Applier](issues/archive/0007-node-model-and-applier.md).

## 6. Layout and Modifiers

- **`Modifier`**: compose-raven has its own immutable chain of elements in `raven.compose.ui`.
  Compose UI's `Modifier` would bring in Compose UI. Every composable takes
  `modifier: Modifier = Modifier`. The node folds the chain into flat layout values, compares them
  with the previous set, and calls only the `Rslot_*` and `Rwidget_set_*size` setters that changed.
  Settings that belong to the widget itself, such as a panel's spacing or a label's text, are
  composable parameters.
- **`Dp`**: a value class in `raven.compose.ui.unit` (`16.dp`). 1.dp is one Raven logical unit
  and is passed through unchanged.
- **`DpSize(width: Dp, height: Dp)`**, in the same package, is a window's size and minimum size
  (phase 2), rounded to whole logical units for Raven.
- **`LocalDensity`** (phase 3), in `raven.compose.ui.platform`, provides a minimal `Density`: its
  `density` is the window's scale (`Rwindow_get_scale`), with `Dp.toPx()`, `Int.toDp()` and
  `Float.toDp()` in its scope, for turning dp (pointer positions) into pixels (a viewport's size)
  and back ([The editor's scene viewport](issues/archive/0101-the-editors-scene-viewport.md)). Raven
  reports no change of scale, so the window reads it once a frame, and a change recomposes its
  readers ([Modifier.offset and LocalDensity](issues/archive/0118-layout-offset-and-density.md)).
- **`RavenUiScale.value`**, in `raven.compose.ui`, is the scale of the whole interface on top of
  each monitor's (`Rset_ui_scale`, 0.25 to 4; outside that it throws), for an app's zoom setting:
  every window is laid out again in the same logical units, so `LocalDensity` follows and a window
  shows less at a larger scale, and Raven closes the open popups. It is snapshot state, read from
  Raven once a frame (`Rwindow_save_preview` changes it while it draws), and a value set before the
  application starts applies at start, so a saved zoom is restored before the first frame
  ([UI scale](issues/archive/0199-ui-scale.md)).
- **Packages follow Compose's**: `Modifier`, `Alignment` and `testTag` are in `raven.compose.ui`.
  The modifier functions (`padding`, `size`, `fillMaxWidth`, ...), `Arrangement`, the scopes and
  `Column`/`Row`/`Box` are in `raven.compose.foundation.layout`. The elements they create, and the
  folding into slot values, are in `compose-raven-ui`.
- **Placement needs the parent**: `fillMaxWidth` means a fill alignment in a Column and a weight
  in a Row, and a child without an alignment takes its container's. So the Applier records each
  node's parent when it inserts it, and the node resolves its folded Modifier against the
  parent's panel layout (axis and default alignments). A container whose layout changes places
  its children again. A content node never applies a Modifier: a Box content node keeps Raven's
  fill defaults and fills its widget, and a Row content node (a button's) is centred in its
  widget, with its children centred vertically, as a Compose Button's content is. While one of
  its children has a weight (or `fillMaxWidth`), it spans the widget instead, as Compose's Row
  given the button's width does, and that child takes the room left.
- **Containers**: `Column` uses VBox, `Row` uses HBox and `Box` uses Overlay.
- **Defaults are Compose's**: each node sets its slot to start/top alignment when it is created,
  overriding Raven's `FILL`. Stretching is opt-in.
- **Phase 1 elements**:

| Element | Scope | Raven |
|---|---|---|
| `padding(all)`, `padding(horizontal, vertical)`, `padding(start, top, end, bottom)` | any | `Rslot_set_padding`. Several paddings add up. |
| `size`, `width`, `height` | any | `Rwidget_set_size` |
| `sizeIn`, `widthIn`, `heightIn` | any | `Rwidget_set_min_size` / `Rwidget_set_max_size` |
| `fillMaxWidth()`, `fillMaxHeight()`, `fillMaxSize()` (no fraction) | any | Cross axis, and both axes in `Box`: `FILL` alignment. Main axis of Row or Column: like `weight(1f)`. Fractions, `weight(fill = false)`, `matchParentSize`, `wrapContentSize` and `aspectRatio` are in [Layout, arrangements and sizes](#layout-arrangements-and-sizes-compose-parity) |
| `weight(Float)` | `RowScope`, `ColumnScope`, `SplitterScope` | `Rslot_set_fill`. In a splitter it is the pane's relative size, 1 by default, and panes fill across. In a scroll container each child keeps its own size, so it is ignored with a warning |
| `align(Alignment)` / `align(Alignment.Horizontal)` / `align(Alignment.Vertical)` | `BoxScope` / `ColumnScope` / `RowScope` | `Rslot_set_halign` / `_valign` |
| `testTag(String)` | any | stored on the node only, with no Raven call ([section 9](#9-testing)) |
| `tooltip(String)` | any | `Rwidget_set_tooltip`, text only |
| `semantics { }` | any | Raven's accessible name, role, description and hidden flag ([section 7](#7-events-and-state)) |
| `clickable`, `combinedClickable`, `onPointerEvent`, `pointerHoverIcon`, `onKeyEvent`, `focusable`, `focusRequester`, `onFocusChanged` | any | Raven's event callback, focus and cursor calls ([section 7](#7-events-and-state)) |
| `appearTransition(AppearTransition, delay)` | any | `Rwidget_set_transition`: plays each time the widget appears |
| `material(Material)` | any | `Rwidget_set_material` on the composable's own (outer) widget; `Material.Default` clears it ([section 8](#8-component-vocabulary)) |
| `alpha(Float)` | any | `Rwidget_set_opacity` on the outer widget, 0 to 1, its children included; 1 when left out of the chain (phase 2) |
| `clipToBounds()` | any | `Rwidget_set_clipping`: the widget's descendants are clipped to its bounds; off when left out (phase 2) |
| `offset(x: Dp, y: Dp)` | any | the slot padding: left +x, right −x, top +y, bottom −y, added to any `padding`, so the widget moves without changing its size or its neighbours' places; negative `padding` stays an error, as in Compose (phase 3, [Small port gaps](issues/archive/0107-small-port-gaps.md)) |

  For size and alignment, the last element in the chain wins. Padding is outside the widget, unless
  a drawing modifier comes before it ([Modifiers that draw](#modifiers-that-draw-compose-parity)).
- **Which widget a Modifier acts on**: always the composable's **outer** widget, never its content
  node ([section 5](#5-node-model-and-applier)), or, from the first drawing modifier on, its
  decorations ([Modifiers that draw](#modifiers-that-draw-compose-parity)). A modifier that a
  composable can't honour (for example `weight` outside a Row or Column, `cell` outside a `Grid`) is
  ignored with a one-time warning naming the composable, never silently.
- **Arrangement and container alignment** keep Compose's parameter shape, for example
  `Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.Start)`.
  Phase 1's `Arrangement` offered `Top`/`Start` and `spacedBy(dp)` (`Rpanel_set_spacing`); every
  arrangement is now built, in [Layout, arrangements and sizes](#layout-arrangements-and-sizes-compose-parity).
  The container's alignment sets each child's default cross-axis alignment, and `Modifier.align`
  overrides it.
- `Alignment.Start` and `Alignment.End` map to `LEFT` and `RIGHT`, which Raven's right-to-left mirror
  turns into start and end ([Right-to-left](#right-to-left-phase-5)).

Decided in: [Layout and Modifiers](issues/archive/0009-layout-and-modifiers.md).

### Layout, arrangements and sizes (Compose parity)

- **Every arrangement**: `Arrangement` gains `Center`, `End`, `Bottom`, `SpaceBetween`,
  `SpaceAround`, `SpaceEvenly` and `spacedBy(space, alignment)`, with Compose's types
  (`Horizontal`, `Vertical`, `HorizontalOrVertical`), for `Row`, `Column`, `LazyRow`,
  `LazyColumn` and `FlowRow`. They are Raven's **justify** ([change 41](#11-required-raven-changes)),
  which places what is left of the panel after its fill slots: a `Row` whose child has a weight
  ignores it, as Compose's does. `spacedBy` keeps `Rpanel_set_spacing`, and its `alignment` is the
  justify of what is left. `Start` and `End` follow Raven's right-to-left mirror.
- **`FlowRow`** takes Compose's `verticalArrangement` (its `spacedBy` the gap between lines, apart
  from the gap between items), its `horizontalArrangement` justifying each line, and
  `itemVerticalAlignment`, how items shorter than their line sit in it. Raven's wrap box gains the
  line spacing and the line alignment.
- **`fillMaxWidth(fraction)`, `fillMaxHeight(fraction)` and `fillMaxSize(fraction)`**: on a cross
  axis and in `Box`, the child is that fraction of its panel's inner size, Raven's slot fraction.
  On a `Row`'s or `Column`'s main axis, a fraction of 1 (the default) is still like `weight(1f)`,
  and a smaller one is that share of the panel, where Compose's is a share of the space left when
  the child is measured.
- **`weight(weight, fill = false)`**: a **loose** fill slot, at most its share and otherwise its
  child's own size, the rest going to the arrangement, as in Compose.
- **`matchParentSize()`** in `Box`: the child fills the `Box` and is left out of its measuring, so
  it never makes the `Box` larger.
- **Size layers**: `wrapContentSize(align, unbounded)`, `wrapContentWidth` and `wrapContentHeight`
  start a new layer in the chain, as a drawing modifier does
  ([Modifiers that draw](#modifiers-that-draw-compose-parity)). What comes before sizes the outer
  layer; the rest sits inside it at its own size, placed by `align`. So
  `fillMaxSize().wrapContentSize(Alignment.Center)` centres the content in all the room.
  `aspectRatio(ratio, matchHeightConstraintsFirst)` is a SizeBox layer
  (`Rsize_box_set_aspect_ratio`) at its place in the chain. Like decorations, size layers are
  hidden from tests and screen readers, and the node owns them.
- Not offered, each a section 12 row, as no corpus passes 0.2%: `requiredSize` and its kin,
  `zIndex`, `Box(propagateMinConstraints)`, `alignBy` and `FirstBaseline`, `defaultMinSize`. The
  `PaddingValues` arithmetic is [Compose parity: small fills](issues/archive/0445-compose-parity-small-fills.md),
  and `asPaddingValues` [Window insets](#window-insets-compose-parity).

As built ([Layout: arrangements, fractions and weights](issues/archive/0456-layout-arrangements-fractions-and-weights.md)):
every `Arrangement` is a spacing and a justify (`Arrangement.Arranged`), bound on `Row`, `Column`,
`FlowRow`, `Toolbar`, `VerticalScroll`, `HorizontalScroll` and so the lazy lists. A scroll
container's arrangement applies while its content is shorter than its view, through a ScrollBox
justify added to change 41. `spacedBy(space, alignment)` justifies the group start, centre or end.
`FlowRow`'s gap between lines is now its `verticalArrangement`'s spacing, 0 by default as in
Compose, where it was the items' gap; the samples that relied on that say so now. A cross-axis
fraction is placed by the parent's alignment (a centred Column centres a `fillMaxWidth(0.5f)`), as
a child of that size would be. `matchParentSize` outside a `Box` is ignored with a warning.

As built ([Layout: size layers](issues/archive/0457-layout-size-layers.md)): `wrapContentSize`,
`wrapContentWidth` and `wrapContentHeight` are a hidden `Overlay` decoration, placing the layer
inside it at its own size by the alignment (filling on an axis it doesn't name). `aspectRatio` is a
hidden SizeBox decoration that sizes itself by the ratio, which needed a Raven change after all
([change 49](#11-required-raven-changes)): a SizeBox only placed its child at the ratio. With
nothing in the chain sizing it, the node takes what its parent offers along the first axis (a fill
slot), as Compose's `aspectRatio` takes the incoming maximum. The outermost layer's placement now
also carries the chain's fractions, loose weight and `matchParentSize`, wherever they are in it.

Decided in: [Compose parity: layout, arrangements and sizes](issues/archive/0433-compose-parity-layout-arrangements-and-sizes.md).

### Scrolling and lazy lists (Compose parity)

- **`Modifier.verticalScroll(state, enabled, flingBehavior, reverseScrolling)`** and
  **`horizontalScroll`** start a **scroll layer** in the chain, a Raven ScrollBox, as a size layer
  does ([Layout, arrangements and sizes](#layout-arrangements-and-sizes-compose-parity)): what
  comes before sizes the viewport, the rest goes on the content inside it, so in
  `Column(Modifier.fillMaxSize().verticalScroll(state).padding(16.dp))` the padding scrolls with
  the content, as in Compose. `enabled = false` stops the user's scrolling, not the state's.
  `reverseScrolling` and `flingBehavior` are taken and ignored. `VerticalScroll {}` and
  `HorizontalScroll {}` stay as compose-raven extras, the same ScrollBox.
- **Scrollbars are Raven's**: every ScrollBox draws its own, so `VerticalScrollbar`,
  `HorizontalScrollbar`, `rememberScrollbarAdapter` (for `ScrollState`, `LazyListState` and
  `LazyGridState`), `ScrollbarAdapter`, `ScrollbarStyle` and `LocalScrollbarStyle` compile and
  draw nothing: where the code puts a scrollbar beside its list, the user sees Raven's, one bar.
- **`contentPadding`** on `LazyColumn`, `LazyRow` and the lazy grids is the ScrollBox's content
  padding ([change 41](#11-required-raven-changes)): it scrolls with the content, and the offset
  range and scrolling to the end include it.
- **`fillParentMaxWidth`, `fillParentMaxHeight` and `fillParentMaxSize(fraction)`** in
  `LazyItemScope` are the slot fraction, which in a ScrollBox is of its viewport: an item with
  `fillParentMaxHeight()` is one screenful tall.
- **Scroll state**: `ScrollState` gains `maxValue` and `viewportSize`; `ScrollState` and
  `LazyListState` (and `LazyGridState`) gain `canScrollForward`, `canScrollBackward`,
  `isScrollInProgress`, `scrollBy(delta)` and `animateScrollBy(delta)`, and implement
  `ScrollableState`. They are polled each frame, as `value` is. `isScrollInProgress` is true while
  the box glides towards where it was sent, or while the user's wheel or finger scrolls it (seen by
  the scroll hook). No Raven change.
- Not offered, each a section 12 row: staggered grids (`LazyVerticalStaggeredGrid` and its kin),
  snapping (`rememberSnapFlingBehavior`) and a `flingBehavior` that does anything, `reverseLayout`,
  and `rememberPagerState(initialPageOffsetFraction)`.

As built ([Scrolling: scroll layers and scrollbars](issues/archive/0458-scrolling-scroll-layers-and-scrollbars.md)):
a scroll layer is a decoration (`ScrollSpec`), a Raven ScrollBox that, unlike the others, takes the
pointer and keeps its scroll role, so the user, a screen reader and a test scroll the composable.
Its state follows it through a follower the element makes (`ScrollLayerElement`), which the host
reads once a frame as it reads a node's (`followedLayers`). `enabled = false` installs a scroll
hook that takes every scroll the user makes. The test API's `performScrollBy` scrolls a node's
scroll layer (`RavenNode.scrollWidget`). `FlingBehavior` is an empty interface, as nothing honours
one.

As built ([Scrolling: content padding and scroll state](issues/archive/0459-scrolling-content-padding-and-scroll-state.md)):
`contentPadding` is the ScrollBox's content padding, its start given as the left for Raven's mirror
to place. `LazyListState` keeps the box's offset as its scroll position, the items' places measured
from where the first starts after the padding, so `scrollToItem(0)` shows the padding as in Compose;
the window knows the padding, clamping to items plus padding and composing what the view shows of
it. A grid's cells share what the padding across leaves. `fillParentMax*` sizes an item from the
list's size, which the state reads each frame, as Raven's viewport fraction can't reach an item's
content inside its item box. `ScrollState` reads `maxValue` and `viewportSize` from its box's
children, as Raven reports no content size. `isScrollInProgress` is true while the box glides or
moved since the last frame (not for the state's own jumps), and keeps frames coming until it
clears.

Decided in: [Compose parity: scrolling and lazy lists](issues/archive/0440-compose-parity-scrolling-and-lazy-lists.md).

### Window insets (Compose parity)

- **Compose's insets API, every system inset zero**, as on desktop Compose, in
  `raven.compose.foundation.layout`: `WindowInsets` (`getLeft`, `getTop`, `getRight`, `getBottom`)
  and `WindowInsets(left, top, right, bottom)`, whose insets are what an app gives; the system
  insets `safeDrawing`, `safeContent`, `safeGestures`, `systemBars`, `statusBars`,
  `navigationBars`, `ime`, `displayCutout`, `captionBar`, `tappableElement` and `waterfall`, all
  zero; `WindowInsetsSides`, `only`, `add`, `union`, `exclude` and `asPaddingValues`; and the
  modifiers `windowInsetsPadding`, `safeDrawingPadding`, `safeContentPadding`, `systemBarsPadding`,
  `statusBarsPadding`, `navigationBarsPadding`, `imePadding`, `consumeWindowInsets`,
  `windowInsetsTopHeight`, `windowInsetsBottomHeight`, `windowInsetsStartWidth` and
  `windowInsetsEndWidth`, padding or sizing by the insets as Compose's do.
- Insets as behaviour (system bars or the IME taking room) stay out of scope: compose-raven targets
  the desktop.

- *As built* ([Window insets: zero on the desktop](issues/archive/0479-window-insets-zero-on-the-desktop.md)):
  in `raven.compose.foundation.layout`, the system insets extensions on `WindowInsets.Companion` as
  Compose's, so they import by name; `windowInsetsPadding` and the `windowInsets*Height`/`Width`
  modifiers are `composed`, reading `LocalDensity` and `LocalLayoutDirection`, and add nothing for
  zero insets. Consumption isn't tracked: compose-raven has no modifier locals for an outer padding
  to tell the inner one, and with the system insets zero only an app's own insets would show it.

Decided in: [Compose parity: a zero-insets WindowInsets](issues/archive/0442-compose-parity-a-zero-insets-windowinsets.md).

### Modifiers that draw (Compose parity)

- **Decorations**: `background(color, shape)`, `border(width, color, shape)`,
  `shadow(elevation, shape)` and `drawBehind { }` draw in hidden widgets compose-raven puts around
  the composable's own widget, its **decorations**, only while its chain holds a drawing modifier.
  A decoration has no accessible role and takes no Modifier, and test finders never see it, as a
  content node ([section 5](#5-node-model-and-applier)). No Raven change: decorations are Raven's
  `Border` and its custom widget.
- **One Border per run**: walking the chain from the left, drawing modifiers fill one `Border`
  (which draws its shadow, then its background, then its outline, with one corner radius). A new
  `Border` nests inside the current one when the part is already taken (a second `background`),
  when the modifier would draw below what is already drawn (a `background` after a `border`), when
  padding comes between, or when its shape differs. `drawBehind` is a custom widget of its own,
  whose paint callback draws before its child with `Canvas`'s `DrawScope`.
  `shadow(4.dp, s).background(c, s).border(1.dp, b, s).padding(16.dp)` is one `Border` with 16 of
  padding; `background(a).padding(8.dp).background(b)` is two.
- **Each element acts on the layer it sits in**, in chain order. What comes before the first
  drawing modifier (slot padding, alignment, weight, size, `fillMax*`, `alpha`, `material`, the
  render transform) goes to the outermost decoration; padding between decorations becomes the
  outer one's `Border` padding; what comes after the last goes to the own widget, which fills its
  innermost decoration unless it is sized. So `size(48.dp).background(c)` and
  `background(c).size(48.dp)` look alike, as in Compose, and an `alpha` before a `background`
  fades the background too.
- **Input by position, identity on the widget**: `clickable`, `combinedClickable`, pointer
  handlers, the pointer icon and the tooltip go to the outermost layer at or outside their place
  in the chain, so `clickable { }.background(c).padding(16.dp)` takes clicks in its padding. The
  test tag, semantics, focus and requesters always stay on the own widget, so tests, screen readers
  and focus find what they found before.
- **The node owns its decorations**: when a recomposed chain gains or loses its first drawing
  modifier, the node re-parents its own widget in Raven into a new decoration or out of the old
  one, so the widget and its state (text, caret, focus, scroll) survive. Slot values move with the
  outermost layer.
- **`shadow`** is `Border`'s shadow as `Surface`'s is (blur = elevation, y offset = elevation / 2),
  and clips to the bounds when its elevation is above 0, as Compose's does; `ambientColor` and
  `spotColor` are taken and ignored.
- **`clip(shape)`** cuts what comes after it in the chain, and the composable itself, to the
  shape: with corners it is a decoration of its own, a hidden clipping `Border` with Raven's
  rounded clip, so a `background` after it is cut too; `RectangleShape` clips the layer to its
  bounds. On `Image` it also rounds the image's own corners (`Rimage_set_corner_radius`), as now.
  See [Rounded clipping](#rounded-clipping-compose-parity).
- **`scale(scale)` and `scale(scaleX, scaleY)`** fold with `graphicsLayer`'s scale into the one
  render transform, on the layer they sit in; no decoration. `rotate` is in
  [Rotation](#rotation-compose-parity).
- **`composed { }`** is expanded by `RavenWidget` while it composes, before the chain is folded, so
  its body may `remember` and read composition locals.
- **`Surface`** is unchanged: its `Border` is its own widget, and a drawing modifier on it
  decorates it as on any composable.
- Not offered: `blur` (no corpus reaches it, and Raven's `BackgroundBlur` blurs what is behind);
  `drawWithContent` is in [drawWithContent](#drawwithcontent-compose-parity).
  `background(brush)` and `RoundedCornerShape`'s percent forms are in
  [Drawing and colour](#drawing-and-colour-compose-parity).

- *As built* ([Modifiers that draw: decorations](issues/archive/0448-modifiers-that-draw-decorations.md)):
  the elements and `planLayers` are in `compose-raven-ui`'s `Decorations.kt`, `background` and
  `border` in `raven.compose.foundation`, `shadow`, `drawBehind`, `scale` and `composed` beside
  `alpha` and `clip` in `raven.compose.ui`. A node's **outer widget** (`RavenNode.outerWidget`) is
  its outermost decoration, or its own widget: the Applier, custom `Layout` and every parent use it.
  Three refinements of the rules above: the node-wide placement (alignment, `fillMax*`, weight,
  cell) always goes to the outermost layer, wherever it is in the chain, so
  `background(c).fillMaxWidth()` fills; identity elements and the placement neither take a layer
  nor break a run; and a node's input handlers all go to one layer, the one at the first input
  element in the chain, which gets `clickable { }.background(c).padding(16.dp)` right with one
  dispatcher per node. A decoration starts transparent (a fresh `Border` draws the theme's panel),
  has no accessible role, takes no pointer unless it holds the input, and has the node as its user
  handle; `drawBehind` is an Overlay holding a sizeless custom widget under the inner layer, its
  drawing observed as `Canvas`'s is. Rebuilding decorations gives the focus back to the own widget
  (or one inside it) that had it, as Raven drops it when a widget leaves its parent. Docked panels,
  a node graph's nodes, a window's island (which Raven destroys on replacing) and popups refuse
  decorations, with a warning. `composed` parts are keyed by their place in the chain. The
  yardstick's rerun takes the area from 25.6% of files to 3.4%: `drawWithContent`, `rotate`,
  `drawWithCache` and `background(brush)` (later tickets), and `paint` and `DrawScope.scale(pivot)`.

Decided in: [Compose parity: modifiers that draw](issues/archive/0434-compose-parity-modifiers-that-draw.md).

### Rotation (Compose parity)

- **Images and icons turn, other widgets don't**: Raven's render transform moves whole widgets by a
  scale and an offset, with no matrix, and turning every primitive would change every backend's
  shaders and clipping. So `Modifier.rotate(degrees)` and `graphicsLayer { rotationZ }` turn an
  `Image` or an `Icon` (`Rimage_set_rotation`, [change 45](#11-required-raven-changes), drawn with
  Raven's existing rotated image draw), about its centre or the layer's `transformOrigin`: the
  chevron that turns, the refresh icon that spins. On any other composable they are ignored with a
  one-time warning naming it.
- **`DrawScope.rotate(degrees, pivot) { }`** and `withTransform { rotate(…) }` in `Canvas`, with no
  Raven change: `drawImage` and `drawText` use Raven's rotated draws, `drawPath` bakes the turn into
  its SVG, and `drawRect`, `drawRoundRect` and `drawLine` become paths while turned; circles need
  nothing. `drawCubic`, `drawTriangles`, glass and shaders are drawn unturned, with a one-time
  warning.
- **Layout and input stay unturned**, as `graphicsLayer` keeps them in Compose.
- Not offered, each a section 12 row: turning other composables; `rotationX`, `rotationY` and
  `cameraDistance`.

As built ([Rotation: images, icons and DrawScope](issues/archive/0482-rotation-images-icons-and-drawscope.md)):
- **Modifiers**: `Modifier.rotate` is Compose's `graphicsLayer { rotationZ }`; `GraphicsLayerScope`
  gains `rotationZ`. A node with a layer is read once a frame, as before, and gives an image
  widget's picture its turn through `DrawCalls.setImageRotation`, so an animated angle turns
  without recomposing.
- **The transform**: `DrawScope` keeps a rigid transform (`DrawTurn`: an angle and a move), which
  `rotate`, `rotateRad`, `translate` and `withTransform` (`DrawTransform.rotate` and `translate`)
  compose and restore.
- **Exact under it**: lines, polylines, cubics, triangles, filled circles, text and images, mapping
  their points or anchors and using Raven's rotated text and image draws.
- **Baked into a path**: paths and their rectangles, rounded rectangles and outlined circles, the
  path made absolute and turned first.
- The rest is in section 12. (The design's "`drawCubic` and `drawTriangles` unturned" turned out
  needless: their points map exactly.)

Decided in: [Compose parity: rotation](issues/archive/0446-compose-parity-rotation.md).

### Rounded clipping (Compose parity)

- **`Modifier.clip(shape)` cuts its content to the shape**: `RoundedCornerShape` (each corner its
  own radius, start and end mirrored under right-to-left, percentages resolved at the size) and
  `CircleShape`. The clipping widget's subtree clips to its rounded bounds through Raven's rounded
  clip ([change 46](#11-required-raven-changes)), anti-aliased at the corners in every backend.
  `RectangleShape` clips to the box, as now.
- **One rounded clip at a time**: box clips intersect as before, and the innermost rounded clip
  cuts its corners; an outer rounded clip around it cuts only by its box. The render transform
  scales a clip's radii with its box.
- **`Surface(shape)`** clips its content to its shape, as Compose's does.
- `Image`'s own corner radius stays as it is, for an image alone.

As built ([Rounded clipping: clip(shape) and Surface](issues/archive/0485-rounded-clipping-clip-and-surface.md)):
a `clip` with corners is a decoration (`ClipSpec`), since Raven cuts a clipping widget's
descendants, not its own painting, and a `background` after the `clip` is a decoration's own fill.
Where a node takes no decorations (a docked panel, a popup), the `clip` rounds its own widget's
clip, cutting its children only. `Surface` clips its content to its bounds with its shape's
corners; its fill, outline and shadow are its own drawing. Start and end corners are mirrored under
right-to-left for every shape Raven is given (`applyShapeCorners` reads the widget's direction each
frame for a shape whose sides differ), `background(shape)`, `border` and `Surface` included, which
they weren't before; and a node's decorations take its layout direction.

Decided in: [Compose parity: rounded clipping](issues/archive/0447-compose-parity-rounded-clipping.md).

### drawWithContent (Compose parity)

- **`Modifier.drawWithContent { … drawContent() … }`** draws in two decorations around the
  composable's own widget, with no Raven change: a **behind** custom widget under it, as
  `drawBehind`'s, and an **over** custom widget above it in an Overlay layer, filling the layer,
  asking for no size, taking no input (`Rwidget_set_hit_testable`) and hidden from screen readers.
  The lambda runs in both paints: the behind one draws what comes before `drawContent()`, the over
  one what comes after. `ContentDrawScope` is `DrawScope` with `drawContent()`.
- **`Modifier.drawWithCache { … onDrawBehind { } | onDrawWithContent { } }`**: the cache block
  runs again only when the size or state it read changes; its results are kept for the draws, which
  are `drawBehind`'s and `drawWithContent`'s.
- A section 12 row: a lambda that never calls `drawContent()` still has its content drawn, as Raven
  paints the children regardless; hiding content is `alpha(0f)`'s.

As built ([Drawing: drawWithContent and drawWithCache](issues/archive/0492-drawing-drawwithcontent-and-drawwithcache.md)):
- **The decoration**: `ContentDrawDecoration` is an `Overlay` holding a hidden behind canvas, the
  inner layer, and a hidden over canvas, the canvas being the decoration's own widget so that taking
  out the inner layer leaves it. Neither canvas takes input or has a size of its own.
- **The split**: each canvas runs the lambda with a `ContentDrawScope` that mutes its other half. A
  muted `DrawScope` gives Raven no painter, so its draws do nothing. The behind canvas draws until
  `drawContent()` and the over canvas after it.
- **`drawWithCache`**: its block runs for a size and is kept until the size, or state it read,
  changes; `onDrawBehind` and `onDrawWithContent` give the drawing.

Decided in: [Compose parity: drawWithContent](issues/archive/0487-compose-parity-drawwithcontent.md).

### Drawing and colour (Compose parity)

- **`ImageVector`** is Compose's type, in Compose's package: `ImageVector.Builder(name,
  defaultWidth, defaultHeight, viewportWidth, viewportHeight)`, `addPath`, `addGroup`, the
  `path(fill, stroke, strokeLineWidth, …) { moveTo(…) }` builder with every `PathBuilder` command,
  and the helpers `materialIcon(name) { }` and `materialPath { }`, which real code uses to write its
  own icons. `rememberVectorPainter(imageVector)` gives a `Painter`; `Icon(imageVector,
  contentDescription, modifier, tint)` and `Image(imageVector, contentDescription, modifier, …)` take
  one directly.
- **Drawn through Raven's SVG reader**: compose-raven writes the vector out as SVG text and hands it
  to `Rtexture_create_from_svg`, at the window's scale, again when the scale changes, so it is
  anti-aliased and sharp at any size. For `Icon` every fill and stroke is `currentColor`, so the
  icon takes the content colour (below) through Raven, following hover, pressing and the disabled
  fade as a `painterResource` icon does; `Image` keeps the vector's own colours. No Raven change.
  *Revised* by [Bundled Material icons](#bundled-material-icons-compose-parity): the colour texture
  is made only when `Image` needs it, a single-colour vector uses its `currentColor` texture alone,
  and textures are shared between call sites.
- **Bundled icons**: `Icons.Default`, `Icons.Filled` and the rest, from an opt-in module, as
  [Bundled Material icons](#bundled-material-icons-compose-parity) says. No `vectorResource`, which
  reads Android's vector XML (2.4% of files): that is
  [Compose resources: XML drawables](issues/0518-compose-resources-xml-drawables.md).
- **`LocalContentColor`** is Compose's composition local, holding the **content colour**. Reading it
  always gives a real colour: the one an ancestor provided, else the theme's text colour
  (`RavenTheme.colors.text`), so `LocalContentColor.current.copy(alpha = 0.6f)` works. Providing it
  (`CompositionLocalProvider`, `Surface(contentColor)`, a button's content) colours the `Text`s and
  `Icon`s below with no colour of their own. Where none is provided, they keep following Raven's
  own text colour where they sit, as now, so hover, pressing and the disabled fade still reach
  them without recomposing. `ColorFilter.textColor()` is unchanged.
- **`Path`** is Compose's builder: `moveTo`, `lineTo`, `quadraticTo`, `cubicTo`, `arcTo`, the
  `relative*` forms, `close`, `addRect`, `addOval`, `addRoundRect`, `reset`, `fillType`, and
  `getBounds`. `DrawScope.drawPath(path, color | brush, alpha, style)` fills it or strokes it
  (`Stroke(width, miter, cap, join)`) by the same SVG route, the texture cached until the path,
  the paint or the scale changes. `drawCubic` and `drawTriangle` stay as Raven extensions.
- **`Brush`**: `SolidColor`, and the linear gradients `Brush.verticalGradient`,
  `horizontalGradient` and `linearGradient` (colours, or colour stops, with `startY`/`endY`,
  `start`/`end` and `TileMode.Clamp`). `Modifier.background(brush, shape)`, `DrawScope.drawRect`,
  `drawRoundRect`, `drawCircle` and `drawPath` take one. A gradient is drawn by the SVG route or
  a shader, whichever the build finds sharper; `background(brush)` draws in a decoration as
  `drawBehind` does, since `Border` fills only with one colour.
- **`RoundedCornerShape`** gains Compose's other forms: `RoundedCornerShape(size: Dp)`,
  `RoundedCornerShape(percent: Int)` and the four-corner percent form, a percentage of the shorter
  side, resolved when the shape is drawn at its size.
- Not offered, each a section 12 row: `radialGradient`, `sweepGradient` and `ShaderBrush`;
  `PathEffect` (dashes), `PathOperation`, `clipPath`, `drawIntoCanvas` and `nativeCanvas`;
  `GenericShape`, `CutCornerShape` and an app's own `Shape` (`Shape` stays sealed): no corpus
  reaches them.

- *As built* ([Drawing and colour: ImageVector](issues/archive/0450-drawing-and-colour-imagevector.md)):
  the model and builders in `raven.compose.ui.graphics.vector` (`ImageVector`, `VectorGroup`,
  `VectorPath`, `PathNode`, `PathBuilder`, `path { }`, `group { }`), `Brush` and `SolidColor`,
  `StrokeJoin` and `PathFillType` in `raven.compose.ui.graphics`, `materialIcon` and
  `materialPath` in `raven.compose.material.icons`. `rememberVectorPainter` makes two textures with
  `Rtexture_create_from_svg` at scale 0 (Raven redraws them at the size and density shown): the
  vector's own colours for `Image`, and `currentColor` as its `mask` for `Icon`, which Raven draws
  in the given tint or the text colour with its states. Both are freed when the painter leaves the
  composition. A vector's `tintColor` paints every path. Clip paths are written but Raven's SVG
  reader ignores them, and trim paths aren't written.

- *As built* ([Drawing and colour: LocalContentColor](issues/archive/0451-drawing-and-colour-localcontentcolor.md)):
  `LocalContentColor` is in `raven.compose.ui.theme`, a computed default (the app theme's text
  colour), and `raven.compose.material3.LocalContentColor` and `raven.compose.material.LocalContentColor`
  are it under Material's names. `Surface(contentColor)` and the buttons provide their content
  colour as *native* (`LocalNativeContentColor`): readable, but left to Raven, so it keeps its
  states and a disabled button fades it. `Text` and `Icon` take the content colour only when it is
  neither the theme's text colour nor a native one (`providedContentColor()`).

- *As built* ([Drawing and colour: RoundedCornerShape's forms](issues/archive/0453-drawing-and-colour-roundedcornershape-forms.md)):
  `RoundedCornerShape`'s corners are Compose's `CornerSize`s (a length, units, or a percentage of
  the shorter side), with Compose's factories, and `CircleShape` is `RoundedCornerShape(50)`. A
  percentage of half or more is Raven's largest radius, which it clamps; one under half follows
  the widget's size, read once a frame after the last layout (`applyShapeCorners`, so a frame late
  after a resize), for `Surface`, decorations, `Image`'s clip, `BackgroundBlur` and the components'
  shapes.

- *As built* ([Drawing and colour: Path and Brush](issues/archive/0452-drawing-and-colour-path-and-brush.md)):
  `Path` keeps Compose's commands (with `arcTo` as SVG arcs, two for a sweep past half a turn) and
  its bounds, control points included. A `drawPath`, and a brush's `drawRect`, `drawRoundRect` and
  `drawCircle`, is a small SVG over the shape's bounds (a stroke's half width, its miter at sharp
  joins, past them), drawn by Raven's SVG reader at scale 0 and kept per canvas by its SVG text:
  each paint frees what the paint before drew and it didn't, and the host frees the rest with the
  canvas. Gradients are SVG `linearGradient`s, an infinite end the far side of what is drawn,
  `Mirror` and `Repeated` as SVG's `reflect` and `repeat`. The SVG route was chosen over a shader
  for one path for shapes and gradients alike; the two were *not* compared by eye for banding, as
  the tests run headless. `Modifier.background(brush, shape, alpha)` is a drawing decoration, as
  `drawBehind` is. `Stroke` gains Compose's `miter`, `cap` and `join`, and `clipRect` is an
  extension, as Compose's, so it imports by name.

Decided in: [Compose parity: drawing and colour](issues/archive/0438-compose-parity-drawing-and-colour.md).

### Bundled Material icons (Compose parity)

Compose's Material icons, as `ImageVector`s. The yardstick finds `Icons.*` in 10.9% of files, mostly
core names (`Search`, `ArrowBack`, `MoreVert`, `Add`, `Close`).

- **The module**: `compose-raven-material-icons-core`, opt-in, named after upstream's artifact. An
  app adds it as a dependency; it `api`-depends on compose-raven-ui. Its package is
  `raven.compose.material.icons` (Raven's, as for every compose-raven API), and so are
  `materialIcon` and `materialPath`, which move there from foundation.
- **What it holds**: the core set, 49 names in five styles, `Icons.Filled`, `Outlined`, `Rounded`,
  `Sharp` and `TwoTone`, with `Icons.Default` as `Filled`. The 7 names upstream mirrors right to
  left (`ArrowBack`, `ArrowForward`, `ExitToApp`, `KeyboardArrowLeft`, `KeyboardArrowRight`,
  `List`, `Send`) are under `Icons.AutoMirrored.<Style>` with `autoMirror` on, which has its own
  `Default`, and, as upstream, also as deprecated plain getters with mirroring off: 280 getters for
  245 drawings. Each getter is an extension property with a cached instance, as upstream's. The
  extended set is a module of its own, `compose-raven-material-icons-extended`, as upstream's
  ([Material Icons: the extended module](issues/archive/0517-material-icons-the-extended-module.md)).
- **Baked vectors**: each icon is a **baked vector** (see the glossary), a plain `ImageVector` that
  carries its drawing as SVG text written at build time, in `currentColor`, with the one colour it
  stands for (black). The SVG text is a `const` string, so release builds strip unused icons, even
  across modules. `toSvg` is skipped; the mirrored drawing is the text wrapped in a flip, made once
  when needed. Its `root` is built only when read, by parsing the text's path data with
  `PathParser` (Compose's, with `addPathNodes`, now offered too). Equality is Compose's:
  structural, two baked vectors compared by their text, and `hashCode` never reads `root`. A baked
  vector has no `tintColor`. The factory, `ImageVector.baked(...)`, is opt-in
  (`InternalComposeRavenApi`) for generated code.
- **The generator**: a cacheable task of the `raven.compose-icons` plugin in `build-logic`, run on
  the JVM, reading the Android vector drawables androidx generated its icons from, unmodified
  (`<style>/<name>.xml`, androidx's `raw-icons` at `b58645e4`), downloaded at build time into the
  module's build folder as a checked-in manifest lists them, each checked against its git blob id. It generates every file in
  that folder, one Kotlin file per getter. Path data is copied as it is; each path's alpha
  becomes `fill-opacity` and the even-odd rule `fill-rule="evenodd"`, which the core set never uses
  but the extended set does. Anything else (strokes, groups, clips, gradients, a second colour, an
  unknown attribute) fails the build, naming the file. It reads, then writes, through a plain list
  of paths, so another reader can be added later.
- **Textures, for every `ImageVector`**: a vector painter makes its colour texture only when an
  `Image` shows it; `Icon` never does. A **single-colour vector** (every paint one colour, each
  path's alpha its own, or a `tintColor`) uses its `currentColor` texture alone, tinted with that
  colour; a `ColorFilter.tint` on `Image` replaces the colour, as Compose's `SrcIn` does. Textures
  are shared between call sites, counted, by vector and mirroring, and freed when the last goes.
  Shown at several sizes, a shared texture is drawn at the largest, so each stays sharp.
- *As built* ([Drawing: baked ImageVector and shared vector textures](issues/archive/0521-drawing-baked-imagevector-and-shared-vector-textures.md)):
  `ImageVector.baked(...)` is a member of `ImageVector`'s companion. `PathParser` has
  `parsePathString`, `addPathNodes(nodes)`, `toNodes` and `clear` (no `toPath`), and
  `addPathNodes(String?)` is top-level, as Compose's; a letter that is no command, or a command
  short of its numbers, throws. A baked vector's `root` is read back as `materialPath` writes paths
  (black fill, its `fill-opacity` and `fill-rule`, Material's stroke defaults), so a baked icon
  equals the same icon written with `materialIcon`. Every vector's mask now keeps each solid paint's
  own alpha, as `SrcIn` would. `Image` tints a one-colour vector through the painter's
  `intrinsicTint` (`InternalComposeRavenApi`). The shared textures live in the host's caches. A
  one-colour vector painter handed to a widget other than `Image` or `Icon` shows its mask, so it
  takes that widget's text colour rather than its own.
- *As built* ([Icons: the raven.compose-icons generator](issues/archive/0522-icons-the-raven-compose-icons-generator.md)):
  `ravenIcons { source; packageName; namespace }`, by default `icons/`, `raven.compose.material.icons`
  and its `Icons`. The output is `build/generated/ravenIcons/kotlin`, a source folder of
  `nativeMain`. Each getter's SVG is a file-private `const`. White fills, in any spelling, are
  dropped, and a `fillAlpha` of 1 is written as none. Every drawable that can't be baked is listed
  before the build fails.
- *As built* ([Icons: the core module](issues/archive/0523-icons-the-core-module.md)): the 245
  drawables and upstream's `LICENSE` and a README of each file's source are in the module's `icons/`.
  `ImageVector.bakedSvg` (`InternalComposeRavenApi`) shows a baked vector's text to tests. The
  generator ignores a `strokeAlpha` with no stroke, which 31 TwoTone paths carry. Identical drawings
  in different styles (40 groups, 119 files) keep one copy of their text in a binary.
- *As built* ([Icons: download the drawables at build time](issues/archive/0525-icons-download-the-drawables-at-build-time.md)):
  the drawables are no longer in the repository. `ravenIcons { drawables }` names a manifest
  (`icons/drawables.txt`: a `commit` line, then `<style>/<stem> <category> <sha256>` per file), and
  the plugin's cacheable `downloadRavenIcons` fetches each file from `raw.githubusercontent.com` at
  that commit into `build/ravenIcons/drawables`, which `generateRavenIcons` then reads. A file
  already there with the right hash is kept, one the manifest dropped is removed, and every file
  that can't be fetched or doesn't match fails the build, listed. The output is fixed by the
  hashes, so a clean build takes it from the build cache without the network. Without `drawables`,
  the plugin bakes `ravenIcons.source` as before.
- *As built* ([Material Icons: the extended module](issues/archive/0517-material-icons-the-extended-module.md)):
  the download fetches git blobs by id instead of files over HTTP. The manifest's third column is
  each file's git blob id, not its SHA-256; one `git fetch --stdin` of the ids into a bare
  repository of the task's own, with no commit or tree, brings them all, and each file is hashed
  again before it is written. The core set takes 0.5 s and the extended set 2.8 s (10,400 files,
  7,703 distinct), against an estimated 2 minutes over HTTP. Git must be on the PATH. A blob
  upstream lacks is fetched alone to name it. `compose-raven-material-icons-extended`, opt-in, holds
  11,090 getters in core's packages on core's `Icons`, every name of upstream's 1.7.8 but
  `LeaveBagsAtHome` and `Motorcycle`, which upstream's Material Icons no longer have. Every
  extended drawable bakes; 64 paths in 45 drawables are even-odd. It compiles in about 50 s (once;
  the build cache keeps it). Its tests draw a sample, every even-odd and unusual-alpha icon among
  it, rather than all 11,090.
- *As built* ([Icons: manifests from an androidx version](issues/archive/0526-icons-manifests-from-an-androidx-version.md)):
  the drawables come from androidx, not Google's repository: `compose/material/material/icons/generator/raw-icons`
  in `androidx/androidx` at `b58645e4`, the folder androidx generated 1.7.x from (unchanged from
  2023-02 until its removal in 2024-05). Google's repository had redrawn 45 extended icons since and
  dropped two, so now both modules match `material-icons-core` and `material-icons-extended`
  1.7.8 exactly: 280 and 11,105 getters, `LeaveBagsAtHome`, `Motorcycle` and `AddChart` (beside
  `Addchart`) included. Each module's `build.gradle.kts` pins `ravenIcons { artifact; commit }`
  (with `repository` and `folder`, androidx's by default), and `updateRavenIconsManifest`, run by
  hand, writes the manifest from them: the artifact's sources jar names the getters, a tree-only
  git fetch lists the folder, each getter is matched to its file by the generator's naming, and the
  fetched files must agree with the artifact on mirroring. The manifest is
  `artifact`, `source <repository> <commit> <folder>` and `<style>/<stem> <blob id>` lines, and the
  download fetches from its `source`. The generator gives a getter whose file name differs from
  another's only in case a file of its own (`Addchart_addchart.kt`). The pins and the steps are in
  [Material icons: the pins and regenerating the manifests](material-icons.md).- **Licence**: the drawables are Apache-2.0, with upstream's `LICENSE` (androidx's
  `raw-icons/LICENSE.txt`) and a README of the pin beside the manifest and a row in the repository's `THIRD_PARTY.md`, among what the build
  fetches; `NOTICE` already points there.
- **Proof**: the yardstick counts icons by name (the manifest's names present, upstream's extended names
  as the extended module's gap, an app's own names not at all), and the `samples/icons` gallery
  shows every core icon by search, style, size and right to left.

Decided in: [Compose parity: Material Icons](issues/maps/0449-compose-parity-material-icons.md).

### Custom layout (phase 5)

- **`Layout(content, modifier, measurePolicy)`** over Raven's custom widget with layout callbacks
  ([change 28](#11-required-raven-changes)): it holds the children and measures and places them
  with `Rwidget_measure_child` and `Rwidget_arrange_child`, inside Raven's own layout pass.
- **Two passes**: Raven measures with no available size and gives a widget its rectangle only at
  arrange, so the policy runs at measure with unbounded constraints, for the desired size, and at
  arrange with `Constraints.fixed` of the rectangle, whose placements are applied.
  `Measurable.measure(constraints)` gives the child's desired size clamped into the constraints;
  a child doesn't measure differently under constraints (text asked to be narrower wraps only when
  it is arranged).
- **The API**: `MeasureScope.layout(width, height) { }`, `Placeable.place`/`placeRelative`,
  `Placeable.width`/`height`, `Constraints` (bounds, `hasBoundedWidth`/`Height`, `fixed`),
  `Measurable.measure`, `Modifier.layoutId`/`Measurable.layoutId`. No intrinsics, alignment lines
  or `SubcomposeLayout`; `Modifier.layout` and `IntrinsicSize` are in [Measuring](#measuring-compose-parity).
- **`BoxWithConstraints { }`** (`maxWidth`, `maxHeight`, `constraints`) composes its content with
  the box's size from the last layout and recomposes when it changes: it settles a frame late.
- *As built* ([Layout: custom Layout and BoxWithConstraints](issues/archive/0364-layout-custom-layout-and-boxwithconstraints.md)): in
  `raven.compose.ui.layout`, with `Constraints` in whole dp (Raven's logical units, where Compose's
  are pixels) and `Constraints.Infinity` for no bound. The policy lives on the Layout's node and
  the callbacks find it through the widget's user handle; a changed policy sets the callbacks again,
  which measures again. `place` is mirrored before Raven's mirror so it stays absolute under
  right-to-left. `BoxWithConstraints`' constraints are fixed to the box's last rectangle, unbounded
  (`Dp.Infinity`, added) before its first layout; a follower keeps the test's `waitForIdle` until
  they settle.

Decided in: [Layout and direction: custom Layout](issues/archive/0300-layout-and-direction-custom-layout.md).

### Measuring (Compose parity)

- **`Modifier.onSizeChanged { size -> }`** and **`onGloballyPositioned { coordinates -> }`**: a
  node carrying either reads its widget's rectangle once a frame, after Raven's layout, and calls
  back when it changed (and once at first), as `BoxWithConstraints` follows its box; only nodes
  that ask are read. `LayoutCoordinates` gives `size`, `positionInRoot`, `positionInWindow`,
  `boundsInRoot`, `boundsInWindow` and `isAttached`, the root being the window's content. No Raven
  change.
- **`Modifier.layout { measurable, constraints -> }`** is a **layout layer**: Raven's custom widget
  with layout callbacks at its place in the chain, holding the rest, its lambda run with
  `Layout`'s two passes and constraints ([Custom layout](#custom-layout-phase-5)). It joins
  decorations, size layers and scroll layers.
- **`IntrinsicSize.Min` and `Max`** in `width(…)`, `height(…)`, `requiredWidth`/`Height` aside: the
  widget's desired size, unstretched by its parent. A `Row(Modifier.height(IntrinsicSize.Min))` is
  as tall as its tallest child, and a `fillMaxHeight()` child fills it, which is what the idiom is
  for. `Min` and `Max` are the same; a text's minimum width (its longest word) isn't offered, nor
  are `MeasurePolicy`'s intrinsic functions.
- Not offered, each a section 12 row: `SubcomposeLayout`, `Layout(contents = …)`, and alignment
  lines.

As built ([Measuring: onSizeChanged and onGloballyPositioned](issues/archive/0473-measuring-onsizechanged-and-ongloballypositioned.md)):
- **Where they live**: both modifiers, `LayoutCoordinates`, and `positionInRoot`,
  `positionInWindow`, `boundsInRoot` and `boundsInWindow` as extensions, are in `ui.layout`.
- **Folding**: the modifiers fold as node-wide elements.
- **Reading**: a node carrying one joins the host's `positionedNodes`. Once a frame, after the
  frame's recomposition (so its callbacks and the density they read are current) and before
  Raven's next layout, each reads its outermost widget's rectangle in the window as the last
  layout left it. When that or the window's scale changed, it calls `onSizeChanged` (on a new size
  only) and `onGloballyPositioned`.
- **Units**: sizes and positions are in pixels, as Compose's: Raven's logical units times the
  window's scale, `LocalDensity`'s density. Six of the seven corpus files with `onSizeChanged`
  convert with `with(density) { it.height.toDp() }`, which so gives dp back. (`Constraints` stay
  in dp.)
- **The root** is the window's root node.
- **Idleness**: the host isn't idle while a node's rectangle differs from the one last reported, so
  `waitForIdle` returns with the callbacks made.
- **Leaving**: a node that leaves is no longer read, and its coordinates stop being attached.

As built ([Measuring: Modifier.layout and IntrinsicSize](issues/archive/0474-measuring-modifier-layout-and-intrinsicsize.md)):
- **`Modifier.layout`** is a layout layer: `LayoutLayerDecoration`, a hidden Raven custom widget
  at its place in the chain, holding the rest. Its lambda is kept by widget and run by the
  callbacks with `Layout`'s machinery:
  - measured unbounded, an unbounded result counting as none;
  - then arranged under constraints up to the size it was given, so its content is measured at
    its own size again, not stretched.
- **`IntrinsicSize`** is a node-wide `IntrinsicSizeElement`. It clears a fill earlier on its
  axis, and `resolve` turns the parent's stretch into a start alignment. A later fill or size
  undoes it.

Decided in: [Compose parity: measuring](issues/archive/0435-compose-parity-measuring.md).

### Right-to-left (phase 5)

- **Raven's mirror**: under right-to-left each parent places its children as in a mirror (not
  inside a canvas, node graph, timeline, text editor or viewport), so `Alignment.Start`/`End`,
  `padding(start, end)`, the order of Rows and grids, and `placeRelative` follow the direction with
  nothing more. `AbsoluteAlignment.Left`/`Right` and `Modifier.absolutePadding(left, right)` are
  swapped under right-to-left so they stay absolute, and `place` is un-mirrored. `Canvas` drawing is
  not mirrored; `DrawScope.layoutDirection` tells.
- **`LocalLayoutDirection`** is each window's direction from Raven, which follows the language under
  `Auto`, updated when the language changes. An override with `CompositionLocalProvider` sets
  `Rwidget_set_direction` on the widgets composed inside where they differ from their parent.
- **`RavenLocale`**: `language` (settable, `Rlocale_set_language`), `systemLanguage`,
  `availableLanguages`, and `layoutDirection = Auto | Ltr | Rtl` (`Rset_layout_direction`). Raven's
  number and time formatting is left to Kotlin.
- *As built* ([Direction: LayoutDirection, absolute alignment and padding](issues/archive/0365-direction-layoutdirection-and-absolute-alignment.md)):
  `LocalLayoutDirection` is in `raven.compose.ui.platform`, the host's direction (snapshot state,
  read from `Rget_layout_direction` at start, on Raven's locale changed callback and when
  `RavenLocale.layoutDirection` is set; its enum is `LocaleDirection`). Each `RavenWidget` compares
  the composition's direction with its parent widget's (an internal local) and sets
  `Rwidget_set_direction` only where they differ, `R_DIRECTION_INHERIT` otherwise. `AbsoluteAlignment`
  (`Left`, `Right` and the six `Alignment`s) and `absolutePadding` are swapped when the slot is
  applied under a right-to-left parent; a container's absolute `horizontalAlignment` too.
  `DrawScope.layoutDirection` is the widget's. Raven keeps the windows' direction past `Rshutdown`,
  so a test that sets it sets it back.
- **Strings**: see [Generated resources](#generated-resources-phase-5). Proved by `samples/notes` in
  English, French and Arabic. *As built* ([samples/notes: localised, right to left, and staggered](issues/archive/0367-samples-notes-localised-right-to-left-and-staggered.md)):
  its texts through `stringResource` and the count through `pluralStringResource` (Arabic's six
  forms), a language picker setting `RavenLocale.language`, the window right to left in Arabic by
  Raven's own rule, and its notes in a two-column staggered `Layout` placed with `placeRelative`.

Decided in: [Layout and direction: right-to-left and localisation](issues/archive/0301-layout-and-direction-right-to-left-and-localisation.md).

## 7. Events and state

- **Wiring**: the node factory registers one shared `staticCFunction` per event kind the
  composable supports, once, with the node's `StableRef` as `user_data`. The lambdas live in
  mutable fields on `RavenNode`. `Updater.set` only replaces the field, and a null lambda makes
  the callback do nothing. Lambdas run synchronously on the UI thread. Any state they write is
  recomposed later through `RavenDispatcher`.
- **Controlled inputs**, as in Compose: a composable shows the value the app composed. Raven
  changes a widget's own value before it calls back, so each input node remembers the value it
  last composed, and a user change marks the node with the current **apply generation** (a counter
  the host advances each time a frame's changes are applied). The host checks the marked nodes at
  the end of each frame callback, after the frame's recomposition. A marked node is checked once
  the app has answered: a batch was applied after its generation, or nothing is left to recompose
  (a rejected change composes nothing, so it would never see an applied batch). Each checked node
  sets its widget back to the composed value if the two differ:
  - An accepted change already matches, so nothing happens and nothing flickers.
  - A rejected change reverts on that frame.
  - Running animations or effects never delay the check: frame awaiters aren't pending
    recomposition, and an animation that recomposes every frame applies a batch every frame.

  Raven's setters don't fire change callbacks, so nothing loops.
- **Text**: `TextField(value: String, onValueChange)`. Text is written back only when it differs
  from what the widget shows, so typing never moves the caret. Text the app rewrites moves the
  caret to the end. Raven sees only committed text, never an IME preedit, so a write-back can't
  cancel a composition ([verified](../spikes/README.md)).
  - `visualTransformation = PasswordVisualTransformation()` uses `Rtext_input_set_password`: Raven
    draws a bullet per character and refuses to copy or cut. `VisualTransformation` is sealed, with
    `None` and `PasswordVisualTransformation(mask)`, since Raven can only show or hide the text; a
    mask other than U+2022 is drawn as a bullet with a warning.
  - `keyboardActions = KeyboardActions(onDone)`: Enter calls `onDone`, from
    `Rtext_input_set_committed_callback`. There is no `KeyboardOptions`, so no IME action picks
    another handler.
  - `maxLength: Int? = null`, a compose-raven extension, uses `Rtext_input_set_max_length`. Raven cuts
    what is typed or pasted to that many code points inside the field, so the caret stays after the
    insertion, which filtering in `onValueChange` can't keep (rewritten text moves the caret to the
    end). A longer `value` from the app is shown whole, and only edits are limited
    ([Password, max length and submit on TextField](issues/archive/0194-password-max-length-and-submit-on-textfield.md)).
- **Errors**: a Kotlin exception must not cross a `staticCFunction`. Each shared callback catches
  it and passes it to the host's error path ([section 4](#4-application-host)).
- **Phase 1 events** are only the callbacks that belong to each widget, listed in
  [section 8](#8-component-vocabulary).

### Generic input and focus (phase 3)

- **Plumbing**: a node registers Raven's single event callback once its Modifier chain has an
  input element. The callback dispatches each event to the handlers in chain order, and the first
  one that consumes it returns true to Raven.
- **Pointer**:
  - `Modifier.clickable(enabled, onClick)` fires on a left press then release, and consumes both.
  - `Modifier.combinedClickable(onClick, onDoubleClick)` uses Raven's click count.
  - `Modifier.onPointerEvent(PointerEventType) { event -> }` handles Press, Release, Move, Enter,
    Exit and Scroll. `PointerEvent` has `position`, `button` (Primary, Secondary, Tertiary, Back,
    Forward), the modifiers and `scrollDelta`. It isn't consumed unless the handler calls
    `consume()`.
  - `Modifier.pointerHoverIcon(PointerIcon)` uses `Rwidget_set_cursor`.
  - From phase 5, `PointerEvent` takes Compose's shape and `clickable` is built on
    `detectTapGestures`: [Gestures](#gestures-phase-5).
- **Keys**: `Modifier.onKeyEvent { event -> Boolean }` handles keys that go to the focused widget
  and bubble up. `KeyEvent` has `key`, `type`, `isCtrlPressed`, `isShiftPressed`, `isAltPressed`,
  `isMetaPressed` and `isRepeat`. `Window(onKeyEvent)` sees what nothing below consumed.
- **Focus**:
  - `Modifier.focusable()` uses `Rwidget_set_focusable`.
  - `FocusRequester` with `Modifier.focusRequester(r)` and `r.requestFocus()` uses `Rwidget_focus`.
  - `Modifier.onFocusChanged { it.isFocused }` comes from Raven's focus events.
  - `LocalFocusManager.current.clearFocus()` calls `Rwindow_clear_focus`
    ([fork change 5](#11-required-raven-changes)). Focusing the root doesn't clear focus, because
    Raven ignores focus requests on widgets that aren't focusable (verified,
    [spikes](../spikes/README.md)). Until the fork change lands, turning the focused widget's
    focusable flag off and on does the same.
  - Tab traversal is Raven's own.
- **Context menus**: `ContextMenuArea(items = { listOf(ContextMenuItem(label) { ... }) }) { }`
  builds an unparented Raven Menu on a right-click and opens it with `Rmenu_open`. The content goes
  in an internal Box, sized by its content or by the area's `modifier` (compose-raven's, from
  [samples/sketch](issues/archive/0380-samples-sketch.md), for a content that fills).
- **Menus opened from a button**: `DropdownMenu(state = rememberDropdownMenuState(), modifier,
  offset: DpOffset = DpOffset.Zero) { }` holds phase 2's `MenuScope` items (`Item`,
  `CheckboxItem`, `Separator`, sub-`Menu`), and `state.open()` opens them as a Raven Menu
  (`Rmenu_open`) under its parent's widget: the parent's bottom-left (`Rwidget_get_rect`) plus
  `offset`, as Compose's `DropdownMenu` anchors to its parent, so `Box { Button(onClick = {
  state.open() }) { }; DropdownMenu(state) { } }` opens under the button. Raven dismisses it (a
  click outside, Escape, a chosen item), as with `ContextMenuArea`; it reports no close, so there
  is no controlled `expanded` ([Menus opened from a button, and Raven's popups](issues/archive/0106-menus-opened-from-a-button-and-ravens-popups.md)).

### Accessibility (phase 3)

Raven exposes every window to the platform screen reader by itself. Widgets report their role,
name, value and state, and a `Text` directly before an input names it.

- **Internal content nodes** get `R_ROLE_NONE`, so the screen reader sees the app's tree.
- **`Modifier.semantics { }`**:
  - `contentDescription` sets the accessible name.
  - `role = Role.Button | Checkbox | Switch | RadioButton | Tab | Image | DropdownList` sets the
    role.
  - `heading()` sets `R_ROLE_HEADING`.
  - `hideFromAccessibility()` hides the widget and its subtree.
  - compose-raven extensions: `accessibleRole = AccessibleRole.<any Raven role>` and
    `accessibleDescription`.
- **Automatic labels**: in a `Row` or `FlowRow`, an input (`Checkbox`, `Switch`, `RadioButton`,
  `Slider`, `TextField`, `ComboBox`, `SpinBox`) that has no `contentDescription` and no `Text`
  directly before it gets `Rwidget_set_accessible_labelled_by` with the `Text` directly after it.
  - The Applier re-checks a parent after its children change.
  - A `Text` below an input in a `Column` is never used as its label.
- **`announceForAccessibility(text, assertive = false)`** uses `Raccessibility_announce`.

Decided in: [Events and state](issues/archive/0010-events-and-state.md),
[Generic input and focus](issues/archive/0025-generic-input-and-focus.md),
[Menus opened from a button, and Raven's popups](issues/archive/0106-menus-opened-from-a-button-and-ravens-popups.md),
[Accessibility semantics](issues/archive/0026-accessibility-semantics.md).

### Gestures (phase 5)

Compose's coroutine pointer input, over Raven's single event callback per widget.

- **`PointerEvent`** has Compose's shape: `changes: List<PointerInputChange>`, `type`, `buttons`,
  `keyboardModifiers`, and Compose Desktop's `button`. `onPointerEvent` hands over the same type.
  `PointerInputChange` has `id` (one pointer, the mouse, until touch and pen), `position`,
  `previousPosition`, `pressed`, `previousPressed`, `uptimeMillis`, `previousUptimeMillis`, `type`
  (`Mouse`), `isConsumed`, `consume()` and `scrollDelta`, with Compose's helpers
  (`positionChange()`, `changedToDown()`, `changedToUp()`, their `IgnoreConsumed` forms,
  `positionChanged()`, `isOutOfBounds(size)`). `buttons` is Compose Desktop's `PointerButtons`
  (`isPrimaryPressed` …, `areAnyPressed`), read from Raven (`Rwindow_is_mouse_button_down`).
  The types are Press, Release, Move, Enter, Exit and Scroll; hovering is Move with
  `pressed = false`. Positions are in logical units (dp), as before, so `PointerInputScope` is not
  a `Density`.
- **`Modifier.pointerInput(keys) { awaitPointerEventScope { } }`**, with `awaitPointerEvent()` and
  `awaitFirstDown(requireUnconsumed)`; the scopes have `size`, `currentEvent` and
  `viewConfiguration`. The block starts with the widget's first pointer event (which it receives),
  runs on `RavenDispatcher`, restarts when its keys change and is cancelled when its node leaves;
  it fails into the host's error path without cancelling the composition. `AwaitPointerEventScope` is restricted, as in Compose, to
  awaiting events and `withTimeout` / `withTimeoutOrNull`, and it is resumed inside Raven's
  callback, so a `consume()` reaches Raven's return value. There is no `PointerEventPass`: Raven
  only bubbles, which is Compose's Main pass.
- **Detectors**: `detectTapGestures(onPress, onTap, onDoubleTap, onLongPress)`,
  `detectDragGestures` and its horizontal and vertical variants, and
  `Modifier.draggable(state, orientation)` with `rememberDraggableState`. They react to the
  primary button only; every button reaches `awaitPointerEvent`. `detectTransformGestures` and
  `detectDragGesturesAfterLongPress` wait for touch and pen. In `raven.compose.foundation.gestures`,
  as in Compose, with `Orientation`, `awaitEachGesture`, `waitForUpOrCancellation`,
  `PressGestureScope` (`awaitRelease`, `tryAwaitRelease`) and `GestureCancellationException`.
  - `detectTapGestures`: `onPress` runs as the button goes down; with `onDoubleTap`, a tap waits
    the double-tap time for a second one (no sooner than 40 ms), as in Compose; a long press calls
    `onLongPress`, claims the pointer and isn't a tap; an Exit, a move outside or a consumed event
    cancels.
  - The drag detectors start past the slop (along their axis, or as a distance), claim the
    pointer, and call `onDragStart` with where the press was and `onDrag` first with what lies
    beyond the slop; a press a child's tap consumed can still become a drag, which then cancels the
    tap.
  - `draggable(state, orientation, enabled, onDragStarted, onDragStopped, reverseDirection)` hands
    the drag to `state.drag(MutatePriority.UserInput)`; `DraggableState(onDelta)`, `DragScope`
    and `MutatePriority` as in Compose. No `interactionSource` or `startDragImmediately`, and
    `onDragStopped`'s velocity is 0: nothing tracks velocity.
- **`clickable` and `combinedClickable(enabled, onLongClick, onDoubleClick, onClick)`** are built
  on the tap detector: they respect consumption, and a release outside the widget, or a drag that
  takes the pointer, cancels the click. `onDoubleClick` keeps Raven's click count, so it doesn't
  wait for a second tap; a long click isn't a click. A right-click still opens `ContextMenuArea`.
- **`LocalViewConfiguration`** (`ViewConfiguration.Default`): a long press of 400 ms, the
  double-tap window from Raven's click timing (400 ms), and a touch slop of 8 dp. A
  `pointerInput` block isn't composed, so its scope's `viewConfiguration` is always the default.
  `withTimeout` runs on the frame clock, so `mainClock` drives it in tests.
- **Dispatch**:
  - Every pointer handler on a node (`pointerInput`, `onPointerEvent`, `clickable`…) sees the
    event, innermost (last in the chain) first, with one consumed flag and no early stop. Key
    handlers keep "the first to consume wins".
  - A consumed event keeps bubbling (compose-raven returns false to Raven) while an ancestor node
    has a pointer handler, and stops at Raven only when none would look at it, so
    `awaitFirstDown(requireUnconsumed = false)` works as in Compose. A gesture can't start on
    Raven's own interactive widgets (`Button`, `Slider`, `TextField`), whose classes consume the
    press.
  - A gesture **claims** the pointer once it is sure (a drag past the slop, a long press that
    fires) through `Rwidget_capture_pointer` ([change 18](#11-required-raven-changes)). From then
    until the release, its widget alone gets the pointer's events, and the window's pointer
    dispatcher hands every other waiting gesture one final consumed event, so it cancels. An Exit
    cancels a tap nobody has claimed, since its release will land elsewhere. Raven delivers one
    event at a time, so one dispatcher per host serves every window: it builds each event once,
    at the first widget's callback, and hands each node it bubbles to the same changes in its own
    coordinates. Claiming is `claimPointer()` in `AwaitPointerEventScope`, for the detectors
    (`@InternalComposeRavenApi`).
- **Tests**: `performMouseInput { moveTo, moveBy, press, release, exit, scroll, advanceEventTime }`
  in `compose-raven-test`, with the `click`, `rightClick`, `doubleClick` and `longClick` helpers,
  over `Rwindow_inject_mouse_*`, positions relative to the node, `MouseButton` and `ScrollWheel` as
  in Compose. Time passes only through `advanceEventTime` and a move's `delayMillis` (0 by
  default), as `mainClock` frames. `performTouchInput` waits for touch and pen.

Decided in: [Gestures and drag: pointerInput and drag gestures](issues/archive/0288-gestures-and-drag-pointerinput-and-drag-gestures.md).
Built in [Gestures: pointerInput and PointerEvent in Compose's shape](issues/archive/0319-gestures-pointerinput-and-pointerevent-in-composes-shape.md)
and [Gestures: tap and drag detectors, draggable, and clickable on taps](issues/archive/0320-gestures-tap-and-drag-detectors.md).

### Drag and drop (phase 5)

Transfers inside the app over `Rdrag_begin` and `Rwidget_set_drop_callback`, and drops from other
apps on any widget.

- **`Modifier.dragAndDropSource(transferData: (Offset) -> DragAndDropTransferData?)`**, Compose's
  newer form, with its gesture built in: a drag past the slop with the primary button claims the
  pointer and starts the transfer; null means nothing to drag there. There is no block form.
- **`DragAndDropTransferData(content, label: String?, allowedActions = setOf(Move, Copy),
  onTransferCompleted: (DragAndDropTransferAction?) -> Unit)`**. `content` is
  `DragContent.Text(String)` (Raven's type `text/plain`), `DragContent.Files(List<String>)`, or
  `DragContent.App(value: Any, type: String)`, whose value stays in a compose-raven side table
  while Raven carries its type and a token. Only the label follows the pointer, defaulting from
  the content. A drop is a move, or a copy while Alt/Option is held, within `allowedActions`;
  `onTransferCompleted` gets what was done, or null when nothing took it or Escape cancelled
  ([change 19](#11-required-raven-changes)).
- **`Modifier.dragAndDropTarget(shouldStartDragAndDrop, target)`** with `onEntered`, `onMoved`,
  `onExited` and `onDrop(event): Boolean`. `shouldStartDragAndDrop` is asked when the pointer comes
  over the target; false refuses it there. `DragAndDropEvent` has the local `position`, the
  `content` and the `action`. Files and text dropped from other apps reach any drop target;
  `Window(onExternalDrop)` stays the catch-all for drops no widget takes. There is no `onStarted`,
  `onEnded` or `onChanged`.
- **Text**: Raven's text widgets drag their selection and take dropped text
  ([change 20](#11-required-raven-changes)), so `TextField` does with no new API: the text removed
  at the source and inserted at the target both arrive as `onValueChange` proposals.
- **TreeView and TileView**: `draggable` (default off) drags the selected items as
  `DragContent.App` of their keys. `TreeViewState` and `TileViewState` gain `itemAt(position)` and
  `showDropHighlight(key)` (null clears it; trees also highlight the whole tree), for drop targets
  placed on them. `LazyColumn` and `LazyRow` reorder with plain source and target modifiers on their
  items. As built ([Drag and drop: TreeView and TileView](issues/archive/0326-drag-and-drop-treeview-and-tileview.md)): the content is
  `DragContent.App` of a list of keys, of the type `TreeViewDragType` or `TileViewDragType`
  (`"TreeView"`, `"TileView"`); Raven starts the drag itself, and compose-raven turns its handles or
  indices back into keys at the target. `TreeViewState.showDropHighlight(key, wholeTree = false)`;
  `itemAt` gives null in the empty space.
- **Tests**: `performMouseInput` drives a transfer, and an Escape key press cancels one.
  `performExternalDrop(paths, text)` is also a method on a node.
- **As built**: the types are in `raven.compose.ui.draganddrop` (`DragAndDropTransferData`,
  `DragContent`, `DragAndDropTransferAction` with `Copy`, `Move` and `Link`, `DragAndDropEvent`,
  `DragAndDropTarget`), the modifiers in `raven.compose.foundation.draganddrop`, as Compose splits
  them. Files travel inside the app as Raven's type `compose-raven/files`; an `App` value's token is
  dropped from the side table once its source is told the end. A drop target makes its widget
  hit-testable, as an input handler does. `DragAndDropEvent.content` is null while a drag from
  another application hovers, since its files or text are only known on the drop. A drag that
  leaves a small source before the slop still starts when Raven's Exit lies past it, so the rows of
  a `LazyColumn` can be dragged quickly. A text widget that refuses what another application drops
  (files) lets the window's `onExternalDrop` take it (`fee505f`).

- **Out of the window** ([Coverage: drag out of the window](issues/archive/0425-coverage-drag-out-of-the-window.md)):
  - `DragAndDropTransferData(..., externalData: List<MimeData> = defaultExternalData(content),
    dragImage: RgbaImage? = null)`. After `Rdrag_begin`, a transfer with external data is given it
    with `Rdrag_begin_external`, so it stays with the app's targets until the pointer leaves the
    window. `onTransferCompleted` is told what the other application did, through the drag's own
    finished callback. By default text goes out as `text/plain` and files as a `text/uri-list`,
    and an `App` value stays in; an empty list keeps any transfer in. `dragImage` is
    `Rdrag_set_image`'s picture: `RgbaImage(width, height, rgba)` (`raven.compose.ui.graphics`, shared with the clipboard), since an `ImageBitmap` can't
    be read back.
  - `MimeData(mimeType, bytes)`, with `MimeData.text` and `MimeData.files`, is in
    `raven.compose.ui.platform`, for the clipboard too. `isExternalDragSupported`
    (`Rdrag_external_supported`): macOS, Windows, and the headless window system, which holds a
    drag until the test ends it with `Rwindow_inject_drag_end`.
  - `TileView(dragOut: ((List<T>) -> ExternalDragData?)?)`: the selected items' data out of the
    window (`Rtile_view_set_drag_out_callback`, registered only with a handler, since its presence
    lets the tiles leave). `ExternalDragData(data, image, allowedActions = setOf(Copy),
    onCompleted)`; with `draggable` too, the drag goes to the app's targets first. The app's own
    drag data (`Rtile_view_set_drag_data_callback`) isn't bound: the indices turned into keys
    stand for it.
- **The drop highlight**: `DragAndDropTarget.highlightOf(event): Rect?`, asked as an accepted
  transfer enters and moves (`Rdrop_set_highlight_rect`), in the target's coordinates. Null is the
  whole target, Raven's default; an empty rect shows none and still accepts. `Rect` was added to
  `raven.compose.ui.geometry` for it.
- **Cancel**: `WindowController.cancelDragAndDrop()` (`Rdrag_cancel`), as Escape does.

Decided in: [Gestures and drag: drag and drop inside the app](issues/archive/0289-gestures-and-drag-drag-and-drop-inside-the-app.md).
Built in [Drag and drop: dragAndDropSource and dragAndDropTarget](issues/archive/0325-drag-and-drop-dragandropsource-and-draganddroptarget.md).

### Touch and pen (phase 5)

Fingers and pens ride on Raven's mouse emulation, so `pointerInput` keeps one pointer.

- **A finger**: a tap is a press and a release at lift (Raven waits to see whether the finger will
  scroll); past the slop (8 units, `LocalViewConfiguration.touchSlop`), a finger scrolls what
  scrolls under it, with Raven's own inertia, or else is a press and moves. Multi-finger input
  reaches Compose only as transforms.
- **The pointer's data** ([change 29](#11-required-raven-changes)): `PointerInputChange.type` is
  `Mouse`, `Touch`, `Stylus` or `Eraser`, and `pressure` is real. A hovering pen is Move with
  `pressed = false`; its second barrel button is `PointerButton.Tertiary`. compose-raven adds
  `penTilt: Offset?` (degrees) and `penRotation: Float?`, null for anything but a pen. *As built*
  ([Touch and pen: pointer types, pressure and test input](issues/archive/0377-touch-and-pen-pointer-types-pressure-and-test-input.md)): read from
  `REvent.pointer_type`, `pressure`, `tilt_x`, `tilt_y` and `rotation` in the pointer dispatcher;
  `pressure` and the pen's extras are new members of `PointerInputChange` (`pressure` 1 for a
  mouse). The second barrel button needed Raven to press the middle button for it (commit
  `ddb9b51`); `touchSlop` was already Raven's 8 units. The test kit's touch and pen scopes are in
  `TouchInjection.kt`: `TouchInjectionScope` (`down`, `moveTo`, `moveBy`, `up`, `advanceEventTime`
  advancing Raven's touch clock and the test's, and `click`, `longClick`, `swipe`,
  `longPressAndDrag`, `pinch`) and `PenInjectionScope` (`hover`, `down`, `moveTo`, `up`, `leave`,
  `eraser { }`, and `stroke`), through `NodeInteraction.performTouchInput` and `performPenInput`.
- **`Modifier.transformable(state, lockRotationOnZoomPan, enabled)`** takes Raven's gesture (a touch
  pinch, a trackpad pinch) and Ctrl+scroll, and declines a gesture over a nested Raven widget that
  zooms or pans by itself (MapView, NodeGraph, the lists…), which keeps its own pinch.
  `TransformableState` is Compose's. There is no `detectTransformGestures`. *As built*
  ([Touch and pen: transformable](issues/archive/0378-touch-and-pen-transformable.md)): the gesture callback is set on the
  widget through a widget-attached element, and a pinch gesture is taken at `R_GESTURE_BEGIN`
  unless a widget between the target and this one is a map, a vector map, a node graph, a
  timeline, a plot, a PDF view, a list, tree, tile view or table, a scroll box or a text editor.
  The state gets `scale_delta`, the pan and `rotation_delta` (no centroid, as Compose's three-value
  `onTransformation`). Ctrl with the wheel zooms by `2^(lines * 48 / 545)`, up zooming in.
  `lockRotationOnZoomPan` decides per gesture: one that zooms or pans first doesn't turn.
  `performTrackpadInput { pinch(scale), rotate(degrees), pan(offset) }` drives
  `Rwindow_inject_trackpad_gesture`.
- **Long press**: Raven's touch long press (0.5 s) is `onLongPress` and `onLongClick`, or a right
  click opening `ContextMenuArea` when nothing takes it. `detectDragGesturesAfterLongPress`,
  `dragAndDropSource` on touch, and TreeView's and TileView's `draggable` start after a long press,
  through a long press that turns into a held button ([change 30](#11-required-raven-changes)),
  while a swipe still scrolls. *As built* ([Touch and pen: long press and long-press drags](issues/archive/0379-touch-and-pen-long-press-and-long-press-drags.md)):
  the tap detector takes a touch right click (Raven's long press under `CLICK`) as `onLongPress`
  when it has one, consuming it so `ContextMenuArea` opens nothing. `detectDragGesturesAfterLongPress`
  sets `R_TOUCH_LONG_PRESS_DRAG` on its widget and starts on a press with `REvent.long_press`
  (`PointerEvent.longPress`, internal), a finger's other presses not dragging; with a mouse it waits
  out the long-press time with the button still. `dragAndDropSource` and draggable TreeViews and
  TileViews set `DRAG` too; a finger's press that isn't its long press starts no transfer. For a
  block to set up its widget before any input, a `pointerInput` block now starts with its node
  rather than on the first event (one whose keys changed still starts on its first event, after the
  old block has ended).
- **Tests**: `performTouchInput { down, moveTo, up, click, swipe, longClick, longPressAndDrag, pinch }`,
  `performPenInput { down(position, pressure, tilt), moveTo, up, hover, eraser }` and
  `performTrackpadInput { pinch, rotate, pan }`. Proved by `samples/sketch`.

- **Settings** ([Coverage: touch, pen and trackpad](issues/archive/0427-coverage-touch-pen-and-trackpad.md)),
  in `raven.compose.ui.input.pointer`:
  - `Modifier.touchBehavior(mode: TouchMode = Auto, twoFingerGestures = true, penAsMouse = true)`
    (`Rwidget_set_touch_mode`, `Rwidget_set_touch_gestures`, `Rwidget_set_pen_mouse`), whose
    widget goes back to Raven's defaults when it leaves the chain. `TouchMode` is `Auto`,
    `Scroll`, `Mouse` or `None`; `None` with `penAsMouse = false` makes a drawing surface whose
    `pointerInput` alone sees fingers and the pen.
  - `TouchSettings(...)`, Raven's `RTouchSettings` with its defaults, `minTouchSize = null` being
    the system's (`Rtouch_get_default_settings` fills what isn't given). `setTouchSettings(settings)`
    for the app (`Rtouch_set_settings`, null Raven's defaults, on the UI thread) and
    `Window(touchSettings)` for one window (`Rwindow_set_touch_settings`, null following the
    app's).
  - The harness: `TrackpadInjectionScope.scroll(delta, at, steps, durationMillis, lift)`
    (`Rwindow_inject_trackpad_scroll`, `_scroll_end`), its steps spaced on Raven's touch clock
    (`Rwindow_advance_touch`), on which a flick's speed is measured.

Decided in: [Touch and pen: pointers from Raven's fingers](issues/archive/0368-touch-and-pen-pointers-from-ravens-fingers.md), [Touch and pen: transform gestures](issues/archive/0369-touch-and-pen-transform-gestures.md), [Touch and pen: long press](issues/archive/0370-touch-and-pen-long-press.md), [Touch and pen: the pen](issues/archive/0371-touch-and-pen-the-pen.md).

### Interaction and semantics (Compose parity)

- **Interaction sources**: `MutableInteractionSource`, `InteractionSource`, `HoverInteraction`,
  `PressInteraction`, `FocusInteraction` and `DragInteraction`, and `collectIsHoveredAsState`,
  `collectIsPressedAsState` and `collectIsFocusedAsState`, are Compose's. A composable given an
  `interactionSource` emits into it from its widget's hover, press and focus events: the modifiers
  `clickable`, `combinedClickable`, `selectable`, `toggleable`, `hoverable`, `focusable` and
  `draggable`, and `Button`, `Checkbox`, `RadioButton`, `Switch`, `Slider` and `TextField`. Two
  composables given one source share it. No Raven change; the explicit hovered and pressed colours
  stay as an extra.
- **Indication**: `clickable`'s `indication` defaults to `LocalIndication.current`, compose-raven's
  default, which draws Raven's hover and pressed shades (`rowHovered`, `controlPressed`) over the
  composable in a decoration ([Modifiers that draw](#modifiers-that-draw-compose-parity)) while its
  interactions say hovered or pressed. `indication = null` draws nothing, and `LocalIndication` may
  provide either. A clickable that drew nothing before now shows hover and press, as Compose's does.
- **`clickable(role)`** sets the accessible role; `onClickLabel` (and `combinedClickable`'s
  `onLongClickLabel`, and `semantics { onClick(label) }`'s) is taken and ignored, as Raven's press
  action has no label.
- **`selectable(selected, enabled, role, interactionSource, indication, onClick)`** is a clickable
  whose accessible checked state is `selected`, under its role (`RadioButton`, `Tab`);
  **`toggleable(value, …, onValueChange)`** and **`triStateToggleable(state, …, onClick)`** a
  clickable with a checked state (`Checkbox`, `Switch`); **`selectableGroup()`** an accessible
  group. `semantics { selected = … }` sets the checked state too.
- **Semantics**, with no Raven change: `liveRegion = LiveRegionMode.Polite | Assertive` announces
  the node's text or `contentDescription` when it changes (`Raccessibility_announce`, assertive
  for `Assertive`); `stateDescription` is the accessible description; `clearAndSetSemantics { }`
  and `semantics(mergeDescendants = true)` give the node's widget a name, the one set or its
  descendants' text joined, and hide its descendants from screen readers.
- **Moving focus**: `LocalFocusManager.current.moveFocus(FocusDirection.Next | Previous)` moves it
  in Tab's order ([change 43](#11-required-raven-changes)), as `KeyboardActions`' `onNext` and
  `onPrevious` do by default ([Text](#text-compose-parity)). `focusProperties { canFocus }` is
  `Rwidget_set_focusable`.
- Not offered, each a section 12 row: the directions `Up`, `Down`, `Left` and `Right`, and
  `focusProperties`' `next`, `previous`, `up` and `down`; a custom `Indication` or
  `IndicationNodeFactory` (the `Modifier.Node` API); `LocalInputModeManager` and `InputMode`; and
  `PointerEventPass`, taken and ignored, as Raven has no event passes.

As built ([Interaction: sources and indication](issues/archive/0467-interaction-sources-and-indication.md)):
a composable given an `interactionSource` adds two elements that watch its widget's events
without consuming them, a pointer listener for hover and press and an input element for focus;
their state is in a tracker remembered with the composable, so an interaction begun before a
recomposition ends after it, and what is under way ends when the composable leaves. A press ends
in a `Release` over the widget, or a `Cancel` when the pointer leaves it (as Compose's tap
detection does past the bounds) or a drag consumes the pointer. `clickable` is `composed`: it
emits into its source (one made when none is given), collects hovered and pressed from it, and
shows the default indication as an `IndicationShadeElement`, a decoration whose hidden shade is
over what follows in the chain, faint (16% and 26% at most) so the content shows through.
`hoverable` is new; `focusable` and `draggable` take a source; `Button`, `OutlinedButton`,
`TextButton`, `Checkbox`, `RadioButton`, `Switch`, `Slider`, `TextField` and `BasicTextField`
emit into one, drawing their own hover and press as before.

As built ([Interaction: selectable, toggleable and semantics](issues/archive/0468-interaction-selectable-toggleable-and-semantics.md)):
`selectable`, `toggleable` and `triStateToggleable` (in `foundation.selection`) are `semantics`
with a selected or toggleable state before a `clickable`, so they show its indication and emit
into its source; `selectableGroup` is the group role. The checked state comes from
`toggleableState`, else `selected`. A panel Raven doesn't expose (a `Row`, a `Box`) is given a
role when it has something to read: a checkbox's, a radio button's or a group's. Merged, cleared
and live nodes are read once a frame, after layout, as the host's `semanticNodes`: a merged one
names itself from its descendants' texts and hides each child's outermost widget; a live region
announces its text, joined the same way, when it changes, never on first showing. The test API
reads checked states through Raven's driver (`raven_driver.h`, now in the bindings): `isOn`,
`isOff`, `isSelected`, `isNotSelected`, `isSelectable`, `assertIsOn`, `assertIsOff`,
`assertIsSelected`, `assertIsNotSelected` and `assertIsToggleable`.

As built ([Focus: moveFocus and focusProperties](issues/archive/0469-focus-movefocus-and-focusproperties.md)):
`FocusDirection` has Compose's eight values. `FocusManager.moveFocus` is `Rwindow_move_focus` for
`Next` and `Previous`, and false with a once-a-process warning for the others.
`focusProperties { canFocus = false }` folds into the chain as one flag that wins over `focusable`
and over the widget's own, wherever it is in the chain. Taken away, the widget gets back what the
chain's `focusable` says, else its own, read with `Rwidget_is_focusable`
([change 50](#11-required-raven-changes)) before compose-raven changed it. A focusable that leaves
a chain now gives back the widget's own too, where it used to turn focus off.
`FocusRequester.Default` and `Cancel` exist for `enter` and `exit`, which are ignored.

Decided in: [Compose parity: interaction and semantics](issues/archive/0441-compose-parity-interaction-and-semantics.md).

### Keys and tooltips (Compose parity)

- **`Modifier.onPreviewKeyEvent { }`**: Raven offers each key event to a window's event hook, which
  finds the focused widget, before it dispatches it (planned as [change 48](#11-required-raven-changes),
  which Raven's existing `Rwindow_set_event_hook` turned out to be); compose-raven
  runs the `onPreviewKeyEvent` handlers from the root down to the focused node, as Compose tunnels
  them, and a handler returning true consumes the key before Raven's own handling (a `TextField`'s
  Enter, a list's arrows). Then `onKeyEvent` bubbles as now.
  - *As built* ([Keys: onPreviewKeyEvent](issues/archive/0495-keys-onpreviewkeyevent.md)):
    - **The path**: the window's hook (`WindowKeys.kt`) finds the focused widget's node (its own
      widget, a decoration's, or the nearest above with one). It calls
      `Window(onPreviewKeyEvent)` first, then each node's handlers from the root down (folded as
      node-wide elements, the outer first).
    - **When nothing has the focus**, only the window's preview runs.
    - **Floating windows** forward through the same hook.
- **`TooltipArea(tooltip, modifier, delayMillis = 500, tooltipPlacement) { }`** and
  **`BasicTooltipBox(positionProvider, tooltip, state, modifier, focusable, enableUserInput) { }`**
  with `rememberBasicTooltipState`, with no Raven change: the tooltip composable shows in a `Popup`
  after the hover delay, placed by `TooltipPlacement.CursorPoint` or `ComponentRect`, or by the
  position provider, and hides when the pointer leaves or a key is pressed. `Modifier.tooltip(text)`
  stays as Raven's own text tooltip. Material's `TooltipBox` and `PlainTooltip` wait with
  [Material 3](issues/on-hold/0439-compose-parity-material-3.md).
  - *As built* ([Tooltips: TooltipArea and BasicTooltipBox](issues/archive/0496-tooltips-tooltiparea-and-basictooltipbox.md)):
    - **`TooltipArea`** watches its area's Enter, Move, Exit and Press, and the keys through
      `onPreviewKeyEvent`. A wait on the frame clock (so the test clock drives it, starting again
      at each move) shows the tooltip in a `Popup` that takes no focus, placed where the pointer
      was when it showed.
    - **Placements**: `CursorPoint` places it against the pointer (`BottomEnd`: below and after),
      kept inside the window; `ComponentRect` against a point of the area's rectangle.
    - **`BasicTooltipBox`** shows while its `BasicTooltipState` says so. Hovering calls `show()`;
      a non-persistent state goes after 1.5 s, and leaving dismisses it.
- Kept as section 12 rows, as no corpus reaches them: `FlowColumn`, `ContentScale.Inside`,
  `FillWidth` and `FillHeight`, `stringArrayResource`, and resource qualifiers other than language.

Decided in: [Compose parity: the rare gaps](issues/archive/0488-compose-parity-the-rare-gaps.md).

## 8. Component vocabulary

Phase 1 covers what the translator sample and a basic settings form need. All composables take
`modifier: Modifier = Modifier`.

| Composable | Raven widget | Notes |
|---|---|---|
| `Column`, `Row`, `Box` | VBox, HBox, Overlay | [section 6](#6-layout-and-modifiers) |
| `Text(text, modifier, color: Color = Color.Unspecified, fontSize: TextUnit = TextUnit.Unspecified, fontFamily, fontWeight, fontStyle, textAlign, softWrap, style: TextStyle = LocalTextStyle.current)` | Label | explicit parameters override `style`. `color` uses `Rlabel_set_color`, `fontSize` (`14.sp`) uses `Rlabel_set_text_size`, and the font uses `Rlabel_set_font` with the variant for the weight and style |
| `Button(onClick, modifier, enabled) { content }` | Button, `R_BUTTON_PRIMARY` | the content goes in an internal Row (HBox, vertically centred), as Compose's `RowScope` does; never `Rbutton_set_text` |
| `OutlinedButton(...) { }`, `TextButton(...) { }` | Button, `R_BUTTON_DEFAULT` / `R_BUTTON_FLAT` | as `Button` |
| `Checkbox(checked, onCheckedChange)` | Checkbox, `R_CHECKBOX_CHECK` | controlled. Raven's own checkbox text isn't used; the label is a `Text` in a `Row` |
| `Switch(checked, onCheckedChange)` | Checkbox, `R_CHECKBOX_SWITCH` | as `Checkbox` |
| `RadioButton(selected, onClick)` | Checkbox, `R_CHECKBOX_RADIO` | the controlled check makes the app's state override Raven's sibling unchecking: Raven reports each sibling it unchecks, so each is marked, and only the radio that became checked calls `onClick` |
| `TextField(value, onValueChange, modifier, enabled, readOnly, textStyle, placeholder: String, leadingIcon, trailingIcon, visualTransformation, keyboardActions, singleLine = true, maxLength: Int? = null, shape, colors)` | TextInput, in an Overlay with its icons when it has any | single line only: `singleLine = false` fails; `maxLength` is a compose-raven extension ([section 7](#7-events-and-state)). The icons are composed over the field at its start and end, which keeps its text clear of them (`Rtext_input_set_insets`, following their widths once a frame), and a click among them leaves the focus in the field (`Rwidget_set_focus_on_click`); with icons, the modifier's layout and visuals go on the Overlay and its tag, semantics, focus and input on the field (`splitAroundWidget`) |
| `Slider(value, onValueChange, modifier, enabled, valueRange, steps)` | Slider | controlled. `steps` values lie between the ends, as in Compose, so Raven's step is `range / (steps + 1)` |
| `LinearProgressIndicator(progress)` | ProgressBar | |
| `HorizontalDivider()`, `VerticalDivider()` | Separator | |
| `Spacer(modifier)` | Spacer | no children |
| `VerticalScroll(modifier, state: ScrollState = rememberScrollState(), verticalArrangement, horizontalAlignment) { }`, `HorizontalScroll(modifier, state, horizontalArrangement, verticalAlignment) { }` | ScrollBox | a scrolling Column or Row, with `ColumnScope`/`RowScope`. The ScrollBox stacks the children itself, each at its own size. `state` arrives in phase 3 ([scroll position](#scroll-position-phase-3)). compose-raven extras, kept beside Compose's `Modifier.verticalScroll` and `horizontalScroll`, which are the same ScrollBox as a scroll layer ([Scrolling and lazy lists](#scrolling-and-lazy-lists-compose-parity)) |
| `CodeEditor(value, onValueChange = {}, modifier, language: String? = null, readOnly = false, lineNumbers = true)` | TextEditor | controlled. Its change callback carries no text, so the node reads `Rtext_editor_get_text`. `language` is a name for `Rtext_editor_set_language`; an unknown one shows plain text (Raven warns). Text the app rewrites also clears Raven's undo history |
| `HorizontalSplitter(modifier) { }`, `VerticalSplitter(modifier) { }` | Splitter | each child is a pane it fills. In `SplitterScope`, `Modifier.weight` is its relative pane size, 1 by default. Dragging a handle keeps the new sizes until a weight changes |

### Phase 2: menus and the header bar

Added for the `notepad` port:

| Composable | Raven widget | Notes |
|---|---|---|
| `MenuBar(modifier, native = false) { }` | MenuBar | a layout composable; `MenuBarScope` allows only `Menu`. `native = true` lets Raven show it in the system menu bar on macOS (`Rmenu_bar_set_native`), where it takes no room in the window; elsewhere it is drawn in the window either way. The default keeps it in the window everywhere |
| `Menu(text) { }` | Menu | `MenuScope` allows `Item`, `CheckboxItem`, `Separator` and sub-`Menu` |
| `Item(text, onClick, shortcut: KeyShortcut? = null, enabled = true)` | MenuItem | no children |
| `CheckboxItem(text, checked, onCheckedChange, shortcut, enabled)` | MenuItem, checkable | controlled |
| `Separator()` (in `MenuScope`) | MenuItem with `Separator = true` | a plain Separator widget is not a menu separator in Raven, but a MenuItem with the `Separator` attribute (`Rwidget_set_attribute`) is, and can be inserted at an index (verified, [spikes](../spikes/README.md)) |
| `HeaderBar(modifier, title: String? = null, buttons: Set<WindowButton> = WindowButton.all(), background: Boolean = true) { }` | HeaderBar | needs `Window(customHeader = true)`, otherwise a warning is logged; in `HeaderBarScope`, `Modifier.align(Alignment.End)` places a child on the right. `background = false` (phase 3, `Rheader_bar_set_background`) removes the bar's own background, for a header over the window's content or in a glass panel ([DockArea and HeaderBar extras](issues/archive/0105-dockarea-and-headerbar-extras.md)). `titleAlignment: HeaderTitleAlignment` (`Center`, `Start`), `titleNotch` and `buttonSide: WindowButtonSide?` (`Left`, round as on macOS; `Right`, as on Windows; null the system's, set as such since Raven has no way back to it) ([Coverage: shell](issues/archive/0423-coverage-shell.md)) |

`KeyShortcut(key: Key, ctrl, shift, alt, meta)` uses `Rmenu_item_set_shortcut`, where `meta` is
Super (Cmd on macOS). `Key` mirrors `RKey`: letters, digits, F1 to F12, and the named keys.

### Phase 2: CodeEditor's editing extras

Added for the `notepad` port. `CodeEditor` stays controlled by `value`/`onValueChange`, and gains:

- **`state: CodeEditorState = rememberCodeEditorState()`**, a holder in the manner of `ScrollState`:
  it holds no text, only commands and what it observes.
  - Commands: `undo()`, `redo()`, `selectAll()`, `showCompletions()`, and `insertText(text)`, which
    types at the cursor as the user would (`Rtext_editor_insert_text`: undoable, and it calls
    `onValueChange`). On a state not attached
    to an editor they do nothing.
  - `cursor: TextPosition(line, column)`, zero-based and read-only, is snapshot state refreshed
    each frame from `Rtext_editor_get_cursor`, since Raven has no callback for it.
- **`wordWrap: Boolean = false`**: `Rtext_editor_set_word_wrap`.
- **`placeholder: String = ""`**: `Rtext_editor_set_placeholder`, shown while the text is empty, as
  `TextField`'s `placeholder` is.
- **`completions: ((prefix: String) -> List<Completion>)? = null`**, with `Completion(text, detail:
  String? = null)`: called synchronously inside Raven's completion callback, and each result goes
  to `Rtext_editor_add_completion`. It must be fast.
- **`markers: List<EditorMarker> = emptyList()`**, with `EditorMarker(line, fromColumn, toColumn:
  Int? = null, kind: MarkerKind, message)`; `null` is the end of the line, and `MarkerKind` is
  `Error`, `Warning` or `Info`. Markers are controlled: Raven drops a marker whose line is edited,
  and after each edit the node puts the composed list back, so the editor always shows exactly
  what the app composed. A marker on an edited line keeps its columns until the app sends a new
  list.

Languages:

- **`rememberCodeEditorLanguage(CodeEditorLanguage(...)): String`** registers a language with
  `Rlanguage_register` once per host and returns its name. Raven can't unregister one, so it lasts
  until shutdown. `CodeEditorLanguage` mirrors every field of `RLanguageDesc` with Kotlin names,
  its flags a `Set<LanguageFlag>`. A language registered in the composition is in
  `codeEditorLanguages()` read after it.
- **`codeEditorLanguageForFile(path): String?`** is `Rlanguage_for_file`, valid only inside the
  composition.
- **Phase 5 extras** ([Small widgets: the CodeEditor extras](issues/archive/0212-small-widgets-the-codeeditor-extras.md)):
  - `CodeEditorState` gains `canUndo` and `canRedo` (`Rtext_editor_can_undo`/`_can_redo`) and
    `selection: EditorSelection?` (`start` and `end` `TextPosition`s in text order, null when
    nothing is selected), followed once a frame as `cursor` is (and at once after `select` and
    `selectAll`); `select(start, end)`, the cursor at `end`; `selectedText()` (a function, not
    copied each frame), `suspend scrollToLine(line)` (a jump, the line a third of the way down);
    and `zoom: Float` (0.5 to 4, coerced), written by Raven's zoom callback (`TextEditorZoomed`) and
    calling `Rtext_editor_set_zoom` when set; a zoom set before the editor is shown is its first.
  - `CodeEditor` gains `zoomable = true`, `tabSize = 4`, `insertSpacesForTab = false`,
    `autoPairs = true` and `autoCompletion = true` (proposals that pop up by themselves; Ctrl+Space
    and `showCompletions()` still work without it), Raven's defaults; `tabSize` is at least 1.
    Raven has no getters for these, so the tests check what they do: Tab typing spaces, a bracket
    closed, proposals while typing, Ctrl + '=' ignored.
  - **`SyntaxTheme(comment, string, number, keyword, type, function, tag, attribute, punctuation,
    directive, heading, strong, emphasis, link)`**, one `Color` per token kind, provided as
    `LocalSyntaxTheme` (every colour `Unspecified` by default). Each `CodeEditor` applies the one
    around it with `Rtext_editor_set_token_color`, clearing first (`Rtext_editor_clear_token_colors`),
    so nested providers scope as a local does and a colour no longer specified goes back; an
    unspecified colour is the editor's Raven theme's, a theme file's `<Syntax>` or Raven's own pick.
  - Left unbound: the token at a position, the line count, a line and the length (the app has the
    text), `set_syntax` and `set_markdown` (`language` covers them, Markdown being Raven's
    `"Markdown"` language) and `is_completing`.

### Phase 2: ComboBox and SpinBox

Added for the `notepad`, `themes` and `overlay` ports (and `glass` in phase 3). All three are controlled.

| Composable | Raven widget | Notes |
|---|---|---|
| `ComboBox(items: List<String>, selectedIndex: Int, onSelectedIndexChange: (Int) -> Unit, modifier, enabled = true, searchable = false)` | ComboBox | -1 means nothing selected. When `items` changes (by value), the node calls `clear_items` and `add_item` again. `searchable` (`Rcombo_box_set_searchable`, added for [samples/workspace: the Tasks panel](issues/archive/0354-samples-workspace-the-tasks-panel.md)) filters the list as the user types |
| `SpinBox(value: Double, onValueChange: (Double) -> Unit, modifier, valueRange = 0.0..100.0, step = 1.0, decimals = 2, enabled = true)` | SpinBox | Raven's `Double` and defaults |
| `SpinBox(value: Int, onValueChange: (Int) -> Unit, modifier, valueRange: IntRange = 0..100, step = 1, enabled = true)` | SpinBox | `decimals = 0`, values rounded with `roundToInt()` |

`codeEditorLanguages(): List<String>` lists Raven's editor languages (`Rlanguage_get_count`/`_name`).
It is valid only inside the composition.

### Date and time pickers (phase 5)

Raven's DatePicker is a date field with a calendar that drops down from it, and its TimePicker a
24-hour field of hours, minutes and seconds changed by the arrows, the wheel or typing. Both are
controlled, as `TextField` is: the user's change calls back, and the app's value is shown again.

- **`DatePicker(date: LocalDate, onDateChange, modifier, enabled, range: ClosedRange<LocalDate>? = null, firstDayOfWeek: DayOfWeek = DayOfWeek.SUNDAY, format: String = "YYYY-MM-DD")`**
  uses `Rdate_picker_set_date` / `_set_changed_callback`, `_set_range` (an open end where `range`
  is null), `_set_first_day_of_week` and `_set_format`, whose pattern is Raven's (`YYYY`, `MM`,
  `M`, `DD`, `D`, `MMMM`, `MMM`, `dddd`, `ddd`; `"D MMMM YYYY"` gives "3 November 2026"). `date`
  is never null, as Raven's widget always holds one. A `date` outside `range` is shown within it,
  as `Slider` coerces its value; Raven's years are 1 to 9999, and a date or range outside them
  throws.
- **`TimePicker(time: LocalTime, onTimeChange, modifier, enabled, showSeconds = false, minuteStep = 1)`**
  uses `Rtime_picker_set_time` / `_set_changed_callback`, `_set_seconds_visible` and
  `_set_minute_step`. It is 24-hour only (`Rtime_picker_set_clock(R_CLOCK_24_HOUR)`, whatever the
  locale's clock); seconds the picker doesn't show are kept, and a fraction of a second is left
  out. `minuteStep` is 1 to 59.
- **Binding**: compose-raven-ui has no kotlinx-datetime, so its controlled values pack a date as
  `year * 10000 + month * 100 + day` and a time as its second of the day; foundation converts.
  Raven has no getter for the first day of the week or the minute step: the minute step is tested
  by what the arrows add, the first day by its mapping (Sunday 0 to Saturday 6).
- **Types**: kotlinx-datetime's `LocalDate`, `LocalTime` and `DayOfWeek`, a dependency of
  compose-raven-foundation that apps see
  ([Small widgets: date and time pickers](issues/archive/0210-small-widgets-date-and-time-pickers.md)).

### Rating, Pagination, Breadcrumb and VerticalSlider (phase 5)

Raven draws these itself, the stars, the chevrons (mirrored right to left) and the arrows, so
they take no icons. Each is controlled.

- **`Rating(value: Float, onValueChange, modifier, enabled, readOnly = false, max = 5, allowHalf = false, starSize: Dp = 18.dp)`**
  over `Rrating_*`: `value` from 0 to `max` (coerced into it), `max` from 1 to 20 (else it
  throws), `readOnly` as `TextField`'s.
- **`Pagination(page: Int, pageCount: Int, onPageChange, modifier, enabled, siblings = 1)`** over
  `Rpagination_*`: pages count from 0, as Raven's and Compose's `PagerState.currentPage` do, and
  are shown from 1. `pageCount` is at least 1, and `page` is coerced into it.
- **`Breadcrumb(items: List<String>, onItemClick: (index: Int) -> Unit, modifier)`** over
  `Rbreadcrumb_*`: the app owns the list and shortens it when an earlier item is clicked; the items
  are given to Raven one by one (`Rbreadcrumb_add_item`), so a text may hold `|`.
- **`VerticalSlider(value, onValueChange, modifier, enabled, valueRange, steps, colors)`**:
  `Slider`'s parameters with `Rslider_set_orientation(R_VERTICAL)`, the minimum at the bottom,
  where Raven's vertical slider already puts it, so the binding flips nothing ([Small widgets: Rating, Pagination, Breadcrumb and a vertical Slider](issues/archive/0211-small-widgets-rating-pagination-breadcrumb-and-a-vertical-slider.md)).

### Tray, notifications and taskbar (phase 5)

- **`ApplicationScope.Tray(icon: Painter, state = rememberTrayState(), tooltip: String? = null, title: String? = null, onAction = {}, menu: @Composable MenuScope.() -> Unit = {})`**,
  Compose Desktop's shape over `Rtray_*`: the menu is made of the menu composables (`Item`,
  `CheckboxItem`, `Menu`, `Separator`); the icon is pixels, so only a `painterResource` can be one,
  as for `Window(icon)`, and another painter leaves it empty, with a warning. `onAction` is
  Raven's clicked callback for the left button (the system shows the menu for the right one).
  While a tray is in the composition the app keeps running after its last window closes, Raven's
  own rule (the null window system takes a tray too, so the tests see it). Where the system shows
  none (`Rtray_is_supported`), or refuses one, it does nothing, with a warning. `title` is the
  text beside the icon in the macOS menu bar (`Rtray_set_title`), sent only when it changes, so
  none is no call; empty is none ([Coverage: shell](issues/archive/0423-coverage-shell.md)).
  - The menu is a Raven Menu with no parent, composed in a composition of its own
    (`rememberDetachedMenu`, internal API in compose-raven-ui) with the locals of where the tray
    is; the Dock menu is made the same way.
- **Notifications**: `TrayState.sendNotification(Notification(title, message, type))`, as Compose
  Desktop's, and `ApplicationScope.sendNotification(notification)` for an app with no tray, over
  `Rnotification_show`; `Notification.Type` maps to Raven's urgency: None to low, Info and Warning
  to normal, Error to critical.
  Each returns whether the system took it, so an app can show its own message where it didn't.
  Both go through `Rnotification_show_desc` ([Coverage: notifications](issues/archive/0424-coverage-notifications.md)):
  - `Notification(title, message, type, tag, icon, actions)`: a `tag` replaces the notification
    still shown with that tag, `icon` is an image file, and `actions` are up to three
    `NotificationAction(id, label)`s, checked as Raven checks them (an id not empty and not
    "default", unique; a title or a message).
  - `sendNotification(notification, onEvent)`: `onEvent` gets a `NotificationEvent` (`Clicked`,
    `ActionClicked(id)`, `Dismissed`) from `Rnotification_set_callback`, which compose-raven sets
    once for the app and dispatches by tag. A notification sent with an `onEvent` and no tag is
    given one (`compose.N`). Raven forgets a notification once something happened to it, and so
    does the handler; at most 32 are kept, as Raven keeps.
  - `Notifications`: `isSupported`, `supports(NotificationFeature)` (`Rnotification_supports`),
    `close(tag)` (`Rnotification_close`, no event) and `bringWindowToFront`
    (`Rnotification_set_bring_to_front`, Raven's setting for the whole app).
  - Where the system shows none: `SnackbarHost(showsNotifications = true)` shows them in its toast
    with their title, icon and buttons (`Rnotification_set_fallback_toast`), and their events are
    told as the system's; without one, `NotificationFallback { notification -> }`
    (`Rnotification_set_fallback`), the last composed winning, gets the title, message and
    urgency. The headless window system shows none, so the tests go through both.
  - Raven's clicked callback isn't bound: `NotificationEvent.Clicked` tells the same.
- **Taskbar and Dock**: `Window(taskbarProgress: TaskbarProgress? = null)` (`Normal(value)`,
  `Indeterminate`, `Paused(value)`, `Error(value)`, values coerced to 0 to 1;
  `Rwindow_set_taskbar_progress`, called only when it changes, so null at first is no call);
  `TaskbarBadge(text)`, a composable anywhere in the app whose badge (`Rtaskbar_set_badge`) goes
  when it leaves the composition, the last composed winning (an earlier one's change doesn't take
  over), an empty text showing none; `ApplicationScope.DockMenu { }`, the Dock icon's menu on macOS
  (`Rtaskbar_set_menu`), nothing elsewhere, the last composed winning in the same way, made as
  the tray's menu is. `ApplicationScope.JumpList(tasks: List<JumpTask>)`, Windows' jump list
  (`Rtaskbar_set_jump_list`; `JumpTask(title, arguments, description)`, a title required), the
  last composed winning in the same way and the list emptied once none is left; the headless
  window system takes it, macOS and Linux don't.
- **Tests** record Raven's calls through a seam (`ShellCalls` in foundation, `WindowCalls` for the
  progress), as for the window operations, since the headless window system shows none of it
  ([Small widgets: notifications and tray](issues/archive/0213-small-widgets-notifications-and-tray.md)).

### ColorPicker (phase 3)

Added for the `music` port, and replacing the stand-in swatches of the phase 2 `themes` port:

| Composable | Raven widget | Notes |
|---|---|---|
| `ColorPicker(color: Color, onColorChange: (Color) -> Unit, modifier, popup = false, alpha = true, compact = false, swatches: List<Color> = emptyList(), enabled = true)` | ColorPicker | controlled; `Rcolor_picker_set_color` doesn't call back, so a refused change reverts on the next frame. `onColorChange` fires on every change, during a drag too, as `Slider`'s does. `popup` is a swatch the size of a button that opens the picker; `alpha = false` makes colours opaque; `compact` hides the code and the numbers. A popup picker shows the colour it opened with beside the new one. Raven's `Numbers` (RGB or HSV) stays its default |

Decided in [Music's accent picker](issues/archive/0100-musics-accent-picker.md).

### Phase 2: Surface, FlowRow and Expander

Added for the `components` port:

| Composable | Raven widget | Notes |
|---|---|---|
| `Surface(modifier, shape: Shape = RectangleShape, color: Color = Color.Unspecified, border: BorderStroke? = null, shadowElevation: Dp = 0.dp) { }` | Border | `Unspecified` means the theme's panel colour. Inner padding is the content's own `Modifier.padding`. `shadowElevation` maps to blur = elevation and y offset = elevation / 2. The content goes in an internal Box |
| `FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(x)) { }` | WrapBox | `x` is the gap between items; `verticalArrangement` gives the gap between lines (0 by default, as in Compose) and `itemVerticalAlignment` where short items sit, in [Layout, arrangements and sizes](#layout-arrangements-and-sizes-compose-parity) |
| `Expander(title: String, expanded: Boolean, onExpandedChange: (Boolean) -> Unit, modifier) { }` | Expander | controlled; the content goes in an internal Box |

Graphics types live in `raven.compose.ui.graphics`:

- **`Color`** is a value class: `Color(0xFF3B82F6)`, `Color(red, green, blue, alpha)`, and the
  constants `Black`, `White`, `Gray`, `Red`, `Green`, `Blue`, `Yellow`, `Transparent` and
  `Unspecified`.
- **`Shape`** is sealed: `RectangleShape`, `RoundedCornerShape(all)`,
  `RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)`, and `CircleShape`, which is a
  large radius that Raven clamps. Its size and percent forms are in
  [Drawing and colour](#drawing-and-colour-compose-parity).
- **`BorderStroke(width: Dp, color: Color)`** uses `Rborder_set_outline`.

### Dividers and Surface (Compose parity)

- **`HorizontalDivider(modifier, thickness = 1.dp, color)`** and **`VerticalDivider`**: Raven's
  separator drawn at that thickness ([change 47](#11-required-raven-changes)), keeping its role
  colour and its accessible separator role.
- **`Surface(onClick, modifier, enabled, shape, color, contentColor, tonalElevation,
  shadowElevation, border, interactionSource) { }`**, **`Surface(selected, onClick, …)`** and
  **`Surface(checked, onCheckedChange, …)`**: a `Surface` with `clickable`, `selectable` or
  `toggleable` (role `Button`, `Tab` or `Checkbox`), the default indication and its
  `interactionSource` ([Interaction and semantics](#interaction-and-semantics-compose-parity)).
- **`tonalElevation`** is taken and ignored: compose-raven has no tonal palette, and it belongs to
  [Material 3](issues/on-hold/0439-compose-parity-material-3.md). A section 12 row.

As built ([Dividers and Surface: thickness and clickable surfaces](issues/archive/0491-dividers-and-surface-thickness-and-clickable-surfaces.md)):
- **Dividers**: `HorizontalDivider(modifier, thickness, color)` and `VerticalDivider` take
  Compose's order and pass the thickness to `Rseparator_set_thickness`; `Dp.Hairline` is 1.
  `DividerDefaults.Thickness` is 1.dp, and `DividerDefaults.color` the theme's separator colour as
  it is read; the default colour, `Unspecified`, follows the theme.
- **`Surface`** takes Compose's order (`tonalElevation`, then `shadowElevation`, then `border`)
  ahead of compose-raven's `effect` and `effectStyle`.
- **Clickable surfaces**: the `onClick`, `selected` and `checked` overloads are that `Surface` with
  a clickable under the button, tab or checkbox role. `selected` and `checked` are its semantics,
  as `selectable` and `toggleable` give them. The indication shade takes the `Surface`'s shape
  (`IndicationShadeElement`'s `shape`), so a rounded card's hover follows its corners.

Decided in: [Compose parity: dividers and Surface](issues/archive/0486-compose-parity-dividers-and-surface.md).

### Phase 2: theming

Added for the `themes` port:

- **`RavenTheme(look: Look? = null, dark: Boolean? = null, theme: String? = null, accent: Color? = null) { }`**, in two
  places:
  - **App-wide, at `application` level**: `application { RavenTheme(look = ..., theme = ...) {
    Window(...) { } } }`. There it emits no node. `look` and `dark` become one `Rlook_set`, `theme`
    uses `Rtheme_use`, and its CompositionLocals reach every window's composition through
    `rememberCompositionContext`. Only this placement may set app-wide settings (`look`, `dark`,
    `accent`, `material`, an app-wide `theme` or `fontFamily`), so two windows can never disagree about
    them. In `singleWindowApplication`, the `RavenTheme` at the top of its content counts as
    application level.
  - **Inside a window**: a subtree setting, which, like `MaterialTheme`, emits no node and so
    leaves the layout alone. `theme` is a CompositionLocal, and every node in the subtree calls
    `Rwidget_set_theme` on its own outer widget when the value it reads changes (null following
    the parent again), through the binding layer, so no composable handles it itself.
    `fontFamily` (phase 3) follows the same pattern with `Rwidget_set_font`, and `typography` is a
    CompositionLocal. Setting an app-wide setting here logs an error. Decided in
    [Subtree themes as a CompositionLocal](issues/archive/0093-subtree-themes-as-a-compositionlocal.md),
    replacing the internal Box of phase 2's first version.
  - `Look` is one of `Raven`, `Glass`, `HighContrast`, `Windows`, `Macos`, `Gnome`, `Native` or
    `MacosGlass`.
- **`accent`** uses `Rtheme_set_accent`, and Raven derives the rest from it: the hovered and
  pressed shades, the focus outline, the selection, the links. Changing the look or the theme
  resets Raven's accent, so compose-raven applies it again after each change.
- **`loadTheme(path): String`** and **`loadThemeFromString(xml): String`** load theme files and
  return the name for `theme =`. They are valid only while Raven runs. While live reload is on
  ([section 4](#4-application-host)), Raven reloads a loaded file when it is saved, updating every
  widget that uses the theme. Apps see no reload event.
- **`saveTheme(path, name: String? = null): Boolean`** writes the theme in use, the accent
  included, with `Rtheme_save`. It is valid only while Raven runs.
- **`RavenTheme.themeNames: List<String>`** is read-only snapshot state listing every named theme
  (`Rtheme_get_count`/`_name_at`), the built-in ones included. It is refreshed after `loadTheme`,
  after a look change, and when Raven reloads a theme file, which can rename it (through
  compose-raven's own reload callback).
- **`RavenTheme.colors`** is a CompositionLocal with one `Color` per Raven colour role, read from
  the app theme with `Rtheme_get_color`. It doesn't see subtree themes.
- **`RavenTheme(metrics: Map<ThemeMetric, Float> = emptyMap())`** (phase 3) sets theme metrics at
  run time with `Rtheme_set_metric`, for example a compact or comfortable density. Only an
  application-level `RavenTheme` may set it, as with `accent`, and compose-raven applies it again
  after each look or theme change, which resets it. A metric left out of the map again goes back to
  the value Raven had before compose-raven set it, since Raven can't reset one. `ThemeMetric` mirrors every Raven metric, the
  glass ones included, in Raven's own values (logical units, fractions for glass). A changed
  `FontSize` moves `Typography.fromTheme()`'s base ([The editor's run-time extras](issues/archive/0102-the-editors-run-time-extras.md)).
- **Colour parameters** follow Material: `XxxDefaults.colors(...)` returns `XxxColors`, passed as
  `colors =`. Every default is `Color.Unspecified`, meaning "keep the Raven theme's value", so
  only the colours given call `Rwidget_set_color`.

  | Composable | Parameter | Raven roles |
  |---|---|---|
  | `Button`, `OutlinedButton`, `TextButton` | `ButtonDefaults.buttonColors(containerColor, contentColor, disabledContentColor, hoveredContainerColor, pressedContainerColor)` | `ACCENT` (`CONTROL` for Outlined/Text), `ACCENT_TEXT` (`TEXT`), `TEXT_DISABLED`, `ACCENT_HOVERED`/`_PRESSED` (`CONTROL_HOVERED`/`_PRESSED`) |
  | `Checkbox` | `CheckboxDefaults.colors(checkedColor, uncheckedColor, checkmarkColor, hoveredCheckedColor, pressedCheckedColor)` | `ACCENT`, `CONTROL_BORDER`, `ACCENT_TEXT`, `ACCENT_HOVERED`, `ACCENT_PRESSED` |
  | `RadioButton` | `RadioButtonDefaults.colors(selectedColor, unselectedColor, hoveredSelectedColor, pressedSelectedColor)` | `ACCENT`, `CONTROL_BORDER`, `ACCENT_HOVERED`, `ACCENT_PRESSED` |
  | `Switch` | `SwitchDefaults.colors(checkedTrackColor, uncheckedTrackColor, thumbColor)` | `SWITCH`, `TRACK`, `HANDLE` |
  | `Slider` | `SliderDefaults.colors(thumbColor, activeTrackColor, inactiveTrackColor, hoveredActiveTrackColor, pressedActiveTrackColor)` | `HANDLE`, `ACCENT`, `TRACK`, `ACCENT_HOVERED`, `ACCENT_PRESSED` |
  | `TextField` | `TextFieldDefaults.colors(containerColor, textColor, placeholderColor, focusedIndicatorColor, unfocusedIndicatorColor, selectionColor)` | `INPUT`, `TEXT`, `TEXT_PLACEHOLDER`, `FOCUS`, `CONTROL_BORDER` and `BORDER`, `SELECTION` |
  | `LinearProgressIndicator` | `color`, `trackColor` | `ACCENT`, `TRACK` |
  | `HorizontalDivider`, `VerticalDivider` | `color` | `SEPARATOR` |
  | `Surface` | `contentColor` | `TEXT`, passed down to the children |

  **Hover and pressed shades:** Raven derives them only for a theme's accent (`Rtheme_set_accent`),
  not for `Rwidget_set_color` ([verified](../spikes/README.md)). So when a `colors` parameter sets
  `ACCENT` or `CONTROL`, compose-raven also sets the hovered and pressed roles, following the
  per-look rules of Raven's `rvn_theme_set_accent`. An explicit hovered or pressed colour (phase
  3, for the buttons, `Checkbox`, `RadioButton` and `Slider`) is used as given instead, each on its
  own, so a transparent button can still have a faint hover
  ([Music's class-styled themes](issues/archive/0099-musics-class-styled-themes.md)).
- **Shape and padding:** buttons take `shape` and `contentPadding: PaddingValues`, and `TextField`
  takes `shape`.
  - `shape` uses `R_METRIC_CORNER_RADIUS`, which is a single radius. A non-uniform shape uses
    `topStart` and logs a warning.
  - `contentPadding` uses `R_METRIC_PADDING_X`/`_Y` (start, top). Non-symmetric values log a
    warning.

### Phase 2: glass and BackgroundBlur

Added for the `overlay` and `glass` ports:

- **`Modifier.material(Material)`** gives any widget a material of its own: `Default`, `Solid`,
  `Glass`, `FrostedGlass` or `TintedGlass`. On `Surface`, `color` then tints the glass:
  `Surface(Modifier.material(Material.FrostedGlass), color = tint)`.
- **`RavenTheme(..., material: Material? = null)`** sets the material app-wide with
  `Rtheme_set_material`. Only an application-level `RavenTheme` may set it. Controls get glass from the
  Glass and macOS Glass looks.
- **`BackgroundBlur(modifier, style: BlurStyle = BlurStyle.Frosted, shape: Shape = RectangleShape, tint: Color = Color.Unspecified, radius: Dp = Dp.Unspecified, saturation: Float? = null, grain: Float? = null, shadowElevation: Dp = 0.dp) { }`**:
  - It is a container over BackgroundBlur, and its content goes in an internal Box.
  - `BlurStyle` is `Plain`, `Frosted`, `Glass` or `Native`; with `Native`, the OS blurs the
    desktop.
  - `radius = Unspecified` uses the theme's blur radius.
  - Use `Modifier.material(FrostedGlass)` for an ordinary glass panel, and `BackgroundBlur` for
    `Native`, `Plain`, or control over the blur.
- The theme's glass metrics (frost, refraction, rim, ...) are set in theme files or with
  `RavenTheme(metrics)`.

### Fonts and text styling (phase 3)

- **`FontFamily(vararg fonts: Font)`**, with `Font(path: String or bytes: ByteArray, weight, style)`:
  - The regular font is the family's Raven handle, and the others attach with `Rfont_set_variant`.
  - It is loaded on first use and cached in the `RavenHost` until shutdown ([section 4](#4-application-host)).
  - `FontFamily.Default` is Roboto and `FontFamily.Monospace` is Roboto Mono.
  - Paths resolve as [Image and resources](issues/archive/0035-image-and-resources.md) decides.
- **Weight and style**: `FontWeight` W100 to W500 mean Regular and W600 to W900 mean Bold.
  `FontStyle` is Normal or Italic. Raven synthesises the styles that have no file.
- **`TextStyle(color, fontSize, fontFamily, fontWeight, fontStyle, textAlign)`** is read from
  `LocalTextStyle` and changed for a subtree with `ProvideTextStyle(style) { }`, which merges with
  the outer style. `TextField` and `CodeEditor` take a `textStyle`:
  - `TextField(textStyle)`'s font is the widget's own `Rwidget_set_font`, winning over a subtree's,
    and its size the widget's `R_METRIC_FONT_SIZE`: Raven's field has no font setter. The field keeps
    the theme's control height, and has no alignment. A `textStyle` colour wins over `colors`.
  - `CodeEditor(textStyle)` uses `Rtext_editor_set_font`; its default is the theme's, in the
    fixed-width font.
- **`Text(softWrap = false)`** by default: a Raven label keeps to one line unless told to wrap,
  so `softWrap = true` wraps it on the width its parent gives it. `TextAlign` is `Left`, `Right`,
  `Center`, and `Start`/`End` as left and right.
- **Bold or italic without a family** is that style of the family a `RavenTheme` gives, else of the
  theme's font, read once.
- **`RavenTheme(fontFamily: FontFamily? = null)`**: at application level it sets `Rtheme_set_font`,
  and inside a window it uses `Rwidget_set_font` on its subtree. The starting `LocalTextStyle` comes from the
  theme's font size metric.
- **`MarkdownText(markdown, modifier, style, onLinkClick = null)`** uses `Rlabel_set_markdown` and
  `Rlabel_set_link_callback`. It arrives early, in phase 2, for `samples/themes`; until phase 3's
  `TextStyle`, it takes no `style`. A clicked link goes to `onLinkClick`, or, when it is null, to
  `LocalUriHandler.current.openUri(url)`, as Compose's links do. Raven's own link handling is never
  used, so `action:` links are not Raven actions; an app that wants one handles it in `onLinkClick`
  and passes the rest to the `UriHandler`.
- **`LocalUriHandler`** provides a `UriHandler` (`openUri(uri)`), in `raven.compose.ui.platform`.
  The host's default opens the URI with `Ropen_url` (the browser, the mail program, a file) and
  throws `IllegalArgumentException` when Raven can't, as Compose's does. An app or a test provides
  its own to change how links open (phase 2,
  [LocalUriHandler](issues/archive/0094-localurihandler.md)).
- **`SelectionContainer(modifier) { }`** and **`DisableSelection { }`**, in
  `raven.compose.foundation.text.selection`, provide a composition local that `Text` and
  `MarkdownText` read: inside a container they call `Rlabel_set_selectable`, so the mouse selects
  (drag, double click for a word, triple for a paragraph, Shift + click) and Ctrl+C (Cmd+C) copies;
  Markdown copies without its marks, and its links are still clicked. The container stacks its
  content as a `Box`, as Compose's lays it out; `DisableSelection` lays nothing out. Each text
  selects on its own, and a selectable text takes the mouse, so a `clickable` around it no longer
  gets the click ([Selectable text](issues/archive/0195-selectable-text.md)).

### Text (Compose parity)

- **`Text(maxLines, overflow)`**: Raven's label takes a line limit and an overflow
  ([change 42](#11-required-raven-changes)). `TextOverflow.Clip` (the default), `Ellipsis` (the
  last line cut short with "…") and `Visible`; `StartEllipsis` and `MiddleEllipsis` only if the
  label makes them cheap. `maxLines = 1` with `softWrap` false is the common case, one line cut
  short.
- **`AnnotatedString`** is Compose's, with `buildAnnotatedString`, `withStyle`, `append`,
  `SpanStyle` (`color`, `background`, `fontSize`, `fontWeight`, `fontStyle`, `fontFamily`,
  `textDecoration`) and `LinkAnnotation.Url`/`Clickable` (`withLink`). `Text(AnnotatedString)` gives
  its spans to Raven's label as **styled spans** ([change 42](#11-required-raven-changes)), on
  Markdown's run model; a link goes to its listener, else `LocalUriHandler`, as `MarkdownText`'s do.
  `TextDecoration.Underline` and `LineThrough` also work on a whole `Text`. `ParagraphStyle` is not
  offered.
- **`TextFieldValue` and `TextFieldState`**: Raven's text input reports and takes its selection
  ([change 42](#11-required-raven-changes)), so `TextField(value: TextFieldValue, onValueChange)`
  keeps the caret and selection when the app rewrites the text, and `TextField(state)` and
  `BasicTextField(state)` take Compose's `TextFieldState` (`rememberTextFieldState`, `text`,
  `selection`, `edit { }`, `setTextAndPlaceCursorAtEnd`, `clearText`), its edits observed as
  snapshot state.
- **`BasicTextField`** (with a `String`, a `TextFieldValue` or a `TextFieldState`) is Raven's text
  input with its frame and background transparent through its role colours; its
  `decorationBox { innerTextField -> }` is composed around the field.
- **`KeyboardOptions(keyboardType, imeAction, capitalization, autoCorrectEnabled)`**: the
  `keyboardType` is Raven's input type and the `imeAction` its return key (for on-screen
  keyboards); Enter calls the `KeyboardActions` callback the `imeAction` names (`onDone`, `onGo`,
  `onSearch`, `onSend`, `onNext`, `onPrevious`), and `onNext`/`onPrevious` with no callback move
  the focus, as Compose's default does. `autoCorrectEnabled` sets spell checking;
  `capitalization` is taken and ignored. No Raven change.
- **`em`**: `TextUnit.em` sizes resolve against the inherited text size where they are used
  (`LocalTextStyle`, else the theme's base size).
- Not offered, each a section 12 row: a multi-line `TextField` (`CodeEditor` edits several lines),
  and Material's `label`, `supportingText`, `prefix` and `suffix` slots and `OutlinedTextField`,
  which wait with [Material 3](issues/on-hold/0439-compose-parity-material-3.md); `lineHeight`
  and `letterSpacing`; `InlineTextContent` and `Placeholder`; `onTextLayout` and
  `TextLayoutResult`; `TextAutoSize`; `minLines`; `TextAlign.Justify`; and a `VisualTransformation`
  of the app's own (`TransformedText`, `OffsetMapping`).

As built ([Text: maxLines, AnnotatedString and em](issues/archive/0462-text-maxlines-annotatedstring-and-em.md)):
`Text(AnnotatedString)` converts each style range and link from UTF-16 indices to the UTF-8 bytes
of Raven's styled spans; the Text's own `textDecoration` is one span under them. A link's span is
named by its index, which the label's link callback maps back to the `LinkAnnotation`: its
listener, else `LocalUriHandler` for a URL. `maxLines` above 1 makes the Text wrap, since
compose-raven's `Text` keeps to one line by default. `TextUnit` packs its value with its unit (sp
or em) as Compose's does; `em` resolves against `LocalTextStyle`'s size, else the theme's, and a
span's `em` against the Text's size. `MarkdownText` takes `maxLines` and `overflow` too.

As built ([Text fields: TextFieldValue, TextFieldState and BasicTextField](issues/archive/0463-text-fields-textfieldvalue-textfieldstate-and-basictextfield.md)):
a field over a `TextFieldValue` or a `TextFieldState` binds Raven's text and selection as one
controlled value (`TextInputValue`, code points in Raven and UTF-16 in Kotlin), reported on both
Raven's changed and selection callbacks (`TextValueChanged`). A value the app rewrites is written
back text first, then its selection, so uppercasing keeps the caret. Such a field has its own
widget descriptor, as both events take Raven's changed callback. `TextFieldState` is snapshot
state edited through a `TextFieldBuffer` that moves the selection with its edits.
`BasicTextField` is the same field with its container and indicator colours transparent, composed
inside its `decorationBox` (or `TextFieldDecorator`).

As built ([Text fields: KeyboardOptions and IME actions](issues/archive/0464-text-fields-keyboardoptions-and-ime-actions.md)):
`KeyboardOptions` (in `foundation.text`) with `KeyboardType`, `ImeAction` and `KeyboardCapitalization`
(in `ui.text.input`) is taken by every `TextField` and `BasicTextField`.
- `keyboardType` is Raven's input type; `Password` and `NumberPassword` also make a password
  field, as `PasswordVisualTransformation` does.
- `imeAction` is the return key.
- `autoCorrectEnabled`, when given, is the spell checking, over the field's `spellCheck`.

`KeyboardActions` has Compose's six callbacks on a `KeyboardActionScope`, and its
`KeyboardActions(onAny)`. Enter runs the callback `imeAction` names (`onDone` for `Default`,
`None` and `Unspecified`). With none, `Next` and `Previous` move the focus through
`FocusManager.moveFocus`, which `defaultKeyboardAction` also does from a callback; the other
actions do nothing, and Raven's committed callback is then not set.

Decided in: [Compose parity: text](issues/archive/0436-compose-parity-text.md).

### Custom drawing, viewports and effects (phase 3)

- **`Canvas(modifier) { }`** is a custom widget, sized by its Modifier.
  - `DrawScope` has `drawRect`, `drawRoundRect`, `drawCircle` and `drawLine`, with `style = Fill
    | Stroke(width)`, plus `clipRect { }` and `drawText`.
  - Raven extensions: `drawCubic`, `drawTriangle`, `drawGlass` and `drawShader`. `Path`,
    `drawPath` and `Brush` are in [Drawing and colour](#drawing-and-colour-compose-parity).
  - `onDraw` is read-observed, and a change in state it read calls `Rwidget_invalidate`.
- **Viewports**:
  - `Viewport(image: ImageBitmap, modifier, stretch, flipY, onSizeChanged: ((IntSize) -> Unit)? = null)`
    shows an `ImageBitmap`. `onSizeChanged` reports the viewport's size in **pixels**
    (`Rviewport_set_resize_callback`), the size to render at. There is no `realtime` flag: updating
    the image redraws it, and an app animating it updates it from a `withFrameNanos` loop, so
    nothing redraws while it is still ([The editor's scene viewport](issues/archive/0101-the-editors-scene-viewport.md)).
  - `NativeViewport(modifier, onCreated: (NativeWindowHandle) -> Unit, onResize)` uses a native
    child window. On macOS, that is an `NSView` with a `CAMetalLayer`, which is the route for Metal
    through `platform.Metal`. It sits above the UI and is not clipped. Raven reports only the
    child's `CAMetalLayer`, so compose-raven finds its `NSView` in the window's view tree by that
    layer, and the macOS `NativeWindowHandle` carries both; GL (`compose-raven-opengl`) attaches to
    the view and Metal draws into the layer, beside Raven's MoltenVK ([verified](../spikes/README.md)).
- **`compose-raven-vulkan`**:
  - `VulkanViewport(modifier, realtime = false, onDraw: (VulkanFrame) -> Unit)` uses Raven's draw
    callback. **`onDraw` runs on Raven's render thread**: it records Vulkan commands into
    `VulkanFrame.commandBuffer`, and must not write Compose state or call Raven's UI API. An
    exception it throws is caught on that thread and ends the app through the host's error path.
  - `ImageBitmap.fromVulkanImageView(imageView, sampler, width, height)` is zero copy, and
    `setVulkanImageView(...)` points it at another view after a resize.
  - `RavenVulkan.device` exposes Raven's Vulkan handles (a `VulkanDevice`, null off Vulkan).
  - `application(vulkan = VulkanSetup.External(...))`, the module's overload of `application`,
    shares the app's own device, made with `VulkanSetup.requiredInstanceExtensions` and
    `requiredDeviceExtensions`.
  - **The queue lock** (phase 5): Raven's render thread and the app can't use one `VkQueue` at
    once. `application(vulkan = VulkanSetup.Raven)` installs a mutex of the module's own
    (`Rvulkan_set_queue_lock_callbacks`, before Raven starts), and `RavenVulkan.withQueueLock { }`
    holds it around the app's submits and `vkDeviceWaitIdle`. With `VulkanSetup.External` it calls
    the app's `lockQueue`/`unlockQueue` (or nothing, when it gave none). After foundation's plain
    `application`, where no lock was installed before Raven started, it throws, naming the module's
    overload.
  - **`ImageBitmap.invalidate()`** (phase 5) redraws every widget showing a bitmap whose Vulkan
    image the app changed on the GPU, called after each submit, usually from a `withFrameNanos`
    loop; the size is read again. `Viewport` keeps no `realtime` flag. *As built* ([Vulkan: the
    queue lock and invalidate](issues/archive/0407-vulkan-the-queue-lock-and-invalidate.md)): `invalidate()` is an extension in
    `compose-raven-vulkan` over ui's internal `textureChanged()`; the module's `application` takes
    the lock out of Raven again (`QueueLocks.release`) once Raven has shut down, so
    `withQueueLock` throws after it returns as well.
  - The app brings its own Vulkan bindings; `samples/viewport-vulkan` shows how (a cinterop with
    `VK_NO_PROTOTYPES`, functions resolved on Raven's device). A `MetalViewport` convenience, zero-copy
    OpenGL textures (`GL_EXT_memory_object`, `Rvulkan_texture_create_shared`) and Vulkan bindings
    shipped with the module are left out ([Opt-in modules: graphics extras](issues/archive/0309-opt-in-modules-graphics-extras.md)).
- **`compose-raven-opengl`**:
  - `OpenGLViewport(modifier, realtime = false, onInit, onDraw: (width, height) -> Unit, onDispose)`
    runs on the UI thread in a context the module creates on a native child window
    (`NSOpenGLContext` on the child's `NSView` on macOS). It sits above the UI. `onDraw` gets the
    size in pixels and runs again when state it read changes, on a resize, and every frame with
    `realtime`. GLX on Linux waits for the Linux build (phase 4): Kotlin/Native has no GL platform
    library there, and until then no context is made, with a warning.
  - `OpenGLTexture(width, height)` renders to an FBO in a context of its own, read back into an
    `ImageBitmap` (`image`, top row first) by `render { }`, for GL under the UI.
  - The app brings its own GL bindings.
- **Shader effects**:
  - `ShaderEffect.builtin(Effect.Aurora | ...)`, `fromFile(spirv path)` and `fromBytes(...)`,
    cached in the `RavenHost`.
  - `Surface(effect, effectStyle)` uses `Rborder_set_effect`, and `DrawScope.drawShader(...)` uses
    `Rdraw_shader`.
  - `EffectStyle(color, color2, params, animate: Boolean? = null, pointer: Boolean = true)`:
    `animate` null moves as the shader does, and `true`/`false` force it; `pointer = false` keeps
    the effect from following the pointer. A changed style calls `Rborder_set_effect` again, which
    only replaces the look, so an effect whose colours follow state keeps moving unbroken. The
    `hover`/`press` overrides and an effect texture are left out ([Animated effects and continuous redraw](issues/archive/0104-animated-effects-and-continuous-redraw.md)).
- **No continuous redraw**: an animated Raven effect keeps its window drawing while it is shown,
  compose-raven's animations and `withFrameNanos` loops keep frames coming through the frame clock,
  and a `Canvas` reading changing state invalidates itself, so there is no
  `Rwindow_set_continuous_redraw` counterpart.

### Lists and trees (phase 3)

- **`LazyColumn { }` / `LazyRow { }`** use Compose's DSL (`items(list, key = { ... }) { item -> }`)
  over `VerticalScroll`/`HorizontalScroll`. In phase 3 they compose every item, with no
  virtualisation (from phase 5, [only the items in view](#lazy-virtualisation-phase-5)). `key` keeps rows stable through `Rwidget_move_child`. Each item is in an
  internal Box filling the list across, as each item of Compose's lazy layouts is a node of its
  own, so `LazyListState` knows where items start.
- **`ListView(items, itemText, selectedIndex, onSelectedIndexChange, modifier, state, onActivate)`** uses
  Raven's virtualised ListView in virtual mode, for text rows. Selection is controlled.
- **`TreeView(roots, children, itemText, key, selection, onSelectionChange, multiSelect,
  initiallyExpanded, onActivate, contextMenuItems, itemIcon, modifier)`** uses Raven's virtualised
  TreeView, diffed by key onto Raven item handles. Raven only appends items, so from the first item
  out of place among siblings the rest are destroyed and added again, keeping their expansion.
  - Selection is a controlled set of keys.
  - Expansion stays Raven's, because Raven reports no expansion. `initiallyExpanded` applies to
    new items only. From phase 5 expansion is controlled, `expanded` and `onExpandedChange`
    replacing `initiallyExpanded` ([TreeView expansion](#treeview-expansion-phase-5)).
  - `contextMenuItems` opens a menu at the pointer.

### Scroll position (phase 3)

The scroll containers, the lazy lists and `ListView` take a state holder, as in Compose. Raven
reports no scroll changes, so what a state reads is polled each frame, as `CodeEditorState.cursor`
is.

- **`ScrollState`** (`rememberScrollState()`), the `state` of `VerticalScroll`/`HorizontalScroll`
  (`VerticalScroll(modifier, state = null, ...)`; without one nothing follows the box):
  - `value: Int`, the offset in dp, read-only snapshot state from `Rscroll_box_get_offset`
    (from phase 5, the offset drawn: [Nested scroll](#nested-scroll-phase-5)).
  - `suspend scrollTo(value)` uses `Rscroll_box_set_offset`, which Raven clamps.
    `animateScrollTo(value)` jumps the same way, because Raven doesn't animate scrolling (from
    phase 5 it glides: [Nested scroll](#nested-scroll-phase-5)).
  - `suspend scrollToEnd()` (a compose-raven extension) uses `Rscroll_box_scroll_to_end`, in place
    of Compose's `scrollTo(maxValue)`. `maxValue`, `isScrollInProgress` and `scrollBy` are in
    [Scrolling and lazy lists](#scrolling-and-lazy-lists-compose-parity).
- **`LazyListState`** (`rememberLazyListState()`), the `state` of `LazyColumn`/`LazyRow`:
  - `firstVisibleItemIndex` and `firstVisibleItemScrollOffset`, from the ScrollBox offset and the
    item widgets' positions (every item is composed in phase 3; from phase 5 the items not composed
    are placed by their cached sizes: [Lazy virtualisation](#lazy-virtualisation-phase-5)).
  - `suspend scrollToItem(index, scrollOffset = 0)` puts the item at the top, as in Compose.
    `animateScrollToItem` jumps the same way. There is no `layoutInfo`, `isScrollInProgress` or
    `canScrollForward` (phase 5 adds `layoutInfo` and the `canScroll` flags:
    [Lazy virtualisation](#lazy-virtualisation-phase-5)).
- **Saved and restored**: both are `rememberSaveable`, with `ScrollState.Saver` and
  `LazyListState.Saver`, so a position comes back wherever saveable state is kept, such as a
  Navigation 3 entry under its saveable-state decorator.
- **Before attach**: a state keeps the position it was asked for (or restored) and applies it when
  it is attached to its ScrollBox.
- **One scrollable per state**: a state given to a second scrollable logs an error, and only the
  first uses it.
- **`ListViewState`** (`rememberListViewState()`), the `state` of `ListView`, has only
  `suspend revealItem(index)`: `Rlist_view_scroll_to_item`, which scrolls just enough to show the
  row. Raven can't report the list's position, so it isn't saveable, and `revealItem` on a state
  not attached to a list does nothing. A log keeps its last line in view with
  `LaunchedEffect(lines.size) { state.revealItem(lines.lastIndex) }`.
- **`BringIntoViewRequester()`** and **`Modifier.bringIntoViewRequester(it)`**, in
  `raven.compose.foundation.relocation`: `suspend bringIntoView()` calls `Rwidget_scroll_into_view`
  on each widget the requester is attached to, so every ScrollBox around it, innermost first,
  scrolls just far enough along its own axis to show it, and the states read the position on the
  next frame. It jumps, as `animateScrollTo` does, and a requester attached to nothing does nothing.
  There is no `rect` parameter, as there is no `Rect`. A `ListView` row isn't a widget, so
  `revealItem` stays its way. The modifier is a `WidgetAttachedElement`, ui's internal hook for an
  element that needs its widget ([Bring into view](issues/archive/0196-bring-into-view.md)).

### Nested scroll (phase 5)

- **`Modifier.nestedScroll(connection)`** with `NestedScrollConnection.onPreScroll(available,
  source): Offset` and `onPostScroll(consumed, available, source): Offset`, for the scroll box under
  `VerticalScroll`, `HorizontalScroll`, `LazyColumn` and `LazyRow`. The box offers each scroll of
  the user to its hook ([change 21](#11-required-raven-changes)) before and after applying it, and
  compose-raven walks the connections of the box node's ancestors: pre outermost first, post
  innermost first. Raven's own wheel chaining between boxes (a box at the end of its range lets the
  wheel go to the one above) is unchanged.
- **What is offered**: the wheel and trackpad and touch drags as `NestedScrollSource.UserInput`, and
  each step of Raven's glide after a fling as `SideEffect`; not scrollbar drags, keys or `scrollTo`.
  Deltas are at the target, as Raven applies them, so a wheel notch (48 dp) reaches connections
  whole; a smooth collapsing header animates its own height towards what it took. There is no
  `onPreFling`, `onPostFling` or `NestedScrollDispatcher`, and `ListView` and `TreeView`, which
  scroll inside their own widgets, have no nested scroll.
- **The drawn position** ([change 22](#11-required-raven-changes)): `ScrollState.value` and
  `LazyListState`'s first visible item and offset follow the offset drawn, every frame while the
  box glides, so scroll-linked effects move with the content. `animateScrollTo` and
  `animateScrollToItem` glide with the box's spring and return when it settles.
- **As built** ([Nested scroll: nestedScroll and the drawn scroll position](issues/archive/0331-nested-scroll-nestedscroll-and-the-drawn-scroll-position.md)):
  `nestedScroll`, `NestedScrollConnection` and `NestedScrollSource` are in
  `raven.compose.ui.input.nestedscroll`; deltas are in dp, Compose's way round (negative towards
  the end). The connections are the box node's own chain's and its ancestors'. Programmatic scrolls
  take effect at once: `scrollTo`, the lazy list's jumps, `scrollToEnd`, `bringIntoView` and the
  test actions jump (`Rscroll_box_jump_to_offset`, or a Raven call that glides followed by a snap),
  while `animateScrollTo` glides (`Rscroll_box_animate_offset`) and, called with no frame clock
  (`runBlocking`), jumps. `animateScrollToItem` glides to an item composed now and jumps to one
  further away. A gliding box keeps the host from being idle until its state has caught up, so
  `waitForIdle` and `awaitIdle` see the settled position.

Decided in: [Gestures and drag: nested scroll](issues/archive/0290-gestures-and-drag-nested-scroll.md).

### Lazy virtualisation (phase 5)

From phase 5, `LazyColumn` and `LazyRow` compose only the items in view, so a list of thousands
of rows is cheap, with no Raven change ([Lists at scale: lazy virtualisation](issues/archive/0214-lists-at-scale-lazy-virtualisation.md)).
`LazyVerticalGrid` still composes every item (until [Lazy grids](#lazy-grids-phase-5)).

- **Spacers in the ScrollBox**: the list stays a `VerticalScroll`/`HorizontalScroll` holding a
  Spacer, the visible items (each in its internal Box), and a Spacer, each Spacer sized to the items
  it stands in for, in whole dp, as Raven keeps a scroll box's offset on whole dp. The state's
  `follow` reads the offset at the start of the frame, before recomposing, so the items it needs
  are composed, laid out and drawn in that same frame. Once the frame's composition is applied,
  before Raven lays out and paints, the state *settles*: a `WidgetFollower.settle` step that ui
  gives every follower. It puts the first visible item, by its real place, where it should be, as
  `Rscroll_box_set_offset` clamps to the content as laid out, so the offset can only be set once
  the new Spacers are in.
- **Sizes**: each item's size along the axis is read from its Box after layout and cached by key
  (an item without one by its place), and read again whenever it is composed. An item never
  measured counts as the average of those measured, 48 dp before any are. On its first frame a
  list composes as many items as the estimate says fill the viewport, and corrects on the next.
- **Past the edges**: one item beyond each edge of the viewport is composed, so arrow keys and Tab
  have somewhere to go, and the item holding the focus stays composed (pinned) while it is
  scrolled out of view.
- **Keeping the place**: when an item above the viewport turns out a different size than its
  estimate, or items are inserted or removed above it, the offset shifts so the first visible
  item, found by its key, stays where it was on screen.
- **State in items**: an item scrolled away is disposed, so its `remember` is lost, as in Compose.
  Its `rememberSaveable` is kept by a `SaveableStateHolder` under the item's key and comes back
  with it. A `BringIntoViewRequester` in an item that isn't composed does nothing; `scrollToItem`
  reaches it.
- **`contentType`** on `item`, `items` and the `items(list)` and `itemsIndexed` extensions is
  accepted, for Compose's code, and ignored: Raven has no compositions to reuse.
  `LazyVerticalGrid`'s DSL doesn't take it yet ([Lazy grids](#lazy-grids-phase-5) adds it).
- **`LazyListState`** gains:
  - `layoutInfo: LazyListLayoutInfo`, snapshot state read once a frame, as the list settles:
    `visibleItemsInfo` (each composed item in view, with `index`, `key`, `offset` from the
    viewport's start and `size`, from its real place), `totalItemsCount`, `viewportStartOffset`
    (0, as there is no content padding) and `viewportEndOffset` (the viewport's length), in whole
    dp. An item given no key has an internal one, as in Compose. Both classes are data classes, so a
    frame that changes nothing writes nothing;
  - `canScrollForward` (content past the viewport's end) and `canScrollBackward` (the offset past
    0), read with it.
  
  `firstVisibleItemIndex` and its offset come from the items composed, and the cached sizes for a
  place within a Spacer, rather than every item's widget. `scrollToItem` to an item never measured
  jumps to its estimated place at once; the next frame composes the items there and settles the
  item exactly at the start, and the frames after correct the Spacers as the new items are
  measured. A position asked for while the list has no items waits for them. `isScrollInProgress`
  stays out, as Raven reports no scrolling.
- **Tests**: `performScrollToIndex` on a lazy list calls `scrollToItem`, through ui's internal
  `ScrollsToIndex` hook on the scroll box's follower, as its widgets are only the items in view.
  A test that scrolls the box itself (`Rscroll_box_set_offset`, `performScrollBy`) or moves the
  focus draws a `frame()` before `waitForIdle()`, since nothing is pending until a frame reads it.
- **The window**: the arithmetic is one internal, pure module, the lazy list window. From the
  cached sizes, the items' keys, the offset, the viewport and the focused item, it gives the range
  to compose, the two Spacers' sizes, the offset correction and the layout info. It is tested on
  its own with plain numbers, and the lists through `runRavenTest`.
- **Later**: keys near the view, sticky headers and `Modifier.animateItem` are in
  [Lazy list extras](#lazy-list-extras-phase-5); there is no prefetching.

### Lazy list extras (phase 5)

- **Keys near the view**: as Compose's `NearestRangeKeyIndexMap` does, keys are computed and mapped
  only for a range around the first visible item (blocks of about 100), rebuilt when the view leaves
  it, so `items(count) { }` over paged data costs only what is near the screen. Duplicate keys are
  checked within the range. The anchor kept across inserts, and the focused item, are looked up in
  the range and fall back to their index. The size cache is limited by count, least recently used
  first. As built ([Lazy lists: keys near the view](issues/archive/0342-lazy-lists-keys-near-the-view.md)): the range is the
  100-item block of the first visible item with one block each side; the list makes new items
  when the first visible item enters another block. A size outside the range counts as the
  estimate, its key not asked for; a key outside it is asked of the app only when needed (an item
  in view, a jump). The size cache keeps the 2,000 most recently measured.
- **`stickyHeader(key, contentType) { }`**: the current section's header (the last one at or before
  the first visible item) is held at the viewport's start, and the next header pushes it out. A
  layer over the list's scroll box holds it: while stuck it is composed only there, and its place
  in the list is a Spacer of its size. As built ([Lazy lists: stickyHeader](issues/archive/0343-lazy-lists-stickyheader.md)): a list with headers
  is a Box around its scroll box and the layer, the list's modifier split as a `TextField`'s is
  (layout to the Box; tag, semantics and input to the scroll box). Each header in the window is
  movable content (`movableContentOf`), called in the list or in the layer, so it keeps all its
  state as it moves; the next header's offset pushes the stuck one back.
- **`Modifier.animateItem(fadeInSpec, placementSpec, fadeOutSpec)`**, over the render transform
  ([change 25](#11-required-raven-changes)) and opacity: a moved item glides from its old place, an
  inserted one fades in, a removed one stays composed while it fades out and takes no input. Only
  items composed near the view animate; a null spec turns its part off.
  As built ([Lazy lists: animateItem](issues/archive/0344-lazy-lists-animateitem.md)): `animateItem` is a member of
  `LazyItemScope`, the item's offset and alpha read once a frame through `graphicsLayer`. Once an
  item of a list asks for it, the list's items are movable content, each reading its place from a
  holder the list updates; a removal is found while composing (an item composed last time, gone
  from the list where it was) and the item kept as a ghost in a slot of no size where it was, its
  composition moved there, fading out. `items(list)` reads a `SnapshotStateList` through its
  immutable snapshot (`toList()`), so a ghost, or any item made from it, keeps its data. Moves are
  found after layout from the items' places; inserts are keys new where the list knew its keys.
- **No prefetching**: compose-raven composes within the frame and keeps one item past each edge,
  so composing ahead would only move the cost. There is no `LazyListPrefetchStrategy`.

Decided in: [Lists at scale, continued: lazy list extras](issues/archive/0293-lists-at-scale-continued-lazy-list-extras.md).

### Lazy grids (phase 5)

- **Lines**: `LazyVerticalGrid` is the lazy list window over **lines** (rows), no longer a
  UniformGrid. A line holds the items from its first index, in cells whose widths come from
  `GridCells`, and is as tall as its tallest item. Heights are cached by item key, the anchor is found
  by item key, and the near-range key map is the lists'. `minCellSize` stays, as a minimum on each
  cell.
- **Cells and arrangements**: `GridCells.Fixed(count)`, `GridCells.Adaptive(minSize)` (as many
  columns as fit) and `GridCells.FixedSize(size)`; `horizontalArrangement` and
  `verticalArrangement` replace `spacing`.
- **Spans**: `span = { GridItemSpan(n) }` on `item` and `items`, with `maxLineSpan`. Without spans
  an item's line is arithmetic; with them, lines are worked out in cached buckets, so a jump lands on
  the right line. `contentType` is accepted and ignored.
- **`LazyHorizontalGrid(rows, ...)`**: the same with the axes swapped, over a `HorizontalScroll`.
- **`LazyGridState`** (`rememberLazyGridState()`): `firstVisibleItemIndex` and its offset,
  `scrollToItem`, `animateScrollToItem`, `layoutInfo` (each item with its row and column),
  `canScrollForward`/`canScrollBackward`, saveable. `animateItem` works in grids; there are no
  sticky headers.
- A grid that scrolls both ways is out of scope: `Table` and TileView cover that ground.
- **As built** ([Lazy grids: lines, cells, arrangements and spans](issues/archive/0346-lazy-grids-lines-cells-and-spans.md)): the grid
  is a `LazyColumn` of lines (keyed by each line's first item), each a Row of cells, inside a Box
  that follows its width once a frame (the columns are worked out from it, one column before it is
  known). A cell stretches its item to its width (`PanelLayout.Fill`). With spans, the lines are
  worked out item by item once per set of items and column count. `LazyGridState` wraps the lines'
  `LazyListState`; `layoutInfo` gives each item its line's height. `samples/glass` moved to the
  arrangements. `LazyHorizontalGrid` is the same over a `LazyRow` of columns
  ([Lazy grids: LazyHorizontalGrid and animateItem](issues/archive/0347-lazy-grids-lazyhorizontalgrid-and-animateitem.md)). In a grid,
  `animateItem` glides an item from its old place in both axes, to another line too (each cell
  reports its place in the scroll content after layout), and fades in an insert; a removed item
  goes at once.

Decided in: [Lists at scale, continued: lazy grids](issues/archive/0295-lists-at-scale-continued-lazy-grids.md).

### Table (phase 5)

`Table` is Raven's sortable data grid, always in virtual mode, for text cells: only the cells drawn
are asked for, so a table of 100,000 rows costs no more than a short one ([Lists at scale: Table](issues/archive/0215-lists-at-scale-table.md)).
Compose has no data table, so the shape follows `ListView`'s.

- **`Table(items: List<T>, selectedIndex, onSelectedIndexChange, modifier, sort: TableSort? = null,
  onSortChange: (TableSort?) -> Unit = {}, state = rememberTableState(), onActivate: (Int) -> Unit = {},
  headerVisible = true, gridLines = false, striped = false, columns: TableScope<T>.() -> Unit)`**:
  ```kotlin
  Table(people, selected, { selected = it }, sort = sort, onSortChange = { sort = it }) {
      column("Name", width = 160.dp) { it.name }
      column("Age", width = 60.dp, align = Alignment.End) { it.age.toString() }
      column("City", fill = 1f) { it.city }
  }
  ```
- **Columns**: `TableScope.column(header, width = 120.dp, fill = 0f, align: Alignment.Horizontal =
  Alignment.Start, sortable = true, text: (T) -> String)`, matched to Raven's columns by place. A
  changed header, alignment, fill or sortable flag is applied; a changed number of columns makes
  them again. The user resizes a column by dragging its header's edge, and Raven keeps that width:
  the app's `width` applies when the column is made and again when the app changes it.
- **Sorting is the app's**: `TableSort(column: Int, descending: Boolean)`. A click on a header
  calls `onSortChange` (null when Raven turns sorting off), and Raven shows the arrow of the `sort`
  passed, so a sort the app doesn't take reverts. The app sorts `items`: the table shows them in the
  order given, and every index is an index of `items`.
- **Selection** is `ListView`'s: one row or none at -1, controlled, a choice the app doesn't take
  reverting. `onActivate` gets a row double-clicked or Enter pressed on it.
- **`TableState`** (`rememberTableState()`) has only `suspend revealRow(index)`
  (`Rtable_scroll_to_row`); Raven can't report the table's position, so it isn't saveable.
- **Several rows**: `Table(items, selection: Set<Int>, onSelectionChange: (Set<Int>) -> Unit, ...)`
  over Raven's multiple selection mode, with Ctrl/Shift ranges and select all; controlled, the
  indices those of `items`.
- **Context menu and the row at a point**: `Table(contextMenu: (rows: List<Int>) -> List<ContextMenuItem>)`
  over `Rtable_get_row_at` ([change 26](#11-required-raven-changes)); a right-click on a row outside
  the selection selects it first. `TableState.rowAt(position)` serves drop targets on a table.
- **Widths the user sets** are kept: `TableState.columnWidths: List<Dp>` is observable and saveable,
  over the column resized callback ([change 27](#11-required-raven-changes)); `column(width)` is the
  starting width.
- *As built* ([Table: several rows, a context menu and column widths](issues/archive/0352-table-several-rows-a-context-menu-and-column-widths.md)):
  both `Table`s take `contextMenu`; the menu opens on the secondary button's release, as Raven's own,
  with an empty list of rows over the header or the empty space. The table of several rows is its
  own widget kind (Raven has one selection callback, and it reports the whole selection, read by
  ranges). `columnWidths` is empty until the user resizes a column, then holds every column's
  width; it applies over `column(width)` while the number of columns matches, and
  `rememberTableState()` saves it (`TableState.Saver`). `rowAt` gives null where Raven gives -1.
- **A cell's tooltip**: `Table(cellTooltip: ((row: Int, column: Int) -> String?)? = null)`, over
  the cell tooltip callback ([change 39](#11-required-raven-changes)): the text shown when the
  pointer rests on a cell, null for none, asked again as the pointer moves to another cell. Raven's
  callback is registered only while there is a handler, since it takes the table's own tooltip
  over: while it is set, it replaces a `Modifier.tooltip` on the table. Raven doesn't wrap a
  tooltip, so a long value is the app's to break (as `samples/sqlite-browser` does).
- **Editing, kinds and frozen columns**: `column(editable = false, kind = TableColumnKind.Text |
  Check | Progress)`, `Table(onCellEdit: (row, column, text) -> Boolean, frozenColumns = 0)` (false
  keeps the editor open after Enter or Tab; a check toggled arrives as "1" or "0"; the app keeps the
  text in its data) and `TableState.editCell(row, column)`. *As built* ([Table: editing, column kinds and frozen columns](issues/archive/0353-table-editing-column-kinds-and-frozen-columns.md)):
  `onCellEdit` is null by default, an edit then taken with nothing kept; a check column is editable
  only with `editable = true` (Raven's own default makes it so); `editCell` gives false for a cell
  out of range, without asking Raven.
- **Composable cells** are a different widget, out of scope: an app builds one from a `LazyColumn` of
  `Row`s under a `stickyHeader`. Proved by `samples/workspace`'s Tasks panel ([Lists at scale, continued: Table extras](issues/archive/0296-lists-at-scale-continued-table-extras.md)).
- **Columns are matched by place** through a mirror of what Raven was last told: a changed header,
  width, fill, alignment or sortable flag is set alone, and a different number of columns clears
  and adds them again, keeping the sort. The cell callback is rebound each composition, so it reads
  the latest `items` and columns; the rows are set again (`Rtable_set_virtual_rows`, which keeps
  the selection and the scroll position) when the list changes, compared by a copy, as `ListView`'s.
- The XML translator maps `<Table>` and its `<Column>`s (or `Columns="A|B"`) onto `Table`, its
  stored `<Row>`s becoming a `listOf` of each row's texts, padded to the columns. `Selected` and
  `SortColumn`/`SortDescending` become hoisted state, and the translation sorts the rows as Raven
  sorts stored ones: numbers first by value, then texts without regard to case. `Editable` and `Kind`
  become the column's `editable` and `kind` (a check column editable unless `Editable="false"`, as
  in Raven), with the rows then a `mutableStateListOf` kept by an `onCellEdit`; `FrozenColumns` becomes
  `frozenColumns`, and `SelectionMode="Multiple"` (or `MultiSelect`) the table of several rows, its
  state a set; `SelectionMode="None"` is a warning.

### TileView (phase 5)

`TileView` is Raven's virtualised grid of tiles, an icon over a name, for collections such as a
folder of files or a library of assets: Raven asks for the tiles in view only, while it paints,
so ten thousand tiles cost what ten do ([Lists at scale: TileView](issues/archive/0216-lists-at-scale-tileview.md)).
The app's items and selection are the model; one function says what each item's tile shows.

- **`TileView(items: List<T>, key: (T) -> Any, selection: Set<Any>, onSelectionChange: (Set<Any>) -> Unit,
  modifier, tileSize = DpSize(112.dp, 112.dp), iconSize = 64.dp, spacing: Dp? = null,
  layout = TileLayout.Tiles, emptyText: String? = null, onActivate: (T) -> Unit = {},
  contextMenuItems: ((T?) -> List<ContextMenuItem>)? = null, state = rememberTileViewState(),
  tile: (T) -> TileContent)`**:
  ```kotlin
  TileView(files, key = { it.path }, selection, { selection = it }, onActivate = { open(it) }) { file ->
      TileContent(file.name, icon = icons[file.kind], detail = file.sizeText)
  }
  ```
- **`TileContent(text, icon: Painter? = null, detail: String? = null, badge: String? = null)`**:
  the name, the icon over it, a dimmer second line and a small text at the top right. `tile` isn't
  `@Composable`: Raven calls it while painting, for the tiles in view, reading the latest `items`.
  Painters are made in composition beforehand, as for `TreeView`'s `itemIcon`. The tint, the
  icon's corner radius and the name's colour stay the theme's.
- **`TileLayout.Tiles`** is the grid; **`TileLayout.Rows`** one item a line, as wide as the view,
  the icon on the left. It and `spacing` (null: Raven's) go through `Rwidget_set_attribute`, as
  Raven has no C setter for them.
- **Selection** is a controlled set of keys, as `TreeView`'s, so it survives the items being
  reordered: the user's change (a click, Ctrl or Shift and a click, a rubber band, Ctrl + A, a right
  click selecting first) calls `onSelectionChange`, and one the app doesn't take reverts. Raven
  always selects several, so there is no `multiSelect`.
- **Changes**: the same number of items redraws the tiles (`Rtile_view_refresh`); a new number gives
  them again (`Rtile_view_set_items`), selecting the app's keys again as Raven clears its selection.
- `onActivate` gets a tile double-clicked or Enter pressed on it; `contextMenuItems`, given the
  tile right-clicked or null for the empty space, lists the menu opened at the pointer.
- **`TileViewState`** (`rememberTileViewState()`) has only `suspend revealItem(index)`
  (`Rtile_view_scroll_to`); Raven can't report the position, so it isn't saveable.
- **Not yet**: dragging tiles out and the drop highlight (with drags inside the app), and
  `Rtile_view_get_item_at`, which only drops need.
- **Built over** ui's `TileViewItem` handler, which fills Raven's `RTileItem` (its texts live until
  the next tile is asked for) and calls `addViewer` on each icon, so an icon still loading redraws
  the view. The selection is a controlled set of indices in ui, which `TileView` maps to and from
  keys. `spacing = null` sets Raven's 8 dp. Tests read a tile with ui's `readTile`, which calls
  the same C callback Raven calls.
- The XML translator maps `<TileView>`'s attributes onto the parameters (`TileWidth` and
  `TileHeight` to `tileSize`, Raven's 112 dp for the one not written, `IconSize`, `Spacing`,
  `Layout`, `EmptyText`), hoists the selection, and leaves a TODO for the items, which the app
  gives. `DragType`, `IconWidth` and `HeaderHeight` are warnings.

### TreeView expansion (phase 5)

From phase 5 `TreeView`'s expansion is the app's state, over Raven change 14, an expand callback
([Lists at scale: TreeView expansion and item operations](issues/archive/0217-lists-at-scale-treeview-expansion-and-item-operations.md)).

- **`expanded: Set<Any>` and `onExpandedChange: (Set<Any>) -> Unit`**, the keys of the open items,
  controlled as `selection` is: the user's change (the arrow, a double click, Left and Right, the
  ancestors a selection opens) calls `onExpandedChange`, and one the app doesn't take reverts. They
  replace `initiallyExpanded`. An app that doesn't care holds
  `var expanded by rememberSaveable { mutableStateOf(setOf<Any>()) }`, which keeps it saveable.
  A collapse that moves the selection to the collapsed item calls `onSelectionChange` too.
- **Children asked for lazily**: `children(item)` is asked for only for the items shown (the roots
  and the children of open items) and one level below them, so their arrows show. A file tree lists
  a folder only once its parent is open. Raven items already added stay when a branch closes.
- **`TreeViewState`** (`rememberTreeViewState()`, the `state` parameter) has only
  `suspend revealItem(key)`: an item inside a closed branch calls `onExpandedChange` with its
  ancestors added and is scrolled to once they are open; a shown one is scrolled to at once
  (`Rtree_view_scroll_to_item`). It isn't saveable.
- **Item operations**: a tab is renamed through `Tab(title)`, as Raven reads its slot's title when it
  paints; the selected item is already controlled; the item at a point (`Rtree_view_get_item_at`)
  waits for drags inside the app, its only use.
- **The signature** from phase 5: `TreeView(roots, children, itemText, key, selection,
  onSelectionChange, expanded, onExpandedChange, multiSelect = false, onActivate, contextMenuItems,
  itemIcon, modifier, state = rememberTreeViewState())`. `expanded` and `onExpandedChange` are
  required, as a default that refuses every change would leave the arrows dead.
- **Built over** ui's `TreeViewExpansion`, a controlled set of item handles, and
  `TreeViewExpandedChanged`, over change 14. The composed set is resolved to handles as it is
  applied, after the items new to the tree are added (a deferred `bind`), so an item restored open
  opens once it is there. `onExpandedChange` is given what Raven shows now, plus the keys of the set
  that have no items yet, so the two branches a selection opens arrive as one set.
- **`revealItem`** finds the item by searching the data (`children` asked along the way), and is
  scrolled to on the composition after `onExpandedChange`, once only.
- The XML translator maps `<TreeView>` and its nested `<Item Text>`s, each known by its place
  (`"0"`, `"0.1"`), with maps of the texts and the children. Its `Expanded="true"` items give the
  initial `expanded` set, the selection and the expansion are hoisted state, and `Icon` is a
  warning, as an icon is a painter given through `itemIcon`.

### Pagers (phase 5)

`HorizontalPager` and `VerticalPager` show one page at a time over Raven's Carousel, named and
shaped after Compose Foundation's pagers, with Raven's dots, arrows, loop and autoplay as parameters
([Overlays and pagers: Carousel](issues/archive/0242-overlays-and-pagers-carousel.md)).

- **`HorizontalPager(state: PagerState, modifier = Modifier, loop = false, indicators = true,
  arrows = true, autoplay: Duration? = null, key: ((page: Int) -> Any)? = null,
  beyondViewportPageCount: Int = 0, content: @Composable (page: Int) -> Unit)`**, and
  `VerticalPager` with the same parameters (`Rcarousel_set_orientation`). Raven swipes the pages
  with the pointer, a finger or a trackpad, and goes to one with the keys, a dot, an arrow or the
  wheel. `indicators` are the dots and `arrows` the buttons shown under the pointer, both on by
  default as in Raven; `loop` lets the user and the autoplay go from the last page to the first.
- **Lazy pages**: every page is a Raven child, an empty Box, so the dots and swipes are Raven's;
  `content(page)` is composed only for the current page ±1 plus `beyondViewportPageCount` on each
  side, since Raven shows the neighbour from a swipe's first move. Raven's page change comes before
  the frame's recomposition, so a jump shows its page in that frame. A page leaving the window is
  disposed; its `rememberSaveable` is kept under `key` (its index without one). An empty page's Box
  keeps its page's last size, or the average, so the pager's size holds. A change of `pageCount`
  adds or removes pages. One widget and one dot per page: for many pages, turn `indicators` off
  ([Lists at scale, continued: lazy pages](issues/archive/0294-lists-at-scale-continued-lazy-pages.md)).
- **`autoplay`** is Raven's timer (`Rcarousel_set_autoplay`): it waits while the pointer is on the
  pager, while the pages are dragged and while the keyboard is in it, and starts again after the
  user picks a page. `null` is never.
- **`PagerState`** (`rememberPagerState(initialPage = 0) { pageCount }`, saveable) has only
  `currentPage`, `pageCount`, `suspend scrollToPage(page)` and `suspend animateScrollToPage(page)`
  (`Rcarousel_set_page`, gliding or not). `currentPage` follows Raven's page changed callback (the
  user, the autoplay); it is the pager's position, not a choice the app accepts. The two moves clamp
  to the pages, as Compose's do: `loop` doesn't make them wrap.
- Tests drive a pager through its `PagerState` and the keys and clicks the harness already has
  (the arrows, Home and End, a dot).
- **Built**: the pagers and `PagerState` are in `raven.compose.foundation.pager`, as Compose's.
  Each page is in an internal Box the size of the pager. A page asked for before Raven has it
  (`initialPage`, a restored page, a move before the pages are composed) is shown as the frame
  settles, once the page is there; it is clamped to `pageCount` first, so an `initialPage` past
  the pages shows the last. When pages go, Raven keeps the page shown or clamps it, and the state
  reads it as the frame settles. `autoplay` is given in seconds; Raven takes 50 ms at least. One
  state can pass from one pager to another put in its place (`samples/carousel` swaps
  `HorizontalPager` for `VerticalPager`): the new one takes the state as the frame settles, once the
  old one has let it go. A state given to two pagers at once logs an error, once.
- The XML translator turns `<Carousel>` into `HorizontalPager` or `VerticalPager` by its
  `Orientation`, over a hoisted `rememberPagerState` with `Page` as `initialPage`, and `Loop`,
  `Autoplay` (as `.seconds`), `Indicators` and `Arrows` as their parameters. Each child element is
  a page, chosen by a `when (page)`; `OnChanged` is a warning pointing at `currentPage`.

- **Lazy pages** (as built, [Pagers: lazy pages](issues/archive/0345-pagers-lazy-pages.md)): every page is an empty
  Box in the Carousel, its content composed only for the current page and one on each side, plus
  `beyondViewportPageCount` (both ways round with `loop`). `key: ((page: Int) -> Any)?` names each
  page (its index without one); a page leaving the window is disposed, its `rememberSaveable` kept
  under its key. An empty page's Box takes the size its page last had, or the average of those
  measured, so a pager sized by its pages keeps its size.
### Snackbars (phase 5)

Short messages over the content, shown through Material 3's `SnackbarHost` and `SnackbarHostState`
over Raven's Toast, with Raven's kinds, and stacking when asked, over Raven change 15 ([Overlays and pagers: Toast](issues/archive/0243-overlays-and-pagers-toast.md)).

- **`SnackbarHost(hostState: SnackbarHostState, modifier = Modifier, maxVisible = 1)`** is a Toast
  the app places where the messages should appear, as Raven's Toast is placed in an Overlay:
  `Box { content; SnackbarHost(state, Modifier.align(Alignment.BottomCenter).padding(16.dp)) }`.
  With `maxVisible = 1` the messages wait their turn (`R_TOAST_SEQUENCE`), as Material's do; above
  1 they stack (`R_TOAST_STACK`, `Rtoast_set_max_visible`), the newest at the bottom, so a host at
  the bottom grows upwards. Raven's replace mode isn't used: cancelling the earlier call does it.
- **`SnackbarHostState`** (`remember { SnackbarHostState() }`) has only
  `suspend showSnackbar(message: String, actionLabel: String? = null, kind: SnackbarKind =
  SnackbarKind.Info, duration: SnackbarDuration = if (actionLabel == null) Short else Indefinite):
  SnackbarResult`. It returns `ActionPerformed` when the message's button is clicked and `Dismissed`
  when it times out or is cleared. Cancelling the calling coroutine hides the message, or takes it
  out of the queue if it waits (`Rtoast_hide_message`).
- **`SnackbarKind`**: `Info`, `Success`, `Warning`, `Error` (`RToastKind`), coloured as Raven colours
  them. **`SnackbarDuration`**: `Short` (4 s), `Long` (10 s), `Indefinite`.
- No `currentSnackbarData` (ambiguous once messages stack), no `withDismissAction` (Raven's messages
  have only their one button), and no `snackbar` slot (Raven draws the messages).
- Tests are headless: a message timing out, its action, queuing, a stack of three, cancelling, and
  the kinds. There is no sample: no example shows a Toast alone.
- **Built**: in `raven.compose.foundation`, over ui's `ToastMessageEnded` (change 15's callback).
  Each call is a request: shown at once with `Rtoast_show_message`, its button set just before
  (each message keeps its own), and resumed by the message's end. A call made while no host shows
  the state waits for one; a host that leaves takes its messages with it, and the next host shows
  them again. A state given to two hosts at once logs an error.
- The XML translator turns `<Toast>` into a `SnackbarHost` at its place, with a remembered
  `SnackbarHostState` and a comment where the app's code shows its messages. `Queue="Stack"`
  gives `maxVisible` (its `MaxVisible`, 3 by default); `Queue="Replace"` is a warning. A `Text`
  written in the XML becomes a `LaunchedEffect` showing it, with its `Kind`, `ActionText` and
  `Duration` (4 s unless written, as Raven shows it, button or not).

### Charts (phase 5)

One composable per kind over Raven's Plot and Chart, their data compared and handed to Raven only
when it changes; Raven keeps drawing, pan and zoom, the legend and the glides ([Charts: one model for Plot and Chart](issues/archive/0245-charts-one-model-for-plot-and-chart.md), from
[Charts: how Compose chart libraries shape their APIs](issues/archive/0244-charts-how-compose-chart-libraries-shape-their-apis.md)).

- **`Plot(modifier, state = rememberPlotState(), title = "", xAxis = PlotAxis(), yAxis = PlotAxis(),
  x2Axis = PlotAxis(), y2Axis = PlotAxis(), legend = PlotLegend.TopRight, crosshair, mouseText,
  tooltips) { ... }`**, the helpers at Raven's defaults. The block declares:
  - **`series(key, y: DoubleArray, x: DoubleArray? = null, name = "", color = Color.Unspecified,
    line = PlotLine.Solid, lineWidth = 1.5f, marker = PlotMarker.None, markerSize = 6f,
    markerFilled = true, step = false, fillOpacity = 0f, axes = PlotAxes.XY)`**: the points of a
    series, `x` null for 0, 1, 2...; NaN leaves a gap. The arrays are compared by reference and
    given to Raven (`Rplot_set_series_data`, which copies them) only when they change, so live data
    is a new array each update and a million points are handed over once. Keys keep a series
    across recompositions as Raven's indices shift. An unspecified colour is Raven's palette;
    `PlotLine.None` is a scatter; `axes` puts a series on X2 or Y2.
  - **`dragLine(key, axis, value: Double, onValueChange: (Double) -> Unit, label = "", color =
    Color.Unspecified)`**: a line the user drags along an axis, controlled as `Slider` is.
- **`PlotAxis(label = "", scale = PlotScale.Linear, linearThreshold = 1.0, format = "%g", range:
  ClosedFloatingPointRange<Double>? = null, grid = true, inverted = false, locked = false)`**:
  `scale` is linear, log or symlog; `format` is Raven's printf; `range = null` fits the data
  (`auto_fit`), and a range is applied when it changes. The second axes show only when a series or
  a drag line uses them.
- **`PlotState`** (`rememberPlotState()`): the view stays Raven's (drag, wheel, pinch, double
  click to fit). The state exposes each axis's visible range as observable state, read on Raven's
  view callback, with `fit()` and `setRange(axis, range)`.
- **The legend** is Raven's, at one of its nine positions or `Hidden`; a click on a series toggles
  it, Raven's own unless the series' visibility is controlled (below).
- **Live data** ([Widget extras: Plot extras](issues/archive/0303-widget-extras-plot-extras.md)): `PlotSeriesData(maxPoints = 0)`, a remembered holder with
  `append(y, x?)`, `appendAll(ys, xs?)` and `clear()`, used through `series(key, data:
  PlotSeriesData, …)`. Only what was appended since the last frame reaches Raven
  (`Rplot_append_series_data`), and `maxPoints` keeps a rolling window
  (`Rplot_set_series_max_points`). The array form stays for data replaced whole.
- **Series visibility, optionally controlled** ([change 31](#11-required-raven-changes)):
  `series(…, visible: Boolean? = null)` and `Plot(onSeriesVisibleChange: (key: Any, visible:
  Boolean) -> Unit)`. `null` leaves the toggling to Raven; with a value, a click in the legend calls
  `onSeriesVisibleChange`, and a toggle the app doesn't take reverts. *As built*
  ([Plot: PlotSeriesData and controlled series visibility](issues/archive/0384-plot-plotseriesdata-and-controlled-series-visibility.md)): a
  `PlotSeriesData`'s points all have x or none does; it counts what was ever appended, and a plot
  sends what it hasn't sent (`Rplot_append_series_data`), or all of it after a `clear()` or a trim
  past what it sent. `rememberPlotSeriesData(maxPoints)` remembers one. The legend's toggle reaches
  the app, and a controlled series' value is put back on Raven at once, the app's recomposition
  then applying what it took (Raven's setter reports nothing).
- **`PieChart(slices: List<PieSlice>, modifier, selectedSlice: Int? = null, onSelectedSliceChange:
  (Int?) -> Unit = {}, hole = 0f, centerText: String? = null, centerCaption: String? = null, title
  = "", format = "%g", legend = true)`**, `PieSlice(label, value, color = Color.Unspecified)`: a
  `hole` from 0.2 to 0.9 makes Raven's donut, and a null `centerText` shows the total. The selected
  slice is controlled, as `ListView`'s selection is.
- **`Gauge(value: Double, modifier, range = 0.0..100.0, bands: List<GaugeBand> = emptyList(),
  title = "", format = "%g", color = Color.Unspecified)`**, `GaugeBand(from, to, color =
  Color.Unspecified)` (unspecified: success, warning and danger in turn).
- **`Heatmap(values: List<DoubleArray>, modifier, rowLabels: List<String> = emptyList(),
  columnLabels: List<String> = emptyList(), colorScale: Pair<Color, Color>? = null, range = null,
  onCellClick: (row: Int, column: Int, value: Double) -> Unit = { _, _, _ -> }, title = "", format =
  "%g")`**: rows of values, NaN an empty cell; the click is an event.
- **`Sparkline(values: DoubleArray, modifier, range = null, fill = false, lastPointMarker = false,
  color = Color.Unspecified, format = "%g")`**: `format` writes the value under the pointer, as
  the `charts` example's tiles have it.
- The four Chart composables share one node over Raven's Chart, its kind set by the composable.
  Their lists are compared by value, each item given to Raven by index (`Rchart_set_slice_value`,
  `Rchart_set_cell`); value changes glide as Raven makes them.
- **Built (Plot)**: in foundation's `Plot.kt`, with `PlotAxisId` (X, Y, X2, Y2) naming one axis for
  `dragLine` and `PlotState`. The style defaults are Raven's (`lineWidth = 1.75f`, `markerSize =
  4f`; the second axes without grids). A mirror keeps Raven's series and drag lines by key: from
  the first out of place they are removed and added again (their data set again), and a drag
  line whose axis or label changes is made again, as Raven can't change either. A colour going
  back to unspecified keeps the last one. The drag lines' values are a controlled list in ui
  (`PlotDragLineValues`), resolved after the mirror syncs; `PlotState` reads the four ranges as
  each frame settles and on the view callback, and a move asked for before the plot is shown is
  made once it is.
- **Built (Chart)**: in foundation's `Chart.kt`, over `ChartSelection`, `ChartSliceClicked` and
  `ChartCellClicked` in ui. The four composables are four descriptors of the one Chart widget, each
  setting its kind; `hole` going to 0 or from it turns the same node between pie and donut, its
  slices kept. Slices change in place by index, those past the end removed or added; bands are
  cleared and added again when they change; the heatmap's cells are set one by one while its size
  stays (a short row ends in empty cells) and as a grid when it changes; a sparkline's values are
  set again only when they differ. An unspecified colour gives Raven's own back (an alpha of 0);
  `colorScale` going back to null keeps the last, as Raven has no way back. The values are
  validated as Raven validates them: a slice 0 or more, a gauge's range upwards, a hole from 0.2
  to 0.9 or 0, the selection one of the slices.
- Tests check what reached Raven through its getters, and send the user's slice and cell clicks and
  drag line moves as Raven's callbacks; no new harness API.
- The XML translator turns `<Plot>` with `<Series>`, `<Scatter>` and `<DragLine>` into `Plot { }`
  (a remembered value for each drag line), and `<Chart Kind=...>` into its composable, its
  `<Slice>`, `<Band>` and `<Row>` children into lists. A pie's selection is hoisted state (from
  `Selected`), so a click selects as it does in Raven; a `Donut` without `Hole` has Raven's 0.62;
  a sparkline's fill and marker are on unless written off, as Raven has them.

### PdfView (phase 5)

The pages of a PDF document over Raven's PdfView, drawn by PDFium when it is installed, with a
`PdfViewState` as the pagers have, over Raven change 16 ([Documents: PdfView](issues/archive/0247-documents-pdfview.md)). Printing and writing PDF documents
are decided with batch ten.

- **`PdfView(source: PdfSource?, modifier = Modifier, state = rememberPdfViewState(), password:
  String? = null)`**: `PdfSource.File(path)` or `PdfSource.Bytes(ByteArray)` (`Rpdf_view_load_file`,
  `_load_memory`); a `Res` file comes in through its path or its bytes. A changed source reloads,
  a file compared by value and bytes by reference; `null` shows no document. Raven scrolls, zooms
  (Ctrl + wheel, the keys, a pinch) and drags the pages itself.
- **`PdfViewState`** (`rememberPdfViewState(initialPage = 0, fit = PdfFit.Width, zoom = 1f)`,
  saveable): observable `currentPage` (Raven's page callback), `pageCount`, `title` and `status`;
  `suspend scrollToPage(page)`; `fit` (`Width`, `Page`, `None`) and `zoom`, observable and set by
  the app, setting a zoom making the fit `None`, as Raven does; `pageSize(page): DpSize` (points at
  96 logical units per inch); `pageText(page): String`. The page is put back once a document has
  loaded; a different source starts at page 0 and keeps the zoom and the fit.
- **`PdfStatus`**: `None`, `Loaded`, `NeedsPassword`, `Unreadable`, `NoPdfium`. Raven draws its own
  message in the view for the last three; on `NeedsPassword` the app asks the user and passes
  `password`, which reloads.
- **Find** ([change 32](#11-required-raven-changes), [Widget extras: search in a PDF](issues/archive/0304-widget-extras-search-in-a-pdf.md)): `suspend find(query,
  matchCase = false, wholeWord = false)` searches every page through PDFium and scrolls to the first
  match at or after `currentPage`; observable `matchCount` and `currentMatch` (-1 for none);
  `suspend nextMatch()` and `previousMatch()`, wrapping round; `clearFind()`. Raven highlights the
  matches in theme colours, the current one stronger. The app owns the field and the keys; the query
  isn't saved, and a new source clears the matches. *As built* ([PdfView: find](issues/archive/0387-pdfview-find.md)):
  without a loaded document `find` clears; `samples/pdf` has a find row (a field searching as it is
  typed, "2 of 5 matches", Previous match and Next match).
- **Links, outline, page labels and metadata** ([change 33](#11-required-raven-changes), [Widget extras: links, outline and labels in a PDF](issues/archive/0381-widget-extras-links-outline-and-labels-in-a-pdf.md)):
  a click on a link inside the document is followed by Raven to its exact spot; a web or mail link
  goes to `PdfView(onLinkClick: ((String) -> Unit)? = null)`, `null` opening it through
  `LocalUriHandler`, as `MarkdownText` does. `outline: List<PdfOutlineItem>` (`title`, `page`,
  `children`) with `suspend scrollTo(item)`; `pageLabel(page)`, falling back to the page number;
  observable `metadata: PdfMetadata(author, subject, keywords, creator, producer, created: Instant?,
  modified: Instant?)`. *As built* ([PdfView: links, outline, page labels and metadata](issues/archive/0390-pdfview-links-outline-page-labels-and-metadata.md)):
  Raven's link callback is always set, so `onLinkClick` or, without it, `LocalUriHandler` (http,
  https and mailto only) decides; the dates are `kotlin.time.Instant`s (what kotlinx-datetime 0.8
  uses), parsed from the PDF form with its optional tail and offset. The manual is written by
  `tools/pdf-manual.py` (the repository's own fixture writer, not a word processor) into
  `samples/pdf` and the tests; verified with PDFium.
- Tests are headless: the `NoPdfium` status always; the tests of a loaded document return early,
  saying so, when `Rpdf_is_available()` is false, as Raven's `test_pdf` skips.
- The XML translator turns `<PdfView Source Fit Zoom Page Password>` into
  `PdfView(PdfSource.File(...), password = ..., state = rememberPdfViewState(...))`, its `Page`
  counted from 1 there and from 0 in the state.
- The `pdf` port writes, saves and prints its invoice, so it is batch ten's.
- **Built**: in foundation's `PdfView.kt`, over ui's `PdfPageChanged` and `PdfZoomChanged`. The
  state reads Raven's page, zoom and fit as each frame settles, and takes the user's from the
  callbacks; a fit the app sets gives its zoom once Raven has laid it out, a frame later, as
  Raven reports none of the app's own. A state held by a second view logs an error, as the scroll
  states do, and isn't loaded into it. A changed source or password loads again; a reload of the
  same source (a password given) keeps the page. `Rpdf_view_load_memory` takes its bytes as a
  pointer (`noStringConversion` in `raven.def`), its password a C string too.
- Tests: `PdfViewTest` with two small documents, the second encrypted (RC4 40-bit, password
  `secret`), written by `compose/tools/pdf-fixtures.py`. A document Raven can't read logs Raven's
  error, which the test takes with the test scope's internal `takeRavenErrors()`.

### DiffView (phase 5)

Two texts, two files or a patch compared over Raven's DiffView, with a `DiffViewState` for moving
between the changes ([Documents: DiffView](issues/archive/0248-documents-diffview.md)).

- **`DiffView(content: DiffContent, modifier = Modifier, state = rememberDiffViewState(), mode =
  DiffMode.Unified, context = 3, whitespace = DiffWhitespace.None, ignoreCase = false, wordDiff =
  true, lineNumbers = true, language: String? = null, annotations: List<DiffAnnotation> =
  emptyList(), onLineClick: (side: DiffSide, line: Int, inGutter: Boolean) -> Unit = { _, _, _ ->
  })`**. `DiffContent.Texts(left, right, leftName = "", rightName = "")`, `.Files(leftPath,
  rightPath, leftName = "", rightName = "")` (the paths as names unless names are given, as the
  `diff_view` example gives them) or `.Patch(text)` (a unified diff: `git diff`, `diff -u`, each
  file under its names); a changed content, compared by value, compares again. `context = -1`
  shows every line; `whitespace` is `None`, `Trailing` or `All`; a null `language` is guessed from
  the names. Raven folds the unchanged lines and opens a fold when it is clicked.
- **`annotations`**, `DiffAnnotation(side, line, text)`: notes under lines, the app's; a change of
  the list clears Raven's and adds them again.
- **`DiffViewState`** (`rememberDiffViewState()`): observable `changeCount` and `currentChange`,
  `goToChange(change)`, `nextChange()`, `previousChange()`, and `selectedText`. `currentChange`
  follows these moves and each new comparison, not the user's scrolling, which Raven doesn't
  report. Raven's rows (folds expanded by the app, scrolling to a row) aren't bound.
- **`unifiedDiff(left, right, leftName = "", rightName = "", context = 3, whitespace, ignoreCase):
  String`** and **`countChanges(left, right, whitespace, ignoreCase): Int`** (`Rdiff_unified`,
  `Rdiff_count_changes`), for a patch without a view.
- Tests are headless and send line clicks as Raven's callback; no new harness API.
- The XML translator turns `<DiffView>` into `DiffView(...)`: `LeftSource`/`RightSource` as
  `DiffContent.Files`, `<Left>`/`<Right>` as `.Texts`, `<Patch>` as `.Patch`. `PatchSource`, a
  file, becomes an empty `.Patch` with a TODO and a warning, as the app reads the file.
- **Built**: in foundation's `DiffView.kt`, over ui's `DiffLineClicked`. The flags are set before
  the content, then the names, then the texts, the files or the patch; the state reads the count
  and the current change after each comparison and as each frame settles, so F7 and Shift + F7 are
  followed. A state held by a second view logs an error. `unifiedDiff`'s empty names are Raven's
  "a" and "b".

### WebView (phase 5)

Web pages shown by the system's engine (WKWebView, WebView2) over Raven's SystemWebView, with one
`WebViewState` for what is observed and the commands ([The web: SystemWebView](issues/archive/0249-the-web-systemwebview.md), from [The web: how Compose web views shape their APIs](issues/archive/0246-the-web-how-compose-web-views-shape-their-apis.md)).

- **`WebView(state: WebViewState, modifier = Modifier, onMessage: (String) -> Unit = {})`**. Raven
  keeps a native view over the widget, following its place, size and visibility, clipped to a
  scroll box. `onMessage` receives what the page sends with `window.raven.postMessage(value)`: a
  string as it was sent, anything else as JSON. Every page the view shows can send one: check it as
  any input.
- **`WebViewState`** (`rememberWebViewState(url)`, `rememberWebViewStateWithHtml(html, baseUrl)`):
  observable `url`, `title`, `isLoading`, `error`, `canGoBack` and `canGoForward`, read again on each
  of Raven's events (which carry nothing); and the commands `loadUrl`, `loadHtml(html, baseUrl)`,
  `loadFile(path)`, `reload`, `stop`, `goBack`, `goForward`, and `suspend
  evaluateJavaScript(script): String`, the JSON of the script's last value (a promise awaited),
  throwing `WebViewScriptException(message)` with Raven's error. The URL isn't a controlled
  parameter: the state loads it, and follows the page.
- **No progress**: `isLoading` only, as Raven reports.
- **Where the system has no engine** (Linux, headless runs, Windows without WebView2's runtime) the
  same composable shows Raven's message, `url` keeps what it was given and scripts throw;
  `WebView.isSupported` tells which.
- **Raven draws over the view** ([change 36](#11-required-raven-changes)): menus, popups and
  tooltips that cross it are cut out of the native view as rectangles, so they show over the page.
- **Calls from the page** ([change 34](#11-required-raven-changes)): the page awaits
  `window.raven.call(name, value)`; `rememberWebViewBridge { on("name") { value: String -> "reply" } }`,
  passed as `WebView(…, bridge)`, answers it with suspend handlers run in the view's composition
  scope. A throw rejects with its message, an unknown name with "no handler for name"; strings both
  ways.
- **`onNavigate: (WebNavigation) -> Boolean = { true }`** ([change 35](#11-required-raven-changes)),
  `WebNavigation(url, isNewWindow)`: the page's own main-frame navigations, allowed or refused; the
  app's loads aren't asked.
- **`WebViewState.nativeHandle: COpaquePointer?`**: the `WKWebView*` or `ICoreWebView2Controller*`,
  null without one. Not bound: the back key. Designed in [Widget extras: web view extras](issues/archive/0305-widget-extras-web-view-extras.md).
  *As built* ([WebView: bridge, onNavigate and nativeHandle](issues/archive/0397-webview-bridge-onnavigate-and-nativehandle.md)): the
  parameters are `WebView(state, modifier, bridge, onNavigate, onMessage)`, `onMessage` kept last
  for the trailing lambda; ui gains `WebViewCall` and `WebViewNavigation` (and `onWebViewCall`,
  `onWebViewNavigation` for the tests). A handler cancelled by the view leaving rejects the call
  with "cancelled" while the view is still there; the native handle on Windows is Raven's
  `ICoreWebView2*`. `samples/web-view` gains a More menu crossing the page, a bridge page of its
  own whose button awaits `raven.call("pickColor")` (answered with the picker's colour), and links
  to the web opened in the browser.
- Tests are headless: the unsupported path's state and scripts, and Raven's events and messages sent
  as its callbacks; no new harness API.
- The XML translator turns `<SystemWebView>` into `WebView(rememberWebViewState...)` from its
  source, URL or HTML, with a comment where the app handles the page's messages.
- **Built**: in foundation's `WebView.kt`, over ui's `WebViewChanged` and `WebViewMessage`. A load
  asked for before the view is there waits for it. `evaluateJavaScript` gives Raven a number, not
  a reference: an answer after its coroutine was cancelled finds nothing, and the scripts of a
  view that goes (Raven forgets them) throw. The tests send Raven's event and message callbacks
  through ui's internal `onWebViewEvent`, `onWebViewMessage` and `RavenNode.callbackUserData`, the
  only way to call them headless. A `Source` in the XML becomes `loadFile` of the path as written,
  which the app resolves from its own folder, where Raven resolves it from the XML file's.

### Maps (phase 5)

`compose-raven-map` holds two maps over two Raven widgets: `MapView` over upstream's raster
MapView, which landed in Raven first and so keeps the name, and `VectorMapView` over the fork's
vector map ([Maps: raster tiles beside the vector map](issues/archive/0250-maps-raster-tiles-beside-the-vector-map.md)). They share a vocabulary (a camera of latitude, longitude and zoom, and a
`TileSource` by z/x/y), not a widget.

- **`TileSource`** (`suspend tile(z, x, y): ByteArray?`, `minZoom`, `maxZoom`): the bytes of a
  tile in its map's format, vector tiles for `VectorMapView` and PNG or JPEG for `MapView`; null
  where there is none, a throw to be asked again later. Called on `Dispatchers.Default` and
  cancelled when the map no longer needs the tile. **`TileSource.files(pathTemplate)`** has Raven
  read the tiles from files (`Rmap_view_set_tile_path`, `Rvector_map_set_tile_path`), for either map.
  A relative template is in the application's resource root, as `painterResource`'s paths are, and
  an absolute one is used as written.
- **`MapStyle.files(style, source = null, sprite = null)`** reads a style from the application's
  files: embedded first (`registerResource`), then in the resource root. `sprite` is a base path,
  `sprite@2x.json` and `.png` read first, else `.json` and `.png`; the style's own `"sprite"` URL
  is not followed. A file that can't be read throws. Remembered by the caller, since a new
  `MapStyle` is applied again and forgets the tiles.
- **`MapView(tiles: TileSource, modifier = Modifier, state = rememberMapViewState(latitude,
  longitude, zoom), markers: List<MapMarker> = emptyList(), onMarkerClick: (key: Any) -> Unit = {},
  attribution: String? = null, zoomRange = 0.0..19.0, tileSize = 256, cacheSize)`** over
  `Rmap_view_*`. **`MapViewState`**: `latitude`, `longitude` and `zoom`, written by the app and by
  the user's drags, wheel and pinches (Raven's view callback); `suspend animateTo(latitude,
  longitude, zoom)` (`Rmap_view_animate_to`, returning when the flight ends); `latLonToScreen`,
  `screenToLatLon` and `cacheUsage()`. **`MapMarker(key, latitude, longitude, label = "", color =
  Color.Unspecified)`**: a changed list moves, relabels, adds or removes markers by key.
- **`VectorMapView(style: MapStyle, tiles: TileSource, modifier, state =
  rememberVectorMapViewState(...), markers, onMarkerClick, attribution, zoomRange, capacity)`** with
  `VectorMapViewState` (`latitude`, `longitude`, `zoom`, `animateTo`, `latLonToScreen`,
  `screenToLatLon`, `cacheUsage()`, `stats()`): what `compose-raven-map` called `MapView` until
  phase 5, renamed. `MapStyle` keeps its name: only the vector map has a style. What it lacked
  beside `MapView` was ported to Raven's vector map and bound in the same shape in
  [Vector map: features from upstream's MapView](issues/archive/0271-vector-map-features-from-upstreams-mapview.md);
  a tile size (a style's zooms are written for 512 units) and a byte budget for the cache (the
  tile count stands for it) weren't.
- Tests are headless: tiles from a Kotlin `TileSource`, marker clicks and view changes sent as
  Raven's callbacks; no new harness API.
- The XML translator turns `<MapView>` (`<Map>`, `<TileMap>`) and its `<Marker>` children into
  `MapView(...)` and a list of markers keyed by their order. `<VectorMap>` becomes
  `VectorMapView(...)`: `Style`, `Source` and `Sprite` a remembered `MapStyle.files(...)`, `TilePath`
  with `MinTileZoom` and `MaxTileZoom` a `TileSource.files(...)`, and the camera, markers,
  attribution and zoom range as for `<MapView>`. Without a `Style` it writes a TODO and an empty
  style, and warns ([Vector map: XML](issues/archive/0314-vector-map-xml.md)).
- **Built (MapView)**: in `compose-raven-map`'s `MapView.kt`, over ui's `MapViewChanged` and
  `MapMarkerClicked`, with `TileSource` and the loader both maps share in `Tiles.kt`.
  `animateTo` waits for Raven's view callback, which comes as a flight lands (at once with
  animations off) or as the user takes the map elsewhere. `latLonToScreen` gives an `Offset` and
  `screenToLatLon` a `LatLon(latitude, longitude)`, null before the map is shown. A tile outside
  the source's `minZoom..maxZoom` is answered as none, and so is a null one; a marker whose colour
  goes back to unspecified is made again, as Raven has no way back. `TileSource.files(pathTemplate,
  minZoom, maxZoom)` is Raven's reading for both maps.
  The tests send marker clicks and view changes through ui's internal `onMapMarkerClicked` and
  `onMapViewChanged`, as for the web view. `samples/xml-examples` depends on `compose-raven-map`
  for `examples/map`.
- **Built (VectorMapView's MapView features)**: the two maps share `MapMarker`, `LatLon` and the
  marker mirror in `Markers.kt`, each over its own marker calls; the vector map's clicks come by
  ui's `VectorMapMarkerClicked`. `animateTo` waits for the camera changed event, which comes as a
  flight lands or as the user moves the map; `cacheUsage()` is the stats' memory of the prepared
  tiles. `TileSource.files` sets the tile path and the source's zooms as the tile zoom range.

### Printing and PDF documents (phase 5)

Raven prints PDFs only, so compose-raven prints PDFs and writes them with a builder over
`Rpdf_document_*`; no widget ([Printing and PDF documents: what Kotlin exposes](issues/archive/0252-printing-and-pdf-documents-what-kotlin-exposes.md), from [Printing: Raven's printing and how Kotlin should expose it](issues/archive/0251-printing-ravens-printing-and-how-kotlin-should-expose-it.md)). They live beside `PdfView`.

- **`buildPdf(title = "", author = "", subject = "") { page(width = 595f, height = 842f) { ... } }:
  ByteArray`** runs at once on the UI thread and returns the document's bytes: `PdfSource.Bytes`
  shows them, `printPdf` prints them, a file saves them. There is no document object to close.
  Sizes are points from the page's top-left corner.
- **A page's scope**: `fillColor`, `strokeColor` (`Color`), `lineWidth`; `rect(x, y, width, height,
  radius = 0f, fill = true, stroke = false)`, `ellipse(...)`, `line(x1, y1, x2, y2)`; `font(font:
  PdfFont = PdfFont.Sans, size, bold = false, italic = false)`, `text(x, y, text): Float` and
  `paragraph(x, y, width, text, align = TextAlign.Start): Float` (each giving where it ends),
  `measureText(text)`, `lineHeight`; `image(x, y, width, height, bitmap: ImageBitmap)`; and
  `window(x, y, width, height)`, the current window from Raven's capture. **`PdfFont.Sans`** and
  **`.Mono`** are Raven's; `addFont(bytes): PdfFont` embeds one in the document.
- **`suspend fun printPdf(source: PdfSource, title: String? = null, printer: String? = null, copies
  = 1, dialog = true, output: String? = null, password: String? = null): PrintResult`** over
  `Rpdf_print` and `Rpdf_print_file`, through `awaitNativeDialog`: the system's print dialog (macOS's
  panel, Windows' dialog, Raven's own over CUPS on Linux). Batch 17 makes it return a `PrintResult`
  (below). `dialog = false` prints at once; `output`
  writes the job to a file instead.
- **`PdfViewState.print(title, printer, copies, dialog, output): PrintResult`** prints what a `PdfView`
  shows (`Rpdf_view_print`).
- **`PrintResult`** ([change 38](#11-required-raven-changes), [Widget extras: printing's result](issues/archive/0307-widget-extras-printings-result.md)): `printPdf` and
  `PdfViewState.print` return `Sent` (handed to the print system), `Cancelled` or `Failed(message)`
  (Raven's error detail; `Failed("no document")` with nothing loaded) instead of a `Boolean`.
  *As built* ([Printing: PrintResult](issues/archive/0403-printing-printresult.md)): a sealed interface with `Sent` and
  `Cancelled` data objects, read after each print from `Rpdf_print_get_last_result` and
  `Rerror_get_last` (a failure without a detail says "the document could not be printed").
  `samples/pdf` says how the last print ended beside its find bar: "Sent to the printer", "Printing
  cancelled" or "Couldn't print: …".
- Tests are headless: `buildPdf`'s bytes (`%PDF-`, the pages drawn, their text read back through a
  `PdfView` where PDFium is, returning early without it) and `printPdf` with `dialog = false` to an
  `output` file; no new harness API. Whether Compose keeps drawing behind macOS's print panel is
  checked by hand when it is built.
- **Built**: in foundation's `PdfDocument.kt`. Two changes from the plan:
  - `image` takes straight RGBA pixels with their size, or an image file's bytes decoded by Raven
    (`Rimage_decode`), rather than an `ImageBitmap`: a bitmap is a texture on the GPU, and Raven
    can't read its pixels back.
  - `font` also takes `underline`, as Raven's text styles do.

  Otherwise as planned. `text` gives the x after its widest line and `paragraph` the y under it.
  `window` captures the active window (ui's internal `activeWindow()`, which `awaitNativeDialog`
  uses too). `buildPdf` needs Raven running, as every call does. `Rpdf_print` and
  `Rpdf_document_add_font` take their bytes as pointers (`noStringConversion`). `printPdf` and
  `PdfViewState.print` print with `dialog = false` and an `output` file headless on macOS.

### NodeGraph (phase 5)

Raven's NodeGraph over app-owned lists of nodes and links, the user's edits proposals the app takes,
as `ListView`'s selection is ([Specialist widgets: NodeGraph](issues/archive/0276-specialist-widgets-nodegraph.md)).

- **`NodeGraph(nodes: List<GraphNode>, links: List<GraphLink>, modifier = Modifier, state =
  rememberNodeGraphState(), selection: Set<Any> = emptySet(), onSelectionChange: (Set<Any>) -> Unit
  = {}, onNodeMove: (key: Any, position: Offset) -> Unit = { _, _ -> }, canLink: (from: PinRef, to:
  PinRef) -> Boolean = { _, _ -> true }, onLink: (from: PinRef, to: PinRef) -> Unit = { _, _ -> },
  onUnlink: (GraphLink) -> Unit = {}, onNodeDelete: ((key: Any) -> Unit)? = null, preset =
  NodeGraphPreset.Auto, pinTypes: Map<String, PinType> = emptyMap(), readOnly = false, grid = true,
  flow: Boolean? = null, content: (@Composable (GraphNode) -> Unit)? = null)`**, with the events
  below. `flow` runs the pulses along the links always (true), never (false), or while the pointer
  is over the graph (null, Raven's own, which `Rnode_graph_set_flow_visible` can't give back).
  - **`GraphNode(key, title, position: Offset, inputs: List<GraphPin> = emptyList(), outputs:
    List<GraphPin> = emptyList(), color = Color.Unspecified, icon: Painter? = null, badge: String? =
    null, active = false, deletable = true)`**, positions in canvas units; **`GraphPin(key, label =
    "", type = "", multiple = false)`** (`multiple`: an input taking several links);
    **`GraphLink(from: PinRef, to: PinRef)`**, `PinRef(nodeKey, pinKey)`, a link being its two ends.
    The lists are diffed by key against Raven's nodes, pins and links.
  - **Controlled edits**: a node moved (on release), a link made (`canLink` answering Raven's
    connect callback first), a link removed, a node deleted (the Delete key removes nodes only when
    `onNodeDelete` is given, as in Raven), and the selection, a set of node keys. An edit the app
    doesn't take reverts on the next composition.
  - **`content`**: a node's body, composed in Raven's node content (`Rnode_graph_set_node_content`).
- **Events**: `onNodeActivate(key)` (a double click), `onContextMenu(nodeKey: Any?, position)` (the
  right button, which does nothing without it), `onCanvasActivate(position)` (a double click on the
  empty canvas; without it Raven frames every node), `onWireDrop(from: PinRef, position)` (a wire
  let go on the empty canvas, to add a node linked to it) and `onPinClick(pin: PinRef)`.
- **`NodeGraphState`** (`rememberNodeGraphState()`): the view stays Raven's; `frameAll()`,
  `setView(x, y, zoom)`, `view()` (read when asked: Raven reports no change of view), `toCanvas` and
  `fromCanvas`. Batch 17 ([change 37](#11-required-raven-changes), [Widget extras: NodeGraph's view observed](issues/archive/0306-widget-extras-nodegraphs-view-observed.md)) replaces `view()` and
  `setView` with one observable `var view: NodeGraphView`, written by Raven's callback on the user's
  pans and zooms and set by the app, and `rememberNodeGraphState(center = Offset.Zero, zoom = 1f)`,
  saveable. *As built* ([NodeGraph: view observed](issues/archive/0400-nodegraph-view-observed.md)): `NodeGraphState(center,
  zoom)` too; a state given no view (the canvas origin at 1) starts with the graph's own, read once
  it is laid out, and one given a view, set before it is shown or restored, applies it. Besides
  Raven's callback (ui's `NodeGraphViewChanged`), the state reads the graph's target view each
  frame, so `frameAll()` and Raven's clamping (the zoom stops at 2) show in `view`; the app's own
  changes aren't echoed. `samples/studio` places added nodes at `view.center` and shows the zoom
  ("100%") in its toolbar.
- **Styling**: `preset` (`Auto`, `Modern`, `Blueprint`, `Blender`, `Neon`) and `pinTypes`
  (`PinType(color, shape)`); the finer parts (link shapes, pin sizes, grids, headers) stay with
  Raven's theme styles (`<Style Widget="NodeGraph" Part=...>`).
- **Extras** ([Specialist widgets: NodeGraph extras](issues/archive/0282-specialist-widgets-nodegraph-extras.md)):
  `GraphPin(tag: String? = null, tagLit = false, emphasis = PinEmphasis.Normal)` (a net's name in a
  chip beside the pin, drawn as under the pointer when lit; `Dimmed`, `Normal` or `Highlighted`),
  changed in place; `GraphLink(hidden = false, animateIn = true)`, a link still known by its two
  ends; `GraphNode(badgeColor = Color.Unspecified, animateIn = true)`; and `NodeGraph(pinLabelWidth:
  Dp = Dp.Unspecified)`, Raven's one width for every pin label. Without `animateIn` a new node or
  link shows at once (`Rnode_graph_set_node_shown`, `_set_link_shown`). Raven reports no click on a
  tag, not even as a pin click, so none is offered.
- Tests are headless: the user's edits sent as Raven's callbacks, refused edits reverting; no new
  harness API. The XML translator turns `<NodeGraph>` with `<Type>`, `<Node>`, `<Input>`, `<Output>`
  and `<Link>` into the lists, keyed by name. `studio` is ported with Timeline.
- **Built**: in foundation's `NodeGraph.kt`, over ui's `NodeGraphBinding.kt`. The whole model is
  one controlled value: each check makes Raven's graph the app's, changing only what differs, and
  reads back what the user edits (positions, links, the selection, deleted nodes). A node's body is
  a content node placed in its node by key (a `ChildKind.Placed` widget's `ChildPlacer`); it leaves
  the node before Raven would destroy it, so a refused delete shows it again. The Delete, context,
  canvas and pin-click callbacks are registered only while listened to, since their presence
  changes what Raven does. Pins are named by their keys; a pin's label or type changing makes that
  side's pins from it again, and a colour taken back makes the node again (Raven can't unset it).

### Timeline (phase 5)

Raven's Timeline over app-owned tracks and items, the user's edits controlled as `NodeGraph`'s are,
and its playhead in a `TimelineState`, as a pager's position is ([Specialist widgets: Timeline](issues/archive/0277-specialist-widgets-timeline.md)).

- **`Timeline(tracks: List<TimelineTrack>, modifier = Modifier, state = rememberTimelineState(),
  markers: List<TimelineMarker> = emptyList(), selection: Set<Any> = emptySet(), onSelectionChange:
  (Set<Any>) -> Unit = {}, onItemChange: (key: Any, trackKey: Any?, start: Double, length: Double)
  -> Unit = { _, _, _, _ -> }, onItemDelete: ((key: Any) -> Unit)? = null, onItemActivate: (key:
  Any) -> Unit = {}, duration: Double, frameRate = 24.0, snapping = true, preset =
  TimelinePreset.Auto, headerWidth: Dp? = null, rulerHeight: Dp? = null, trackHeight: Dp? = null)`**.
  - **`TimelineTrack(key, name, color = Color.Unspecified, height = 0f, locked = false, muted =
    false, items: List<TimelineItem>)`**, muted drawn dimmed, what it means the app's;
    **`TimelineItem`**: `Clip(key, start, length, label = "", color = Color.Unspecified)` or
    `Key(key, time)`; **`TimelineMarker(key, time, label = "")`**. Times in seconds; the lists are
    diffed by key against Raven's tracks and items.
  - **Controlled edits**: an item moved or trimmed (once per gesture, on release) calls
    `onItemChange`; the Delete key removes items only when `onItemDelete` is given, as in Raven; the
    selection is a set of item keys. An edit the app doesn't take reverts.
- **`TimelineState`** (`rememberTimelineState(time = 0.0)`): observable `time` (Raven's time
  callback: scrubbed or playing) and `isPlaying`; `play()`, `pause()`, `seek(seconds)`, `loop`; the
  view `setView(start, end)` and `view()`, read when asked (Raven reports no change of view). Raven
  runs the playback.
- The finer parts (clips, keys, the playhead, the ruler) stay with Raven's theme styles, as
  `NodeGraph`'s do.
- Tests are headless: edits and the time sent as Raven's callbacks, refused edits reverting; no new
  harness API. The XML translator turns `<Timeline>` with `<Track>`, `<Clip>`, `<Key>` and `<Marker>`
  into the lists, keyed by their order.
- **Added for `studio`**: `TimelineItem.Key(key, time, label = "", color = Color.Unspecified)` and
  `TimelineMarker(key, time, label = "", color = Color.Unspecified)`, as Raven labels keys and
  colours markers (the example's "Land" key and orange "Act 2").
- **Built**: in foundation's `Timeline.kt`, over ui's `TimelineBinding.kt` and the `WidgetModel`
  `NodeGraph` shares. Raven's changed callback fires as an item is dragged, so the items it names
  are collected and reported once the gesture ends: on the widget's action, which Raven fires once
  per gesture and which every timeline is given (`compose-raven.timeline.gesture`). Nothing is
  synced while a gesture is under way. A marker is moved too, so `onItemChange`'s `trackKey` is
  null for one. Items are keyed across tracks and moved between them in place; tracks out of order
  are made again from the first, with their items. `locked` and `muted` are set when the app's value
  changes: the header's own toggles of them stay Raven's, which reports neither (an action only)
  and has no getter for the lock. `TimelineState` reads the playhead on the time callback and once
  a frame, for the end of playing.

### BlockEditor (phase 5)

Raven's BlockEditor, programs of blocks that snap into each other in the style of Scratch, its
program controlled as text, as `CodeEditor`'s is ([Specialist widgets: BlockEditor](issues/archive/0278-specialist-widgets-blockeditor.md)). Raven reports only that the program changed,
not how, so the program is Raven's saved form rather than lists the app keys.

- **`BlockEditor(program: String, onProgramChange: (String) -> Unit, kinds: List<BlockKind>,
  modifier = Modifier, state = rememberBlockEditorState(), categoryColors: Map<String, Color> =
  emptyMap(), palette = true, onScriptClick: (topBlock: Int) -> Unit = {}, onContextMenu: (block:
  Int?, position: Offset) -> Unit = { _, _ -> })`**. On each change the binding reads
  `Rblock_editor_save` and calls `onProgramChange`; a `program` different from the one shown is
  loaded (`Rblock_editor_load`), so a change the app doesn't take goes back.
- **`BlockKind(name, label, shape: BlockShape, category, slotOptions: Map<Int, List<String>> =
  emptyMap(), visible = true)`**: Raven's label syntax (`%n`, `%s`, `%b`, `%r`, `%m`, `{default}`,
  `|` between a C block's sections: `"repeat %n{10}"`, `"if %b then|else"`); `BlockShape`:
  `Statement`, `Hat`, `Cap`, `C`, `Reporter`, `Boolean`. A changed list adds, relabels or hides kinds
  by name.
- **`BlockEditorState`** (`rememberBlockEditorState()`): `scripts(): List<Block>`, a read-only
  snapshot of the tree from Raven's getters (`Block(id, kind, values, inputs, next, bodies)`), for an
  app that runs the program; `glow(block, on)` for the running blocks; `select`; `setView` and
  `view()`, read when asked.
- A block marked undeletable (`Rblock_editor_set_block_deletable`) isn't bound: it isn't part of the
  saved program.
- Tests are headless: a program loaded and read back, a user's change made through Raven's calls and
  its callback reaching `onProgramChange`, a refused change loaded back, the snapshot, glow, kinds
  added and relabelled; no new harness API. The XML translator turns `<BlockEditor>` with `<Kind>`
  and `<Category>` into `kinds` and `categoryColors`, with a remembered program.
- **Built**: in foundation's `BlockEditor.kt`, over ui's `BlockEditorBinding.kt`. The program is a
  controlled value whose getter is `Rblock_editor_save` and setter `Rblock_editor_load`; Raven
  reports a change once per edit (a drop, a field closed, a deletion), and the callback passes the
  saved text on. Kinds are kept by name: added, relabelled, shown and hidden, their slot options
  set when they change; a kind left out of the list leaves the palette, and a new shape or category
  is warned about, as Raven fixes both when a kind is made. A category's colour can't be taken back.
  The state also has `clearSelection()`, and its view is a `BlockEditorView(origin, zoom)`; block
  ids hold until the program is loaded again.

### Tabs and grids (phase 3)

- **`TabView(selectedIndex, onSelectedIndexChange, modifier, documents = false) { Tab(title,
  closable, onClose, icon) { page } }`** puts each `Tab` page in an internal Box, titled through its slot.
  Selection and closing are controlled: Raven's close callback keeps the tab and calls `onClose`.
  Raven closes tabs, and shows icons, only in the documents form.
- **No Switcher**: use `when (page) { }`.
- **`LazyVerticalGrid(columns = GridCells.Fixed(n), minCellSize: DpSize? = null, ...) { items(...) }`**
  uses UniformGrid, and composes every item in phase 3. It has one spacing for both directions.
  `minCellSize` is `Runiform_grid_set_min_cell_size` ([Small port gaps](issues/archive/0107-small-port-gaps.md)).
- **`Grid(columns: List<GridTrack>, rows: List<GridTrack>, modifier, spacing) { }`** uses Raven's
  Grid. `GridTrack` is `Auto` or `Fill(weight)`, and children are placed with `GridScope`'s
  `Modifier.cell(column, row, columnSpan, rowSpan)`.

### Images and resources (phase 3)

- **Resource root**: relative paths resolve against `resources/` next to the executable, which
  `application(resourceRoot = ...)` overrides. `registerResource(path, bytes)` embeds a file
  (`Rfile_register_memory`), and Raven then finds it first everywhere. It may be called before
  `application`: the files are kept for the process and given to each run of Raven as it starts,
  since `Rshutdown` forgets them.
- **`ImageBitmap`** wraps a Raven texture: `ImageBitmap(width, height, rgba)` with
  `update(width, height, rgba)`, which may change its size (`width` and `height` follow) and
  invalidates every `Viewport` showing it, since Raven doesn't redraw for a texture update. `update` is
  called on the UI thread, like the rest of Raven's API; pixels can be computed elsewhere (an app's
  coroutines on `Dispatchers.Default`, in place of Raven's `Rparallel_for`). Its `filterQuality`
  (Compose's `FilterQuality`, settable and a constructor parameter) is the texture's filter, which
  is why it lives on the bitmap and not on `Image`: `None` is nearest, `Low` linear (the default of
  bitmaps made from pixels), `Medium` and `High` mipmapped (`Rtexture_set_filter`); `painterResource`
  images keep Raven's mipmapped default ([Small port gaps](issues/archive/0107-small-port-gaps.md)). Others
  come from `bytes.decodeToImageBitmap()` (Compose Multiplatform's form; mipmapped, as Raven makes
  textures from files, so `Medium`) and `ImageBitmap.fromVulkanImageView(...)`. It lives on the GPU.
  The widgets showing it register with it (`addViewer`, internal API, for `Image`, menu items and
  `Viewport`), and `update` calls `Rwidget_invalidate` on each.
  App-made ones are freed by a `Cleaner` or by `close()`, both of which do nothing once the
  Raven instance that made it has shut down (the host epoch, [section 4](#4-application-host)).
- **`Image(painter, contentDescription, modifier, contentScale = ContentScale.Fit, colorFilter)`**:
  - `painterResource(path)` decodes asynchronously and is cached in the `RavenHost`.
  - `BitmapPainter(image, srcOffset, srcSize)` shows part of an image (a source region).
  - `ContentScale` is `Fit`, `Crop`, `FillBounds` or `None`.
  - `Image(bitmap: ImageBitmap, ...)` is shorthand for a `BitmapPainter` of the whole bitmap.
  - `ColorFilter.tint(color)` tints it: Raven multiplies the pixels by the colour, so a white or
    monochrome icon takes it (Compose's default blend, `SrcIn`, would replace them).
    `ColorFilter.textColor()` (a compose-raven extension,
    `Rimage_set_tint_text`) tints it with the text colour where it sits, so an icon follows the
    theme, a button's content colour or a hover colour without recomposing.
  - `Modifier.clip(RoundedCornerShape(r))` rounds its corners, and is a rounded clip around it as
    on any composable ([Rounded clipping](#rounded-clipping-compose-parity)).
  - Formats are PNG, JPEG, BMP, TGA, GIF and PSD, and SVG, which Raven now rasterises into a
    texture (`Rtexture_create_from_svg`) at the size it is shown.
- **Icons** (`Painter?`): `Item(icon)`, `Tab(icon)`, `TreeView(itemIcon)`, `Window(icon)`, and
  `DrawScope.drawImage(...)`. A menu item's icon is drawn as it is, untinted. A window icon is
  pixels (`Rwindow_set_icon`, Windows and X11), and a texture can't be read back, so it is read
  again from the image file: only a `painterResource` can be one, and another painter logs a
  warning.
- **`Icon(painter, contentDescription, modifier, tint: Color = Color.Unspecified)`** (phase 5), in
  `raven.compose.foundation`, draws a vector or raster icon in one colour, 24 dp by default whatever
  the file's own size. A `painterResource` is drawn as a **mask**: its alpha only, loaded with
  `Rtexture_create_mask_from_file_async` and cached beside the colour texture by path, so the tint
  gives exactly its colour and a two-tone icon's lighter layer stays lighter; another painter is
  multiplied, as `Image`'s tint is. `Unspecified` is the text colour where the icon sits
  (`Rimage_set_tint_text`), so it follows a button's content colour, hover and the disabled fade
  without recomposing; an untinted icon is an `Image`. Raven redraws an SVG at each density and
  `RavenUiScale`, so an icon stays sharp at any size. **Any icon downloaded from
  fonts.google.com/icons** renders correctly (Material Symbols' `0 -960 960 960` viewBox, Material
  Icons' two-tone layers, a grey fill): committed Google fixtures prove it. There is no
  bundled icon set: an app ships the SVG files it downloads
  ([Icons and resources: vector icons](issues/archive/0207-icons-and-resources-vector-icons.md)).
  `ImageVector`, `Icon(imageVector)` and `LocalContentColor` are in
  [Drawing and colour](#drawing-and-colour-compose-parity).

### Generated resources (phase 5)

- **Layout**: an app keeps its files in Compose Multiplatform's `composeResources/`, here
  `src/nativeMain/composeResources/` (the source set holding the code), under `drawable/`, `font/`
  and `files/`, and `values/` for strings. There are no qualifiers but the language
  (`values-<language>/`): an SVG is redrawn at each density already, and dark waits for theming.
- **Strings** (from batch 15): `values/strings.xml` and `values-<language>/strings.xml`, with `<string>`
  and `<plurals>`, give `Res.string.<name>` and `Res.plurals.<name>`. The plugin compiles every
  language into one Raven CSV at build time (`%1$s` as `{0}`, plurals as `key.one`, `key.other` …),
  loaded at startup, so Raven's keyed widgets share it. `stringResource(res, vararg args)` is
  `Rtr`/`Rtr_format`, `pluralStringResource(res, count, vararg args)` is `Rtr_plural`, and both
  recompose when the language changes. No `stringArrayResource`
  ([Right-to-left](#right-to-left-phase-5)). *As built* ([Localisation: strings and RavenLocale](issues/archive/0366-localisation-strings-and-ravenlocale.md)): the
  default language, `values/`'s, is the CSV's first column, Raven's fallback (`ravenResources {
  defaultLanguage }`, "en"); `values-pt-rBR` is `pt-BR`. The CSV is a constant of the generated `Res`
  (which opts into the internal API), registered when `Res.string` or `Res.plurals` is first used and
  loaded again at each host start, as Raven forgets its tables at shutdown. The placeholders are
  filled in Kotlin: `stringResource` reads `Rtr` and `pluralStringResource` reads `Rtr_plural` (the
  plural forms' braces escaped once more, since it substitutes the form it picks), then `{i}` and
  `{{` are replaced. `RavenLocale.language` is snapshot state, refreshed on Raven's locale changed
  callback.
- **`Res`**: a Gradle convention plugin in `build-logic` (`raven.compose-resources`, applied by the
  samples) generates `Res`, with `Res.drawable.<name>` (`DrawableResource`), `Res.font.<name>`
  (`FontResource`) and `suspend Res.readBytes(path)`. It goes in Compose's default package,
  `<group>.<module>.generated.resources`, lowercased with other characters `_` as Compose does
  (`compose_raven.samples.resources.generated.resources` for `samples/resources`), set by
  `ravenResources { packageOfResClass }`. File names
  become identifiers by Compose's rules (`ic-arrow back.svg` is `ic_arrow_back`), and two files
  with one name in one kind fail the build. A resource is its path under `composeResources/`.
- **Shipping**: by default the plugin syncs `composeResources/` into the `resources/` folder beside
  each executable, test executables too, the default resource root, after linking and before
  running or testing. With `ravenResources { embed = true }` it instead generates
  `EmbeddedResources`, every file as string literals (a character a byte), registered with
  `registerResource` the first time `Res` is used, which builds every file into the binary for a
  single-file app; Raven finds an embedded file before the resource root, and `Res.readBytes` finds
  one before an application starts, so the code reading them is the same.
  `ravenResources { composeResourcesDirectory }` names another folder.
- **What embedding costs** (`samples/resources`, release, macOS): its 34 KB of files add nothing
  measurable to the build (34 s compile and link, embedded or copied) and 84 KB to the executable;
  1 MB more adds about 3 s and 2.1 MB, as Kotlin/Native keeps string literals in UTF-16, two bytes
  a character. That suits icons and fonts. Files of megabytes would want a linker section instead
  (the bytes placed by the linker, read through a symbol), which waits until an app needs it.
- **Runtime**, in `raven.compose.ui.res` beside `painterResource(path)`: `DrawableResource`,
  `FontResource`, `painterResource(res: DrawableResource)` and `@Composable Font(res: FontResource,
  weight, style)` take Compose's signatures; `Res.readBytes(path)` calls `readResourceBytes(path)`,
  which reads through Raven's files (`Rfile_read`: the embedded ones, then the resource root) and
  throws for a file it can't read.
- **Not yet**: a published Gradle plugin for apps outside this repository goes with the release
  (phase 4). `samples/resources`, a check module and not a port, holds an SVG drawable, a font and
  a file, and tests them copied and embedded
  ([Icons and resources: generated resources](issues/archive/0208-icons-and-resources-generated-resources.md)).

### Transitions and Island (phase 3)

- **`Modifier.appearTransition(AppearTransition.Fade | Pop | Zoom | FlyUp | FlyDown | FlyLeft |
  FlyRight | Drop | SlideLeft | SlideRight, delay)`** plays Raven's transition each time the
  widget appears. It arrives early, in phase 2, for `samples/components`.
- **`AnimatedVisibility(visible, enter, exit) { }`**:
  - Enter specs map to the nearest Raven transition: `fadeIn` is Fade, `scaleIn` is Pop or
    Zoom, and `slideIn*` are the Fly transitions. Animation specs are ignored.
  - Exit supports `fadeOut()` only, animated with `Rwidget_set_opacity`. Other exits fall back
    to it.
  - From phase 5, both run on compose-raven's own animations with their specs:
    [Enter and exit transitions](#enter-and-exit-transitions-phase-5).
- **`animate*AsState` and `Animatable`** are compose-raven's own small set, on its frame clock, in
  `raven.compose.animation.core`. Compose's `animation-core` can't be used: it has no macOS or
  Windows variant, and on Linux it is a stub that needs Compose UI (verified,
  [spikes](../spikes/README.md)). The set ([Animations beyond appear transitions](issues/archive/0103-animations-beyond-appear-transitions.md)):
  - `animateFloatAsState`, `animateDpAsState`, `animateColorAsState` and `animateOffsetAsState`;
  - `Animatable(Float)`: `value`, `velocity`, `targetValue`, `isRunning`,
    `animateTo(target, animationSpec, initialVelocity)`, `snapTo` and `stop`;
  - specs `spring(dampingRatio, stiffness)`, the default, and `tween(durationMillis, delayMillis,
    easing)` with the four standard easings;
  - **`RavenMotion.Snappy | Smooth | Bouncy | Wobbly`**, spring specs built from Raven's own motions
    (response and damping, `stiffness = (2π / response)²`), so an app moves as Raven's controls do.
    A kick is `animateTo(target, RavenMotion.Bouncy, initialVelocity = v)`.
  - Left out: `updateTransition`, keyframes, `rememberInfiniteTransition`, and `Animatable` of other
    types.
- **`TransitionRequester`**, in `raven.compose.animation`, plays a transition on demand on a widget
  already shown, as `FocusRequester` focuses one: `Modifier.transitionRequester(r)`, then
  `r.play(AppearTransition.Drop, delay)` (`Rwidget_play_transition`), whatever its
  `appearTransition`. A requester not attached does nothing.
- **`RavenAnimation.speed: Float`** and **`RavenAnimation.enabled: Boolean`**, in
  `raven.compose.animation.core`, are snapshot-backed and set Raven's `Rset_animation_speed` and
  `Rset_animations_enabled` for the whole app. They start from the system's reduced motion, which
  the host follows, and compose-raven's own animations obey them too: `speed` scales their time,
  as Compose's `MotionDurationScale` does, and `enabled = false` makes them snap.
- **`Island(expanded, onExpandedChange, modifier, expandOnHover, expandOnClick, attached, notch,
  folded, unfolded)`** is controlled. `Window(island = { Island(...) })` floats it at the top of
  the window (`Rwindow_set_island`), in its own composition. `controller: IslandController?`
  (`rememberIslandController()`) unfolds it for a while with `expandFor(duration)`
  (`Risland_expand_for`): `expanded` stays the app's, since Raven unfolds it without calling
  `onExpandedChange` and calls it with false when it folds back. The music sample unfolds its
  island for a moment when a new song starts.

### Enter and exit transitions (phase 5)

- **`AnimatedVisibility(visible, enter, exit) { }`** runs both directions on compose-raven's own
  animations (`Animatable`, `spring`, `tween`, on the frame clock), with their specs honoured
  (Compose's defaults otherwise), over `Rwidget_set_render_transform`
  ([fork change 25](#11-required-raven-changes)) and `Rwidget_set_opacity`. Raven's transitions stay
  `appearTransition`'s and `TransitionRequester`'s.
  - `fadeIn`/`fadeOut`; `slideIn`/`slideOut` and their horizontal and vertical variants;
    `scaleIn`/`scaleOut` with `transformOrigin`; `expandIn`/`shrinkOut` and their horizontal and
    vertical variants, which animate the laid-out size every frame with clipping on, so siblings
    move with it. They combine with `+`; `EnterTransition.None` and `ExitTransition.None`.
  - While it exits, the content stays composed and laid out, and takes no input (a render
    transform moves only the drawing); it is removed when the exit ends. A flip of `visible` turns
    the animations round from where they are; leaving the composition mid-exit removes the content
    at once. Entering content takes input at its final place.
  - Left out: `Modifier.animateEnterExit`. `AnimatedContent`, `Crossfade` and `animateContentSize`
    are in [Animation](#animation-compose-parity).
- **`Modifier.graphicsLayer(alpha, translationX, translationY, scaleX, scaleY, transformOrigin)`**
  and its lambda form `graphicsLayer { }`, read in the frame so animated values don't recompose,
  over the same render transform: drawing only, not layout or hit-testing. No rotation, shadow,
  clip shape or render effect.
  As built ([Motion: graphicsLayer](issues/archive/0341-motion-graphicslayer.md)): in `raven.compose.ui.graphics` with
  `GraphicsLayerScope`; the value form is the lambda form with constants. The host runs each
  layer's block once a frame, after the frame's animations have stepped, so what it reads moves
  the drawing without recomposing. Its alpha multiplies the chain's `alpha`; its transform
  replaces an internal one on the same widget.
- **Tests**: headless, with `mainClock.autoAdvance` off for values partway through and for
  interruptions.

- **As built** ([Motion: AnimatedVisibility's enter and exit on compose-raven's animations](issues/archive/0340-motion-animatedvisibility-enter-and-exit.md)):
  the defaults are Compose's (`fadeIn() + expandIn()`, `shrinkOut() + fadeOut()`), and in a `+`
  the first given of each kind counts. Each value (alpha, offset, scale, width, height) is an
  `Animatable` of its own, so a flip turns round from where it is; a slide's or a size's spec
  drives each of its axes as a float. An entering content waits a few frames, hidden, for its
  size before it starts. The values are read in composition, so the Box recomposes each frame of a
  transition. `TransformOrigin` joins `raven.compose.ui.graphics`; a render transform reaches Raven
  through an internal Modifier element. A shield over exiting content takes its input.

Decided in: [Popups and motion: exit transitions](issues/archive/0292-popups-and-motion-exit-transitions.md).

### Animation (Compose parity)

- **`AnimatedContent(targetState, modifier, transitionSpec, contentAlignment, label, contentKey)
  { state -> }`** keeps each target still showing composed in its own child of one `Box`, keyed
  by `contentKey`: the new one runs its enter and the old one its exit on `AnimatedVisibility`'s
  machinery (its values, interruption and input shield). `ContentTransform`, `togetherWith` and
  `using`; `SizeTransform(clip, sizeAnimationSpec)`, on by default, animates the `Box`'s laid-out
  size from the old content's to the new one's, as `expandIn` does; `AnimatedContentTransitionScope`
  has `initialState`, `targetState`, `slideIntoContainer` and `slideOutOfContainer(SlideDirection)`.
  The content's receiver is `AnimatedContentScope`, an `AnimatedVisibilityScope`.
  `targetContentZIndex` is taken and ignored.
- **`Crossfade(targetState, modifier, animationSpec, label) { }`** is `AnimatedContent` with
  `fadeIn(spec) togetherWith fadeOut(spec)` and no size transform.
- **`Modifier.animateContentSize(animationSpec, finishedListener)`** is a size layer
  ([Layout, arrangements and sizes](#layout-arrangements-and-sizes-compose-parity)) whose size
  follows its content's desired size through the animation, clipping while it moves, so siblings
  move with it; its place in the chain decides what animates, as in Compose.
- **Infinite transitions**: `rememberInfiniteTransition()` with `animateFloat`, `animateColor` and
  `animateValue`, `infiniteRepeatable`, `repeatable` and `RepeatMode`, on the frame clock.
- **Fills**: Compose's named easings (`Ease`, `EaseIn`, `EaseOut`, `EaseInOut` and their `Sine`,
  `Quad`, `Cubic`, `Quart`, `Quint`, `Expo`, `Circ`, `Back`, `Elastic` and `Bounce` forms) and
  `CubicBezierEasing`; `AnimationConstants`; the `VisibilityThreshold`s; `animateIntAsState`,
  `animateIntOffsetAsState`, `animateSizeAsState` and `animateRectAsState`.
- No Raven change. Not offered, each a section 12 row: `updateTransition` and `Transition`'s
  `animate*`, `MutableTransitionState`, `Modifier.animateEnterExit`; and shared elements
  (`SharedTransitionLayout`, `SharedTransitionScope`, `sharedElement`, `sharedBounds`).

- *As built* ([Animation: infinite transitions and fills](issues/archive/0472-animation-infinite-transitions-and-fills.md)):
  tweens are Compose's `DurationBasedAnimationSpec`, which `repeatable` and `infiniteRepeatable`
  repeat (with `RepeatMode` and a `StartOffset`), played by the same vector animation as a tween; an
  `InfiniteTransition` value is an `Animatable` snapped to its initial value and sent to its target
  by the infinite spec, again whenever an argument changes, and stops with its composition.
  `animateColor` is in `raven.compose.animation`, as Compose's. `animateValue` is left out (it needs
  Compose's `TwoWayConverter`). The test harness's `waitForIdle` holds infinite animations while it
  waits (`RavenAnimation.holdInfiniteAnimations`), as Compose's test rule does, or a composition
  reading one would never settle.

- *As built* ([Animation: AnimatedContent and Crossfade](issues/archive/0470-animation-animatedcontent-and-crossfade.md)):
  each content still showing is an `AnimatedVisibilitySlot`, `AnimatedVisibility`'s own body, keyed
  by `contentKey`, in one `Box`.
  - A new target's slot enters even on its first appearance (`animateFirst`), hidden until its
    starting values are set.
  - Every other slot exits with the new transform's exit, and is removed once gone (`onExited`).
  - A key that comes back finds its slot mid-exit and turns round.
  - A change of state under the same key shows at once, as Compose's.
  - With a `SizeTransform`, the size shown at the change is held, then animated to the new
    content's measured size with the transform's spec, the `Box` clipped while it moves.
  - `AnimatedVisibility`'s content is now an `AnimatedVisibilityScope`, as Compose's.

- *As built* ([Animation: animateContentSize](issues/archive/0471-animation-animatecontentsize.md)):
  `AnimateContentSizeElement` makes a decoration at its place in the chain: a clipping `Overlay`
  that is a followed layer, read once a frame.
  - It reads its content's desired size and tells the modifier's state, which holds the size shown
    at a change and then animates both axes with the spec; the layer fixes its own size to the
    one shown, and to none at rest.
  - A running animation doesn't keep the host busy, as no frame awaiter does; only a size held for
    one to start does.
  - `alignment` (Compose 1.8's) places the content at its own size; the default fills
    (section 12).

Decided in: [Compose parity: animation](issues/archive/0437-compose-parity-animation.md).

### Docking and the file browser (phase 3)

- **`DockArea(state = rememberDockAreaState(), modifier, movable, tearable) { Panel(name, title,
  initialDock, closable, icon, open, onClose) { } }`**:
  - The arrangement is Raven's. `initialDock` (`Dock.Left/Right/Top/Bottom(size, of)`, along a
    side of the area or of the panel named `of`, and `Dock.Tab(of)`) applies when a panel is
    first added.
  - `state.saveLayout()` and `loadLayout(text)` persist the arrangement, and panels need a
    `name` for that. `state.layout` is the same text as read-only snapshot state, refreshed from
    Raven's changed callback after the user moves, resizes, shows or closes a panel.
  - `state.showPanel(name)` brings a panel's tab to the front (`Rdock_area_show_panel`); a panel
    hidden or unknown logs a warning. Which tab is shown stays Raven's, as the arrangement does;
    reopening a panel with `open = true` brings it forward too ([DockArea and HeaderBar extras](issues/archive/0105-dockarea-and-headerbar-extras.md)).
  - `open` and `onClose` are controlled, and closing hides the panel.
  - Torn-off panels live in Raven's floating windows but stay in their window's composition, so
    window-level settings still refer to the original window.
  - From phase 5: `DockArea(floatMode = DockFloatMode.Window | InWindow)`;
    `DockAreaState.floatPanel(name, position)`, `dockPanel(name)` and `isFloating(name)`; and a key
    nothing in a floating window consumes reaches its home window's `onKeyEvent`. A torn-off panel
    is never a compose `Window`: its content can't move to another composition
    ([Windows: torn-off panels as Windows](issues/archive/0298-windows-torn-off-panels-as-windows.md)).
    *As built* ([Docking: floating panels](issues/archive/0356-docking-floating-panels.md)): `floatPanel`'s null position
    is where the panel is now (on the screen, or in the window for a card); `isFloating` is
    refreshed with `layout`, and by `floatPanel` and `dockPanel`. The keys reach home through the
    area's float window callback (`Rdock_area_set_float_window`, the window's flags left at the
    default and its content the floating area), which hooks the home `Window`'s key handling onto
    the new window. In tests, `onWindow(title)` finds a floating window by the panel's title, and a
    window's finders take only the nodes whose widgets are in it.
- **`FileBrowser(modifier, mode, initialDirectory, filters, multiple, showHidden, controls, places,
  fileName, defaultExtension, state, onAccept, onCancel, onSelectionChange)`**: the directory is
  Raven's, and `FileFilter` is shared with the file dialogs. `FileBrowserState`
  (`rememberFileBrowserState()`) follows it as `directory`, reads it again with `refresh()`
  (`Rfile_browser_refresh`) and selects an entry by name with `select(name)`
  (`Rfile_browser_select`), which calls `onSelectionChange` and returns whether the folder has it.

### Toolbar (phase 3)

- **`Toolbar(modifier, contentPadding = PaddingValues(6.dp, 4.dp), horizontalArrangement =
  Arrangement.spacedBy(4.dp)) { }`** is an HBox with `R_ROLE_TOOLBAR`. Its children are centred
  vertically, and `ToolbarScope` (a `RowScope`, for `weight`) adds `ToolbarSeparator()`. Raven's
  HBox has no padding of its own, so the role and the Modifier are on an Overlay that holds the
  HBox, padded by `contentPadding` and filling it ([Toolbar](issues/archive/0123-toolbar.md)).
- **Arrangements**:

  ```kotlin
  Column {                                   // like Raven's editor
      MenuBar { /* ... */ }
      Toolbar {
          Button(onClick = ::play) { Text("Pause") }
          TextButton(onClick = ::add) { Text("Add object") }
          ToolbarSeparator()
          Spacer(Modifier.weight(1f))
          TextField(query, { query = it }, placeholder = "Search")
      }
      HorizontalDivider()
  }
  HeaderBar { Toolbar { /* in the title bar */ } }
  Surface(Modifier.material(Material.TintedGlass), shape = CircleShape) { Toolbar { /* floating */ } }
  ```

### Navigation 3 (phase 3, `compose-raven-navigation3`)

The module lives in `compose/navigation/compose-raven-navigation3`, beside compose-raven's other navigation modules, its Gradle path still `:compose-raven-navigation3` (`projectDir` in `settings.gradle.kts`), so its dependents and coordinates are unchanged ([Navigation: move compose-raven-navigation3 into compose/navigation](issues/archive/0408-navigation-move-navigation3-into-compose-navigation.md)).

Apps use `navigation3-runtime` as on Android (`NavKey`, `entryProvider`, `rememberNavBackStack`)
and apply `org.jetbrains.kotlin.plugin.serialization`, because `NavKey`s are `@Serializable`.
Kotlin/Native has no reflection, so `rememberNavBackStack` takes a `SavedStateConfiguration` that
declares the keys, and refuses the default one ([verified](../spikes/README.md)):

```kotlin
val navConfig = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) { subclass(Home::class); subclass(ConfirmDelete::class) }
    }
}
val backStack = rememberNavBackStack(navConfig, Home)
```

```kotlin
NavDisplay(
    backStack = backStack, onBack = { backStack.removeLastOrNull() },
    sceneStrategy = DialogSceneStrategy<NavKey>() then SinglePaneSceneStrategy(),
    transition = NavTransition(push = AppearTransition.SlideLeft, pop = AppearTransition.SlideRight),
    entryProvider = entryProvider {
        entry<Home> { HomeScreen() }
        entry<ConfirmDelete>(metadata = DialogSceneStrategy.dialog()) { ConfirmDeleteDialog() }
    },
)
```

- **The Scene layer** (`Scene`, `SceneStrategy`, `OverlayScene`, `SinglePaneScene`,
  `DialogScene`, `SceneDecoratorStrategy`, `SceneState`) keeps Navigation 3's names and
  behaviour, adapted from AndroidX 1.2.1 without Compose UI.
- **Dialog destinations** render with `Dialog`, and their dismissal calls `onBack`. They stack.
- **Transitions** are Raven appear transitions, chosen by push or pop. There are none by default.
- **Back** comes from each window's `NavigationEventDispatcher` (`LocalNavigationEventDispatcher`,
  from `androidx.navigationevent`, whose Compose artifact has no macOS variant), fed by the mouse
  Back button and Cmd+[ or Alt+Left that nothing else consumed (`Window(backKeys = true)`).
  `NavDisplay` adds a handler, enabled while there is somewhere to go back to, that calls `onBack`.
  Escape only closes dialogs.
- **`NavDisplay(backStack, modifier, onBack, entryDecorators, sceneStrategy,
  sceneDecoratorStrategies, transition, entryProvider)`**: `entryDecorators` defaults to the
  saveable-state decorator, `sceneStrategy` to `SinglePaneSceneStrategy`, and `onBack` removes the
  last key of a mutable back stack. The first scene shown has no transition.
- **Phase 5 scenes** ([Windows: Navigation 3 scenes](issues/archive/0299-windows-navigation-3-scenes.md)):
  - `WindowSceneStrategy` with `window(title, size)` metadata opens an entry in its own `Window`,
    an overlay scene; closing it calls `onBack` until its entry is gone. *As built*
    ([Navigation 3: WindowSceneStrategy](issues/archive/0357-navigation-3-windowscenestrategy.md)): the windows are composed in the
    `NavDisplay`'s window, as `Window`s may be; the number of `onBack` calls is the back stack's size
    when the window closes less the entry's place, so the windows opened after it go with it (the
    strategy scope reads the back stack's live size for it). `size` null is Raven's.
  - `ListDetailSceneStrategy(minWidthForTwoPanes = 600.dp, listPaneWidth = 300.dp)`, compose-raven's
    own (Compose's needs Compose UI), with `listPane()` and `detailPane()`: two panes side by side
    when the window is wide enough. *As built* ([Navigation 3: ListDetailSceneStrategy](issues/archive/0358-navigation-3-listdetailscenestrategy.md)):
    the width is the window's, `LocalWindowInfo.current.containerSize` (added, in dp, read from
    the `WindowState` that resizes write), which `NavDisplay` reads and hands the strategies as
    `SceneStrategyScope.windowWidth`, so a resize decides again. A list alone on a wide window has an
    empty detail pane beside it; the scene is keyed by the list, so a detail replaced is the same
    scene, the detail pane keyed by its entry. Both scenes are proved by `samples/music`
    ([samples/music: a Now playing window and list-detail](issues/archive/0361-samples-music-now-playing-window-and-list-detail.md)): its Now
    playing panel opens in a window of its own, and Albums lists every album beside the one open
    when the player's window is at least 1,200 dp wide.
  - `DockSceneStrategy(…, onPanelShown, onPanelClosed)` with `dockPanel(initialDock)`: docked entries
    are `DockArea` panels, the topmost shown; a tab picked moves its key to the top, a panel closed
    removes it, by default. *As built* ([Navigation 3: DockSceneStrategy](issues/archive/0360-navigation-3-dockscenestrategy.md)):
    `DockSceneStrategy(movable, tearable, floatMode, onPanelShown, onPanelClosed)`; `dockPanel(initialDock,
    title)`, the title by default the entry's content key. The docked run at the top of the stack is
    one scene with a fixed key, so the area keeps its arrangement as entries come and go; each
    panel is named by its entry's content key. A tab picked is told from Raven's changed callback
    (`DockAreaState.onUserChange`, internal): the panel newly shown that isn't the top's.
    `DockAreaState.isPanelShown(name)` reads Raven. The strategy scope reads the live back stack
    for the default handlers.
  - ViewModels: AndroidX's `rememberViewModelStoreNavEntryDecorator()` (`lifecycle-viewmodel-navigation3`,
    native without Compose UI from 2.11; lifecycle is 2.11.1), and every `Window` provides
    `LocalViewModelStoreOwner`, cleared when it closes. *As built* ([Navigation 3: ViewModels](issues/archive/0359-navigation-3-viewmodels.md)): the
    store is the window owners' (`WindowOwners`, cleared after the lifecycle is DESTROYED);
    `compose-raven-ui` brings `lifecycle-viewmodel-compose` with `api`, and `compose-raven-navigation3`
    `lifecycle-viewmodel-navigation3`.

### Decompose (`compose-raven-decompose`)

Decompose's core (`com.arkivanov.decompose:decompose` 3.6.2, with Essenty 2.7.1: components,
`childStack` and the other navigation models, lifecycle, StateKeeper, InstanceKeeper, back
handling) has no Compose dependency and is used as it is. `compose-raven-decompose`, in
`compose/navigation/`, stands in for `extensions-compose`, which needs Compose UI:

- **`Value<T>.subscribeAsState(): State<T>`**, as Decompose's own.
- **`Children(stack, modifier, transition: StackTransition? = null) { child -> }`**: the active
  child, each child's saveable state kept while it is in the stack and forgotten when it leaves.
  `StackTransition(push, pop)` takes Raven's appear transitions, as `NavTransition` does; there
  are no stack animations, predictive back or pages.
- **`rememberRootComponentContext()`**: the root `ComponentContext` of a window's composition, as
  `defaultComponentContext` is elsewhere: Essenty's lifecycle follows the window's and is destroyed
  when it leaves the composition, as is the InstanceKeeper; the StateKeeper is saved with the
  window's saved state (`SerializableContainer` through savedstate's serialization); the back
  handler takes the window's back (`navigationevent`) while a component wants it.
- Targets: `macosArm64` and `linuxX64`; Decompose publishes no `mingwX64`.
- Shown in `samples/navigation`'s Decompose tab. Decided in [Research: Decompose, Voyager and
  Circuit under compose-raven](issues/archive/0313-research-decompose-voyager-and-circuit.md); built
  in [Navigation: compose-raven-decompose](issues/archive/0409-navigation-compose-raven-decompose.md).

### Circuit (`compose-raven-circuit`)

Circuit's runtime (`circuit-runtime`, `-runtime-presenter` and `circuit-retained` 0.39.0: screens,
`Navigator`, presenters, `rememberRetained`) needs only the Compose runtime, the one compose-raven
uses, and is used as it is. Its UI layer is not: `circuit-runtime-ui`'s `Ui` takes Compose UI's
`Modifier`, `circuit-foundation` needs foundation and animation, and `circuit-backstack` brings
Compose UI with it. `compose-raven-circuit`, in `compose/navigation/`, stands in for the three,
with Circuit's names:

- **`Ui<UiState>`** (`Content(state, modifier)` with compose-raven's `Modifier`), `ui { state,
  modifier -> }` and `Ui.Factory`.
- **`Circuit.Builder()`**: `addPresenterFactory`, `addUiFactory`, `addScreen<S, State>(presenter,
  ui)` for a screen type, `setOnUnavailableContent`. `CircuitCompositionLocals(circuit)` gives it
  and a retained state registry; `CircuitContent(screen, modifier, navigator)` presents a screen
  and draws its state.
- **`rememberCircuitBackStack(root)`** (saveable) and **`rememberCircuitNavigator(backStack,
  onRootPop)`**: `goTo` (not the screen on top again), `pop` with a `PopResult`, `resetRoot`; no
  forward entries (`forward` is false, `peekNavStack` null). `rememberAnsweringNavigator<R>(navigator)
  { result -> }` hears the result a screen it went to pops back with.
- **`NavigableCircuitContent(navigator, backStack, modifier, transition)`**: the top screen, its
  saveable and retained state kept while it is in the back stack (an outer retained registry, a
  `SaveableStateHolder` and a `RetainedStateHolder` per record, as Circuit's own) and forgotten
  when it leaves; `ScreenTransition(push, pop)` over Raven's appear transitions; the window's back
  pops while there is somewhere to go back to.
- Contexts are `CircuitContext.EMPTY` (Circuit's constructor is internal API): no tags. Left out:
  animated screen transforms and shared elements, overlays, `circuitx`, presenters paused with
  the lifecycle, and an event listener.
- Targets: Circuit's runtime publishes `macosArm64`, `linuxX64` and `mingwX64`.
- Shown in `samples/navigation`'s Circuit tab. Decided in [Research: Decompose, Voyager and Circuit
  under compose-raven](issues/archive/0313-research-decompose-voyager-and-circuit.md); built in
  [Navigation: compose-raven-circuit](issues/archive/0410-navigation-compose-raven-circuit.md).

### Voyager (`compose-raven-voyager`)

Voyager's `voyager-navigator` and `voyager-screenmodel` (2.2.21-1.10.3) run under compose-raven as
they are: `Navigator`, `CurrentScreen`, `Screen.Content()` and `ScreenModel` need only the Compose
runtime. Voyager's `BackHandler` does nothing on macOS, so the thin `compose-raven-voyager`, in
`compose/navigation/`, gives it the window's back:

- **`VoyagerBackHandler(navigator)`**: a `navigationevent` handler on the window's dispatcher that
  pops while `navigator.canPop`, put inside a `Navigator`'s content.
- **`RavenNavigator(screen) { navigator -> }`**: Voyager's `Navigator` with it, `CurrentScreen()` by
  default.
- **Caveats**: Voyager publishes iOS and macOS only, so the module is built on macOS hosts only
  (`settings.gradle.kts` includes it there) and stays out of `samples/navigation`; it is built
  against Kotlin 2.2.21 and Compose 1.10 (it compiles and runs against compose-raven's); upstream
  isn't actively maintained. `voyager-transitions`, tabs and bottom sheets need Compose UI and are
  left out.
- Decided in [Research: Decompose, Voyager and Circuit under compose-raven](issues/archive/0313-research-decompose-voyager-and-circuit.md);
  built in [Navigation: compose-raven-voyager](issues/archive/0411-navigation-compose-raven-voyager.md).

### Lottie animations (phase 5, `compose-raven-lottie`)

- **The module** is opt-in, like `compose-raven-vulkan`, package `raven.compose.lottie`, with its own
  cinterop over ThorVG's C API (`thorvg_capi.h`, `thorvg.cinterop`, internal). It needs only
  `Viewport(image)`, `ImageBitmap.update`, `onSizeChanged` and the frame clock.
- **ThorVG** is built from source at a pinned version by the same Gradle native-build step as
  libraven, into `compose/build/thorvg/<target>`, with only the CPU engine and the Lottie loader
  (no SVG or other loaders, no GPU engines, no threads or OpenMP), and linked statically into the
  module's cinterop (`staticLibraries`), on `macosArm64`, `linuxX64` and `mingwX64` alike. Nothing
  is installed at run time. SVG stays Raven's (`Rtexture_create_from_svg`, [Images and
  resources](#images-and-resources-phase-3)).
- **Formats**: plain Lottie JSON. dotLottie (`.lottie`) is left out, as are images and fonts
  embedded in a file.
- **API**, the part lottie-compose and Compottie share:
  - `rememberLottieComposition(spec: LottieCompositionSpec): LottieCompositionResult`, with
    `LottieCompositionSpec.JsonString(json)` and `.File(path)` (read through `Rfile_read`). A
    resource is `JsonString(Res.readBytes("files/x.json").decodeToString())`, as with Compottie.
    `LottieCompositionResult` is `State<LottieComposition?>` with `isLoading`, `isComplete`,
    `isFailure`, `error` and `suspend await()`. Parsing runs off the UI thread; the composition is
    remembered per spec and freed when it leaves the composition or the host ends.
  - `LottieComposition` holds the parsed ThorVG animation: `durationFrames`, `frameRate`,
    `duration` (ms) and its size.
  - `animateLottieCompositionAsState(composition, isPlaying = true, restartOnPlay = true,
    iterations = 1, speed = 1f): State<Float>`, progress from 0 to 1, a `withFrameNanos` loop on
    the frame clock, so it obeys `RavenAnimation.speed`/`.enabled` and reduced motion, and tests
    drive it with `mainClock`. `LottieConstants.IterateForever`; a negative `speed` plays backwards.
  - `LottieAnimation(composition, progress: () -> Float, modifier, alignment = Center,
    contentScale = ContentScale.Fit)`, and the overload that animates itself,
    `LottieAnimation(composition, modifier, isPlaying, restartOnPlay, iterations, speed, alignment,
    contentScale)`. Nothing is drawn until the composition loads.
- **Drawing**: `LottieAnimation` is a `Viewport(image)` over an `ImageBitmap` it owns, an ordinary
  widget, so it layers in a `Box` over a `Canvas`. It renders on the UI thread with ThorVG's CPU
  canvas (straight-alpha RGBA, `TVG_COLORSPACE_ABGR8888S`) into native memory it keeps for the
  canvas's life, at the viewport's size in pixels (`onSizeChanged`), so edges stay sharp, with the
  picture placed by `contentScale` and `alignment`. `progress` is read in the frame, and a frame is
  rendered only when the frame number (`progress` times `durationFrames`) or the size changes. No
  rendering thread and no frame cache: a small frame takes about 0.07 ms.
- **Left out**: `clipSpec` and markers, `LottieAnimatable`, dynamic properties (colours and text
  changed at run time), merge paths and other renderer flags, and the `Url` and `Asset` specs.
- **Tests**: headless, with a hand-made animation; frames checked at set progress values, and
  `mainClock` driving `animateLottieCompositionAsState` through iterations, pause and speed.

*As built* ([compose-raven-lottie: ThorVG and the composition](issues/archive/0404-compose-raven-lottie-thorvg-and-the-composition.md)): ThorVG
1.1.4, its tag's tarball downloaded by `compose-raven-lottie/build.gradle.kts` and checked against
its SHA-256, is compiled by a CMake script of the module's own (`thorvg/CMakeLists.txt`, following
ThorVG's Meson files for the parts kept, so no Meson is needed) into
`compose/build/thorvg/<target>/libthorvg.a`: the CPU engine, the raw and Lottie loaders and the C
API, without threads, OpenMP or Lottie expressions (JerryScript); NEON on arm64. The cinterop links
the C++ runtime (`-lc++`, `-lstdc++`). `LottieComposition.size` is a `Size` in the animation's own
units; a load that can't parse or read fails with `LottieException`. ThorVG is started once and
every call goes through one lock, as compositions are parsed on `Dispatchers.Default` (not
cancelled half-way: one parsed after its load was forgotten is freed). Built and tested on
`macosArm64`; `linuxX64` and `mingwX64` not built here.

*As built* ([Lottie: LottieAnimation and animateLottieCompositionAsState](issues/archive/0405-lottie-lottieanimation-and-animatelottiecompositionasstate.md)):
`LottieAnimation` reads `progress` through a `snapshotFlow` (with the size and the placement), so
it renders after the snapshot changes rather than inside the frame, and nothing runs while nothing
changes; the frame is `progress * durationFrames`. Each render adds the composition's picture to
the canvas and removes it after (the animation keeps its own reference), so one composition can be
shown by several `LottieAnimation`s; `ContentScale.None` draws at the animation's size in dp. The
player is restarted only by `isPlaying` turning true (with `restartOnPlay`) or a new composition;
`speed` and `iterations` changes take effect as it plays. Reduced motion
(`RavenAnimation.enabled` false) shows the last frame (the first, backwards) at once.

Decided in: [A compose-raven-lottie module](issues/archive/0111-compose-raven-lottie-module.md),
[Opt-in modules: compose-raven-lottie](issues/archive/0308-opt-in-modules-compose-raven-lottie.md).

### Typography (phase 3)

`RavenTheme(typography = Typography.fromTheme())` provides `RavenTheme.typography`, with roles
sized from Raven's base font size *B* using Raven's own Markdown heading factors:

| Role | Size | Default for |
|---|---|---|
| `display` | 1.9 B | |
| `headline` | 1.52 B | |
| `title` | 1.26 B | |
| `subtitle` | 1.1 B | |
| `body` | B (Raven's own size) | `Text` (`LocalTextStyle`), `TextField` |
| `label` | B (Raven's own size) | content of `Button`, `OutlinedButton`, `TextButton` |
| `caption` | 0.92 B | |
| `code` | B, monospace | `CodeEditor` |

- **Raven's own sizes**: `body`, `label` and `code` leave the size to Raven, so theme files still
  set them. The scaled roles are recalculated when the theme or look changes.
- **Custom typography**: `Typography.fromTheme().copy(...)`. A nested `RavenTheme(typography)`
  changes it for a subtree, at application level or in a window, and gives the subtree its `body`
  as the text style; `typography = null`, the default, keeps the outer one.
- **Button content** gets `label` merged over the text style around it, as Material's buttons do.
- **Raven-drawn text** (menus, tabs, list and tree rows, header and dock titles) keeps Raven's
  theme font.
- **`MarkdownText` headings** use Raven's factors.

Decided in: [v1 component vocabulary](issues/archive/0011-v1-component-vocabulary.md),
[Menus and the header bar](issues/archive/0018-menus-and-header-bar.md),
[ComboBox and SpinBox](issues/archive/0019-combobox-and-spinbox.md),
[Border, WrapBox and Expander](issues/archive/0020-border-wrapbox-expander.md),
[Theming](issues/archive/0021-theming.md),
[Glass and BackgroundBlur](issues/archive/0022-glass-and-background-blur.md),
[Fonts and text styling](issues/archive/0027-fonts-and-text-styling.md),
[Custom drawing and custom layout](issues/archive/0028-custom-drawing-and-layout.md),
[Animated effects and continuous redraw](issues/archive/0104-animated-effects-and-continuous-redraw.md),
[The editor's scene viewport](issues/archive/0101-the-editors-scene-viewport.md),
[Lists and trees](issues/archive/0033-lists-and-trees.md),
[Tabs, Switcher and grids](issues/archive/0034-tabs-switcher-and-grids.md),
[Small port gaps](issues/archive/0107-small-port-gaps.md),
[Scroll position](issues/archive/0096-scroll-position.md),
[Image and resources](issues/archive/0035-image-and-resources.md),
[Music's class-styled themes](issues/archive/0099-musics-class-styled-themes.md),
[Island and appear transitions](issues/archive/0036-island-and-appear-transitions.md),
[Animations beyond appear transitions](issues/archive/0103-animations-beyond-appear-transitions.md),
[DockArea and FileBrowser](issues/archive/0037-docking-and-file-browser.md),
[DockArea and HeaderBar extras](issues/archive/0105-dockarea-and-headerbar-extras.md),
[Toolbar](issues/archive/0038-toolbar.md),
[Navigation 3 and scenes](issues/archive/0039-navigation3-and-scenes.md),
[Typography in RavenTheme](issues/archive/0040-typography-in-raventheme.md).

## 9. Testing

- **The harness** lives in `compose-raven-test` (see below) and tests compose-raven itself and
  apps. It is built on `RavenHost` ([section 4](#4-application-host)) and runs
  headless: `Rinit_ex` with `R_BACKEND_NULL`, `headless = R_TRUE`, `worker_threads = -1`, and a
  fixed `Rset_animation_time_step`. `waitForIdle()` keeps calling `Rdraw_frame()` until no
  invalidation, snapshot apply or controlled check is pending. Frame awaiters (running animations,
  `withFrameNanos` loops) don't count, so an infinite animation never stalls a test: time for them
  advances through `mainClock`.
  - `RavenHost.isIdle()` checks for no queued dispatch, no pending snapshot apply, and no
    `Recomposer.hasPendingWork` while the composition frame clock is paused for the check, since
    pausing hides its awaiters.
  - Every module's tests use it: foundation's, navigation3's, the samples' and the spikes'. What
    it drives in `compose-raven-ui` (`RavenHost`, the node tree, the binding layer) is public
    behind `@InternalComposeRavenApi`, as are its own members that hand out Raven types, for
    compose-raven's tests: `host`, `fetchNode()`, `fetchWidget()`, `findNodes`, `openMenus` and
    `widgetRect`. Its own main sources opt in; its own tests don't, so they check the API an app
    sees.
- **API**, a small part of `ComposeUiTest`:
  ```kotlin
  runRavenTest {
      setContent { Counter() }
      onNodeWithText("Add").performClick()
      onNodeWithText("Count: 1").assertExists()
  }
  ```
  - `onNodeWithText`, `onNodeWithTag` and `onNodeWithContentDescription` search compose-raven's
    node tree, leaving out content nodes. Each use waits for idle and expects exactly one match.
  - In phase 1, `onNodeWithText` matches a `Text` by its label's text: it finds the `Text` inside
    a button, not the button, and clicking it clicks the button. `onNodeWithContentDescription`
    matches the accessible name Raven gives a widget other than a `Text`, which Raven derives from
    the text inside when nothing sets it, so a button is found by its label.
  - `performClick()` injects a mouse press and release at the centre of `Rwidget_get_rect`.
  - `performTextInput` clicks the field to focus it, then calls `Rwindow_inject_text`.
  - Assertions include `assertExists` and `assertIsChecked`, plus widget values read through
    `compose-raven-native` getters.
- **Leak checks after every test**: after `close()`/`Rshutdown`, `Rmemory_get_stats` must report
  zero blocks held, and the `raven.native` registry must report zero live `StableRef`s.
- **Live reload is off in tests**: the harness's host runs with `liveReload = false`, so no test
  reacts to the disk by itself. A test of reloading writes the file, then calls an internal
  `checkFiles()` over `Rxml_check_files`, which looks at the files even with live reload off. The
  watcher thread a loaded theme file starts is stopped by `Rshutdown`, so leak checks need nothing
  more (phase 2).
- **Isolation**: Raven starts fresh for every test. `Rinit`/`Rshutdown` can be repeated in one
  process with no memory left held ([verified](../spikes/README.md)).
- **Pure logic** gets plain Kotlin unit tests, with no Raven: Modifier folding, move-index
  adjustment and mirror-list bookkeeping. There are no screenshot tests, because the null renderer
  draws nothing.
- **CI** (phase 4; until then, local builds only): a compose job in `.github/workflows/build.yml`
  on a macOS, a Linux and a Windows runner with MSYS2, running `./gradlew -p compose allTests`.
- **What headless tests can't cover** gets a short manual checklist, run before each release on a
  real display: native, OpenGL and Metal viewports, `VulkanViewport`, dock panel tearing, the
  island notch, `native = true` dialogs, window transparency and backdrops, and IME input.

### Public test module (phase 4)

The harness is `compose-raven-test`, package `raven.compose.ui.test` (as Compose's
`androidx.compose.ui.test`). An app adds it as a test dependency: it brings
`compose-raven-foundation` and `kotlin-test` with `api`, and no Raven type.

- **Several windows** (phase 5, [Windows: tests of several windows](issues/archive/0297-windows-tests-of-several-windows.md)): `onWindow(title)` and `onWindow(index)` give a
  window's finders and actions, `performClose()` and `assertTitleEquals`; `windowCount()`;
  `onDialog()` and `onPopup()` give the top dialog's or popup's, with `performDismiss()`. Window
  actions with several windows open ask for `onWindow`. `exitApplication()` in a test closes every
  window; `assertApplicationExited()` checks it.
  *As built* ([Testing: several windows, dialogs and popups](issues/archive/0355-testing-several-windows-dialogs-and-popups.md)): the
  finders are one base (`NodeFinders`) searching the test's every window, an `onWindow`'s (its
  island, dialogs and popups with it), or the top dialog or popup; the window actions
  (`pressKey`, `clickOpenMenuItem`, `openMenuCount`, `performExternalDrop`, `performMouseInput`,
  `onDialog`, `onPopup`) are another (`WindowActions`), the test's acting on its one window and
  failing with "2 windows are open: use onWindow(title)". `setApplicationContent`'s content has an
  `ApplicationScope` receiver whose `exitApplication()` stops composing it; once no window is left,
  the frames the test draws go on (Raven reporting it isn't running is no longer a failure, a quit
  with windows open still is). `PopupInteraction.performClickOutside()` clicks a corner of the
  window away from the popup.
- **`runRavenTest(checkLeaks = true) { setContent { } }`** hosts a single window.
  `setApplicationContent { }` hosts what an app's `application { }` holds instead: its own
  `Window`, with its title, island, key handling and app-wide theme.
- **Finders**: `onNodeWithText(text, substring)`, `onNodeWithTag`, `onNodeWithContentDescription`,
  their `onAllNodesWith...` forms, and `onNode(matcher)`/`onAllNodes(matcher)`. The matchers
  (`hasText`, `hasTestTag`, `hasContentDescription`, `isEnabled`, `isNotEnabled`, `isFocused`,
  `isToggleable`) combine with `and` and `or`. A collection has `assertCountEquals`, `fetchCount`,
  `[index]`, `onFirst` and `onLast`.
- **Actions** on a node, through Raven's input injection: `performClick`, `performDoubleClick`,
  `performRightClick`, `performMouseEnter`/`Exit`, `performTextInput`, `performTextReplacement`
  (selects the field's text and types over it), `performKeyPress(KeyShortcut)` (focuses the node
  first), `performSelection(index)` on a `ComboBox`, `performValueInput` on a `SpinBox`, and
  `performColorChange(color)` on a `ColorPicker`, which opens its popup if it has one and types the
  colour's hex code into its code field. Scrolling sets the offset instead: `performScrollBy(dx, dy)`
  on a scroll container, `performScrollTo()` (`Rwidget_scroll_into_view`), and
  `performScrollToIndex(i)` on a lazy list (`scrollToItem`) or a `ListView` (`revealItem`).
- **On the window**: `pressKey(key, ctrl, shift, alt, meta)` or `pressKey(KeyShortcut)` (to the
  focused widget, or the window), `clickOpenMenuItem(text)` and `openMenuCount()` for a menu the app
  built from data, `performExternalDrop(paths, text)`, and `checkFiles()` for theme files changed
  on disk, since live reload is off.
- **Assertions**: `assertExists`, `assertDoesNotExist`, `assertIsDisplayed` (shown, sized, and not
  scrolled or clipped out of an ancestor), `assertTextEquals`, `assertIsChecked`/`NotChecked`,
  `assertIsEnabled`/`NotEnabled`, `assertIsFocused`/`NotFocused`, `assertSelectedIndex` on a
  `ComboBox`, `assertValueEquals` on a `Slider`, a `SpinBox` or a progress bar, and
  `assert(matcher)`. `fetchText()` reads what a Text, a text field, a `CodeEditor` or a menu item
  shows, for a check `assertTextEquals` can't make.
- **`mainClock`**: `autoAdvance` (the default) or stepping with `advanceTimeBy(ms)` /
  `advanceTimeByFrame()`, using Raven's fixed animation time step.
- **Leak checks**: `checkLeaks = true` by default, and a failure lists the composables whose
  widgets were not released, by name and test tag (`CallbackRegistry.liveTargets`).

**Shared with Raven MCP.** As Compose splits `ui-test` from `ui-test-junit4`, the parts that don't
belong to a test move to **`compose-raven-ui-test`**: the matchers, finding nodes, the `perform…`
actions and the `fetch…` reads. They work against any `RavenHost`, headless or live, and don't depend
on `kotlin.test`. `compose-raven-test` keeps `runRavenTest`, `mainClock`, the leak checks and the
`assert…` functions on top of it (`api`), and its public API is unchanged.

- The matchers stay public, in the same package. Finding nodes and running actions on a host are
  `@InternalComposeRavenApi`, for `compose-raven-test` and `compose-raven-mcp`'s UI tools:
  `RavenHost.findNodes` and `RavenHost.findNode(matcher, index)`, which gives a `FoundNode` with the
  `fetch…` reads and `perform…` actions, plus `singleWindow`, `openMenus`, `clickOpenMenuItem`,
  `injectKey` and `widgetRect`. `nodeMatcher(description, matches)` makes a matcher of the UI tools'
  own. Nothing there waits or draws a frame: the harness waits for idle before each use and draws
  the frame a scroll needs.
- Lookups and actions throw one `NodeException`, with the messages above (`no node with text
  "Save"`). The harness reports it as a test failure, and the UI tools as a tool failure
  (`Rmcp_call_fail`), so tests and agents read the same words.
- **Idle** (see `GLOSSARY.md`) is `RavenHost.isIdle()` for both. The harness draws frames until it
  holds. A live app's tool can't draw frames, so it suspends in `RavenHost.awaitIdle(maxFrames)`,
  which returns true at the end of the first idle frame and false after `maxFrames` busy ones.
  While anything waits, it wakes the app's loop, so frames keep coming.
  - A frame is judged as the next frame callback starts, before the host drains anything. By then
    the frame has been laid out and painted, and what arrived since (input, posted tasks, timers)
    is still pending. At the end of a frame callback the host is nearly always idle, because
    whatever the frame itself changed has already been composed within it.
  - Only frames that start after the call count, so a tool that acts and then waits always sees
    at least one whole frame.
- In a live window, actions are the same real input: a pointer move, then press and release. So an
  agent can't press a disabled button, and its clicks move hover and focus as a user's would.

Decided in: [Testing strategy](issues/archive/0012-testing-strategy.md),
[Public test module for apps](issues/archive/0029-app-testing-module.md),
[Finders and actions shared by tests and UI tools](issues/archive/0150-shared-finders-and-actions.md).

## 10. Samples

Each sample is its own executable module under `compose/samples/`. A port is idiomatic,
hand-written Compose with the look of the C example it ports, and the behaviour its phase's
vocabulary covers. What it leaves out is a **port gap**, listed on its ticket with the phase that
completes it, and `roadmap.md` lists the gap under that phase; there is no gap without one. A part of
the C example with no Compose counterpart (an XML document built from code, interface files
reloaded from disk) is not a gap, and the ticket says so.

### `samples/hello`

A port of Raven's `examples/hello`: a 24 sp title, a click counter, and Click me (with a tooltip)
and Quit buttons, centred in a 420 by 220 window. The C example has no timer, so the port has no
`LaunchedEffect`. For it, phase 1 also has `Text(fontSize)` with `TextUnit`/`.sp`,
`Modifier.tooltip` and `application { }` ([section 4](#4-application-host)).

### `samples/xml-translator`

This sample translates Raven XML into compose-raven source.

- **UI**: a `HorizontalSplitter`.
  - The left pane is `CodeEditor(xml, language = "XML")`, starting with the example from
    `docs/XML.md`.
  - The right pane is `CodeEditor(code, readOnly = true, language = "Kotlin")`, using Raven's
    built-in Kotlin language ([section 11](#11-required-raven-changes)).
  - A `Text` below shows the warnings.
  - Translation reruns on every change.
- **Parsing**: Raven's own parser, through `compose-raven-native`'s `raven.cinterop`, which already
  binds `raven_xml.h` (in `compose-raven-xml` from phase 5, in the sample before that, as an
  `implementation` dependency, so no Raven type is in its API). A single adapter,
  `parseRavenXml(text)`, calls `Rxml_document_parse` (UI thread, Raven running) and copies the
  result into a Kotlin `XmlElement(tag, attributes, text, line, children)` tree, then destroys the
  document. It throws `XmlParseException(line, column, reason)` for text that isn't well-formed.
  - Comments are kept as nodes with an empty `tag` (`isComment`), as in Raven's tree, except those
    before the root: Raven keeps them out of the tree, with no getter.
  - Raven gives a node its line only. A column exists only for a parse error.
- **Translator**: `translate(xml: String): Translation(code, warnings)`, working on the Kotlin
  tree, which `translate(root: XmlElement)` takes directly, for the unit tests. A text that doesn't
  parse gives no code and its parse error, with its column, as the one warning. Names are matched
  case-insensitively, through an alias table taken from `docs/XML.md` (also `Name`/`Id`,
  `TextSize`/`FontSize`, and the five action spellings). `Box` is Raven's alias for `SizeBox`, not
  `Overlay`, so it is not in the vocabulary.
- **Mapping** (exactly the [phase 1 vocabulary](#8-component-vocabulary)):

  | XML | Compose |
  |---|---|
  | `Window` | `fun main() = singleWindowApplication(...)` |
  | `VBox`, `HBox`, `Overlay` | `Column`, `Row`, `Box` |
  | `ScrollBox` | `VerticalScroll` / `HorizontalScroll` |
  | `Splitter` | `HorizontalSplitter` / `VerticalSplitter` |
  | `Label` | `Text` |
  | `Button` by `Style` | `Button` / `OutlinedButton` / `TextButton`, with `{ Text(...) }` |
  | `Checkbox` by `Style` | `Checkbox` / `Switch` / `RadioButton`, each in a `Row` with a `Text` |
  | `TextInput` | `TextField` |
  | `TextEditor` | `CodeEditor` |
  | `Slider` | `Slider` |
  | `ProgressBar` | `LinearProgressIndicator` |
  | `Separator` | `HorizontalDivider` / `VerticalDivider` |
  | `Spacer` | `Spacer` |
  | `Table`, with `<Column>`s and `<Row>`s (phase 5) | `Table`, the rows a `listOf` ([Table](#table-phase-5)) |
  | `TileView` (phase 5) | `TileView`, its items left to the app ([TileView](#tileview-phase-5)) |
  | `TreeView` with nested `<Item>`s (phase 5) | `TreeView`, its items by place ([TreeView expansion](#treeview-expansion-phase-5)) |
  | `Slot.*`, `Width`/`Height`, `Min*`/`Max*` | Modifiers |
  | `Spacing` | `Arrangement.spacedBy` |
- **Faithful output**: wherever the XML relies on Raven's `Fill` default, the output adds
  explicit `fillMax*` modifiers. What a child gets depends on what its parent reads in Raven:
  - In a `Column` or `VerticalScroll`, `Slot.HAlign` gives `fillMaxWidth()` (Fill) or
    `align(Alignment.Start/CenterHorizontally/End)`. In a `Row` or `HorizontalScroll`, the same
    for `Slot.VAlign`. In a `Box`, both: `align(...)` first, then `fillMax*()` for an axis that
    fills, since the last element wins on each axis.
  - `Slot.Fill` is `weight` in a `Row`, a `Column` and a splitter (the pane's size). Raven's
    ScrollBox and Overlay ignore it, and so does the output.
  - The window's content fills it: `fillMaxSize()`. Content aligned otherwise goes in a
    `Box(Modifier.fillMaxSize())`, since `TranslatedUi()` has no scope to align in.
  - A root other than `<Window>` gets no implicit fill, and its `Slot` attributes are warnings.
- **State and actions**: each input gets a hoisted
  `var <name> by remember { mutableStateOf(<initial>) }` and is wired as a controlled input. The
  name comes from `Name`, or is generated (`checkbox1`). Actions become stub lambdas, for example
  `onClick = { /* file.save */ }`.
  - The radio buttons of one parent share one `Int` state, the index of the checked one or -1,
    since Raven keeps them exclusive: `selected = radioGroup1 == 0`.
  - A `Checkbox` with text becomes a `Row(verticalAlignment = Alignment.CenterVertically)` of the
    toggle and a `Text`, and the slot Modifier goes on the `Row`.
  - A Slider's `Step` becomes `steps`, the count of values between the ends, when it divides the
    range; otherwise a warning. A TextInput's action, whichever of the action names the XML
    gives it, fires on Enter in Raven, so it becomes `keyboardActions = KeyboardActions(onDone = {
    /* name */ })`. `Password="true"` becomes `visualTransformation = PasswordVisualTransformation()`,
    or an `if` with `VisualTransformation.None` when it is bound; `MaxLength` becomes `maxLength`,
    0 (Raven's no limit) nothing, a bound one `.takeIf { it > 0 }`, and a negative one a warning
    ([TextInput's Password, MaxLength and action in the translator](issues/archive/0201-textinputs-password-maxlength-and-action-in-the-translator.md)).
- **Templates**:
  - Each `<Widget Name="Card" Title="Untitled" Wide="false">` becomes a top-level composable,
    `@Composable fun Card(modifier: Modifier = Modifier, title: String = "Untitled", wide: Boolean = false, content: @Composable () -> Unit = {})`,
    emitted before `TranslatedUi()`.
    - Parameters are renamed to lowerCamelCase.
    - Types come from the default value: `Boolean`, `Float` (a number with a dot), `Int`, or
      `String`.
    - Inputs get `remember` state inside the function.
    - A `<Widgets>` root produces only the functions.
    - Declarations are collected in document order, wherever they are. A name Raven refuses (one
      of its tags, `Children`, `Repeat`...) or a `<Widget>` with no element is a warning, and a
      use of a widget inside its own body is a TODO, as in Raven. A function named like a
      composable it would hide (`Column`) gets `Widget` appended.
  - `<Children/>` becomes the trailing `content` slot, and `<Children Name="x"/>` becomes a slot
    `x: @Composable () -> Unit = {}`. At the use site, children with `Into="x"` go to `x = { }`.
    - A slot takes the scope of the panel its `<Children/>` sits in (`content: @Composable
      RowScope.() -> Unit = {}` in an HBox), so the children given to it are placed as there.
    - `content` goes last, for a trailing lambda. The default content written inside
      `<Children>` is left out with a warning.
  - Layout attributes at the use site become the call's `modifier`, which the function passes to
    its root. Any other attribute that would pass through becomes a warning.
    - The call places the root: the root's written-out `Slot.*`, size and tooltip attributes,
      overridden by the use's, are resolved against the use's parent, including the implicit
      fills.
    - Inside the function, the root keeps only what is computed from parameters, then the call's
      modifier: `Modifier.width((if (wide) 200 else 100).dp).then(modifier)`, so the call wins on
      each axis, as the use's attributes do in Raven.
    - The text inside the use goes to a `Text` parameter.
  - The whole `{...}` expression language is translated into Kotlin, with the type taken from the
    target attribute: `Width="{Wide ? 452 : 220}"` becomes
    `Modifier.width((if (wide) 452 else 220).dp)`. Interpolated text becomes string templates.
    `{Instance}` becomes a comment.
    - As in Raven, `{...}` is computed only inside a `<Widget>`, `<Repeat>` or `<ForEach>`;
      elsewhere braces are ordinary characters. `{{` and `}}` are braces.
    - Each expression gets a static type (`Boolean`, `Int`, `Float`, `String`), and Raven's
      conversions are written out: `+` joins texts unless both sides are numbers, `/` is always a
      `Float` division, a comparison is numeric between numbers and textual otherwise, and a
      truth is a number that isn't 0 or a text that isn't empty. `round` is `floor(x + 0.5f)`.
    - Where Raven reads a text as a number (`'12' * 2`), the output does too, with
      `toFloatOrNull() ?: 0f`. Two cases differ: a `Float` prints as `1.0` where Raven prints `1`,
      and a text "0" or "false" counts as true.
    - An attribute that chooses a composable or an alignment (`Style`, `Orientation`,
      `Slot.HAlign`...) can't be an expression: the default is used, with a warning.
  - `If`/`<If>` becomes `if`, `<Repeat>` becomes `repeat(n) { i -> }`, and `<ForEach>` becomes
    `listOf(...).forEachIndexed { n, x -> }`.
    - A condition written out is decided by the translator, as Raven would: an element left out
      becomes a comment.
    - The default variable names are Raven's (`Index`; `Item` and `Index`). `ForEach` splits a
      written-out list as Raven does (an empty last item is no item), and a computed one with
      `split`.
    - Inputs inside a loop declare their state at the top of the loop's body, one per
      iteration.
  - `<Include>` stays a TODO plus a warning.
  - `Rxml_document_parse` registers no declarations globally and leaves `<Widget>` unexpanded
    ([verified](../spikes/README.md)), so `parseRavenXml` needs no clean-up.
- **Unsupported input** is never refused:
  - An element with no composable, `<Include>`, or an expression that fails to parse becomes
    `// TODO(raven-xml): ...` in its place, plus a warning with its line (Raven gives a node no
    column).
  - An attribute with no equivalent becomes a warning plus a trailing comment.
- **Output**: one compilable file, with 4-space indents. It holds the imports, then
  `@Composable fun TranslatedUi()` with the hoisted state at the top, then `main()` when the root
  is `<Window>`.
- **Tests**: most tests build `XmlElement` trees and check the generated code, as plain unit
  tests. A few headless smoke tests cover `parseRavenXml`. A CI test translates the `.xml` files of
  Raven's `examples/` and **compiles** the output against the current `compose-raven-foundation`,
  so the translator can't drift from the API.
  - It is the check module `samples/xml-examples` (from phase 5; before that, a second executable
    and compilation of the sample), run by `check`: the `raven.compose-xml` plugin translates
    Raven's `examples/` folder, each example in its subpackage of `examples`
    (`music/ui/nowplaying.xml` is `examples.music.ui.Nowplaying`), and its `nativeMain` compiles
    them against foundation. The tool is an input, so a changed translator always translates again.

### `samples/effects` (phase 5)

A port of Raven's `examples/effects`: a four-column grid of cards, one for each of Raven's eight
built-in effects (`Surface(effect = ShaderEffect.builtin(...), effectStyle = EffectStyle(color,
color2, params))`, ripple over a card it runs across), and a row of the app's two effects,
`wave.spv` and `liquid.spv` (`ShaderEffect.fromFile(path, backdrop, animated)`, liquid reading
what is behind it). A `Card` composable stands for the XML's `<Widget Name="Card">`. The `.spv`
files are read from Raven's `examples/effects` at a path the build writes into the sample, as
`samples/themes` does, not copied. The C example's web-only code (GLSL handed to WebGL) has no
counterpart, as there is no web target. No library change; the headless test checks each card's
effect and style and that both of the app's shaders load
([Designed samples: the three ports' plan](issues/archive/0205-designed-samples-the-three-ports-plan.md)).

### `samples/viewport-opengl` (phase 5)

A port of Raven's `examples/viewport_opengl` over `OpenGLViewport`: the spinning scene in a native
child window, a speed slider, a wireframe switch and a label with the GL renderer. The C example
draws with OpenGL 1.1 on a WGL or GLX context and has no macOS branch; `compose-raven-opengl`
makes a 3.2 core context, so the port draws the same scene with a small vertex and fragment shader
and a vertex buffer, a deviation with no library change. It runs on macOS; Linux is a port gap
that waits for GLX on Linux (graphics extras). The headless test checks the controls and the
viewport's warning; with `RAVEN_GPU_TESTS=1`, a frame is drawn and read back.

### `samples/viewport-vulkan` (phase 5)

A port of Raven's `examples/viewport_vulkan` over `compose-raven-vulkan`: the scene shown both ways,
rendered into the app's own image and shown as a texture (`ImageBitmap.fromVulkanImageView`), and
drawn in Raven's frame by `VulkanViewport(onDraw)`, on Raven's device with the queue lock. The Vulkan
calls come from a cinterop local to the sample (`VK_NO_PROTOTYPES`), against the Vulkan headers
Raven's own build found or fetched, which `-PravenVulkanInclude` overrides; Homebrew's MoltenVK
ships no `vulkan/vulkan.h`. As Raven links no Vulkan library, the sample links none either: it opens
the library Raven opened and resolves each function on Raven's device; the module ships none
([Opt-in modules: graphics extras](issues/archive/0309-opt-in-modules-graphics-extras.md)). It takes
the queue lock with `RavenVulkan.withQueueLock` and redraws its image with `ImageBitmap.invalidate()`
(from batch 18). The headless test checks
the controls and that neither view draws; with `RAVEN_GPU_TESTS=1`, both views draw a frame.

### `samples/carousel` (phase 5)

A port of Raven's `examples/carousel`: five pages in a `HorizontalPager`, the title and the count of
the page shown in a label, check boxes for `loop`, `autoplay` (three seconds) and the orientation,
which swaps `HorizontalPager` for `VerticalPager` over the same hoisted `PagerState`, and Back and
Next buttons, Next going back to the first page from the last when it doesn't loop, as the C
example does. No port gaps; the headless test checks each control
([Overlays and pagers: Carousel](issues/archive/0242-overlays-and-pagers-carousel.md)). Built: the
C example's Back is disabled on the first page unless the pages loop, and Next reads "Get started"
on the last; the port does the same.

### `samples/plot` (phase 5)

A port of Raven's `examples/plot`: three live series of 600 points, one on Y2, a new array each
update; a Bode plot on a log X with fixed, locked Y ranges, `"%g dB"` labels and a cutoff drag line;
and a million-point random walk on a symlog Y, its view read back through `PlotState`. No port
gaps; the headless test checks each plot ([Charts: one model for Plot and Chart](issues/archive/0245-charts-one-model-for-plot-and-chart.md)).
Built: the C example's readings plot, written in its XML, is a fourth `Plot`; Fit all fits the four
`PlotState`s, and the Bode plot's locked ranges stay, as `Rplot_fit` leaves locked axes.
Batch 17 ([Widget extras: Plot extras](issues/archive/0303-widget-extras-plot-extras.md)): the live stream moves to `PlotSeriesData`, and a checkbox per series follows the
legend.

### `samples/charts` (phase 5)

A port of Raven's `examples/charts`: sparklines pushed every second, gauges nudged, pie slices
rescaled in place, and the heatmap retitled from its cell click. No port gaps; the headless test
checks each chart ([Charts: one model for Plot and Chart](issues/archive/0245-charts-one-model-for-plot-and-chart.md)).
Built: the timer ticks by the frame clock, so the test clock drives it; the Dark switch sets the
application's theme around the window (`ChartsApp`), and the test opens that window at its size.

### `samples/diff-view` (phase 5)

A port of Raven's `examples/diff_view`: two versions of `server.c` side by side, the mode and
context controls, the whitespace and case toggles, Previous and Next with "change N of M", and a
note added where a line is clicked. The two files are read from Raven's `examples/diff_view` at a
path the build writes into the sample. No port gaps; the headless test checks each control ([Documents: DiffView](issues/archive/0248-documents-diffview.md)).
Built: the C example's review note on line 62 and its status ("Change 2 of 5  -  right line 12")
are kept; the case toggle and the note on a clicked line are the port's, beside them. The files go
under the C example's names through `DiffContent.Files(leftName, rightName)`.

### `samples/web-view` (phase 5)

A port of Raven's `examples/web_view`: Back, Forward (enabled from the state), Reload and Home; an
address field loading on Enter; the title and the loading or error status; a colour picker setting
a CSS variable of the bundled `welcome.html` through `evaluateJavaScript`; "Ask the page for its
size" and its answer; and a log of the page's messages. The page is read from Raven's
`examples/web_view/pages` at a path the build writes into the sample. Without an engine it shows
Raven's message. No port gaps; the headless test checks the controls on the unsupported path
([The web: SystemWebView](issues/archive/0249-the-web-systemwebview.md)).
Built: the address bar follows the page only when its address changes, as the C example's does;
the tint's colour picker is compact, as there, so the harness can't type a colour into it, and the
test checks the rest. Batch 17 ([Widget extras: web view extras](issues/archive/0305-widget-extras-web-view-extras.md)): a page button awaits `raven.call("pickColor")`, answered
from Raven's color picker; external links are refused by `onNavigate` and opened with
`LocalUriHandler`; and a `DropdownMenu` crosses the page.

### `samples/map` (phase 5)

A port of Raven's `examples/map`: tiles it draws itself, offline, from a Kotlin `TileSource` as the
C example draws them from `world.h` (or tiles read from files with `TileSource.files`), the cities'
markers, World, Europe, Americas and Asia flying there with `animateTo`, zoom in and out, a click
on a marker flying to it, and the place and cache usage in a label. `RAVEN_MAP_DEMO`'s tour, the C
example faking a drag and the wheel to show itself, isn't ported: the headless test covers the same
paths through the state. No port gaps ([Maps: raster tiles beside the vector map](issues/archive/0250-maps-raster-tiles-beside-the-vector-map.md)).
Built: the C example hands Raven each tile's pixels; a `TileSource` gives an image's bytes, so the
port draws the same tiles in Kotlin and writes each as a PNG (stored, uncompressed), reading the
outline of the land from Raven's `examples/map/world.h` at a path the build writes in. The
status's counts come from the source; a click during a flight starts from the zoom shown then, as
in the C example.

### `samples/pdf` (phase 5)

A port of Raven's `examples/pdf`: the three-page invoice written with `buildPdf` and shown at the
start, Open... and Save... through the file dialogs, Print..., Previous and Next with "Page N of
M", zoom out and in with its percentage (over `PdfViewState`'s observable zoom), the fit, and the
document's title. No port gaps; the headless test checks each control, those needing PDFium
returning early without it ([Printing and PDF documents: what Kotlin exposes](issues/archive/0252-printing-and-pdf-documents-what-kotlin-exposes.md)). Batch 17 adds a find row, an Invoice / Manual picker
(the manual bundled), an outline sidebar (`TreeView`) and "Page *label* of *count*"
([PdfView: find](issues/archive/0387-pdfview-find.md), [PdfView: links, outline, page labels and metadata](issues/archive/0390-pdfview-links-outline-page-labels-and-metadata.md)).
Built: Open reads the file's bytes, as the C example does, so Save writes whatever is shown; the
file dialogs are compose-raven's own (`openFileDialog`, `saveFileDialog`), which on macOS is the
file browser Raven's native one shows too. A document that needs a password is told in a
`messageBox`, as there. Batch 17 ([Widget extras: search in a PDF](issues/archive/0304-widget-extras-search-in-a-pdf.md), [Widget extras: links, outline and labels in a PDF](issues/archive/0381-widget-extras-links-outline-and-labels-in-a-pdf.md), [Widget extras: printing's result](issues/archive/0307-widget-extras-printings-result.md)): a find field with the match
count, Previous and Next; a bundled "manual" PDF beside the invoice, with an outline sidebar
(`TreeView`), "Page *label* of *count*" and a web link; and the print's result under the toolbar.

### `samples/studio` (phase 5)

A port of Raven's `examples/studio`: the node graph with its typed pins, links refusing a loop
(`canLink`), the selected nodes shown in a label and coloured from the `ColorPicker`; the timeline's
tracks, clips, keys and markers, Play, Pause and Loop over `TimelineState`, the time in a label;
and the presets of both picked from a `ComboBox`. The C example's XML live reload
(`Rxml_set_reload_callback`) has no counterpart: the composition is the source. No port gaps; the
headless test checks each control ([Specialist widgets: Timeline](issues/archive/0277-specialist-widgets-timeline.md), with
[Specialist widgets: NodeGraph](issues/archive/0276-specialist-widgets-nodegraph.md)). **Built**: the Time node's `clock.svg` comes through
`composeResources/`; the theme box's seven entries are looks, dark or light, in an
application-level `RavenTheme`; the node bodies (Noise's slider, the ramp's box and checkbox, a
slider in each added node) are the graph's `content`, their values hoisted. Batch 17
([Widget extras: NodeGraph's view observed](issues/archive/0306-widget-extras-nodegraphs-view-observed.md)): a zoom readout in the toolbar follows the wheel, and `addNode` reads `graphState.view`.

### `samples/blocks` (phase 5)

A sample of compose-raven's own, as no C example uses BlockEditor: a turtle. Kinds for move, turn,
pen up and down, repeat and if; a Run button stepping through the clicked script
(`onScriptClick`), each running block glowing (`state.glow`), its program read through
`state.scripts()`; and a `Canvas` drawing the turtle's path. The program is held in a
`rememberSaveable` string. The headless test runs a script and checks the path ([Specialist widgets: BlockEditor](issues/archive/0278-specialist-widgets-blockeditor.md)).
**Built**: a hat, move, turn, pen down and up, repeat and if (on a "pen is down" condition); a
pure `trace` unrolls the clicked script into steps, which a `LaunchedEffect` applies one by one,
each block glowing for its step; Clear empties the canvas.

### `samples/sketch` (phase 5)

A sample of compose-raven's own proving batch 16, as no C example uses touch or a pen: a drawing
canvas. A pen draws strokes whose width follows its pressure and whose shade follows its tilt
(`penTilt`), the eraser erases, and a finger draws too. The canvas is `transformable` (pinch,
trackpad pinch, Ctrl+scroll), and a long press on a stroke opens a menu with "Delete". The headless
tests drive it with `performPenInput`, `performTouchInput` and `performTrackpadInput`
([Touch and pen: the pen](issues/archive/0371-touch-and-pen-the-pen.md)). *As built* ([samples/sketch](issues/archive/0380-samples-sketch.md)): strokes are
kept in page units under the `transformable` view (zoom 25% to 800%), a pen's width up to 10 units
by its pressure and its shade from its lean (upright darkest, 60 degrees the lightest), a finger
drawing 5 wide; the eraser removes the strokes it touches. The menu is a `ContextMenuArea` whose
items read where the long press (a touch right click) was; to fill the page it needed a `modifier`
for its internal Box, added as a compose-raven extra. A pen still in range makes Raven ignore
fingers (its palm rejection), so the tests take it out of reach before a finger's long press.

### `samples/board` (phase 5)

A sample of compose-raven's own proving batch 11: a board of cards in columns, each column a
`LazyColumn`. Cards reorder within a column and move between columns (`dragAndDropSource` and
`dragAndDropTarget`, `DragContent.App` of a card's key); a tap selects a card, a double tap opens
it for editing and a long press opens its menu; text drags between cards' text fields; a collapsing
header sits over the board (`nestedScroll`, animating its own height); and a dragged handle
resizes a column (`draggable`). The headless test drives it with `performMouseInput`
([Gestures and drag: nested scroll](issues/archive/0290-gestures-and-drag-nested-scroll.md)).
Built in [samples/board](issues/archive/0332-samples-board.md): three columns, a card dropped on
another going before it and on a column's empty space to its end; the menu has Rename and Delete,
and the double tap renames. It found two bugs, fixed with it: a `LazyColumn` whose app list lost an
item before the next frame looked up a key past its end (`LazyListItems` now keeps the keys it was
made with), and a drag that started on Raven's Exit counted its first move twice (the drag
detector now measures each step from the last position it saw).

### `samples/sqlite-browser`

A sample of compose-raven's own, not a port: a browser of SQLite databases, proving the lists at
scale against real data. SQLite comes through Touchlab's SQLiter (the driver under SQLDelight's
native one; SQLDelight's own cursor names no columns), linking the system's `libsqlite3`; a file is
opened without changing it (no version check, its own journal mode). The schema `TreeView` (tables
and views; columns, indexes and foreign keys read as they're expanded) sits beside three tabs:
**Rows**, a read-only `Table` over a `List` whose rows are read in 200-row pages of
`LIMIT`/`OFFSET` as the table draws them (sorting by a header is `ORDER BY`), the selected row's
values in full beneath; **SQL**, a `CodeEditor` with a SQL language the sample registers, the first
statement run with Cmd/Ctrl+Enter, a query's own columns in a `Table` (10,000 rows at most), SQLite's
errors in red; **Diagram**, a read-only `NodeGraph` of the tables and their foreign keys, laid out
in layers (Sugiyama) with each column on one row and its links routed square through lanes of their
own (`GraphLink.waypoints`), in
[samples/sqlite-browser: lay the diagram out in layers](issues/archive/0428-samples-sqlite-browser-layered-diagram-layout.md). It starts
on a demo music catalogue of 100,000 tracks made in a temporary file. Built in
[samples/sqlite-browser: build it](issues/archive/0412-samples-sqlite-browser-build-it.md), decided in
[samples/sqlite-browser](issues/archive/0312-samples-sqlite-browser.md). It found that `Table`
copied its list on every composition, which read a lazy list through (fixed: only a
`SnapshotStateList` is copied), that Raven's table has no cell tooltips, and that a node graph's
links couldn't be routed ([change 40](#11-required-raven-changes)).

### `samples/navigation`

The same small app, a list of planets and a page for each, written with each navigation library
compose-raven supports, a tab each: Decompose through `compose-raven-decompose` (components made
outside Compose, `Children` showing them), and Circuit through `compose-raven-circuit` (a presenter
and a UI per screen, `NavigableCircuitContent` showing them). A library's tab is composed only while it is selected,
so only its navigation takes the window's back. The headless test opens pages and comes back by
the page's button and the window's back key, on each tab.

### `samples/lottie` (phase 5)

A sample of compose-raven's own proving `compose-raven-lottie`, as no C example plays Lottie: a
hand-made animation (`files/` in its resources, no licence to track) looping in a
`LottieAnimation` over a `Canvas` that paints behind it, with a play/pause button and a speed
slider. The headless tests drive it with `mainClock`
([Opt-in modules: compose-raven-lottie](issues/archive/0308-opt-in-modules-compose-raven-lottie.md)).
*As built* ([samples/lottie](issues/archive/0406-samples-lottie.md)): `files/orbit.json`, a ring that breathes, a
planet and a translucent moon turning opposite ways, 2 seconds at 60 frames a second, loops over a
grid, played with `restartOnPlay = false` so Play goes on where Pause left it; the speed runs from
0.25x to 3x. The sample reads the progress only in `LottieAnimation`'s lambda: read in composition,
a looping animation would recompose it every frame and the host would never be idle.

### `samples/icons`

A gallery of the bundled Material icons, proving `compose-raven-material-icons-core` and
`-extended` ([Icons: gallery sample and proof](issues/archive/0524-icons-gallery-sample-and-proof.md),
[Icons: the gallery shows the extended set](issues/archive/0527-icons-the-gallery-shows-the-extended-set.md)), in two
parts. At the top, an "Icons in use" panel, bordered and captioned, shows icons as an app shows
them: tinted, following a surface's content colour, in an enabled and a disabled button, and
`Image(Icons.Filled.Star)` in its own black. Below a divider, "All icons" counts the names shown,
and its controls sit over its grid: a
search field (focused on start, Escape clears it, a clear icon while it holds text) matches an
icon's Kotlin name or its file stem; a checkbox for each set, Core (49) and Extended (2,083),
both on at first, a choice of style and of size (18, 24, 36, 48 or 96 dp) and a right-to-left
switch sit beside it, over a lazy grid of the icons of the sets checked, the AutoMirrored ones
first, by name. With neither set checked the grid says to choose one. The catalog, one entry per
name with its getter in each style, is generated at build time from the two modules' manifests and
downloaded drawables (`generateIconCatalog`), so it follows a regenerated manifest. The headless
tests check the search, the sets, the size, right to left and the catalog against the getters, and
render nine previews: one per style, right to left, the query `arrow`, extended only, and 96 dp.
The release executable keeps every icon, as the catalog refers to them all: 29.8 MB.

### `compose-raven-xml` and `raven-xml2compose` (phase 5; published in phase 4)

The translator moves out of the sample into the library module `compose-raven-xml` (package
`raven.compose.xml`), and the sample depends on it. Both are built and tested in this repository in
phase 5; publishing them stays with the release, phase 4. The command-line tool `raven-xml2compose`
(`tools/raven-xml2compose`) is built on the module and starts Raven headless, with no window
(`withHeadlessRaven`). The module's `translateFolder(files, packageName, main)` takes the folder's
files as path and text and returns the Kotlin files and the diagnostics; the tool reads and writes
the files.

```
raven-xml2compose ui/ --out src/nativeMain/kotlin/app/ui --package app.ui [--main main.xml] [--werror]
```

- **One Kotlin file per XML file**, named in PascalCase (`now_playing.xml` becomes
  `NowPlaying.kt`), in the same subfolder of `--out`; a subfolder is a subpackage of `--package`.
  A file whose root is an element also becomes a composable named after the file,
  `NowPlaying(modifier: Modifier = Modifier)`, its root placed by whoever includes it as a
  `<Widget>`'s root is by its call; `Ui` is added to a name its own declarations or the vocabulary
  already take (`ButtonUi`). A `<Window>` root becomes a composable of the window's content. Two
  files that would become the same Kotlin file are an error.
- **`<Include Source>`** resolves relative to the including file, then the folder's root, and
  becomes a call to that file's composable, imported from its package. Shared files are translated
  once, include cycles are errors, and a file that isn't there is a warning. An included file's
  declarations are known in the including file; a file of declarations only (root `<Widgets>`)
  leaves a comment where it is included, and isn't a window's content.
- **Declarations without an include**: Raven registers declarations for the whole app and finds
  files of them where it looks for files, so a file of declarations only is known in every file
  next to it or in a parent folder, included or not (Raven's `music` uses `widgets.xml` so).
- **`main()`** is generated only for the `<Window>` root given with `--main`; a `--main` file that
  isn't there or isn't a `<Window>` is an error.
- **Overwriting**: generated files start with `// Generated by raven-xml2compose from <path>. Do not
  edit.`, and only files with that header are overwritten.
- **Diagnostics** go to stderr as `file:line:column: warning: message` (or `error:`), the column
  1 when Raven gives only the line. A file that doesn't parse is an error, and the others are still
  translated. The exit code is 1 on errors, and `--werror` also fails on warnings; a wrong command
  line is 2. A file whose output path holds a file without the header is an error and isn't
  written.

**Build-time translation** (phase 5): the convention plugin `raven.compose-xml` in `build-logic`,
separate from the resources plugin, translates an app's XML as part of its build:

```kotlin
ravenXml {
    source = "src/nativeMain/xml"
    packageName = "app.ui"
    main = "main.xml"
    werror = false
}
```

- One task per target, `translateRavenXml<Target>`, runs `raven-xml2compose` over the whole
  folder (relative to the project); each subfolder is a subpackage of
  `packageName` (`xml/notes/notes.xml` under `app.ui` is in `app.ui.notes`). Its inputs are the XML
  files and the tool, taken from the tool project's link task, so a changed translator translates
  again; its output, `build/generated/ravenXml/<target>`, is a source directory of `nativeMain`,
  emptied before each run so files of removed XML go too. `ravenXml { tool }` can name another
  executable, which the plugin's own tests use.
- Warnings show in the build's output, a line each as the tool reports them; `werror = true` fails
  the build on them, and errors always do.
- A file the XML names (`<Image Source="drawable/logo.png"/>`) keeps its path, which resolves
  against the resource root: with the resources plugin, that is its path under `composeResources/`.
- Only apps in this repository use it, through the tool's project; apps outside wait for the release.
- The examples check, `samples/xml-examples`, translates Raven's examples through the plugin, each
  example in its subpackage ([Icons and resources: build-time XML translation](issues/archive/0209-icons-and-resources-build-time-xml-translation.md)).
- Its functional tests (`build-logic/src/test`, Gradle TestKit) run a build of their own over a
  stand-in tool: translated then up to date, a changed XML file or tool translating again, warnings
  in the output, `werror`, and errors.

Decided in: [XML to Compose translator sample](issues/archive/0013-xml-to-compose-translator.md),
[Templates in the XML translator](issues/archive/0016-xml-translator-templates.md),
[XML translator as a tool](issues/archive/0030-translator-as-a-tool.md),
[Port the Raven samples to Compose](issues/archive/0014-port-raven-samples.md).

## 11. Required Raven changes

These changes go into the `psh/Raven` fork and are offered upstream later. Changes 1, 3, 4, 5,
6, 7, 8, 9, 10, 11, 13, 14 and 15 are made, one commit each on the `compose-raven` branch, with a C test except
for change 6, which only a real macOS window reaches.

1. **`Rwidget_move_child(Rid parent, int from, int to)`** (required): it moves one child, and
   `to` is counted after the child has been taken out, as in `Rwidget_insert_child`. It keeps
   focus, hover and capture, doesn't replay the appear transition, invalidates layout, and treats
   an index out of range as an error.
2. ~~**Repeated `Rinit`/`Rshutdown` in one process**~~: **not needed**. Repeating them works
   and leaves no memory held ([verified](../spikes/README.md)).
3. **A built-in Kotlin language** (required), next to Java in `src/widgets/syntax.c`:
   - `name = "Kotlin"`, `extensions = "kt;kts"`.
   - The keywords are Prism.js's Kotlin list: `abstract actual annotation as break by catch class
     companion const constructor continue crossinline data do dynamic else enum expect external
     final finally for fun get if import in infix init inline inner interface internal is lateinit
     noinline object open operator out override package private protected public reified return
     sealed set super suspend tailrec this throw to try typealias val var vararg when where
     while`.
   - `constants = "true false null"`.
   - The types are `Int Long Short Byte Float Double Boolean Char String Unit Any Nothing Array
     List MutableList Map MutableMap Set MutableSet Sequence Pair Triple`.
   - Comments are `//` and `/* */`, and strings use `"` and `'`, `"""` for multiline, and `@`
     for annotations.
   - Flags: `R_LANGUAGE_NESTED_COMMENTS | R_LANGUAGE_CHAR_LITERALS`.
   - Known limits: string templates aren't highlighted, labels look like annotations,
     trailing-lambda calls aren't marked as functions, and a keyword right after a `.` may be
     highlighted.

4. **`Rdialog_set_dismiss_callback`** (required, phase 3): it is called when Escape would
   dismiss a dialog (and, since [change 44](#11-required-raven-changes), when a click on its veil
   would, where asked), and it can refuse. `Dialog` then calls `onDismissRequest` and the
   app decides, instead of Raven deleting the content behind Compose's back.
5. **`Rwindow_clear_focus(Rid window)`** (required, phase 3): leaves the window with no focused
   widget, by calling the internal `rvn_window_set_focus(window, NULL)`, as Raven already does when
   the focused widget is disabled or stops being focusable. It's used by
   `LocalFocusManager.clearFocus()`. Until it lands, the flag toggle verified in the
   [spikes](../spikes/README.md) does the same with public API only.
6. **Modifier keys on macOS** (required, a bug fix): Raven's Cocoa `flagsChanged:` asked the event
   for `charactersIgnoringModifiers`, which AppKit refuses for a modifier key with
   `NSInternalInconsistencyException`, so pressing Cmd, Shift, Ctrl or Option in any Raven window
   ended the app. Modifier keys are mapped by key code, so it now passes no characters. Found
   with [samples/hello](issues/archive/0051-samples-hello.md), and checked there by posting Cmd
   presses to the running app.
7. **`Rborder_get_outline`, `Rborder_get_corner_radius` and `Rborder_get_shadow`** (required for
   tests, phase 2): a Border had setters for its outline, corner radii and shadow but no getters,
   so `Surface`'s tests couldn't read them back. Any pointer may be NULL; on a widget that isn't a
   Border they report an error and read zeros; the corner radii are the ones drawn (the Border's
   own, else a style's `R_METRIC_CORNER_RADIUS`). With a C test in `tests/test_layout.c` and the
   language bindings regenerated. Found by
   [Surface, FlowRow and Expander](issues/archive/0064-surface-flowrow-and-expander.md).
8. **The reload callback for theme files** (required, phase 2): Raven reloaded a changed theme
   file without calling `Rxml_set_reload_callback`, which reported interface files only, so
   compose-raven had to re-read the theme names and colours every frame while live reload was on.
   A theme file's reload now calls it with the file's path and whether it loaded, as an interface
   file's does, after the theme was loaded again; a file with a mistake is reported once, not ok,
   when Raven stops trying it again. No function changes, only the header's description of the
   callback. With a C test in `tests/test_themes.c`. Found by
   [RavenTheme and theme files](issues/archive/0065-raventheme-and-theme-files.md), made in
   [Raven reports theme file reloads](issues/archive/0090-raven-reports-theme-file-reloads.md).
9. **`Rwindow_focus` in the null window system** (required for tests, phase 3): headless, every
   window had the keyboard from its creation and the null window system had no `window_focus`, so
   no test could make a window inactive. It now keeps its windows (not the camera-housing
   overlays) and gives the keyboard to the focused one, sending a focus event to each other window
   that loses it, as a window system does. No function changes. With a C test in
   `tests/test_widgets.c`. Made in
   [Windows that come and go, and their owners](issues/archive/0112-windows-that-come-and-go-and-their-owners.md).
10. **`Rtext_input_set_insets(Rid text_input, float start, float end)`** and `Rtext_input_get_insets`
    (required for `TextField`'s icons): room at the start and the end of a text input's text, in
    logical units, beyond the look's margin. The text, caret, placeholder and selection, scrolling
    and placing the caret with the mouse keep to what is left; the background and focus ring stay
    the whole widget, and the desired width grows by both. The start is on the right in
    right-to-left; a negative inset is an error. With a C test in `tests/test_widgets.c`. Made in
    [Leading and trailing icons on TextField](issues/archive/0200-leading-and-trailing-icons-on-textfield.md).
11. **`Rwidget_set_focus_on_click(Rid widget, int enabled)`** and `Rwidget_get_focus_on_click`
    (required for `TextField`'s icons): with false, a click on the widget or inside it leaves the
    keyboard focus where it is, as a toolbar button does, while the click works and Tab still
    reaches what is focusable inside; the window's press checks the widget and its ancestors up to
    a popup. With a C test in `tests/test_widgets.c`. Made in the same ticket.
12. **`Rtexture_create_mask_from_file_async(const char* path)`** (required for `Icon`, made in `67da73d`):
    decodes any image, SVG or raster, keeping only its alpha in `R_TEXTURE_ALPHA8`, which the shader
    samples as white with that alpha, so a tint gives exactly its colour; an SVG is redrawn at each
    scale as a colour texture is. Planned in [Icons and resources: vector icons](issues/archive/0207-icons-and-resources-vector-icons.md).
13. **`Rtext_editor_set_token_color(Rid editor, RToken token, float r, float g, float b, float a)`**
    and `Rtext_editor_clear_token_colors(Rid editor)` (required for `SyntaxTheme`, made in
    `c3d5a2b`): a colour for one kind of token in one editor, over its theme's; Raven's are
    otherwise only the global theme's (`Rtheme_set_token_color`). With
    `Rtext_editor_get_token_color`, the colour the editor paints a kind of token in, for the tests;
    an invalid kind (`R_TOKEN_TEXT` among them) is an error. With a C test in
    `tests/test_text_editor.c`. Planned in
    [Small widgets: the CodeEditor extras](issues/archive/0212-small-widgets-the-codeeditor-extras.md).
14. **`Rtree_view_set_expanded_callback(Rid tree, RTreeExpandCallback callback, void* user_data)`**,
    `typedef void (*RTreeExpandCallback)(Rid tree, Rid item, int expanded, void* user_data)`
    (required for `TreeView`'s controlled expansion, made in `41af6b4`): called for each expansion
    change Raven makes itself (the arrow, a double click, Left and Right, the ancestors a selection
    opens, outermost first, whether the user or `Rtree_view_set_selected_item` selected), not for
    `Rtree_item_set_expanded`. A collapse that moves the selection to the collapsed item reports
    the collapse and then calls the selection-changed callback, which it already did (the plan
    thought it skipped it). With a C test in `tests/test_widgets.c`. Planned in
    [Lists at scale: TreeView expansion and item operations](issues/archive/0217-lists-at-scale-treeview-expansion-and-item-operations.md).

15. **Toast message ids**: `int Rtoast_show_message(Rid toast, const char* text, RToastKind kind,
    double seconds)` returning the message's id, `Rtoast_hide_message(Rid toast, int id)` hiding it
    or taking it out of the queue, and `Rtoast_set_message_ended_callback(Rid toast,
    RToastEndedCallback callback, void* user_data)`, `typedef void (*RToastEndedCallback)(Rid toast,
    int id, int by_action, void* user_data)` (required for `showSnackbar`'s result, made in
    `2df5ca5`): called once for every message that goes, timed out, hidden, cleared, replaced or
    ended by its button (after the action callback), once the toast is done changing. Raven
    reported only the button, and a message had no identity, so the end of one message among
    several couldn't be told. Ids start at 1 and aren't reused; the messages of `Rtoast_show` and
    the notifications have them too. With a C test in `tests/test_more_widgets.c`. Planned in [Overlays and pagers: Toast](issues/archive/0243-overlays-and-pagers-toast.md).

16. **`Rpdf_view_set_zoom_changed_callback(Rid view, RPdfZoomChangedCallback callback, void*
    user_data)`**, `typedef void (*RPdfZoomChangedCallback)(Rid view, float zoom, RPdfFit fit, void*
    user_data)` (required for `PdfViewState`'s observable zoom, made in `12d9ac8`): called when the
    user zooms (Ctrl + wheel, Ctrl + = and -, a pinch, the fit becoming None) or fits the width
    (Ctrl + 0, reported once the layout gives its zoom, changed or not), and when a fit gives a new
    zoom because the view was resized or a document shown; not for `Rpdf_view_set_zoom` and
    `Rpdf_view_set_fit`. Raven reported only the page, so the `pdf` example polls the zoom on a
    timer. With a C test in `tests/test_pdf.c`, which runs where PDFium is. Planned in [Documents: PdfView](issues/archive/0247-documents-pdfview.md).

17. **The vector map's own names** (required so that upstream's map keeps `Map`, made in `6b6bfdf`): the
    fork's vector map widget, already the class `VectorMap`, has its C API renamed from `Rmap_*` to
    `Rvector_map_*`, `R_WIDGET_MAP` to `R_WIDGET_VECTOR_MAP` and `RAVEN_WITH_MAP` to
    `RAVEN_WITH_VECTOR_MAP`, with `test_vector_map` and `vector_map_benchmark`; upstream's MapView
    owns `<Map>` and `Rmap_view_*`. Planned in [Maps: raster tiles beside the vector map](issues/archive/0250-maps-raster-tiles-beside-the-vector-map.md).

18. **`Rwidget_capture_pointer(Rid widget)`** and **`Rwidget_release_pointer(Rid widget)`**
    (required for gestures): the internal capture made public, so an application's event callback
    keeps a drag's moves and release once the pointer leaves its widget, as Raven's own widgets do.
    The captured widget alone gets the pointer's events, without bubbling, until the last button is
    released. With a C test. Made in `378e8be`, with `Rwidget_has_pointer_capture(Rid widget)`
    too; capture also ends when a drag and drop starts. Planned in [Gestures and drag: pointerInput and drag gestures](issues/archive/0288-gestures-and-drag-pointerinput-and-drag-gestures.md);
    built in [Raven: pointer capture](issues/archive/0317-raven-pointer-capture.md).

19. **`Rdrag_set_operations(Ruint operations)`**, **`Rdrag_set_finished_callback(RDragFinishedCallback
    callback, void* user_data)`** and **`RDropEvent.operation`** (required for
    `onTransferCompleted` and moving text): called right after `Rdrag_begin`, they let a drag inside
    the app be a move or a copy (Alt/Option) and tell its source once, however it ends, what was
    done. Raven told only the source of a drag out of the window. With a C test. Made in
    `e545919`: a drop from another application is a copy; a drag that leaves the window tells its
    source what the other application, or a drop back in the application, did. Planned in
    [Gestures and drag: drag and drop inside the app](issues/archive/0289-gestures-and-drag-drag-and-drop-inside-the-app.md);
    built in [Raven: a drag's result inside the app](issues/archive/0321-raven-drag-result-inside-the-app.md).

20. **Text widgets drag and drop text** (required for dragging text): a press inside the selection
    and a move past the slop drag it (`text/plain`); the fields take dropped text at a drop caret
    under the pointer, and a move removes the text at the source once it was taken (change 19), as
    one undo step. No new API, in `textedit.c` and the fields over it. With a C test. Made in
    `5653a0f`, in `TextInput` and `TextEditor`, through a new class hook (`drop`) that an
    application's drop callback replaces; the touch long press follows with change 30. Planned in
    [Gestures and drag: drag and drop inside the app](issues/archive/0289-gestures-and-drag-drag-and-drop-inside-the-app.md);
    built in [Raven: text widgets drag and drop text](issues/archive/0323-raven-text-widgets-drag-and-drop-text.md).

21. **`Rscroll_box_set_scroll_hook(Rid box, RScrollHook hook, void* user_data)`**, `typedef void
    (*RScrollHook)(Rid box, RScrollHookPhase phase, RScrollSource source, float available_x, float
    available_y, float* consumed_x, float* consumed_y, void* user_data)` (required for
    `nestedScroll`): each scroll of the user (wheel, touch, a glide's step) offered before the box
    applies it (`R_SCROLL_HOOK_PRE`, what is consumed taken off it) and after
    (`R_SCROLL_HOOK_POST`, with what was left). Not scrollbar drags, keys or
    `Rscroll_box_set_offset`. With a C test. Made in `74685b5`: offered `available` is a change of
    the offset (positive towards the end), and what is left is all that lay past the end once the
    box got there. Planned in [Gestures and drag: nested scroll](issues/archive/0290-gestures-and-drag-nested-scroll.md);
    built in [Raven: scroll box scroll hook](issues/archive/0327-raven-scroll-box-scroll-hook.md).

22. **`Rscroll_box_get_drawn_offset(Rid box, float* x, float* y)`** and
    **`Rscroll_box_animate_offset(Rid box, float x, float y)`** (required for the drawn scroll
    position and `animateScrollTo`): the offset drawn this frame while the box glides, and a
    target reached with the box's spring, as the wheel's is. `Rscroll_box_get_offset` stays the
    target and `Rscroll_box_set_offset` still jumps. With a C test. Made in `eb35807`, with one
    correction: `Rscroll_box_set_offset` already glided (and `test_animation` relies on it), so it
    keeps its glide and `Rscroll_box_animate_offset` is the same scroll under the name a binding's
    animated scroll asks for; both are now documented. `Rscroll_box_jump_to_offset` (`e7000e3`)
    was added for a scroll that must not glide (Compose's `scrollTo`). Planned in [Gestures and drag: nested scroll](issues/archive/0290-gestures-and-drag-nested-scroll.md);
    built in [Raven: scroll box drawn offset and animated offset](issues/archive/0329-raven-scroll-box-drawn-offset.md).

23. **`Rpopup_set_dismiss_callback(Rid content, RPopupDismissCallback callback, void* user_data)`**,
    `typedef int (*RPopupDismissCallback)(Rid content, RPopupDismissReason reason, void*
    user_data)` with `R_POPUP_DISMISS_CLICK_OUTSIDE` and `R_POPUP_DISMISS_ESCAPE` (required for a
    controlled `Popup`): asked before a light dismissal, false keeping the popup open. Raven closed
    popups without asking, and `Rdialog_set_dismiss_callback` is for dialogs only and gives no
    reason. With a C test. Made in `c0c4126`. Planned in [Popups and motion: Popup](issues/archive/0291-popups-and-motion-popup.md);
    built in [Raven: popup dismiss callback](issues/archive/0333-raven-popup-dismiss-callback.md).

24. **`Rpopup_set_position(Rid content, float x, float y)`** (required for a `Popup` that follows its
    parent): moves an open popup, kept inside the window. Raven placed a popup once, at
    `Rpopup_open`. With a C test. Made in `1ba3823`. Planned in [Popups and motion: Popup](issues/archive/0291-popups-and-motion-popup.md);
    built in [Raven: moving an open popup](issues/archive/0335-raven-moving-an-open-popup.md).

25. **`Rwidget_set_render_transform(Rid widget, float translate_x, float translate_y, float scale_x,
    float scale_y, float origin_x, float origin_y)`** (required for enter and exit transitions with
    their specs, and `graphicsLayer`): moves and scales what a widget and its children draw, not
    its layout or hit-testing, as a transition does. Raven had only opacity for that. With a C
    test. Made in `098c81c`. Planned in [Popups and motion: exit transitions](issues/archive/0292-popups-and-motion-exit-transitions.md);
    built in [Raven: render transform](issues/archive/0338-raven-render-transform.md).

26. **`Rtable_get_row_at(Rid table, float local_x, float local_y)`** (required for a table's context
    menu and drops on it): the row under a point, -1 for none, as `Rtree_view_get_item_at` gives a
    tree's item. With a C test. Made in `0414bc4`. Planned in [Lists at scale, continued: Table extras](issues/archive/0296-lists-at-scale-continued-table-extras.md);
    built in [Raven: table row at a point](issues/archive/0348-raven-table-row-at-a-point.md).

27. **`Rtable_set_column_resized_callback(Rid table, RTableColumnResizedCallback callback, void*
    user_data)`**, `typedef void (*RTableColumnResizedCallback)(Rid table, int column, float width,
    void* user_data)` (required for keeping the widths the user sets): called as the user drags a
    column's edge, not for `Rtable_set_column_width`. With a C test. Made in `db5699b`. Planned in [Lists at scale, continued: Table extras](issues/archive/0296-lists-at-scale-continued-table-extras.md).
    Built in [Raven: table column resized callback](issues/archive/0350-raven-table-column-resized-callback.md).

28. **`Rcustom_set_layout_callbacks(Rid widget, RCustomMeasureCallback measure, RCustomArrangeCallback
    arrange, void* user_data)`**, with **`Rwidget_measure_child(Rid child, float* width, float*
    height)`** and **`Rwidget_arrange_child(Rid child, float x, float y, float width, float height)`**
    allowed only inside them (required for `Layout`): a custom widget that holds children and lays
    them out through the application, in Raven's measure-then-arrange. Raven's custom widget only
    painted and reported a size. With a C test. Made in `92e9779`. Planned in [Layout and direction: custom Layout](issues/archive/0300-layout-and-direction-custom-layout.md).
    Built in [Raven: custom widget layout callbacks](issues/archive/0362-raven-custom-widget-layout-callbacks.md).

29. **`REvent.pointer_type`** (`R_POINTER_MOUSE`, `_TOUCH`, `_PEN`, `_ERASER`), **`REvent.pressure`**,
    **`REvent.tilt_x`, `tilt_y`** and **`rotation`** (required for Compose's pointer types and
    pressure): set on every mouse event, the ones Raven emulates from fingers and pens included.
    Only the window-wide `Rwindow_is_touch_active` hinted at the pointer before. With a C test. Made in `e4121bb`.
    Planned in [Touch and pen: pointers from Raven's fingers](issues/archive/0368-touch-and-pen-pointers-from-ravens-fingers.md) and [Touch and pen: the pen](issues/archive/0371-touch-and-pen-the-pen.md).
    Built in [Raven: pointer data in REvent](issues/archive/0373-raven-pointer-data-in-revent.md).

30. **`Rwidget_set_touch_long_press(Rid widget, RTouchLongPress mode)`** (`R_TOUCH_LONG_PRESS_CLICK`,
    the default, or `R_TOUCH_LONG_PRESS_DRAG`) and **`REvent.long_press`** (required for long-press
    drags and touch transfers): in `DRAG` mode a long press becomes a held left button the finger
    then drags, so `Rdrag_begin` works; a swipe still scrolls. A long press was only a right click.
    With a C test. Made in `ce2891d`. Planned in [Touch and pen: long press](issues/archive/0370-touch-and-pen-long-press.md).
    Built in [Raven: a touch long press that drags](issues/archive/0375-raven-a-touch-long-press-that-drags.md); the XML attribute is
    `Touch.LongPressMode`, the window's `Touch.LongPress` being the delay.

31. **`Rplot_set_series_toggled_callback(Rid plot, RPlotSeriesCallback callback, void*
    user_data)`** (required for controlled series visibility): called when the user toggles a series
    in the legend, not for `Rplot_set_series_visible`. **Already in Raven**: the Plot widget has had it
    since it arrived (as `RPlotSeriesCallback`), so no fork change was needed; the C test gained a check
    that the app's own toggle is silent (commit `f13c988`), in [Raven: plot series toggled callback](issues/archive/0382-raven-plot-series-toggled-callback.md).
    Planned in [Widget extras: Plot extras](issues/archive/0303-widget-extras-plot-extras.md).

32. **`Rpdf_view_find(Rid view, const char* text, int flags)`** (`R_PDF_FIND_MATCH_CASE`,
    `_WHOLE_WORD`), **`_get_match_count`**, **`_set_current_match`**, **`_get_current_match`** and
    **`_get_match_page`** (required for `PdfViewState.find`): every page searched through PDFium,
    synchronously, the matches highlighted and the current one scrolled into view. Raven gave only a
    page's text. With a C test. Made in `bca316c` (bindings `bc7f3a2`). Planned in [Widget extras: search in a PDF](issues/archive/0304-widget-extras-search-in-a-pdf.md).
    Built in [Raven: find in a PDF view](issues/archive/0385-raven-find-in-a-pdf-view.md), verified with PDFium.

33. **PdfView links, outline, page labels and metadata** (required for `onLinkClick`, `outline`,
    `pageLabel` and `metadata`): a link clicked (inside ones followed, web ones to
    `Rpdf_view_set_link_callback` or `Ropen_url`), `Rpdf_view_get_outline_count`, `_title`,
    `_depth`, `_page` and `Rpdf_view_show_outline_item`, `Rpdf_view_get_page_label` and
    `Rpdf_view_get_metadata`. With a C test. Made in `d0dbff9`. Planned in [Widget extras: links, outline and labels in a PDF](issues/archive/0381-widget-extras-links-outline-and-labels-in-a-pdf.md).
    Built in [Raven: PDF view links, outline, page labels and metadata](issues/archive/0388-raven-pdf-view-links-outline-page-labels-and-metadata.md), verified with PDFium.

34. **`window.raven.call(name, value)`**, **`Rsystem_web_view_set_call_callback`** and
    **`Rsystem_web_view_reply(Rid view, uint64_t id, const char* result, const char* error)`**
    (required for `rememberWebViewBridge`): a page's call awaiting the application's reply, rejected
    by Raven without a callback or when the page navigates first. Messages were one-way. With a C
    test. Made in `6725af8`. Planned in [Widget extras: web view extras](issues/archive/0305-widget-extras-web-view-extras.md).
    Built in [Raven: system web view calls with replies](issues/archive/0391-raven-system-web-view-calls-with-replies.md); tested over WKWebView, the WebView2 script changed alike but not run.

35. **`Rsystem_web_view_set_navigation_callback(Rid view, RSystemWebViewNavigationCallback callback,
    void* user_data)`**, the callback given the URL and `new_window` and returning whether to go
    (required for `onNavigate`): main-frame navigations the page starts, on the UI thread. With a C
    test. Made in `677797b`. Planned in [Widget extras: web view extras](issues/archive/0305-widget-extras-web-view-extras.md).
    Built in [Raven: system web view navigation callback](issues/archive/0393-raven-system-web-view-navigation-callback.md); tested over WKWebView, WebView2's hook not run.

36. **Raven's drawing cut out of a SystemWebView** (required for menus and popups over a
    `WebView`): what Raven paints over the widget tree, cut out of a native view it overlaps as
    rectangles (a window region on Windows, a mask layer on macOS). It went under the view. With a C
    test of the rectangles. Made in `1242f53`. Planned in [Widget extras: web view extras](issues/archive/0305-widget-extras-web-view-extras.md).
    Built in [Raven: drawing over a system web view](issues/archive/0395-raven-drawing-over-a-system-web-view.md); the rectangles and the WebKit mask tested, not looked at by eye, WebView2's region not run.

37. **`Rnode_graph_set_view_changed_callback(Rid graph, RNodeGraphViewChangedCallback callback,
    void* user_data)`** (required for an observable `NodeGraphState.view`): the user's pans and
    zooms, the target view, not for `Rnode_graph_set_view` or `_frame_all`. With a C test. Made in `fc8be3d`. Planned in
    [Widget extras: NodeGraph's view observed](issues/archive/0306-widget-extras-nodegraphs-view-observed.md).
    Built in [Raven: NodeGraph view changed callback](issues/archive/0398-raven-nodegraph-view-changed-callback.md).

38. **`Rpdf_print_get_last_result(void)`** (`R_PDF_PRINT_SENT`, `_CANCELLED`, `_FAILED`) (required
    for `PrintResult`): the last print's result, the functions' returns unchanged; macOS's print panel
    run apart from the operation so a cancel is known. With a C test. Made in `9487b42`. Planned in [Widget extras: printing's result](issues/archive/0307-widget-extras-printings-result.md).
    Built in [Raven: a print's result](issues/archive/0401-raven-a-prints-result.md); the dialogs' Cancel not checked by hand.

39. **`Rtable_set_cell_tooltip_callback(Rid table, RTableCellTooltipCallback callback, void*
    user_data)`**, `typedef const char* (*RTableCellTooltipCallback)(Rid table, int row, int column,
    void* user_data)` (required for a table's cell tooltips): asked when the pointer comes to rest on
    another cell of the rows, the text returned (NULL or "" for none) shown as the table's tooltip
    with the window's own delay and look, replacing a tooltip set on the table while a cell shows
    one. Lists and trees don't take it until something needs it. With a C test. Made in `94753c3`.
    Built in [Raven: table cell tooltips](issues/archive/0413-raven-table-cell-tooltips.md), found by
    `samples/sqlite-browser`.
40. **`Rnode_graph_set_link_waypoints(Rid graph, int link, const float* xy, int count)`** and
    **`Rnode_graph_get_link_waypoints(Rid graph, int link, float* xy, int max)`** (required for a
    diagram's routed links): up to 16 points a link goes through on the canvas. A Step link runs
    through them square, each point a lane (its x) and the height it leaves the lane at (its y), so
    its runs stay square when a node moves; the other shapes go from point to point. Kept as given
    when nodes move. With a C test. Made in `eced3953`. Built in
    [Raven: NodeGraph link waypoints](issues/archive/0429-raven-nodegraph-link-waypoints.md), found by
    `samples/sqlite-browser`.
41. **Justify, line spacing and slot sizes** (required for Compose's arrangements, `FlowRow`'s,
    `fillMax*(fraction)`, `weight(fill = false)`, `matchParentSize`, a lazy list's `contentPadding`
    and `fillParentMax*`), each defaulting to what Raven does now, so no existing layout changes:
    - `Rpanel_set_justify(Rid panel, RJustify justify)`, `R_JUSTIFY_START` (the default),
      `_CENTER`, `_END`, `_SPACE_BETWEEN`, `_SPACE_AROUND`, `_SPACE_EVENLY`: where a VBox or HBox
      puts the room its fill slots leave, and a WrapBox each line's. Start and end follow the
      right-to-left mirror.
    - `Rwrap_box_set_line_spacing(Rid box, float spacing)`: the gap between lines; negative (the
      default) is the panel's spacing. `Rwrap_box_set_line_alignment(Rid box, RVAlign align)`:
      where an item shorter than its line sits in it, `R_VALIGN_TOP` by default.
    - `Rslot_set_fraction(Rid child, float width, float height)`: the child that fraction of its
      panel's inner width or height, 0 (the default) for none. VBox, HBox, Overlay, and ScrollBox,
      where it is a fraction of the viewport.
    - `Rslot_set_fill_loose(Rid child, int loose)`: a fill slot at most its share and otherwise
      its child's desired size, the rest going to the justify; `R_FALSE` by default. VBox, HBox.
    - `Rslot_set_measured(Rid child, int measured)`: `R_FALSE` leaves the child out of its
      panel's measuring, so it takes the panel's size without adding to it; `R_TRUE` by default.
      Overlay.
    - `Rscroll_box_set_content_padding(Rid box, float left, float top, float right, float bottom)`:
      room around the content that scrolls with it, counted in the offset range and in
      `Rscroll_box_scroll_to_end`; 0 by default.

    `Rpanel_get_justify` reads a justify back, and a ScrollBox takes a justify too, applied while its
    content is shorter than its view (commit `8b11e16b`, for `LazyColumn`'s and `verticalScroll`'s
    arrangements). XML: `Justify`, `LineSpacing`, `LineAlignment`,
    `ContentPadding`, `Slot.Fraction`, `Slot.FillLoose`, `Slot.Measured`. With C tests (commit
    `94d4aad3`). Planned in [Compose parity: layout, arrangements and sizes](issues/archive/0433-compose-parity-layout-arrangements-and-sizes.md),
    widened by [Compose parity: scrolling and lazy lists](issues/archive/0440-compose-parity-scrolling-and-lazy-lists.md),
    built in [Raven: justify, line spacing and slot sizes](issues/archive/0454-raven-justify-line-spacing-and-slot-sizes.md).
42. **Text: line limits, styled spans and an input's selection** (required for `Text(maxLines,
    overflow)`, `AnnotatedString`, `TextFieldValue` and `TextFieldState`), each defaulting to what
    Raven does now:
    - `Rlabel_set_max_lines(Rid label, int lines)`, 0 (the default) for none, and
      `Rlabel_set_overflow(Rid label, RTextOverflow overflow)`, `R_TEXT_OVERFLOW_CLIP` (the
      default), `_ELLIPSIS`, `_VISIBLE`; for plain, Markdown and spanned text.
    - `Rlabel_set_spans(Rid label, const RTextSpan* spans, int count)`: ranges of the text (in
      UTF-8 bytes) with a colour, a background, bold, italic, a size, a font, underline,
      line-through and a link (given to `Rlabel_set_link_callback`), each unset field the label's
      own; 0 spans (the default) is the label as now. Markdown's runs take any colour for it.
    - `Rtext_input_get_selection(Rid input, int* start, int* end)` and
      `Rtext_input_set_selection(Rid input, int start, int end)`, in characters, the caret where
      they are equal; and `Rtext_input_set_selection_callback(Rid input, RTextInputSelectionCallback
      callback, void* user_data)`, called when the selection or caret moves without the text
      changing (NULL, the default, for none). The changed callback is unchanged.

    As built: a styled label is laid out as one Markdown paragraph, spaced as a plain label's;
    `Rlabel_get_max_lines` and `Rlabel_get_overflow` read them back; XML `MaxLines` and `Overflow`.
    `Rtext_input_set_text` still puts the caret at the end, as before (the selection is set after
    it). With C tests (commit `4414d30c`). Planned in [Compose parity: text](issues/archive/0436-compose-parity-text.md),
    built in [Raven: line limits, styled spans and an input's selection](issues/archive/0460-raven-line-limits-styled-spans-and-an-inputs-selection.md).
43. **`Rwindow_move_focus(Rid window, RFocusMove move)`**, `R_FOCUS_NEXT` and `R_FOCUS_PREVIOUS`
    (required for `FocusManager.moveFocus` and the `onNext`/`onPrevious` IME actions): moves the
    keyboard focus as Tab and Shift+Tab do, in their order, wrapping as they wrap, and returns
    `R_FALSE` when nothing could take it. Nothing changes for an application that doesn't call it.
    It shares Tab's code, so it skips disabled and unfocusable widgets, stays inside an open dialog
    and scrolls the widget into view, and it moves the focus where Tab is turned off. With a C test
    (commit `c82b8209`). Planned in [Compose parity: interaction and semantics](issues/archive/0441-compose-parity-interaction-and-semantics.md),
    built in [Raven: moving focus](issues/archive/0465-raven-moving-focus.md). Its upstream proposal is
    [on hold](issues/on-hold/0466-propose-moving-focus-upstream.md).
44. **The desktop's dark mode, and a dialog dismissed from outside** (required for
    `isSystemInDarkTheme` and `DialogProperties(dismissOnClickOutside)`), each leaving what Raven
    does now unchanged by default:
    - `Rtheme_get_system_dark` answers on macOS (the app's effective appearance), Windows
      (`AppsUseLightTheme`) and GNOME (the settings portal's `color-scheme`), still -1 where the
      desktop doesn't tell; `Rtheme_set_system_dark_callback(RSystemDarkCallback callback, void*
      user_data)` is called when it changes (NULL, the default, for none). `Rtheme_follow_system`
      stays off by default and now works on those desktops.
    - `Rdialog_set_dismiss_on_click_outside(Rid dialog, int enabled)`: a click on the scrim calls
      the dismiss callback, as Escape does; `R_FALSE` by default, so a dialog stays modal as now.

    A click within the dialog's rectangle never dismisses it, even on a part that takes no clicks.
    Raven's XML has no dialog element, so there is no XML attribute. With C tests (commit
    `0107efb0`). Planned in [Compose parity: platform shims](issues/archive/0443-compose-parity-platform-shims.md),
    built in [Raven: the desktop's dark mode and dialogs dismissed from outside](issues/archive/0475-raven-the-desktops-dark-mode-and-dialogs-dismissed-from-outside.md). Its
    upstream proposal is [on hold](issues/on-hold/0476-propose-the-desktops-dark-mode-and-dialogs-dismissed-from-outside-upstream.md).
45. **`Rimage_set_rotation(Rid image, float degrees)`** and `Rimage_set_rotation_origin(Rid image,
    float x, float y)` (fractions of its size, 0.5 by default) (required for `Modifier.rotate` and
    `rotationZ` on `Image` and `Icon`): an image widget's picture turned clockwise, drawn with
    `Rdraw_image_rotated`; 0 by default, so nothing changes. Its layout and hit-testing stay
    unturned; its corner radius isn't drawn while it is turned. XML `Rotation` and
    `RotationOrigin`. The Metal shader now turns rotated quads, which it didn't, so
    `Rdraw_image_rotated` itself now works on Metal. With a C test (commit `3ade13ad`). Planned
    in [Compose parity: rotation](issues/archive/0446-compose-parity-rotation.md), built in
    [Raven: image rotation](issues/archive/0480-raven-image-rotation.md). Its upstream proposal is
    [on hold](issues/on-hold/0481-propose-image-rotation-upstream.md).
46. **Rounded clipping** (required for `Modifier.clip(shape)` and `Surface(shape)` cutting their
    content): `RDrawInstance` gains `round_clip[4]` (the innermost rounded clip's box) and
    `clip_radii[4]` (top-left, top-right, bottom-right, bottom-left) after `flags`, 112 bytes in
    all, 0 by default, and every backend's shader (Metal, Vulkan, WebGL; the null
    backend ignores it) fades the clip's corners with an anti-aliased rounded-rectangle test;
    `Rwidget_set_clip_radii(Rid widget, float tl, float tr, float br, float bl)` makes a clipping
    widget (`Rwidget_set_clipping`) clip its subtree to its rounded bounds, 0 by default, so
    nothing changes. The painter keeps one rounded clip, the innermost, intersected with the box
    clips; the render transform scales its radii; text is cut too. XML `ClipRadius` (one or four
    numbers; a `Timeline` keeps its own `ClipRadius`). With C tests on Metal and Vulkan (commit
    `9eeb0d20`). Planned in
    [Compose parity: rounded clipping](issues/archive/0447-compose-parity-rounded-clipping.md),
    built in [Raven: rounded clipping](issues/archive/0483-raven-rounded-clipping.md).
47. **`Rseparator_set_thickness(Rid separator, float thickness)`** (required for
    `HorizontalDivider(thickness)` and `VerticalDivider(thickness)`): the separator's line that
    thick, measured and painted so, centred as now; 1 by default, so nothing changes. XML
    `Thickness`. With a C test (commit `6892a8bb`). Planned in [Compose parity: dividers and Surface](issues/archive/0486-compose-parity-dividers-and-surface.md),
    built in [Raven: separator thickness](issues/archive/0489-raven-separator-thickness.md). Its upstream proposal is
    [on hold](issues/on-hold/0490-propose-separator-thickness-upstream.md).
48. **`Rwindow_set_key_filter(Rid window, RKeyFilter filter, void* user_data)`**, `typedef int
    (*RKeyFilter)(Rid window, Rid focused, const REvent* event, void* user_data)` (required for
    `onPreviewKeyEvent`): called with each key event and the focused widget before Raven dispatches
    it; returning `R_TRUE` consumes it. NULL (the default) for none, so nothing changes. **Not
    built**: Raven's existing `Rwindow_set_event_hook` is called first in `rvn_window_key` and
    `rvn_window_text` (before popups, the focused widget, Tab's focus moves and the shortcuts) and
    consumes with `R_TRUE`, and `Rwindow_get_focused_widget` gives the focused widget; compose-raven
    already installs that hook on every window it composes, so `onPreviewKeyEvent` is built on it.
    Planned in [Compose parity: the rare gaps](issues/archive/0488-compose-parity-the-rare-gaps.md),
    closed in [Raven: a window's key filter](issues/archive/0493-raven-a-windows-key-filter.md).
49. **`Rsize_box_set_aspect_sizing(Rid size_box, RAspectSizing sizing)`** (required for
    `Modifier.aspectRatio`): `R_ASPECT_SIZING_WIDTH_FIRST` makes a SizeBox with an aspect ratio size
    itself by it, its height following its width (its fixed width, else its fixed height times the
    ratio, else the width its parent gave it at the last layout, with one more pass when that
    changes); `R_ASPECT_SIZING_HEIGHT_FIRST` the other way round; `R_ASPECT_SIZING_CHILD`, the
    default, keeps it its child's size, so nothing changes. XML `AspectSizing`. With a C test
    (commit `749b5237`). Found while building [Layout: size layers](issues/archive/0457-layout-size-layers.md),
    which had planned none: a SizeBox only placed its child at the ratio, so `aspectRatio` couldn't
    size the node as Compose's does. Its upstream proposal is
    [on hold](issues/on-hold/0505-propose-aspect-sizing-upstream.md).
50. **`Rwidget_is_focusable(Rid widget)`** (required for `focusProperties { canFocus }`): whether the
    widget can take the keyboard focus, its type's default or what `Rwidget_set_focusable` gave it,
    so compose-raven gives a widget its own back once `canFocus = false` goes. A getter only:
    nothing changes for an application. With a C check (commit `10c07925`). Found while building
    [Focus: moveFocus and focusProperties](issues/archive/0469-focus-movefocus-and-focusproperties.md),
    which had planned none. Its upstream proposal is
    [on hold](issues/on-hold/0506-propose-a-focusable-getter-upstream.md).

Decided in: [Node model and Applier](issues/archive/0007-node-model-and-applier.md),
[Testing strategy](issues/archive/0012-testing-strategy.md),
[Kotlin highlighting in CodeEditor](issues/archive/0017-kotlin-highlighting.md),
[Multiple windows, dialogs and popups](issues/archive/0024-multiple-windows.md),
[Generic input and focus](issues/archive/0025-generic-input-and-focus.md), [verify-first spikes](../spikes/README.md).

## 12. Differences from Compose

Checked against the code on 2026-12-09. The gaps worth closing are charted on
[Compose parity](issues/maps/0431-compose-parity.md); a row comes out when its gap closes, and one goes in for
each difference that map decides to keep.

| compose-raven | Compose | Section |
|---|---|---|
| On a node that takes no decorations (a docked panel, a popup), `clip(shape)` cuts its children, not the node's own drawing | cuts the composable and its content | [6](#rounded-clipping-compose-parity) |
| `fillMaxWidth`/`fillMaxHeight` on a Row's or Column's main axis behave like `weight(1f)`, and a fraction under 1 is that share of the whole panel | takes all the remaining space, or that share of the space left when the child is measured | [6](#layout-arrangements-and-sizes-compose-parity) |
| `Modifier.rotate` and `graphicsLayer { rotationZ }` turn only an `Image`'s or an `Icon`'s picture; any other composable stays upright, with a one-time warning naming it. In the corpora most uses turn a `Box` or a `Text`, which this leaves upright; turning any widget is planned in [Raven: a widget's render rotation](issues/0507-raven-a-widgets-render-rotation.md) | every composable turned | [6](#rotation-compose-parity) |
| No `rotationX`, `rotationY` or `cameraDistance` | turns out of the screen's plane | [6](#rotation-compose-parity) |
| Under `DrawScope.rotate` and `withTransform`, shadows, glass, shader effects and clips are moved but drawn unturned (a clip as the box around it), with a one-time warning; a path's gradient stays the canvas's, unturned; `withTransform`'s `scale` and `inset` are ignored, with a warning | every drawing turned, scaled and inset | [6](#rotation-compose-parity) |
| `selected` is Raven's checked state, and `ToggleableState.Indeterminate` reads as off: Raven has neither a selected state of its own for a custom widget nor a mixed one | selected and mixed states of their own | [6](#interaction-and-semantics-compose-parity) |
| A toggleable, selectable, merged or cleared panel with no role is given one (checkbox, radio button, group): Raven exposes no role-less widget to screen readers | a node with no role, read by its states | [6](#interaction-and-semantics-compose-parity) |
| No `requiredSize`, `requiredWidth`, `requiredHeight` or `requiredSizeIn` for a size (`requiredWidth` and `requiredHeight` take an `IntrinsicSize` only, as `width` and `height` do) | sizes that override the parent's constraints | [6](#layout-arrangements-and-sizes-compose-parity) |
| No `zIndex`: children draw in their order | `zIndex` reorders drawing | [6](#layout-arrangements-and-sizes-compose-parity) |
| `Box` has no `propagateMinConstraints` | passes its minimum size to its children | [6](#layout-arrangements-and-sizes-compose-parity) |
| No `alignBy` or `FirstBaseline`: a Row aligns by its children's boxes | aligns text by its baseline | [6](#layout-arrangements-and-sizes-compose-parity) |
| No `defaultMinSize` | a minimum that applies when nothing else constrains | [6](#layout-arrangements-and-sizes-compose-parity) |
| `wrapContentSize(unbounded = true)` changes nothing: Raven never lets content be larger than its room | the content may be larger and overflow | [6](#layout-arrangements-and-sizes-compose-parity) |
| `aspectRatio` takes the width its parent offers when nothing sizes it (a Row's remaining width, a Column's or Box's width), else its own width or height; it doesn't try further constraints | tries `maxWidth`, `maxHeight`, `minWidth`, `minHeight` in turn | [6](#layout-arrangements-and-sizes-compose-parity) |
| `Shape` is sealed: `RectangleShape` and `RoundedCornerShape` (`CircleShape` among them) only, no `GenericShape`, `CutCornerShape` or app's own `Shape`; a percentage corner follows a resize a frame late | any `Shape`, its outline made at the size drawn | [6](#drawing-and-colour-compose-parity) |
| A `Layout`'s children, and a `Modifier.layout`'s content, don't measure differently under constraints (their desired size is clamped), and the policy or lambda runs twice: measured unbounded, then arranged (a `Layout` under its size fixed, a `Modifier.layout` under constraints up to it) | children measured under any constraints | [6](#custom-layout-phase-5) |
| No alignment lines, `SubcomposeLayout` or `Layout(contents = …)`; `BoxWithConstraints` settles a frame late | all of them | [6](#custom-layout-phase-5) |
| `IntrinsicSize` is the widget's desired size with its parent's stretch turned off: `Min` and `Max` are the same, a text's minimum width (its longest word) isn't offered, nor are `MeasurePolicy`'s intrinsic functions | each intrinsic measured | [6](#measuring-compose-parity) |
| A `Modifier.layout` that lays out at its unbounded measure constraints' maximum (`layout(constraints.maxWidth, …)`, to fill its parent) asks for no size: it is as big as its parent makes it (with `fillMaxSize`, the parent's size), and its arrange pass gets the real bound | the parent's constraints in both passes | [6](#measuring-compose-parity) |
| `RavenLocale` rather than `Locale.current`; no `stringArrayResource`, and numbers and times are formatted by the app | Compose's intl and resources | [6](#right-to-left-phase-5) |
| Lottie: plain JSON only, no dynamic properties, `clipSpec` or markers; ThorVG renders it, not Compose UI | lottie-compose and Compottie: dotLottie, dynamic properties, clip specs | [8](#lottie-animations-phase-5-compose-raven-lottie) |
| `VerticalScrollbar`, `HorizontalScrollbar` and their adapters and style draw nothing: every ScrollBox draws its own bars, in the theme's look | scrollbars the app places and styles | [6](#scrolling-and-lazy-lists-compose-parity) |
| `verticalScroll`'s and `horizontalScroll`'s `flingBehavior` and `reverseScrolling` are taken and ignored | a custom fling; content scrolled from the end | [6](#scrolling-and-lazy-lists-compose-parity) |
| `verticalScroll(enabled = false)` stops the wheel and a finger, not a drag of Raven's scrollbar or the keys | no user scrolling at all | [6](#scrolling-and-lazy-lists-compose-parity) |
| The scrollbars take no `interactionSource` | an `interactionSource` for hover and drag | [6](#scrolling-and-lazy-lists-compose-parity) |
| `ScrollState` has `scrollToEnd()`; `animateScrollTo` and `animateScrollBy` glide with Raven's spring (an `AnimationSpec` is taken and ignored), and `animateScrollToItem` glides only to an item already composed, jumping further; `ScrollableState` has `dispatchRawDelta`, `scrollBy` and `animateScrollBy`, not `scroll { }` or `stopScroll` | the full scroll state, animated by any spec | [8](#scroll-position-phase-3), [8](#lazy-virtualisation-phase-5) |
| No staggered grids (`LazyVerticalStaggeredGrid`, `LazyHorizontalStaggeredGrid`) | staggered grids | [6](#scrolling-and-lazy-lists-compose-parity) |
| No snapping (`rememberSnapFlingBehavior`), and a `flingBehavior` does nothing | snapping and custom flings | [6](#scrolling-and-lazy-lists-compose-parity) |
| No `reverseLayout` on the lazy lists and grids | lists laid out from the end | [6](#scrolling-and-lazy-lists-compose-parity) |
| `rememberPagerState` takes no `initialPageOffsetFraction` | a pager starting between pages | [6](#scrolling-and-lazy-lists-compose-parity) |
| `fillParentMax*` is a fixed size from the list's size read each frame (one frame filling the item before the list is measured), and not in a sticky header | a constraint from the list's | [6](#scrolling-and-lazy-lists-compose-parity) |
| `ListView` takes a `ListViewState` that can only reveal a row | n/a (no `ListView` in Compose) | [8](#scroll-position-phase-3) |
| `bringIntoView()` takes no `rect`, brings the whole widget and jumps | `bringIntoView(rect)` animates to show a part of it | [8](#scroll-position-phase-3) |
| `DatePicker` is a field with a drop-down calendar, controlled by a `LocalDate`; `TimePicker` a 24-hour field controlled by a `LocalTime` | Material 3's inline calendar and clock dial, driven by `DatePickerState` (UTC milliseconds) and `TimePickerState(is24Hour)` | [8](#date-and-time-pickers-phase-5) |
| `Rating`, `Pagination` and `Breadcrumb` | no counterpart | [8](#rating-pagination-breadcrumb-and-verticalslider-phase-5) |
| `VerticalSlider` is controlled by a `value` | Material 3's `VerticalSlider(state: SliderState)` | [8](#rating-pagination-breadcrumb-and-verticalslider-phase-5) |
| `HorizontalPager`/`VerticalPager` take `loop`, `indicators`, `arrows` and `autoplay`; no `contentPadding`, `pageSpacing`, `pageSize`, `flingBehavior` or `userScrollEnabled` | those parameters; dots, loops and autoplay are the app's to build | [8](#pagers-phase-5) |
| `PagerState` has only `currentPage`, `pageCount`, `scrollToPage` and `animateScrollToPage` | `currentPageOffsetFraction`, `settledPage`, `targetPage`, `isScrollInProgress` and more | [8](#pagers-phase-5) |
| `showSnackbar` takes a `kind` (`SnackbarKind`), `SnackbarHost` a `maxVisible` that stacks messages; no `withDismissAction`, `currentSnackbarData` or `snackbar` slot | no kinds, one message at a time, a dismiss button and custom snackbars | [8](#snackbars-phase-5) |
| `Plot`, `PieChart`, `Gauge`, `Heatmap` and `Sparkline`, drawn by Raven; labels formatted by printf strings; the view is Raven's, and the legend's series visibility unless controlled | no charts (libraries format labels with lambdas, and hoist their views) | [8](#charts-phase-5) |
| `PdfView` with a `PdfViewState`: find, links, an outline, page labels and metadata from PDFium; no text selection | no PDF view | [8](#pdfview-phase-5) |
| `buildPdf { page { } }` returning bytes and `suspend printPdf(...)`: `PrintResult`, no widget | AWT's `PrinterJob`/`Printable` and Android's `PrintManager` | [8](#printing-and-pdf-documents-phase-5) |
| `DiffView` with a `DiffViewState` whose `currentChange` follows navigation only; Raven's rows unbound | no diff view | [8](#diffview-phase-5) |
| `WebView(state)` with one `WebViewState` for observed values and commands; calls from the page with replies (`rememberWebViewBridge`), `onNavigate` allowing or refusing, `nativeHandle`; no progress or back key; Raven's popups cut out of the native view | compose-webview-multiplatform's `WebViewState` and `WebViewNavigator`, loading progress, a request interceptor and a JS bridge with replies | [8](#webview-phase-5) |
| `MapView` (raster, markers) and `VectorMapView` (a MapLibre style), sharing `TileSource` | no maps | [8](#maps-phase-5) |
| `NodeGraph` over app-owned nodes and links, edits controlled; links routed through `waypoints`; its view an observable `var`; no click on a pin's tag | no node graph | [8](#nodegraph-phase-5) |
| `Timeline` over app-owned tracks and items, edits controlled; the playhead in a `TimelineState` Raven plays; its view not observable; the header's mute and lock toggles Raven's, not reported | no timeline | [8](#timeline-phase-5) |
| `BlockEditor` controlled by its program as text, the tree read through a snapshot; undeletable blocks not bound | no block editor | [8](#blockeditor-phase-5) |
| `SyntaxTheme` and `LocalSyntaxTheme` colour `CodeEditor`'s tokens | no code editor | [8](#phase-2-codeeditors-editing-extras) |
| `ApplicationScope.sendNotification` beside `TrayState.sendNotification`, each returning whether the system took it | notifications only through a `TrayState` | [8](#tray-notifications-and-taskbar-phase-5) |
| `Window(taskbarProgress)`, `TaskbarBadge` and `DockMenu` | AWT's `Taskbar` | [8](#tray-notifications-and-taskbar-phase-5) |
| `TextField` takes a `String` placeholder, single line only (a `CodeEditor` edits several lines), and has no `label`, `prefix`, `suffix` or `supportingText`, nor an `OutlinedTextField`: Material's, waiting with [Material 3](issues/on-hold/0439-compose-parity-material-3.md) | a placeholder slot, multi-line, and those slots | [8](#8-component-vocabulary) |
| `Text(softWrap)` is false by default, as Raven's labels are, except that `maxLines` above 1 wraps | true | [8](#fonts-and-text-styling-phase-3) |
| `TextField(String)` puts the caret at the end when the app rewrites the text (`TextFieldValue` and `TextFieldState` keep it) | the caret kept | [6](#text-compose-parity) |
| `TextField(state)` and `BasicTextField(state)` take no `inputTransformation`, `outputTransformation` or `scrollState`, and only `TextFieldLineLimits.SingleLine` | transformations, scrolling and multi-line state fields | [6](#text-compose-parity) |
| `BasicTextField`'s `cursorBrush` is taken and ignored: Raven's caret takes the text's colour; and its field keeps Raven's padding inside | a caret of any brush, a field with no padding | [6](#text-compose-parity) |
| `TextField(maxLength)` limits typing and pasting inside the field | no limit; the app filters in `onValueChange` | [7](#7-events-and-state) |
| `VisualTransformation` is sealed: `None` or `PasswordVisualTransformation` | any `filter(AnnotatedString)` | [7](#7-events-and-state) |
| `tonalElevation` is taken and ignored on every `Surface`: compose-raven has no tonal palette, which belongs to Material 3 | a surface tinted by its elevation | [6](#dividers-and-surface-compose-parity) |
| A divider's `Dp.Hairline` thickness is Raven's one-unit line: Raven has no line one pixel thin | one physical pixel | [6](#dividers-and-surface-compose-parity) |
| `KeyboardOptions.capitalization` is taken and ignored: Raven's fields have no capitalization of their own, and a desktop keyboard none | the on-screen keyboard's capitals | [6](#text-compose-parity) |
| `ImeAction.Previous` shows the on-screen keyboard's Next key: Raven's return keys have no Previous | a Previous key | [6](#text-compose-parity) |
| `CodeEditor(completions)` is a synchronous `(prefix) -> List<Completion>`, called inside Raven's completion callback | no code editor; completions come from the app's own popup | [8](#phase-2-codeeditors-editing-extras) |
| A rejected input change can show for a frame before it reverts | never shown | [7](#7-events-and-state) |
| Plain `Button` is Raven's primary style; `OutlinedButton` is the default style | Material's filled and outlined buttons | [8](#8-component-vocabulary) |
| `CodeEditor`, `HorizontalSplitter`, `VerticalSplitter`, `ComboBox`, `SpinBox` | no counterpart in Compose Foundation | [8](#8-component-vocabulary) |
| `ColorPicker` | no counterpart in Compose Foundation | [8](#colorpicker-phase-3) |
| `SpinBox` shows 2 decimals unless told otherwise (Raven's default) | none | [8](#8-component-vocabulary) |
| No `Modifier.blur` or `paint`, and `DrawScope.scale` has no `pivot` | all of them | [6](#modifiers-that-draw-compose-parity) |
| `drawWithContent`'s content is Raven's widgets, drawn even when `drawContent()` isn't called, and nothing the lambda does around `drawContent()` (a turn, a clip, `drawIntoCanvas`, a recorded `GraphicsLayer`) applies to it; the lambda runs twice a frame, once for each half | the content drawn by `drawContent()` only, under the lambda's transforms | [6](#drawwithcontent-compose-parity) |
| A node's input handlers all go to one layer, the decoration (or own widget) at the chain's first input element | each pointer handler acts on the layer it sits in | [6](#modifiers-that-draw-compose-parity) |
| Compose's opt-in markers (`ExperimentalFoundationApi`, `ExperimentalLayoutApi`, `ExperimentalComposeUiApi`, `ExperimentalMaterial3Api`, `ExperimentalMaterialApi`, `ExperimentalSharedTransitionApi`, `ExperimentalResourceApi`, `InternalComposeUiApi`) and `@Preview`, `@PreviewParameter` and `PreviewParameterProvider` are accepted and do nothing: nothing in compose-raven requires the markers, and a preview renders through the raven skill's `renderPreview` | they mark Compose's own experimental API, and Android Studio renders previews | [8](#8-component-vocabulary) |
| Drawing modifiers on a docked panel, a node graph's node, a window's island or a popup are ignored, with a warning | they draw | [6](#modifiers-that-draw-compose-parity) |
| The system insets (`safeDrawing`, `systemBars`, `ime` and the rest) are always zero, as on desktop Compose; `consumeWindowInsets` is accepted but consumption isn't tracked (no modifier locals), so a `windowInsetsPadding` inside another pads by an app's own insets again | insets follow the system, and a consumed inset pads once | [6](#window-insets-compose-parity) |
| `shadowElevation` and `Modifier.shadow` map to blur and offset as an approximation; `shadow`'s `ambientColor` and `spotColor` are ignored, and its shadow shows only under a `background` beside it | Material elevation, coloured | [8](#8-component-vocabulary) |
| `Shape` is rounded rectangles only | any `Shape` | [8](#8-component-vocabulary) |
| `Expander` | no counterpart | [8](#8-component-vocabulary) |
| Colour defaults are `Unspecified` (the Raven theme), and there is no `disabledContainerColor` | Material defaults read its theme | [8](#8-component-vocabulary) |
| `shape` is one corner radius, and `contentPadding` is symmetric | any shape and padding | [8](#8-component-vocabulary) |
| The look can only be set by the outermost `RavenTheme`, and `RavenTheme.colors` shows only the app theme | nested themes are fully independent | [8](#8-component-vocabulary) |
| No style classes; theme rules by class don't apply | no such concept | [8](#8-component-vocabulary) |
| Buttons, `Checkbox`, `RadioButton` and `Slider` colours take explicit hovered and pressed colours, an extra beside their `interactionSource`, which emits Raven's hover, press and focus | hover and press come from `interactionSource` and indication | [8](#phase-2-theming) |
| `LocalContentColor` reads as the theme's text colour where nothing provides one, and `Text` and `Icon` follow Raven's text colour there (and a `Surface`'s or a button's content colour), with its hover, pressed and disabled states; only a colour an app provides is given them explicitly | the content colour is what is provided, and every `Text` and `Icon` takes it | [6](#drawing-and-colour-compose-parity) |
| `Icon`'s `tint = Color.Unspecified` is the text colour where it sits; an untinted icon is an `Image` | `Unspecified` draws the icon untinted, and the default is `LocalContentColor.current` | [8](#images-and-resources-phase-3) |
| No `PointerEventPass`: Raven only bubbles events, Compose's Main pass; a pass given is taken and ignored | Initial, Main and Final passes | [7](#gestures-phase-5) |
| `clickable`'s and `combinedClickable`'s `onClickLabel` and `onLongClickLabel` are taken and ignored: Raven's press action has no label | labels read out for the actions | [6](#interaction-and-semantics-compose-parity) |
| No `Indication` of the app's own, nor `IndicationNodeFactory` (the `Modifier.Node` API): compose-raven draws its default (Raven's hover and press shades) or none | any indication, ripples among them | [6](#interaction-and-semantics-compose-parity) |
| In a lazy grid, `animateItem` doesn't fade a removed item out: it goes at once | it fades out in place | [8](#lazy-grids-phase-5) |
| `draggable` has no `startDragImmediately`, and its `onDragStopped` velocity is 0 | a `VelocityTracker`'s fling velocity | [7](#gestures-phase-5) |
| `combinedClickable`'s `onDoubleClick` follows Raven's click count: the first click calls `onClick` at once | waits the double-tap time before `onClick` | [7](#gestures-phase-5) |
| A gesture can't start on Raven's own interactive widgets (`Button`, `Slider`, `TextField`) | a parent's drag starts over a button | [7](#gestures-phase-5) |
| One pointer: fingers and pens ride on Raven's mouse emulation, so no gestures from several raw pointers and no `detectTransformGestures` | multi-pointer `changes` | [7](#touch-and-pen-phase-5) |
| On touch, a tap's press arrives at lift, a drag along a scrollable's axis scrolls it, and a long press is Raven's 0.5 s | press at down, Compose's slop and timeout | [7](#touch-and-pen-phase-5) |
| `penTilt` and `penRotation` are compose-raven extras; Windows trackpads have no rotation, and the web has no trackpad gestures | no tilt in Compose | [7](#touch-and-pen-phase-5) |
| A transfer carries text, files or an app value, and only a text label follows the pointer | an AWT `Transferable`, and the node's content drawn under the pointer | [7](#drag-and-drop-phase-5) |
| `DragAndDropTarget` has no `onStarted`, `onEnded` or `onChanged`; `dragAndDropSource` has only its newer form | every target told when a transfer starts | [7](#drag-and-drop-phase-5) |
| No `onPreFling`, `onPostFling` or `NestedScrollDispatcher`; a glide's steps reach connections as `SideEffect`, and a wheel notch whole | flings offered to connections, custom scrollables in the chain | [8](#nested-scroll-phase-5) |
| `ListView` and `TreeView` have no nested scroll | n/a (no such widgets in Compose) | [8](#nested-scroll-phase-5) |
| `mergeDescendants` names the node by its descendants' texts and `contentDescription`s joined with commas, read again each frame, and hides them; their actions and states are not merged | a merged node with its descendants' properties | [6](#interaction-and-semantics-compose-parity) |
| An input in a `Row` is labelled automatically by the `Text` after it | the app merges semantics itself | [7](#7-events-and-state) |
| `accessibleRole` and `accessibleDescription` reach Raven roles that Compose's `Role` lacks | `Role` has a fixed set | [7](#7-events-and-state) |
| `FontWeight` has two steps (W100 to W500 regular, W600 to W900 bold) | any weight the font file has | [8](#8-component-vocabulary) |
| No `ParagraphStyle` in an `AnnotatedString` | paragraph styles over ranges | [6](#text-compose-parity) |
| No `lineHeight` or `letterSpacing` | line height and letter spacing | [6](#text-compose-parity) |
| No `InlineTextContent` or `Placeholder` | composables inline in text | [6](#text-compose-parity) |
| No `onTextLayout` or `TextLayoutResult` | the laid out text reported | [6](#text-compose-parity) |
| No `TextAutoSize`, `minLines` or `TextAlign.Justify` | auto-sized text, a minimum of lines, justified lines | [6](#text-compose-parity) |
| `TextOverflow` has `Clip`, `Ellipsis` and `Visible`, not `StartEllipsis` or `MiddleEllipsis`; a link's `TextLinkStyles` states (focused, hovered, pressed) are taken and ignored, a link drawn in the theme's link colour and underlined under the pointer | every overflow, and links styled by state | [6](#text-compose-parity) |
| `MarkdownText`'s links go to `onLinkClick` or `LocalUriHandler`; Raven's `action:` links aren't special | `LinkAnnotation` listeners, then `LocalUriHandler` | [8](#8-component-vocabulary) |
| In a `SelectionContainer`, each `Text` selects on its own, and Ctrl+A selects the focused one; a selectable text takes the click from a `clickable` around it | one selection runs across every text in the container | [8](#fonts-and-text-styling-phase-3) |
| `Typography` has eight compose-raven roles (`display` ... `code`), sized by Raven's Markdown factors; Raven-drawn text and Markdown headings don't follow a custom typography | Material's fifteen roles, applied to every component | [8](#8-component-vocabulary) |
| `DrawScope` has no `PathEffect` (dashes), `PathOperation`, `clipPath`, `drawIntoCanvas` or `nativeCanvas`, and no `translate`, `inset` or `withTransform` yet (with rotation); beside Compose's, Raven's cubic curves, triangles, glass and shaders | all of Compose's `DrawScope` on Skia | [8](#8-component-vocabulary) |
| `Brush` is `SolidColor` and the linear gradients only: no `radialGradient`, `sweepGradient` or `ShaderBrush` | every brush | [6](#drawing-and-colour-compose-parity) |
| `Viewport(onSizeChanged)` reports its pixel size, and `Density` has `density`, `fontScale` (1 in compose-raven's own, as Raven scales text itself), `toPx` and `toDp` only | a full `Density` whose `fontScale` follows the system, with `sp` conversions | [8](#custom-drawing-viewports-and-effects-phase-3) |
| Shader effects are SPIR-V (`ShaderEffect`) | `RuntimeShader` / AGSL | [8](#8-component-vocabulary) |
| Native, OpenGL and Metal viewports sit above the UI and aren't clipped | composited like any element | [8](#8-component-vocabulary) |
| `VulkanViewport.onDraw` runs on Raven's render thread | drawing happens on the UI thread | [8](#8-component-vocabulary) |
| `LazyColumn`/`LazyRow` compose the items in view and one past each edge, sized by estimate until measured | only visible items are composed, measured as they are | [8](#lazy-virtualisation-phase-5) |
| `Table` has text cells (check and progress columns aside); the app sorts its items | no data table in Compose | [8](#table-phase-5) |
| `TileView`'s tiles are described by data (`TileContent`), not composed; `dragOut` drags them to other apps | no tile view in Compose | [8](#tileview-phase-5) |
| `contentType` is accepted and ignored, and there is no prefetching (`LazyListPrefetchStrategy`) | compositions reused by content type, items composed ahead | [8](#lazy-list-extras-phase-5) |
| `ListView` and `TreeView` take data and text, not composable rows | rows are composables in lazy lists | [8](#8-component-vocabulary) |
| `TreeView` expansion is a controlled set of keys, and `children` is asked for only for the items shown | n/a (no tree in Compose Foundation) | [8](#treeview-expansion-phase-5) |
| `TabView` holds its pages | Material's `TabRow` is separate from the content | [8](#8-component-vocabulary) |
| Lazy grids take a `minCellSize` and have no sticky headers | no `minCellSize` | [8](#lazy-grids-phase-5) |
| `filterQuality` is a property of `ImageBitmap`, not a parameter of `Image` | `Image(filterQuality)` | [8](#images-and-resources-phase-3) |
| `Grid` with tracks and `Modifier.cell` | no explicit grid in Foundation | [8](#8-component-vocabulary) |
| `ImageBitmap` lives on the GPU and can't be read back | a CPU bitmap with `readPixels` | [8](#8-component-vocabulary) |
| No `vectorResource` (Android's vector XML), though 2.4% of the yardstick's files use it; a vector's clip paths and trim paths are ignored, as Raven's SVG reader neither clips nor trims | `vectorResource`, clipping and trimming vectors | [6](#drawing-and-colour-compose-parity) |
| `ColorFilter.tint` multiplies, except on a single-colour vector, where the tint replaces its colour, as `SrcIn` does; `ColorFilter.textColor()` follows the text colour | `tint` blends `SrcIn` | [8](#images-and-resources-phase-3) |
| `Window(icon)` is a `painterResource` only | any `Painter` | [8](#images-and-resources-phase-3) |
| `ContentScale` has `Fit`, `Crop`, `FillBounds` and `None` only | also `Inside`, `FillWidth`, `FillHeight` | [8](#8-component-vocabulary) |
| `Res` has drawables, fonts, files and strings (`stringResource`, `pluralStringResource`, compiled into Raven's string tables), qualified by language only, from an in-repo convention plugin; embedding is opt-in; no `stringArrayResource` | every qualifier (density, theme…), string arrays, and the published `org.jetbrains.compose` plugin | [8](#generated-resources-phase-5) |
| `AnimatedVisibility`'s exiting content takes no input | exiting content is still interactive | [8](#enter-and-exit-transitions-phase-5) |
| No `animateEnterExit` (nor `AnimatedVisibilityScope.transition`), `updateTransition`, `MutableTransitionState`, shared elements, or `InfiniteTransition.animateValue`; `animate*AsState` for `Float`, `Dp`, `Color`, `Offset`, `Int`, `IntOffset`, `Size` and `Rect` only, and only tweens (not keyframes or snap) repeat | all of them | [8](#enter-and-exit-transitions-phase-5) |
| `animateContentSize` with its default alignment lays its content out in the animated size (filling it), so content that fills its parent still does; any other alignment places it at its own size, clipped, as Compose does | the content at its own size, aligned | [6](#animation-compose-parity) |
| `AnimatedContent`'s `targetContentZIndex` is taken and ignored: the newest content is drawn on top | contents ordered by their z-index | [6](#animation-compose-parity) |
| `slideIntoContainer` and `slideOutOfContainer` slide by the content's size, not the container's; they differ only while a size transform runs | the container's size | [6](#animation-compose-parity) |
| `graphicsLayer` has alpha, translation, scale and origin only | rotation, shadows, clip shapes, render effects | [8](#enter-and-exit-transitions-phase-5) |
| `Modifier.appearTransition` replays on every appearance | no counterpart | [6](#6-layout-and-modifiers) |
| `TransitionRequester` plays a Raven transition on demand | no counterpart | [8](#transitions-and-island-phase-3) |
| `RavenMotion` spring presets, and app-wide `RavenAnimation.speed`/`.enabled` that Raven's own animations obey too | `spring()` parameters; `MotionDurationScale` per coroutine | [8](#transitions-and-island-phase-3) |
| `DockArea`'s arrangement is Raven's: `initialDock`, saved layouts, and `DockAreaState`'s floating panels | no docking in Compose | [8](#8-component-vocabulary) |
| Torn-off dock panels are Raven windows, not `Window`s | n/a | [8](#8-component-vocabulary) |
| `FileBrowser`'s directory isn't controlled | no file browser in Compose | [8](#8-component-vocabulary) |
| Navigation 3's Scene layer and `NavDisplay` come from `compose-raven-navigation3`, in compose-raven packages | `androidx.navigation3.ui` / `.scene` | [8](#8-component-vocabulary) |
| `ListDetailSceneStrategy` is compose-raven's own two-pane scene, and `WindowSceneStrategy` and `DockSceneStrategy` have no Compose counterpart | `material3-adaptive-navigation3`'s list-detail and supporting panes | [8](#navigation-3-phase-3-compose-raven-navigation3) |
| `NavDisplay` transitions are Raven appear transitions (`NavTransition`) | `transitionSpec` / `popTransitionSpec` with `ContentTransform` | [8](#8-component-vocabulary) |
| Back comes from the mouse Back button and Cmd+[ / Alt+Left, not Escape | the system back gesture | [8](#8-component-vocabulary) |
| `rememberNavBackStack` needs a `SavedStateConfiguration` declaring the `NavKey` subclasses (Kotlin/Native) | Android finds them by reflection | [8](#navigation-3-phase-3-compose-raven-navigation3) |
| `runRavenTest` has no tree dumps (`printToLog`) or `captureToImage`: screenshots come from `renderPreview`, outside a test's window; windows are reached by title (`onWindow`), dialogs and popups by `onDialog` and `onPopup` | `ComposeUiTest` with multiple roots, tree dumps and screenshots | [9](#9-testing) |
| App-wide theme settings (`look`, `dark`, `material`, app-wide `theme`/`fontFamily`) only at `application` level | any `MaterialTheme` can set anything | [8](#8-component-vocabulary) |
| A modifier a composable can't honour is ignored with a warning | modifiers always apply | [6](#6-layout-and-modifiers) |
| Focus traversal is Raven's own: `moveFocus` moves only `Next` and `Previous`, in Tab's order; `Left`, `Right`, `Up`, `Down`, `Enter` and `Exit` return false with a warning | geometric and group moves | [6](#interaction-and-semantics-compose-parity) |
| `focusProperties` sets only `canFocus`; `next`, `previous`, `up`, `down`, `start`, `end`, `enter` and `exit` are taken and ignored with a warning: Raven's Tab order is the widgets' order | a custom focus order | [6](#interaction-and-semantics-compose-parity) |
| `MenuBar` is a layout composable drawn in the window unless `native = true` | a window-level call, the system menu bar on macOS | [8](#8-component-vocabulary) |
| Shortcuts have no automatic Ctrl-to-Cmd; apps write `meta = true` for macOS | the same in Compose Desktop, but its menus are native | [8](#8-component-vocabulary) |
| `customHeader = true` keeps the OS's resizing and window behaviour; `undecorated = true` removes all decoration, as in Compose Desktop | only `undecorated` | [4](#4-application-host) |
| `Modifier.material(...)` gives any widget a glass or solid surface | no counterpart | [6](#6-layout-and-modifiers) |
| `BackgroundBlur` blurs what is behind it (backdrop blur) | `Modifier.blur` blurs the element itself | [8](#8-component-vocabulary) |
| The backdrop is set with the `WindowBackdrop(...)` composable | no counterpart | [4](#4-application-host) |
| `LocalWindowInfo` adds `isTransparent` | `WindowInfo` has focus, modifiers and size | [4](#4-application-host) |
| `LocalWindowInfo.frameStats()` reports Raven's frame timings and counts | no counterpart | [4](#4-application-host) |
| `LocalWindowController` brings a window to the front and asks for attention | `window.toFront()` and AWT's `Taskbar` through `FrameWindowScope.window` | [4](#4-application-host) |
| `LocalAccessibilitySettings` reports reduced motion, contrast, text scale and the screen reader, following the system while the app runs | no counterpart on desktop; `LocalDensity.fontScale` for the text scale | [4](#4-application-host) |
| `RavenUiScale.value` zooms the whole interface | no counterpart; an app scales its own `LocalDensity` | [6](#6-layout-and-modifiers) |
| `WindowPlacement.PictureInPicture`; no `Fullscreen` | `Floating`, `Maximized`, `Fullscreen` | [4](#4-application-host) |
| `WindowPosition.Aligned` only centres | any alignment on the screen | [4](#4-application-host) |
| `WindowDraggableArea` needs no `WindowScope`, and only drags a `customHeader` window | an extension of `WindowScope` | [4](#4-application-host) |
| `ClipboardManager.getText()` returns a `String`; `setText` takes an `AnnotatedString` too, as its plain text (the suspending `Clipboard` and `ClipEntry` are offered beside it) | `AnnotatedString` both ways | [4](#4-application-host) |
| No `getStringArray`, `ClipEntry(Transferable)` or `asAwtTransferable` (AWT interop) | string arrays; AWT's clipboard objects | [6](#platform-shims-compose-parity) |
| `RavenTheme(metrics)` sets Raven's theme metrics at run time | Material has no metrics; sizes are per component | [8](#phase-2-theming) |
| `Modifier.tooltip(text)` is Raven's own text tooltip, beside the composable `TooltipArea` and `BasicTooltipBox`; `BasicTooltipBox` shows on hovering the mouse, with no long press, and Material's `TooltipBox` and `PlainTooltip` wait with Material 3 | tooltips of every kind and input | [6](#keys-and-tooltips-compose-parity) |
| `Dialog` is a sheet over its window, sized to its content (`DialogProperties.usePlatformDefaultWidth` is taken and ignored) | a separate window on desktop, at the platform's default width | [4](#4-application-host) |
| `WindowPlacement.Fullscreen` maximises the window, with a warning: Raven has no full screen | the window filling the whole screen | [6](#platform-shims-compose-parity) |
| A `Popup` is always kept inside the window (no `clippingEnabled = false`), and the click outside that dismisses it isn't passed on | popups may cross the window's edge | [4](#4-application-host) |
| `DropdownMenu` opens from `rememberDropdownMenuState().open()`, and Raven dismisses it | `DropdownMenu(expanded, onDismissRequest)`, controlled (Material) | [7](#generic-input-and-focus-phase-3) |
| Message boxes and file dialogs are suspend functions, built on `Dialog` and `FileBrowser` unless `native = true` | no built-in equivalent | [4](#4-application-host) |
| No Material 3: no `MaterialTheme`, `Scaffold`, `TopAppBar`, `Card`, `AlertDialog`, `IconButton`, chips or the rest; compose-raven is Foundation's vocabulary and Raven's widgets, themed by `RavenTheme` | `androidx.compose.material3` | [8](#8-component-vocabulary) |

## 13. Roadmap

What gets built and in what order is in [`roadmap.md`](roadmap.md):
- verification spikes
- the fork changes
- the phase 1 and phase 2 milestones
- the phase 3 samples and the decisions each one needs
- phase 4, the release: the public test module, the translator tool, publishing and Windows
- what waits on fog

## 14. Out of scope

- **JVM** and the `raven-gui` Java binding: compose-raven is Kotlin/Native only.
- **Source compatibility with Compose Foundation or Material**: names and shapes follow Compose,
  but code written against androidx foundation or material isn't guaranteed to compile against
  compose-raven.
- **Mixing Raven XML documents with composables at run time**: composables build the whole tree.
  Translating XML into Compose source is in scope ([section 10](#10-samples)).
- **A Material-like module**: Raven's looks already imitate each platform.
- **A Metal backend for Raven**: Raven renders through Vulkan (MoltenVK on macOS). Metal content goes
  through `NativeViewport`.
- **Cross-compilation**: each target builds on its own host.
