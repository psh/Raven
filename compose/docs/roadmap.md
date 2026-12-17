# compose-raven roadmap

The source of truth for **what gets built, in what order**. [`spec.md`](spec.md) says *what*
compose-raven is, and this file says *when*. Implementation planning starts here: each milestone
links to the spec sections that define it. Phases 1 to 3 are fully designed, and all four wayfinder
maps are closed ([compose-raven phase 2 sample gaps](issues/maps/0073-compose-raven-phase-2-sample-gaps.md)
and [compose-raven phase 3 sample gaps](issues/maps/0095-compose-raven-phase-3-sample-gaps.md) settled
the samples of phases 2 and 3). The remaining fog, listed on
[compose-raven phase 3 spec](issues/maps/0023-compose-raven-phase-3-spec.md#not-yet-specified), waits
for a phase 5 map. The split between phases 2, 3 and 4 follows [ADR 0001](adr/0001-phase-split-after-the-phase-2-sample-gaps.md).

## Milestones at a glance

| Milestone | Delivers | Samples |
|---|---|---|
| [0. Verify first](#0-verify-first) | answers to the open facts the spec depends on | none |
| [1. Raven fork changes](#1-raven-fork-changes) | the changes compose-raven needs in `psh/Raven` | none |
| [2. Phase 1](#2-phase-1) | the library (`compose-raven-ui` with the binding layer, then `compose-raven-foundation`), the host, the phase 1 vocabulary, tests and CI | `hello`, `xml-translator` |
| [3. Phase 2](#3-phase-2) | the finished single `Window` (`WindowState`), menus and the header bar, native dialogs, the CodeEditor extras, ComboBox/SpinBox, Surface/FlowRow/Expander, theming, glass, `MarkdownText`, `appearTransition` | `notepad`, `components`, `themes`, `overlay` |
| [4. Phase 3](#4-phase-3) | the app vocabulary: windows that come and go, dialogs, input, accessibility, fonts, drawing and graphics modules, lists, tabs and grids, images, transitions, docking, toolbar, navigation | `editor`, `workspace`, `music`, `animations`, `glass` |
| [5. Phase 4](#5-phase-4-release) | the release: CI and the Linux build finished, the public test module, publishing the translator tool (built in phase 5), packaging and publishing, the Windows target | none new |
| [6. Phase 5](#6-phase-5) | eighteen batches: icons and resources, small widgets, lists at scale, pagers, charts, documents and the web, maps, specialist widgets, printing, gestures, popups and motion, windows, layout and direction, touch and pen, widget extras, opt-in modules (built 2026-12-02) | `effects` (built), `viewport_opengl` (built, macOS), `viewport_vulkan` (built), `carousel` (built), `plot` (built), `charts` (built), `diff_view` (built), `web_view` (built), `map` (built), `pdf` (built), `git-history` (built, compose-raven's own), `studio` (built), `blocks` (built, compose-raven's own), `browser` |
| [7. After phase 5](#7-after-phase-5) | navigation adapters, Raven API coverage (built 2026-12-08) | `sqlite-browser` |
| [8. Compose parity](#8-compose-parity) | what ordinary Compose code reaches for: modifiers that draw, drawing and colour, layout, scrolling, text, interaction, animation, measuring, platform shims, shapes; eight Raven changes (41 to 48) | corpus files lifted into samples, per stage |
| [9. Documentation](#9-documentation) | compose-raven's own site on psh/Raven's GitHub Pages: a guide in seven sections and a Dokka API reference, deployed from `compose-raven` | sample screenshots on the Samples page |
| [Later](#later) | what waits for an app that needs it | none |

Not ported: `memory` (it demonstrates the C-level allocator), `languages` and `bevy_editor` (they
show the other bindings and Bevy, not Raven UIs).

## 0. Verify first

Facts the spec depends on. The ones that need only Raven or Gradle are checked in
[`../spikes/`](../spikes/README.md), and the spec follows their results. The rest wait for the host,
a Windows host or a real window:

| Fact to check | If it fails | Spec | Result (2026-11-06) |
|---|---|---|---|
| `Rinit`/`Rshutdown` can be repeated in one process | fix it in the fork (fork change 2) | [11](spec.md#11-required-raven-changes), [9](spec.md#9-testing) | **Passed** |
| `Rxml_document_parse` registers no `<Widget>` declarations globally | `parseRavenXml` unregisters them | [10](spec.md#10-samples) | **Passed** |
| A `Separator` inserted into a Menu acts as a menu separator | needed before the menus of phase 2 | [8](spec.md#8-component-vocabulary) | **Failed**, worked around: a MenuItem with `Separator = true` |
| Raven derives hover and pressed shades from an overridden accent or control colour | compose-raven sets lighter and darker shades itself | [8](spec.md#8-component-vocabulary) | **Failed**: compose-raven sets them |
| Compose can recompose safely inside the nested frames that Raven's blocking dialogs run (phase 3) | `native = true` dialogs are dropped (the default ones are already built on `Dialog` and FileBrowser) | [4](spec.md#4-application-host) | **Passed** (2026-11-11): recomposition, applies and controlled values stay correct and nothing re-enters the Applier. Calls waiting together return in reverse order, and Windows' own modal loop waits for a Windows host |
| A MinGW-gcc `libraven.a` links with Kotlin/Native's `mingwX64` toolchain (phase 4) | build libraven with Kotlin/Native's own clang and sysroot | [2](spec.md#2-modules-and-build) | Waits for a Windows host |
| Raven applies the accessibility text scale to explicit text sizes (`Rlabel_set_text_size`) too (phase 3) | compose-raven multiplies explicit sizes by the scale itself | [8](spec.md#8-component-vocabulary) | **Passed** |
| Writing text back to a TextInput during IME composition (preedit) doesn't cancel the composition, and what Raven reports as the text during preedit (phase 1) | `TextField` defers write-backs while a composition is active, if Raven exposes that, or a fork change adds it | [7](spec.md#7-events-and-state) | **Passed**: Raven has no preedit on any backend and reports only committed text (checked in the platform code, 2026-11-11) |
| Focusing the root clears focus in Raven, for `clearFocus()` (phase 3) | add "focus nothing" to the fork | [7](spec.md#7-events-and-state) | **Failed**: fork change 5, `Rwindow_clear_focus` (the flag toggle works until then) |
| A GL context (`NSOpenGLContext`) works on Raven's macOS child view, which carries a Metal layer (phase 3) | macOS gets `OpenGLTexture` only | [8](spec.md#8-component-vocabulary) | **Passed** (2026-11-12): GL draws on the child view and shows beside Raven; the context needs the `NSView`, which compose-raven finds by its layer ([Verify GL and Metal on macOS child views](issues/archive/0108-verify-gl-and-metal-on-macos-child-views.md)) |
| An app can render Metal into the child view's `CAMetalLayer` while Raven uses MoltenVK in the parent (phase 3) | Metal content goes through a texture | [8](spec.md#8-component-vocabulary) | **Passed** (2026-11-12): Metal frames in the child's `CAMetalLayer` read back and show beside Raven's MoltenVK ([Verify GL and Metal on macOS child views](issues/archive/0108-verify-gl-and-metal-on-macos-child-views.md)) |
| `androidx.compose.animation:animation-core` resolves for our targets without Compose UI (phase 3) | compose-raven provides a small `animate*AsState` set | [8](spec.md#8-component-vocabulary) | **Failed**: compose-raven provides its own |
| `rememberNavBackStack` and the saved-state decorator of `navigation3-runtime` work under compose-raven's host and window owners, with the kotlinx-serialization plugin, and `navigationevent` resolves without Compose UI (phase 3) | windows call registered back handlers directly; any other gap is fixed in `compose-raven-navigation3` | [8](spec.md#8-component-vocabulary) | **Passed** (2026-11-12): the back stack, the saveable-state decorator and restoring through a `SaveableStateRegistry` work under the host; on Kotlin/Native `rememberNavBackStack` needs a `SavedStateConfiguration` declaring the `NavKey` subclasses ([Verify Navigation 3 under the host](issues/archive/0097-verify-navigation-3-under-the-host.md)) |

## 1. Raven fork changes

Made in the `psh/Raven` fork and offered upstream later ([spec section 11](spec.md#11-required-raven-changes)).
**Done** for 1, 3, 4, 5, 6, 7 and 8, one commit each on `fork/compose-raven`:

1. `Rwidget_move_child(parent, from, to)`: required by the Applier (milestone 2).
2. ~~A fix for repeated `Rinit`/`Rshutdown`~~: not needed, milestone 0 found it works.
3. A built-in Kotlin language in `src/widgets/syntax.c`: needed by the `xml-translator` sample.
4. `Rdialog_set_dismiss_callback`, which can refuse a dismissal by Escape: needed by `Dialog` (phase 3).
5. `Rwindow_clear_focus(window)`, which leaves no widget focused: needed by `clearFocus()` (phase 3).
6. A macOS bug fix: a modifier key no longer ends the app (Cocoa `flagsChanged:`). Found by
   `samples/hello`; it has no C test, because only a real window reaches it.
7. `Rborder_get_outline`, `_corner_radius` and `_shadow`, reading a Border back: needed by
   `Surface`'s tests (phase 2).
8. Raven calls the reload callback for theme files too, so compose-raven refreshes
   `RavenTheme.themeNames` and the colours when a theme file reloads instead of every frame
   (phase 2, [Raven reports theme file reloads](issues/archive/0090-raven-reports-theme-file-reloads.md)).

Noted for upstream, not a fork change: `raven_xml.h` says of `Rxml_check_files` that files are
looked at "five per second", but the watcher in `src/xml/xml_watch.c` is event-driven, polling every
0.2 s only as a fallback ([Raven's live reload under compose-raven](issues/archive/0084-ravens-live-reload-under-compose-raven.md)).

Each change is **one isolated commit** in the fork, with a C test in Raven's own `tests/`, and is
offered upstream as its own pull request, so the fork rebases on upstream cheaply and drops each
change once upstream has it.

## 2. Phase 1

Broken into tickets, in dependency order. Each ticket's **Depends on** line names its blockers.
**Done on macOS** but for two rows: CI ([CI job for compose](issues/archive/0052-ci-job-for-compose.md)) and
the Linux build ([Linux build and libraven](issues/archive/0058-linux-build-and-libraven.md)). Both are
closed unfinished for now and finish in [phase 4](#5-phase-4-release), the release. The compose
workflow was removed until then (its last version is in git history), and every phase is checked
with local builds on macOS only.

| Part | Spec | Ticket |
|---|---|---|
| Gradle build: `compose-raven-native`, `compose-raven-ui`, `compose-raven-foundation`, `samples/*`; libraven through CMake, static linking | [2](spec.md#2-modules-and-build) | [Gradle build and libraven](issues/archive/0041-gradle-build-and-libraven.md) (macOS), [Linux build and libraven](issues/archive/0058-linux-build-and-libraven.md) |
| `compose-raven-native`: `raven.def` and the `raven.native` helpers (callback registry, strings, UI-thread check) | [3](spec.md#3-compose-raven-native) | [raven.native helpers](issues/archive/0042-raven-native-helpers.md) |
| `RavenNode` and `RavenApplier` | [5](spec.md#5-node-model-and-applier) | [RavenNode and RavenApplier](issues/archive/0043-ravennode-and-ravenapplier.md) |
| `RavenHost` and `singleWindowApplication`: dispatcher, frame clock, snapshot pump, host epoch and per-host caches, ownership and shutdown order, errors; the harness core | [4](spec.md#4-application-host), [9](spec.md#9-testing) | [RavenHost and singleWindowApplication](issues/archive/0044-ravenhost-and-singlewindowapplication.md) |
| The binding layer in `compose-raven-ui`, **before any composable**: widget descriptors, property and event binding, the content node, `ControlledValue<T>` | [5](spec.md#the-binding-layer), [7](spec.md#7-events-and-state) | [The binding layer](issues/archive/0045-binding-layer.md) |
| `Modifier`, `Dp`, `Column`/`Row`/`Box`, `Arrangement` | [6](spec.md#6-layout-and-modifiers) | [Modifier, Dp and the layout containers](issues/archive/0046-modifier-dp-and-layout-containers.md) |
| The phase 1 vocabulary table, with the harness's finders, actions and assertions | [8](spec.md#8-component-vocabulary), [9](spec.md#9-testing) | [Text, buttons and the first finders](issues/archive/0047-text-buttons-and-first-finders.md), [Checkbox, Switch and RadioButton](issues/archive/0048-checkbox-switch-and-radiobutton.md), [TextField and Slider](issues/archive/0049-textfield-and-slider.md) (with the IME check), [Scroll containers, splitters and CodeEditor](issues/archive/0050-scroll-containers-splitters-and-codeeditor.md) |
| CI on macOS and Linux | [9](spec.md#9-testing) | [CI job for compose](issues/archive/0052-ci-job-for-compose.md) |
| `samples/hello` | [10](spec.md#10-samples) | [samples/hello](issues/archive/0051-samples-hello.md) |
| `samples/xml-translator`, including templates (needs fork change 3) | [10](spec.md#10-samples) | [parsing](issues/archive/0054-xml-translator-parsing.md), [mapping the phase 1 vocabulary](issues/archive/0055-xml-translator-mapping.md), [templates and expressions](issues/archive/0056-xml-translator-templates-and-expressions.md), [the sample UI and the examples check](issues/archive/0057-xml-translator-sample-ui-and-examples-check.md) |
| Verify first: recomposition inside nested frames, now that the host exists | [4](spec.md#4-application-host) | [Verify recomposition inside nested frames](issues/archive/0053-verify-recomposition-in-nested-frames.md) |

## 3. Phase 2

Each family is fully decided. Broken into tickets, in dependency order; each ticket's **Depends
on** line names its blockers. The samples port when their families are done, and each sample
ticket lists its port gaps, each with the later phase that completes it (listed under that phase
below). The map [compose-raven phase 2 sample gaps](issues/maps/0073-compose-raven-phase-2-sample-gaps.md)
settled every one; nothing is left open before implementation.

| Family | Spec | Needed by | Ticket |
|---|---|---|---|
| `Color`, `Shape`, `BorderStroke`, `Text(color)` | [8: Surface](spec.md#phase-2-surface-flowrow-and-expander) | every family below | [Color, Shape and BorderStroke](issues/archive/0060-color-shape-and-borderstroke.md) |
| The single `Window` finished: `WindowState`, `DpSize`, `minimumSize`, the flags, `background`, `opacity`, `WindowBackdrop`, `LocalWindowInfo.isTransparent` | [4](spec.md#4-application-host), [6](spec.md#6-layout-and-modifiers) | every phase 2 sample | [Window: WindowState and its parameters](issues/archive/0086-window-windowstate-and-its-parameters.md) |
| Menus and the header bar (`KeyShortcut`, `HeaderBar`) | [8: menus](spec.md#phase-2-menus-and-the-header-bar) | `notepad` | [Menus and KeyShortcut](issues/archive/0061-menus-and-keyshortcut.md), [HeaderBar](issues/archive/0062-headerbar.md) |
| Native message and file dialogs (`native = true` only) | [4](spec.md#4-application-host) | `notepad` | [Native message and file dialogs](issues/archive/0080-native-message-and-file-dialogs.md) |
| CodeEditor's editing extras: `CodeEditorState`, word wrap, completions, markers, registered languages | [8: CodeEditor](spec.md#phase-2-codeeditors-editing-extras) | `notepad` | [CodeEditorState, completions, markers and languages](issues/archive/0081-codeeditorstate-completions-markers-and-languages.md) |
| Files and text dropped on a window (`Window(onExternalDrop)`) | [4](spec.md#4-application-host) | `notepad` | [Files and text dropped on a window](issues/archive/0082-files-and-text-dropped-on-a-window.md) |
| `MenuBar(native)`, a choice of the macOS system menu bar | [8: menus](spec.md#phase-2-menus-and-the-header-bar) | `notepad` | [MenuBar(native)](issues/archive/0089-menubar-native-parameter.md) |
| Theme file reloads reported by Raven (fork change 8) | [11](spec.md#11-required-raven-changes), [4](spec.md#4-application-host) | `themes` | [Raven reports theme file reloads](issues/archive/0090-raven-reports-theme-file-reloads.md) |
| `Modifier.alpha` and `Modifier.clipToBounds` | [6](spec.md#6-layout-and-modifiers) | `components`, `notepad`, `overlay` | [Modifier.alpha and clipToBounds](issues/archive/0091-modifier-alpha-and-cliptobounds.md) |
| `CodeEditor(placeholder)` | [8: CodeEditor](spec.md#phase-2-codeeditors-editing-extras) | `notepad` | [CodeEditor placeholder](issues/archive/0092-codeeditor-placeholder.md) |
| Subtree themes as a CompositionLocal, with no node of their own | [8: theming](spec.md#phase-2-theming) | `themes` | [Subtree themes as a CompositionLocal](issues/archive/0093-subtree-themes-as-a-compositionlocal.md) |
| `LocalUriHandler`, and `MarkdownText`'s links going through it | [8: fonts](spec.md#fonts-and-text-styling-phase-3) | `themes` | [LocalUriHandler](issues/archive/0094-localurihandler.md) |
| ComboBox, SpinBox, `codeEditorLanguages()` | [8: ComboBox](spec.md#phase-2-combobox-and-spinbox) | `notepad`, `themes`, `overlay` (and `glass` in phase 3) | [ComboBox, SpinBox and codeEditorLanguages](issues/archive/0063-combobox-spinbox-and-codeeditorlanguages.md) |
| Surface, FlowRow, Expander | [8: Surface](spec.md#phase-2-surface-flowrow-and-expander) | `components` | [Surface, FlowRow and Expander](issues/archive/0064-surface-flowrow-and-expander.md) |
| Theming: `RavenTheme` (with `accent`), theme files, `saveTheme`, `themeNames`, `XxxDefaults.colors()`, `shape`/`contentPadding` | [8: theming](spec.md#phase-2-theming) | `themes`, `notepad` | [RavenTheme and theme files](issues/archive/0065-raventheme-and-theme-files.md), [Component colours, shapes and padding](issues/archive/0066-component-colors-shapes-and-padding.md) |
| Glass: `Modifier.material`, `BackgroundBlur` | [8: glass](spec.md#phase-2-glass-and-backgroundblur) | `overlay` (and `glass` in phase 3) | [Modifier.material and BackgroundBlur](issues/archive/0067-material-and-backgroundblur.md) |
| `MarkdownText` (early from phase 3, without `style`) | [8: fonts](spec.md#fonts-and-text-styling-phase-3) | `themes` | [MarkdownText](issues/archive/0087-markdowntext.md) |
| `Modifier.appearTransition` (early from phase 3) | [8: transitions](spec.md#transitions-and-island-phase-3) | `components` | [Modifier.appearTransition](issues/archive/0088-modifier-appeartransition.md) |
| Samples | [10](spec.md#10-samples) | | [notepad](issues/archive/0069-samples-notepad.md), [components](issues/archive/0070-samples-components.md), [themes](issues/archive/0071-samples-themes.md), [overlay](issues/archive/0072-samples-overlay.md) |

## 4. Phase 3

Designed on [compose-raven phase 3 spec](issues/maps/0023-compose-raven-phase-3-spec.md), and its
samples' port gaps settled by [compose-raven phase 3 sample gaps](issues/maps/0095-compose-raven-phase-3-sample-gaps.md).
Broken into tickets, in dependency order; each ticket's **Depends on** line names its blockers.
They were worked in lanes, by agents at once, and are all closed. The
five samples have no port gap left, and phase 3 also completes the phase 2 samples (the default
dialogs for `notepad`, `ListView`, `ColorPicker` and the text styling for `themes`, `softWrap` for
`overlay`). `MarkdownText` and `Modifier.appearTransition` arrived early, in phase 2
([ADR 0001](adr/0001-phase-split-after-the-phase-2-sample-gaps.md)).

| Family | Spec | Needed by | Ticket |
|---|---|---|---|
| Windows that come and go, lifecycle and saved-state owners, `frameStats()`, `RavenInfo.version` | [4](spec.md#4-application-host) | most samples | [Windows that come and go, and their owners](issues/archive/0112-windows-that-come-and-go-and-their-owners.md) |
| Generic input and focus, `ContextMenuArea`, `DropdownMenu` | [7](spec.md#generic-input-and-focus-phase-3) | all five | [Generic input, focus and menus](issues/archive/0113-generic-input-focus-and-menus.md) |
| Accessibility semantics | [7](spec.md#accessibility-phase-3) | `music` | [Accessibility semantics](issues/archive/0114-accessibility-semantics.md) |
| Images and resources, `ImageBitmap`, icons | [8](spec.md#images-and-resources-phase-3) | `music`, `glass`, and the rows below | [Images and resources](issues/archive/0115-images-and-resources.md) |
| Fonts and text styling (completes `Text(softWrap/fontFamily)`) | [8](spec.md#fonts-and-text-styling-phase-3) | `music`, `workspace`, `themes`, `overlay` | [Fonts and text styling](issues/archive/0116-fonts-and-text-styling.md) |
| Typography | [8](spec.md#typography-phase-3) | every sample | [Typography in RavenTheme](issues/archive/0117-typography-in-raventheme.md) |
| `Modifier.offset`, `LocalDensity` | [6](spec.md#6-layout-and-modifiers) | `music`, `editor` | [Modifier.offset and LocalDensity](issues/archive/0118-layout-offset-and-density.md) |
| Theming extras: hovered and pressed colours, `unfocusedIndicatorColor`, `metrics`, `HeaderBar(background)` | [8](spec.md#phase-2-theming) | `music`, `editor`, `workspace` | [Theming extras](issues/archive/0119-theming-extras.md) |
| Lists and trees (completes `themes`' `ListView`) | [8](spec.md#lists-and-trees-phase-3) | `editor`, `workspace`, `music`, `glass`, `themes` | [Lists and trees](issues/archive/0120-lists-and-trees.md) |
| Scroll position | [8](spec.md#scroll-position-phase-3) | `editor`, `workspace`, `music` | [Scroll position](issues/archive/0121-scroll-position.md) |
| Tabs and grids | [8](spec.md#tabs-and-grids-phase-3) | `editor`, `music`, `glass` | [Tabs and grids](issues/archive/0122-tabs-and-grids.md) |
| Toolbar | [8](spec.md#toolbar-phase-3) | `editor` | [Toolbar](issues/archive/0123-toolbar.md) |
| Custom drawing, viewports and effects | [8](spec.md#custom-drawing-viewports-and-effects-phase-3) | `editor`, `music`, `animations` | [Custom drawing, viewports and effects](issues/archive/0124-custom-drawing-viewports-and-effects.md) |
| `compose-raven-vulkan` | [8](spec.md#custom-drawing-viewports-and-effects-phase-3) | `viewport_vulkan` (phase 5) | [compose-raven-vulkan](issues/archive/0125-compose-raven-vulkan.md) |
| `compose-raven-opengl` | [8](spec.md#custom-drawing-viewports-and-effects-phase-3) | `viewport_opengl` (phase 5) | [compose-raven-opengl](issues/archive/0126-compose-raven-opengl.md) |
| Animation: `animate*AsState`, `Animatable`, `RavenMotion`, `RavenAnimation`, `AnimatedVisibility`, `TransitionRequester` | [8](spec.md#transitions-and-island-phase-3) | `animations`, `music` | [Animation](issues/archive/0127-animation.md) |
| Island | [8](spec.md#transitions-and-island-phase-3) | `workspace`, `music`, `animations` | [Island](issues/archive/0128-island.md) |
| DockArea and FileBrowser | [8](spec.md#docking-and-the-file-browser-phase-3) | `workspace` | [DockArea and FileBrowser](issues/archive/0129-dockarea-and-filebrowser.md) |
| `Dialog` and the default message and file dialogs | [4](spec.md#4-application-host) | `notepad`, navigation's dialog destinations | [Dialog and the default dialogs](issues/archive/0130-dialog-and-the-default-dialogs.md) |
| `compose-raven-navigation3` | [8](spec.md#navigation-3-phase-3-compose-raven-navigation3) | `music` | [compose-raven-navigation3](issues/archive/0131-compose-raven-navigation3.md) |
| ColorPicker | [8](spec.md#colorpicker-phase-3) | `music`, `themes` | [ColorPicker](issues/archive/0132-colorpicker.md) |
| The phase 2 samples completed | [10](spec.md#10-samples) | `themes`, `overlay`, `notepad` | [The phase 2 samples completed](issues/archive/0133-phase-2-samples-completed.md) |
| Samples | [10](spec.md#10-samples) | | [samples/editor](issues/archive/0134-samples-editor.md), [samples/workspace](issues/archive/0135-samples-workspace.md), [samples/music](issues/archive/0136-samples-music.md), [samples/animations](issues/archive/0137-samples-animations.md), [samples/glass](issues/archive/0138-samples-glass.md) |

Decided for phase 3 so far (in the spec):

- [Multiple windows, dialogs and popups](issues/archive/0024-multiple-windows.md): `application { Window { } }`,
  `singleWindowApplication`, `Dialog`, suspend message and file dialogs, `Modifier.tooltip`
  (`application`, a phase 1 `Window` and `Modifier.tooltip` arrived early, with
  [samples/hello](issues/archive/0051-samples-hello.md))
- [Generic input and focus](issues/archive/0025-generic-input-and-focus.md): `clickable`, `onPointerEvent`,
  `onKeyEvent`, `FocusRequester`, `pointerHoverIcon`, `ContextMenuArea`
- [Accessibility semantics](issues/archive/0026-accessibility-semantics.md): `Modifier.semantics`, automatic
  labels in rows, `announceForAccessibility`, following the system's settings
- [Fonts and text styling](issues/archive/0027-fonts-and-text-styling.md): `FontFamily`, two-step `FontWeight`,
  `TextStyle`/`LocalTextStyle`, `RavenTheme(fontFamily)`, `MarkdownText`
- [Custom drawing and custom layout](issues/archive/0028-custom-drawing-and-layout.md): `Canvas`, `Viewport`,
  `NativeViewport`, the `compose-raven-vulkan` and `compose-raven-opengl` modules, shader effects
- [Lists and trees](issues/archive/0033-lists-and-trees.md): `LazyColumn`/`LazyRow` (composing every item for
  now), `ListView` and `TreeView` over Raven's virtualised widgets
- [Tabs, Switcher and grids](issues/archive/0034-tabs-switcher-and-grids.md): controlled `TabView` with `Tab`
  pages, no Switcher, `LazyVerticalGrid` over UniformGrid, `Grid` with tracks and `Modifier.cell`
- [Scroll position](issues/archive/0096-scroll-position.md): `ScrollState` for the scroll containers,
  `LazyListState` for the lazy lists and `ListViewState` (`revealItem`) for `ListView`, saveable where
  Raven can report the position; `performScrollTo`/`performScrollToIndex` in the harness
- [Music's class-styled themes](issues/archive/0099-musics-class-styled-themes.md): explicit hovered and
  pressed colours for the buttons, `Checkbox`, `RadioButton` and `Slider`, `ColorFilter.textColor()`, and
  `TextFieldDefaults.colors(unfocusedIndicatorColor)`
- [Music's accent picker](issues/archive/0100-musics-accent-picker.md): a slim controlled `ColorPicker` in phase 3, for `music`, and for
  `samples/themes` in place of its stand-in swatches ([Theme extras the themes sample uses](issues/archive/0077-theme-extras-the-themes-sample-uses.md))
- [The editor's scene viewport](issues/archive/0101-the-editors-scene-viewport.md): `Viewport(onSizeChanged)` in
  pixels, a minimal `LocalDensity`, and `ImageBitmap.update` resizing and redrawing its viewports
- [The editor's run-time extras](issues/archive/0102-the-editors-run-time-extras.md): `LocalWindowInfo.frameStats()`,
  `RavenTheme(metrics)` and `RavenInfo.version`
- [Animations beyond appear transitions](issues/archive/0103-animations-beyond-appear-transitions.md):
  `TransitionRequester`, the `animate*AsState`/`Animatable` set with `RavenMotion`, and `RavenAnimation`
- [Animated effects and continuous redraw](issues/archive/0104-animated-effects-and-continuous-redraw.md):
  `EffectStyle(animate, pointer)`, and no continuous-redraw API
- [DockArea and HeaderBar extras](issues/archive/0105-dockarea-and-headerbar-extras.md): `DockAreaState.layout`,
  `DockAreaState.showPanel(name)` and `HeaderBar(background)`
- [Menus opened from a button, and Raven's popups](issues/archive/0106-menus-opened-from-a-button-and-ravens-popups.md):
  `DropdownMenu` with `rememberDropdownMenuState()`; `Popup` stays phase 5
- [Small port gaps](issues/archive/0107-small-port-gaps.md): `Modifier.offset`, `LazyVerticalGrid(minCellSize)` and
  `ImageBitmap.filterQuality`
- [Image and resources](issues/archive/0035-image-and-resources.md): resource root and `registerResource`,
  `ImageBitmap` (renamed from `Texture`), `Image` with `painterResource`/`BitmapPainter`, icons everywhere
- [Island and appear transitions](issues/archive/0036-island-and-appear-transitions.md): `Modifier.appearTransition`,
  `AnimatedVisibility` over Raven's transitions (fade-out exits only), `animation-core` if it resolves, `Island`
- [DockArea and FileBrowser](issues/archive/0037-docking-and-file-browser.md): `DockArea` with `Panel`s, Raven's
  arrangement with saved layouts, controlled open and close, torn-off panels in Raven windows; `FileBrowser`
- [Toolbar](issues/archive/0038-toolbar.md): `Toolbar` with the toolbar role, centred children and
  `ToolbarSeparator`
- [Navigation 3 and scenes](issues/archive/0039-navigation3-and-scenes.md): `compose-raven-navigation3` with the
  Scene layer adapted from AndroidX, `NavDisplay`, dialog destinations, desktop back keys
- [Typography in RavenTheme](issues/archive/0040-typography-in-raventheme.md): eight roles sized by Raven's
  Markdown factors, `RavenTheme.typography`, component defaults, custom typographies

## 5. Phase 4: release

What makes compose-raven usable outside this repository, split from phase 3 by [ADR 0001](adr/0001-phase-split-after-the-phase-2-sample-gaps.md).
It needs none of phase 3's vocabulary, so it can start as soon as phase 2 is done, beside phase 3.

- Phase 1's unfinished CI and Linux build: [CI job for compose](issues/archive/0052-ci-job-for-compose.md)
  and [Linux build and libraven](issues/archive/0058-linux-build-and-libraven.md). The compose
  workflow was removed until this phase: it comes back here, with the spikes left out of its build
  and the OpenGL tests skipped where a runner has no GL context, the two reasons it last failed.

Decided for phase 4 (in the spec):

- [Public test module for apps](issues/archive/0029-app-testing-module.md): `compose-raven-test` with the one
  harness, Compose-style finders, actions and assertions, `mainClock`, leak checks; ticket:
  [The public compose-raven-test module](issues/archive/0139-compose-raven-test-module.md), taken ahead of the
  release since it needs no publishing
- [XML translator as a tool](issues/archive/0030-translator-as-a-tool.md): the `compose-raven-xml` module and
  the `raven-xml2compose` command-line tool, one Kotlin file per XML file, `<Include>` across files;
  built in phase 5 with the `raven.compose-xml` plugin ([XML translation: compose-raven-xml and raven-xml2compose](issues/archive/0225-xml-translation-compose-raven-xml-and-raven-xml2compose.md),
  [XML translation: the raven.compose-xml plugin](issues/archive/0226-xml-translation-the-raven-compose-xml-plugin.md)),
  so only publishing them is left here
- [Packaging and publishing](issues/archive/0031-packaging-and-publishing.md): Maven Central under `io.github.psh`,
  one shared version with its own semantic versioning, a `compose-raven-bom`, each target published from its
  own host by CI
- [Windows (mingwX64) target](issues/archive/0032-windows-target.md): libraven through Raven's `mingw` preset,
  Windows linker options kept in sync with CMake, WGL in the OpenGL module, a third CI and publishing job

## 6. Phase 5

Built. Designed on three maps, each closed: [compose-raven phase 5 spec](issues/maps/0204-compose-raven-phase-5-spec.md) (batches 1 to 4), [compose-raven phase 5 widgets](issues/maps/0241-compose-raven-phase-5-widgets.md) (5 to 10) and [compose-raven phase 5 remaining fog](issues/maps/0287-compose-raven-phase-5-remaining-fog.md) (11 to 18), in spec sections 2 to 11 (Raven changes up to 38). Each batch's tickets run from the first to the last in the table, and its samples prove it.

| Batch | Designed on | Tickets | Built | What |
|--:|---|---|---|---|
| 1. Designed samples | 0204 | [samples/effects](issues/archive/0218-samples-effects.md) to [samples/viewport-vulkan](issues/archive/0220-samples-viewport-vulkan.md) | 2026-11-26 | `effects`, `viewport_opengl` (macOS; Linux waits for GLX) and `viewport_vulkan` ported |
| 2. Icons and resources | 0204 | [Raven: mask textures](issues/archive/0221-raven-mask-textures.md) to [XML translation: the raven.compose-xml plugin](issues/archive/0226-xml-translation-the-raven-compose-xml-plugin.md) | 2026-11-27 | mask textures, `Icon`, `Res` and its plugin, build-time XML translation |
| 3. Small widgets | 0204 | [Small widgets: DatePicker and TimePicker](issues/archive/0227-small-widgets-datepicker-and-timepicker.md) to [Small widgets: taskbar progress, badge and Dock menu](issues/archive/0232-small-widgets-taskbar-progress-badge-and-dock-menu.md) | 2026-11-27 | date and time pickers, Rating and the rest, CodeEditor extras, tray, taskbar |
| 4. Lists at scale | 0204 | [Lists at scale: the lazy list window](issues/archive/0233-lists-at-scale-the-lazy-list-window.md) to [Lists at scale: TreeView expansion and revealItem](issues/archive/0238-lists-at-scale-treeview-expansion-and-revealitem.md) | 2026-11-27 | lazy virtualisation, Table, TileView, TreeView |
| 5. Overlays and pagers | 0241 | [Overlays and pagers: HorizontalPager and VerticalPager](issues/archive/0253-overlays-and-pagers-horizontalpager-and-verticalpager.md) to [Overlays and pagers: SnackbarHost](issues/archive/0257-overlays-and-pagers-snackbarhost.md) | 2026-11-27 | pagers, Carousel, Toast, SnackbarHost |
| 6. Charts | 0241 | [Raven: a bar chart widget, proposed upstream](issues/on-hold/0258-raven-a-bar-chart-widget-proposed-upstream.md) to [samples/charts](issues/archive/0262-samples-charts.md) | 2026-11-28 | Plot and the charts; the bar chart widget proposed upstream, on hold |
| 7. Documents and the web | 0241 | [Raven: PDF view zoom callback](issues/archive/0263-raven-pdf-view-zoom-callback.md) to [samples/web-view](issues/archive/0270-samples-web-view.md) | 2026-11-28 | PdfView, DiffView, WebView |
| 8. Maps | 0241 | [Vector map: features from upstream's MapView](issues/archive/0271-vector-map-features-from-upstreams-mapview.md) to [samples/map](issues/archive/0275-samples-map.md) | 2026-11-28 | VectorMapView, MapView |
| 9. Specialist widgets | 0241 | [Specialist widgets: NodeGraph](issues/archive/0276-specialist-widgets-nodegraph.md) to [samples/blocks](issues/archive/0286-samples-blocks.md) | 2026-11-28 | NodeGraph, Timeline, BlockEditor; `studio` and `blocks` (`browser` out of scope: SystemWebView covers it) |
| 10. Printing and PDF documents | 0241 | [Printing and PDF documents: buildPdf and printPdf](issues/archive/0279-printing-and-pdf-documents-buildpdf-and-printpdf.md) to [samples/pdf](issues/archive/0280-samples-pdf.md) | 2026-11-28 | `buildPdf`, `printPdf` |
| 11. Gestures and drag | 0287 | [Raven: pointer capture](issues/archive/0317-raven-pointer-capture.md) to [samples/board](issues/archive/0332-samples-board.md) | 2026-12-01 | changes 18 to 22: pointer capture, drag and drop, nested scroll |
| 12. Popups and motion | 0287 | [Raven: popup dismiss callback](issues/archive/0333-raven-popup-dismiss-callback.md) to [Motion: graphicsLayer](issues/archive/0341-motion-graphicslayer.md) | 2026-12-02 | changes 23 to 25: `Popup`, the render transform, `AnimatedVisibility`, `graphicsLayer` |
| 13. Lists at scale, continued | 0287 | [Lazy lists: keys near the view](issues/archive/0342-lazy-lists-keys-near-the-view.md) to [samples/workspace: the Tasks panel](issues/archive/0354-samples-workspace-the-tasks-panel.md) | 2026-12-02 | changes 26 and 27: sticky headers, `animateItem`, lazy grids, Table extras |
| 14. Windows | 0287 | [Testing: several windows, dialogs and popups](issues/archive/0355-testing-several-windows-dialogs-and-popups.md) to [samples/music: a Now playing window and list-detail](issues/archive/0361-samples-music-now-playing-window-and-list-detail.md) | 2026-12-02 | no Raven change: multi-window tests, floating panels, Navigation 3 scenes |
| 15. Layout and direction | 0287 | [Raven: custom widget layout callbacks](issues/archive/0362-raven-custom-widget-layout-callbacks.md) to [samples/notes: localised, right to left, and staggered](issues/archive/0367-samples-notes-localised-right-to-left-and-staggered.md) | 2026-12-02 | change 28: custom `Layout`, right-to-left, localisation |
| 16. Touch and pen | 0287 | [Raven: pointer data in REvent](issues/archive/0373-raven-pointer-data-in-revent.md) to [samples/sketch](issues/archive/0380-samples-sketch.md) | 2026-12-02 | changes 29 and 30: pointers, transform gestures, long press, the pen |
| 17. Widget extras | 0287 | [Raven: plot series toggled callback](issues/archive/0382-raven-plot-series-toggled-callback.md) to [Printing: PrintResult](issues/archive/0403-printing-printresult.md) | 2026-12-02 | changes 31 to 38; proved by `plot`, `pdf`, `web-view` and `studio` |
| 18. Opt-in modules | 0287 | [compose-raven-lottie: ThorVG and the composition](issues/archive/0404-compose-raven-lottie-thorvg-and-the-composition.md) to [Vulkan: the queue lock and invalidate](issues/archive/0407-vulkan-the-queue-lock-and-invalidate.md) | 2026-12-02 | `compose-raven-lottie` over ThorVG, the Vulkan queue lock |

## 7. After phase 5

Built, outside any map, between phase 5 and Compose parity:

- **Navigation modules**: [Navigation: move compose-raven-navigation3 into compose/navigation](issues/archive/0408-navigation-move-navigation3-into-compose-navigation.md) to [Navigation: compose-raven-voyager](issues/archive/0411-navigation-compose-raven-voyager.md) (2026-12-02): Navigation 3 moved, and Decompose, Circuit and Voyager adapters, after [Research: Decompose, Voyager and Circuit under compose-raven](issues/archive/0313-research-decompose-voyager-and-circuit.md).
- **`samples/sqlite-browser`**: [samples/sqlite-browser](issues/archive/0312-samples-sqlite-browser.md), built in [samples/sqlite-browser: build it](issues/archive/0412-samples-sqlite-browser-build-it.md) (2026-12-02), then [Raven: table cell tooltips](issues/archive/0413-raven-table-cell-tooltips.md) and [samples/sqlite-browser: lay the diagram out in layers (Sugiyama)](issues/archive/0428-samples-sqlite-browser-layered-diagram-layout.md) with [Raven: NodeGraph link waypoints](issues/archive/0429-raven-nodegraph-link-waypoints.md) (2026-12-09).
- **Raven API coverage**: [api-coverage.md](api-coverage.md) measures what of Raven's C API compose-raven reaches; its gaps were bound in [Coverage: widget details](issues/archive/0416-coverage-widget-details.md) to [Coverage: touch, pen and trackpad](issues/archive/0427-coverage-touch-pen-and-trackpad.md) (2026-12-08), reaching all of what it can use.

Still open, outside every plan:

- [The fork's drawing on the Metal backend](issues/0240-the-forks-drawing-on-the-metal-backend.md): upstream's Metal backend runs the render tests too.
- [Vector map: one tile source seam](issues/0315-vector-map-one-tile-source-seam.md) and [Maps: tiles over HTTP, outside Raven's core](issues/0316-maps-http-tile-source.md): the vector map's tiles without networking in Raven's core.
- [The raven plugin installs the whole repository](issues/0415-the-raven-plugin-installs-the-whole-repository.md).

## 8. Compose parity

Built from [Compose parity](issues/maps/0431-compose-parity.md) (closed 2026-12-10), whose decisions live in
spec sections 4 to 8 (each "(Compose parity)" section) and section 11's changes 41 to 48. Thirty-nine
tickets in ten stages, after [samples/sqlite-browser: lay the diagram out in layers](issues/archive/0428-samples-sqlite-browser-layered-diagram-layout.md).

- **The order** follows the yardstick's reach (the share of real Compose files a gap blocks), within
  the tickets' own "built after" lines: a stage's later tickets wait on its earlier ones, and on
  what the third column names from an earlier stage. Tickets with nothing in that column can move,
  inside their stage or earlier, if something else is quicker.
- **Each Raven change** comes just before the work it unlocks: one commit on `compose-raven` with a
  C test and the bindings regenerated, its hash in spec section 11, and its upstream proposal left
  on hold. Each defaults to what Raven does now.
- **Tracking**: tick a ticket here when it closes and moves to `archive/`, and point its link there.
  A stage is done when its tickets are ticked and the yardstick's rerun (`run.sh` on
  `research/compose-parity-yardstick`) shows its gaps gone.
- **The proof, without corpus code**: in place of lifting corpus files into a sample, each ticket
  adds a section to [Compose parity: requirements for an original sample](compose-parity-sample-requirements.md),
  how the corpora use what it built, so a later ideation session can design an original sample
  from them. No corpus code comes into this repository.
- **Not in the plan**: [Compose parity: Material 3](issues/on-hold/0439-compose-parity-material-3.md),
  on hold to restart as its own effort, and the upstream proposals, on hold until releases go beyond
  this machine. [Compose parity: Material Icons](issues/maps/0449-compose-parity-material-icons.md) came
  off hold on 2026-12-10 as a map of its own: the core icons, generated at build time. It closed on
  2026-12-13 with four build tickets: [Drawing: baked ImageVector and shared vector textures](issues/archive/0521-drawing-baked-imagevector-and-shared-vector-textures.md)
  and [Icons: the raven.compose-icons generator](issues/archive/0522-icons-the-raven-compose-icons-generator.md)
  in parallel, then [Icons: the core module](issues/archive/0523-icons-the-core-module.md), then
  [Icons: gallery sample and proof](issues/archive/0524-icons-gallery-sample-and-proof.md).

### Stage 1: decorations

The layer machinery the later stages build on, and the yardstick's largest gap (`background` 22%, `border` 8%).

| Done | Ticket | Built after |
|:-:|---|---|
| [x] | [Modifiers that draw: decorations](issues/archive/0448-modifiers-that-draw-decorations.md) |  |

### Stage 2: quick wins

Pure Kotlin, no design left, high reach (the annotations 18%, the small fills 12%, insets 4%).

| Done | Ticket | Built after |
|:-:|---|---|
| [x] | [Compose parity: opt-in and preview annotations](issues/archive/0444-compose-parity-opt-in-and-preview-annotations.md) |  |
| [x] | [Compose parity: small fills](issues/archive/0445-compose-parity-small-fills.md) |  |
| [x] | [Window insets: zero on the desktop](issues/archive/0479-window-insets-zero-on-the-desktop.md) |  |
| [x] | [Animation: infinite transitions and fills](issues/archive/0472-animation-infinite-transitions-and-fills.md) |  |

### Stage 3: drawing and colour

Icons first (`Icon(imageVector)` 6%), then content colour, shapes and paths.

| Done | Ticket | Built after |
|:-:|---|---|
| [x] | [Drawing and colour: ImageVector](issues/archive/0450-drawing-and-colour-imagevector.md) |  |
| [x] | [Drawing and colour: LocalContentColor](issues/archive/0451-drawing-and-colour-localcontentcolor.md) |  |
| [x] | [Drawing and colour: RoundedCornerShape's forms](issues/archive/0453-drawing-and-colour-roundedcornershape-forms.md) |  |
| [x] | [Drawing and colour: Path and Brush](issues/archive/0452-drawing-and-colour-path-and-brush.md) | ImageVector |

### Stage 4: rounded clipping

`clip` reaches 12.6% of files; the one renderer change in the plan, so early, while the backends are fresh.

| Done | Ticket | Built after |
|:-:|---|---|
| [x] | [Raven: rounded clipping](issues/archive/0483-raven-rounded-clipping.md) | Raven change 46 |
| [x] | [Rounded clipping: clip(shape) and Surface](issues/archive/0485-rounded-clipping-clip-and-surface.md) | Raven: rounded clipping; RoundedCornerShape's forms |

### Stage 5: layout and scrolling

One Raven change serves both areas (`verticalScroll` 5%, `aspectRatio` 4%, `contentPadding` 4.5%).

| Done | Ticket | Built after |
|:-:|---|---|
| [x] | [Raven: justify, line spacing and slot sizes](issues/archive/0454-raven-justify-line-spacing-and-slot-sizes.md) | Raven change 41 |
| [x] | [Layout: arrangements, fractions and weights](issues/archive/0456-layout-arrangements-fractions-and-weights.md) | Raven: justify… |
| [x] | [Layout: size layers](issues/archive/0457-layout-size-layers.md) | decorations |
| [x] | [Scrolling: scroll layers and scrollbars](issues/archive/0458-scrolling-scroll-layers-and-scrollbars.md) | size layers |
| [x] | [Scrolling: content padding and scroll state](issues/archive/0459-scrolling-content-padding-and-scroll-state.md) | Raven: justify… |

### Stage 6: text

`maxLines`/`overflow` 3.4%, spans 2.4%, `TextFieldState` 2%.

| Done | Ticket | Built after |
|:-:|---|---|
| [x] | [Raven: line limits, styled spans and an input's selection](issues/archive/0460-raven-line-limits-styled-spans-and-an-inputs-selection.md) | Raven change 42 |
| [x] | [Text: maxLines, AnnotatedString and em](issues/archive/0462-text-maxlines-annotatedstring-and-em.md) | Raven: line limits… |
| [x] | [Text fields: TextFieldValue, TextFieldState and BasicTextField](issues/archive/0463-text-fields-textfieldvalue-textfieldstate-and-basictextfield.md) | Raven: line limits… |

### Stage 7: interaction and focus

`MutableInteractionSource` 4%, `selectable`/`toggleable` 4%; the IME actions close the text area once focus can move.

| Done | Ticket | Built after |
|:-:|---|---|
| [x] | [Interaction: sources and indication](issues/archive/0467-interaction-sources-and-indication.md) | decorations |
| [x] | [Interaction: selectable, toggleable and semantics](issues/archive/0468-interaction-selectable-toggleable-and-semantics.md) | sources and indication |
| [x] | [Raven: moving focus](issues/archive/0465-raven-moving-focus.md) | Raven change 43 |
| [x] | [Focus: moveFocus and focusProperties](issues/archive/0469-focus-movefocus-and-focusproperties.md) | Raven: moving focus |
| [x] | [Text fields: KeyboardOptions and IME actions](issues/archive/0464-text-fields-keyboardoptions-and-ime-actions.md) | moveFocus |
| [x] | [Raven: separator thickness](issues/archive/0489-raven-separator-thickness.md) | Raven change 47 |
| [x] | [Dividers and Surface: thickness and clickable surfaces](issues/archive/0491-dividers-and-surface-thickness-and-clickable-surfaces.md) | Raven: separator thickness; selectable |

### Stage 8: animation and measuring

`AnimatedContent` 3.2%, `animateContentSize` 1.4%; measuring under 1% each.

| Done | Ticket | Built after |
|:-:|---|---|
| [x] | [Animation: AnimatedContent and Crossfade](issues/archive/0470-animation-animatedcontent-and-crossfade.md) |  |
| [x] | [Animation: animateContentSize](issues/archive/0471-animation-animatecontentsize.md) | size layers |
| [x] | [Measuring: onSizeChanged and onGloballyPositioned](issues/archive/0473-measuring-onsizechanged-and-ongloballypositioned.md) |  |
| [x] | [Measuring: Modifier.layout and IntrinsicSize](issues/archive/0474-measuring-modifier-layout-and-intrinsicsize.md) | size layers |

### Stage 9: platform shims

`isSystemInDarkTheme` 1.9%, `getString` 1%, the clipboard and dialogs under 1%.

| Done | Ticket | Built after |
|:-:|---|---|
| [x] | [Raven: the desktop's dark mode and dialogs dismissed from outside](issues/archive/0475-raven-the-desktops-dark-mode-and-dialogs-dismissed-from-outside.md) | Raven change 44 |
| [x] | [Platform shims: dark theme, windows and dialogs](issues/archive/0477-platform-shims-dark-theme-windows-and-dialogs.md) | Raven: the desktop's dark mode… |
| [x] | [Platform shims: strings, clipboard and keyboard](issues/archive/0478-platform-shims-strings-clipboard-and-keyboard.md) | AnnotatedString (stage 6) |

### Stage 10: the long tail

Each under 1%.

| Done | Ticket | Built after |
|:-:|---|---|
| [x] | [Raven: image rotation](issues/archive/0480-raven-image-rotation.md) | Raven change 45 |
| [x] | [Rotation: images, icons and DrawScope](issues/archive/0482-rotation-images-icons-and-drawscope.md) | Raven: image rotation; Path and Brush |
| [x] | [Drawing: drawWithContent and drawWithCache](issues/archive/0492-drawing-drawwithcontent-and-drawwithcache.md) | decorations |
| [x] | [Raven: a window's key filter](issues/archive/0493-raven-a-windows-key-filter.md) | Raven change 48 |
| [x] | [Keys: onPreviewKeyEvent](issues/archive/0495-keys-onpreviewkeyevent.md) | Raven: a window's key filter |
| [x] | [Tooltips: TooltipArea and BasicTooltipBox](issues/archive/0496-tooltips-tooltiparea-and-basictooltipbox.md) |  |

## 9. Documentation

Built from [compose-raven documentation](issues/maps/0528-compose-raven-documentation.md) (closed
2026-12-16): Zensical over `compose/docs/guide/`, Dokka under `api/`, one strict `./gradlew docsSite`,
deployed to `https://psh.github.io/Raven/` from a macOS runner. Docs on Pages are exempt from the hold
on releases. Tick a ticket here when it closes and moves to `archive/`, and point its link there.

### Stage 1: the site

| Done | Ticket | Built after |
|:-:|---|---|
| [x] | [Docs: the site build](issues/archive/0535-docs-the-site-build.md) |  |
| [ ] | [Docs: deploy to GitHub Pages](issues/0536-docs-deploy-to-github-pages.md) | the site build |

### Stage 2: the guide

| Done | Ticket | Built after |
|:-:|---|---|
| [ ] | [Docs: Home and Get started](issues/0541-docs-home-and-get-started.md) | the site build |
| [ ] | [Docs: the layers page](issues/0537-docs-the-layers-page.md) | the site build |
| [ ] | [Docs: Differences from Compose and Samples](issues/0546-docs-differences-from-compose-and-samples.md) | the site build |
| [ ] | [Docs: Concepts](issues/0542-docs-concepts.md) | the site build |
| [ ] | [Docs: Building UIs](issues/0543-docs-building-uis.md) | the site build |
| [ ] | [Docs: the component catalogue page](issues/0548-docs-the-component-catalogue-page.md) | the site build |
| [ ] | [Docs: Testing](issues/0544-docs-testing.md) | the site build |
| [ ] | [Docs: Optional modules](issues/0545-docs-optional-modules.md) | the site build |
| [ ] | [Docs: the README for contributors](issues/0547-docs-the-readme-for-contributors.md) | Testing |
| [ ] | [Docs: sample screenshots in the docs build](issues/0553-docs-sample-screenshots-in-the-docs-build.md) | the deploy; Differences and Samples |

### Stage 3: the API reference

| Done | Ticket | Built after |
|:-:|---|---|
| [ ] | [API: module pages and the landing page](issues/0549-api-module-pages-and-the-landing-page.md) | the site build |
| [ ] | [API: KDoc for foundation](issues/0550-api-kdoc-for-foundation.md) | the site build |
| [ ] | [API: KDoc for ui](issues/0551-api-kdoc-for-ui.md) | the site build |
| [ ] | [API: KDoc for the other modules](issues/0552-api-kdoc-for-the-other-modules.md) | KDoc for ui |

Waiting for releases: versioned docs, and Getting started's Maven coordinates.

## Later

[Raven API coverage](api-coverage.md) tracks what of Raven's C API is still unbound, and which of
those gaps have tickets or wait here.

**Compose parity** (charted 2026-12-09) looks the other way, from Compose's side: what ordinary
Compose code reaches for and doesn't find. [Compose parity](issues/maps/0431-compose-parity.md) charts it in
areas (a yardstick of real code, layout, modifiers that draw, measuring, text, animation, drawing
and colour, Material 3), with [spec section 12](spec.md#12-differences-from-compose) as its record. Its map closed on 2026-12-10, and its
implementation tickets are ordered in [8. Compose parity](#8-compose-parity).

**Phase 5** is built: its batches are in [6. Phase 5](#6-phase-5), and what came after it in
[7. After phase 5](#7-after-phase-5).

**Beyond phase 5**: what phase 5's last map left in its fog, each waiting for an app or sample
that needs it ([compose-raven phase 5 remaining fog](issues/maps/0287-compose-raven-phase-5-remaining-fog.md#not-yet-specified)):
a picture during a transfer inside the app; dragging text out to other apps; searching a large PDF
incrementally; PDF page thumbnails and a rotated view; writing links, outlines and page labels into
a PDF; Raven's drawing over a native viewport; Lottie clip specs and markers; and rendering a
Lottie off the UI thread. GL contexts on Linux, and with them zero-copy OpenGL textures, go with
phase 4's Linux build.
