---
status: open
wayfinder: map
---

# compose-raven phase 5 remaining fog

## Destination

The fog left by [compose-raven phase 5 spec](maps/0204-compose-raven-phase-5-spec.md#not-yet-specified)
and [compose-raven phase 5 widgets](maps/0241-compose-raven-phase-5-widgets.md#not-yet-specified),
designed into `compose/docs/spec.md` as phase 5 **batches** eleven to eighteen, each with its
implementation tickets filed in the tracker, ready to build in this order: gestures and drag,
popups and motion, lists at scale continued, windows, layout and direction, touch and pen, widget
extras, opt-in modules. Patches that turn out not to be worth building are ruled out of scope
instead. This map files the implementation tickets; it doesn't build them. Charted on 2026-11-27
from those two maps' fog; phase 5 is then wholly designed.

| Batch | Patches | Source |
|---|---|---|
| 11. Gestures and drag | coroutine `pointerInput` and drag gestures; drag and drop inside the app; nested scroll | 0204 |
| 12. Popups and motion | `Popup`; exit transitions for `AnimatedVisibility` | 0204 |
| 13. Lists at scale, continued | lazy list extras; lazy pages for the pagers; lazy grids; Table extras | 0204, 0241 |
| 14. Windows | tests of several windows; torn-off panels as Windows; Navigation 3 scenes | 0204 |
| 15. Layout and direction | custom `Layout { }`; right-to-left and localisation | 0204 |
| 16. Touch and pen | `raven_touch.h` | 0204 |
| 17. Widget extras | Plot extras; search in a PDF; web view extras; NodeGraph's view observed; printing's result | 0241 |
| 18. Opt-in modules | `compose-raven-lottie`; graphics extras | 0204 |

## Notes

- Domain: the Compose runtime over Raven's retained widget tree, as before. Vocabulary is in
  `compose/GLOSSARY.md` (**Phase**, **Batch**, **Port gap**); keep it current as terms resolve.
- Skills: grilling tickets call `grilling` + `domain-modeling`; call `codebase-design` for anything
  that changes the binding layer (gestures, lazy layouts, custom `Layout { }`, layout direction).
- Standing preference: **keep it slim.** The smallest design that works; extras go to fog or out
  of scope. A patch no sample or test app needs may be ruled out of scope rather than designed.
- Standing preference: **favour Compose conventions and ergonomics.** Names, parameter shapes,
  defaults and behaviour follow Compose (and well-known Compose libraries where Compose has none);
  where Raven differs, compose-raven adapts, and section 12 records the difference.
- **Raven changes are allowed** when small: one commit each on `compose-raven` with a C test, the
  bindings regenerated, an entry in spec section 11, and an on-hold upstream ticket.
- **Implementation tickets**: ordinary tracker tickets (no `wayfinder:` field), each linking its
  spec section, with Deliverables. They are built **in sequence** after phase 5's last so far,
  [samples/blocks](archive/0286-samples-blocks.md): each batch's first implementation ticket names the
  previous batch's last in its **Depends on:** line. Decision tickets have blocking edges only
  within their batch, so the design can run ahead of the build.
- **Each batch is proved** by a sample port or a test app where one fits, ticketed with the batch,
  or by headless tests where none does.
- Keep [`api-coverage.md`](../api-coverage.md) in step as each batch's tickets are filed and built.
- Nothing is released beyond the local machine: research branches stay local and unpushed.

## Decisions so far

<!-- the index: one line per closed ticket -->

- [Gestures and drag: pointerInput and drag gestures](archive/0288-gestures-and-drag-pointerinput-and-drag-gestures.md): coroutine `pointerInput` with taps, drags and `draggable`, in Compose's `PointerEvent` shape and the Main pass only. A gesture claims the pointer through a new public Raven capture, and consumed events keep bubbling to compose-raven ancestors. `clickable` is rebuilt on taps, and headless tests use `performMouseInput`. Dragging text goes to drag and drop. Filed as [Raven: pointer capture](0317-raven-pointer-capture.md), [Propose pointer capture upstream](on-hold/0318-propose-pointer-capture-upstream.md), [Gestures: pointerInput and PointerEvent in Compose's shape](0319-gestures-pointerinput-and-pointerevent-in-composes-shape.md) and [Gestures: tap and drag detectors, draggable, and clickable on taps](0320-gestures-tap-and-drag-detectors.md).
- [Gestures and drag: drag and drop inside the app](archive/0289-gestures-and-drag-drag-and-drop-inside-the-app.md): Compose's `dragAndDropSource` (the newer form) and `dragAndDropTarget` over Raven's drag, carrying text, files or an app value, with a label only. Drops from other apps reach any target. Fork changes: the source learns the result, and text widgets drag their selection. TreeView and TileView gain `draggable`, `itemAt` and drop highlights. Filed as [Raven: a drag's result inside the app](0321-raven-drag-result-inside-the-app.md), [Propose a drag's result inside the app upstream](on-hold/0322-propose-drag-result-inside-the-app-upstream.md), [Raven: text widgets drag and drop text](0323-raven-text-widgets-drag-and-drop-text.md), [Propose text drag and drop upstream](on-hold/0324-propose-text-drag-and-drop-upstream.md), [Drag and drop: dragAndDropSource and dragAndDropTarget](0325-drag-and-drop-dragandropsource-and-draganddroptarget.md) and [Drag and drop: TreeView and TileView](0326-drag-and-drop-treeview-and-tileview.md).
- [Gestures and drag: nested scroll](archive/0290-gestures-and-drag-nested-scroll.md): `nestedScroll` with `onPreScroll` and `onPostScroll` over a new Raven scroll hook, with the chain walked in Kotlin and no flings. `ScrollState.value` follows the drawn offset and `animateScrollTo` glides (fork changes). Batch 11 is proved by a new `samples/board`. Filed as [Raven: scroll box scroll hook](0327-raven-scroll-box-scroll-hook.md), [Propose the scroll box scroll hook upstream](on-hold/0328-propose-scroll-box-scroll-hook-upstream.md), [Raven: scroll box drawn offset and animated offset](0329-raven-scroll-box-drawn-offset.md), [Propose the scroll box drawn offset upstream](on-hold/0330-propose-scroll-box-drawn-offset-upstream.md), [Nested scroll: nestedScroll and the drawn scroll position](0331-nested-scroll-nestedscroll-and-the-drawn-scroll-position.md) and [samples/board](0332-samples-board.md); batch eleven runs from pointer capture to samples/board, straight after samples/blocks.
- [Popups and motion: Popup](archive/0291-popups-and-motion-popup.md): a controlled `Popup` with alignment and offset or a `PopupPositionProvider`, and `PopupProperties(focusable, dismissOnBackPress, dismissOnClickOutside)`. Two fork changes: Raven asks before a popup goes, with a reason, and an open popup can be moved, so it follows its parent. `DropdownMenu` stays on Raven's Menu. Filed as [Raven: popup dismiss callback](0333-raven-popup-dismiss-callback.md), [Propose the popup dismiss callback upstream](on-hold/0334-propose-popup-dismiss-callback-upstream.md), [Raven: moving an open popup](0335-raven-moving-an-open-popup.md), [Propose moving an open popup upstream](on-hold/0336-propose-moving-an-open-popup-upstream.md) and [Popups: Popup](0337-popups-popup.md).
- [Popups and motion: exit transitions](archive/0292-popups-and-motion-exit-transitions.md): a Raven render transform (drawing only), with `AnimatedVisibility`'s enter and exit both on compose-raven's own animations with their specs. Fade, slide, scale and expand/shrink are in, content stays composed until its exit ends, and exiting content takes no input. A small `graphicsLayer` comes with it. Batch 12 is proved by headless tests. Filed as [Raven: render transform](0338-raven-render-transform.md), [Propose the render transform upstream](on-hold/0339-propose-render-transform-upstream.md), [Motion: AnimatedVisibility's enter and exit on compose-raven's animations](0340-motion-animatedvisibility-enter-and-exit.md) and [Motion: graphicsLayer](0341-motion-graphicslayer.md); batch twelve runs from the popup dismiss callback to graphicsLayer, after samples/board.
- [Lists at scale, continued: lazy list extras](archive/0293-lists-at-scale-continued-lazy-list-extras.md): keys mapped only near the view, so paged `items(count)` is cheap. `stickyHeader` lives in a layer over the scroll box, and `animateItem` is built on batch 12's render transform. No prefetching. Filed as [Lazy lists: keys near the view](0342-lazy-lists-keys-near-the-view.md), [Lazy lists: stickyHeader](0343-lazy-lists-stickyheader.md) and [Lazy lists: animateItem](0344-lazy-lists-animateitem.md).
- [Lists at scale, continued: lazy pages](archive/0294-lists-at-scale-continued-lazy-pages.md): pagers compose the current page ±1 plus `beyondViewportPageCount`, over empty Boxes that keep Raven's Carousel whole and their pages' last sizes. They gain `key`, with `rememberSaveable` kept. No Raven change. Filed as [Pagers: lazy pages](0345-pagers-lazy-pages.md).
- [Lists at scale, continued: lazy grids](archive/0295-lists-at-scale-continued-lazy-grids.md): grids become the lazy list window over lines, dropping UniformGrid. They gain `Adaptive` and `FixedSize` cells, Compose's arrangements, spans and `LazyHorizontalGrid`, and `LazyGridState` mirrors the lists'. Filed as [Lazy grids: lines, cells, arrangements and spans](0346-lazy-grids-lines-cells-and-spans.md) and [Lazy grids: LazyHorizontalGrid and animateItem](0347-lazy-grids-lazyhorizontalgrid-and-animateitem.md).
- [Lists at scale, continued: Table extras](archive/0296-lists-at-scale-continued-table-extras.md): multiple selection, a context menu and `rowAt` over a new Raven row-at-a-point, and saved column widths over a new Raven resize callback. Editing, check and progress columns and frozen columns come over what Raven has. Batch 13 is proved by porting workspace's Tasks panel. Filed as [Raven: table row at a point](0348-raven-table-row-at-a-point.md), [Propose the table row at a point upstream](on-hold/0349-propose-table-row-at-a-point-upstream.md), [Raven: table column resized callback](0350-raven-table-column-resized-callback.md), [Propose the table column resized callback upstream](on-hold/0351-propose-table-column-resized-callback-upstream.md), [Table: several rows, a context menu and column widths](0352-table-several-rows-a-context-menu-and-column-widths.md), [Table: editing, column kinds and frozen columns](0353-table-editing-column-kinds-and-frozen-columns.md) and [samples/workspace: the Tasks panel](0354-samples-workspace-the-tasks-panel.md); batch thirteen runs from keys near the view to the Tasks panel, after graphicsLayer.
- [Windows: tests of several windows](archive/0297-windows-tests-of-several-windows.md): `onWindow(title)` scopes with the window's finders and actions and a `performClose()`, plus `onDialog()` and `onPopup()` scopes and `exitApplication()` in tests. Window actions with several windows open ask for `onWindow`. No Raven change. Filed as [Testing: several windows, dialogs and popups](0355-testing-several-windows-dialogs-and-popups.md).
- [Windows: torn-off panels as Windows](archive/0298-windows-torn-off-panels-as-windows.md): torn-off panels stay in Raven's floating windows, with their content in the home composition. `DockArea` gains `floatMode`, `DockAreaState` gains float, dock and `isFloating`, and unconsumed keys reach the home window. No Raven change. Filed as [Docking: floating panels](0356-docking-floating-panels.md).
- [Windows: Navigation 3 scenes](archive/0299-windows-navigation-3-scenes.md): `WindowSceneStrategy` (closing a window goes back past it), compose-raven's own `ListDetailSceneStrategy`, and `DockSceneStrategy` (the stack follows the user's tabs). ViewModels use AndroidX's nav3 decorator, with lifecycle bumped to 2.11.1. Batch 14 is proved by `samples/music`, with no Raven change. Filed as [Navigation 3: WindowSceneStrategy](0357-navigation-3-windowscenestrategy.md), [Navigation 3: ListDetailSceneStrategy](0358-navigation-3-listdetailscenestrategy.md), [Navigation 3: ViewModels](0359-navigation-3-viewmodels.md), [Navigation 3: DockSceneStrategy](0360-navigation-3-dockscenestrategy.md) and [samples/music: a Now playing window and list-detail](0361-samples-music-now-playing-window-and-list-detail.md); batch fourteen runs from several windows in tests to samples/music, after the Tasks panel.
- [Layout and direction: custom Layout](archive/0300-layout-and-direction-custom-layout.md): `Layout` over a fork change (layout callbacks on the custom widget, measuring and arranging its children), with its policy run unbounded at measure and fixed at arrange. Children are clamped, not re-measured. `BoxWithConstraints` settles a frame late. No intrinsics, `SubcomposeLayout` or `Modifier.layout`. Filed as [Raven: custom widget layout callbacks](0362-raven-custom-widget-layout-callbacks.md), [Propose the custom widget layout callbacks upstream](on-hold/0363-propose-custom-widget-layout-callbacks-upstream.md) and [Layout: custom Layout and BoxWithConstraints](0364-layout-custom-layout-and-boxwithconstraints.md).
- [Layout and direction: right-to-left and localisation](archive/0301-layout-and-direction-right-to-left-and-localisation.md): direction comes from Raven's mirror, with `AbsoluteAlignment` and `absolutePadding` swapped back. `LocalLayoutDirection` follows Raven, and `RavenLocale` sets the language and direction. `strings.xml` is compiled into Raven's CSV tables for `stringResource` and `pluralStringResource`. Batch 15 is proved by `samples/notes`. Filed as [Direction: LayoutDirection, absolute alignment and padding](0365-direction-layoutdirection-and-absolute-alignment.md), [Localisation: strings and RavenLocale](0366-localisation-strings-and-ravenlocale.md) and [samples/notes: localised, right to left, and staggered](0367-samples-notes-localised-right-to-left-and-staggered.md); batch fifteen runs from the layout callbacks to samples/notes, after samples/music.
- [Touch and pen: what Raven offers and how Compose shapes it](archive/0302-touch-and-pen-what-raven-offers-and-how-compose-shapes-it.md): Raven drives widgets with fingers and pens as a mouse, but also has typed callbacks per finger, pen and gesture, taken only at the down. Compose wants several typed pointers claimed after the slop. Findings are on `research/touch-and-pen`, and the design became four decision tickets.
- [Touch and pen: pointers from Raven's fingers](archive/0368-touch-and-pen-pointers-from-ravens-fingers.md): touch rides on Raven's mouse emulation (one pointer, with Raven's taps, panning and slop), and a fork change gives `REvent.pointer_type`. Tests get `performTouchInput`, and multi-finger input comes only as transforms. Filed as [Raven: pointer data in REvent](0373-raven-pointer-data-in-revent.md), [Propose the pointer data in REvent upstream](on-hold/0374-propose-pointer-data-in-revent-upstream.md) and [Touch and pen: pointer types, pressure and test input](0377-touch-and-pen-pointer-types-pressure-and-test-input.md).
- [Touch and pen: transform gestures](archive/0369-touch-and-pen-transform-gestures.md): `transformable` is built on Raven's gesture (touch pinch, trackpad pinch, Ctrl+scroll) and declines gestures over Raven's own zooming widgets. Its state matches Compose's. No `detectTransformGestures` and no Raven change. Filed as [Touch and pen: transformable](0378-touch-and-pen-transformable.md).
- [Touch and pen: long press](archive/0370-touch-and-pen-long-press.md): Raven's 0.5 s touch long press becomes `onLongPress` and `onLongClick` (a right click when nobody takes it). A fork change lets a long press turn into a held button, so `detectDragGesturesAfterLongPress`, touch transfers, TreeView and TileView drags, and text drags start after a long press. Filed as [Raven: a touch long press that drags](0375-raven-a-touch-long-press-that-drags.md), [Propose a touch long press that drags upstream](on-hold/0376-propose-a-touch-long-press-that-drags-upstream.md) and [Touch and pen: long press and long-press drags](0379-touch-and-pen-long-press-and-long-press-drags.md).
- [Touch and pen: the pen](archive/0371-touch-and-pen-the-pen.md): the fork change grows (`REvent` gains pressure, tilt, rotation and the eraser), so Compose gets `pressure` and `Stylus`/`Eraser`, plus `penTilt` and `penRotation` extras. Raven's X11 and macOS pen bug is kept on hold. Batch 16 is proved by a new `samples/sketch`. Filed with the pointers' tickets, and as [samples/sketch](0380-samples-sketch.md); batch sixteen runs from the pointer data to samples/sketch, after samples/notes.
- [Widget extras: Plot extras](archive/0303-widget-extras-plot-extras.md): an explicit `PlotSeriesData` stream (appends forwarded, `maxPoints` rolling) instead of detected appends, and optionally controlled series visibility over a new Raven callback for legend toggles.

## Not yet specified

- **Graphics extras' Raven side**: the queue lock for Raven's own Vulkan device and a public redraw
  for a bitmap whose Vulkan image changed may need Raven changes, which
  [Opt-in modules: graphics extras](0309-opt-in-modules-graphics-extras.md) will show.
- **A picture during a transfer inside the app**: Raven shows only a text label. Compose draws the node's content, so this would be a fork change (the source widget's pixels or an app's image), once a sample needs it.
- **Dragging text out to other apps**: Raven's text widgets could also hand their selection to `Rdrag_begin_external` (macOS and Windows), after [Gestures and drag: drag and drop inside the app](archive/0289-gestures-and-drag-drag-and-drop-inside-the-app.md)'s text drag inside the app.

## Out of scope

- **The pen on iOS and Android** (Apple Pencil and styluses arriving as fingers, no tilt): compose-raven targets macOS, Linux and Windows ([Touch and pen: the pen](archive/0371-touch-and-pen-the-pen.md)).
- **A torn-off panel as a real `Window`**: content can't move between compositions, and Raven makes the floating window itself; panels stay in Raven's floating windows ([Windows: torn-off panels as Windows](archive/0298-windows-torn-off-panels-as-windows.md)).
- **A table with composable cells**: a different widget, built by an app from `LazyColumn`, `Row` and `stickyHeader`; `Table` stays Raven's text grid ([Lists at scale, continued: Table extras](archive/0296-lists-at-scale-continued-table-extras.md)).
- **A grid that scrolls both ways** (spreadsheet style): `Table` covers tabular data and TileView huge collections, and no sample needs one ([Lists at scale, continued: lazy grids](archive/0295-lists-at-scale-continued-lazy-grids.md)).
- **App bundling** (a macOS `.app` with MoltenVK, Linux packages): it goes with the release, phase
  4, on hold while nothing is released beyond the local machine.
- **raven_web's `WebView` and the `browser` port**: SystemWebView covers web pages in the window
  ([compose-raven phase 5 widgets](maps/0241-compose-raven-phase-5-widgets.md#out-of-scope)).
- **Work already ticketed outside the maps**:
  [Raven: a bar chart widget, proposed upstream](on-hold/0258-raven-a-bar-chart-widget-proposed-upstream.md),
  [Vector map: features from upstream's MapView](archive/0271-vector-map-features-from-upstreams-mapview.md)
  and [samples/git-history](archive/0268-samples-git-history.md).
