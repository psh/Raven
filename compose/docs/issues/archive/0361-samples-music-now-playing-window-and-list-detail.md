---
status: closed
---

# samples/music: a Now playing window and list-detail

Prove batch 14 in `samples/music`, which already navigates with `NavDisplay`. Spec: [8: Navigation 3](../spec.md#navigation-3-phase-3-compose-raven-navigation3). Planned in [Windows: Navigation 3 scenes](archive/0299-windows-navigation-3-scenes.md).

**Depends on:** [Navigation 3: DockSceneStrategy](archive/0360-navigation-3-dockscenestrategy.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] A "Now playing" entry opened in its own window through `WindowSceneStrategy`, closed by its window's close button.
- [x] Albums and their tracks as a list-detail layout through `ListDetailSceneStrategy`.
- [x] Headless tests of both with `onWindow("Now playing")` and a window resized across the breakpoint.
- [x] The spec's sections checked against what was built.

## Resolution

Built on 2026-12-02.

- **Now playing in a window**: a `NowPlayingPage` key with `WindowSceneStrategy.window("Now playing", 380 x 680 dp)`, opened by the side panel's new "Open in a window" button; while it is open the side panel isn't shown (the panel is in the window, without its open and hide buttons). The window's close button goes back until the page is gone.
- **Albums as list-detail**: an `AlbumsPage` key (`listPane()`, "Albums" in the side bar) listing every album; `AlbumPage` is `detailPane()`. An album chosen from the list takes the place of the one open beside it (`MusicState.openAlbumFromList`). The breakpoint is 1,200 dp of window (the window's minimum is 1,040), the list 280 dp wide. The window's `WindowState` moved into `MusicState` (`state.window`) so the tests resize it.
- **Tests** in `MusicTest` (2 new): Now playing opened, found by `onWindow("Now playing")`, the main window without its side panel, closed with `performClose()`; Albums beside the album open, another album replacing it, a resize to 1,100 dp showing the album alone and back to 1,360 dp both. Every module's `macosArm64Test` passes.

Nothing of the C example is left out: it has neither (they are compose-raven's scenes).
