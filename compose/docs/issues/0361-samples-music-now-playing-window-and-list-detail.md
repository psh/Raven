---
status: open
---

# samples/music: a Now playing window and list-detail

Prove batch 14 in `samples/music`, which already navigates with `NavDisplay`. Spec: [8: Navigation 3](../spec.md#navigation-3-phase-3-compose-raven-navigation3). Planned in [Windows: Navigation 3 scenes](archive/0299-windows-navigation-3-scenes.md).

**Depends on:** [Navigation 3: DockSceneStrategy](archive/0360-navigation-3-dockscenestrategy.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] A "Now playing" entry opened in its own window through `WindowSceneStrategy`, closed by its window's close button.
- [ ] Albums and their tracks as a list-detail layout through `ListDetailSceneStrategy`.
- [ ] Headless tests of both with `onWindow("Now playing")` and a window resized across the breakpoint.
- [ ] The spec's sections checked against what was built.
