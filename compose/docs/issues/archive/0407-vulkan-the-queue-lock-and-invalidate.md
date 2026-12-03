---
status: closed
---

# Vulkan: the queue lock and invalidate

Close the two gaps `samples/viewport-vulkan` found in `compose-raven-vulkan`: a queue lock for Raven's own device, and a public redraw for a bitmap whose Vulkan image changed on the GPU. Spec: [8: Custom drawing, viewports and effects](../spec.md#custom-drawing-viewports-and-effects-phase-3) and section 10's [samples/viewport-vulkan](../spec.md#samplesviewport-vulkan-phase-5). Planned in [Opt-in modules: graphics extras](archive/0309-opt-in-modules-graphics-extras.md).

**Depends on:** [samples/lottie](archive/0406-samples-lottie.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `application(vulkan = VulkanSetup.Raven)` installs a mutex of the module's own with `Rvulkan_set_queue_lock_callbacks` before Raven starts.
- [x] `RavenVulkan.withQueueLock { }`: holds that mutex; with `VulkanSetup.External`, calls the app's `lockQueue`/`unlockQueue` (nothing when it gave none); after foundation's plain `application`, throws `IllegalStateException` naming the module's overload.
- [x] `ImageBitmap.invalidate()` in `compose-raven-vulkan`, public, over the internal `textureChanged()`: the size read again, every widget showing the bitmap drawn again.
- [x] `samples/viewport-vulkan` moved onto both: its `QueueLock` and its opt-in to `textureChanged` removed, its submits and `vkDeviceWaitIdle` in `withQueueLock`.
- [x] Headless tests: `withQueueLock` throws after plain `application` and runs its block after the module's; the app's callbacks called with `External`; `invalidate()` redraws a viewer. With `RAVEN_GPU_TESTS=1`, the sample's two views still draw.
- [x] The spec's sections checked against what was built; batch 18 checked as proved by `samples/lottie` and `samples/viewport-vulkan`.

## Resolution

Built on 2026-12-02.

- **The queue lock** (`RavenVulkan.kt`): `application(vulkan = ...)` installs a lock with `Rvulkan_set_queue_lock_callbacks` before Raven starts (`QueueLocks.install`): with `VulkanSetup.Raven` a pthread mutex of the module's own; with `VulkanSetup.External` the app's `lockQueue`/`unlockQueue`, or a lock doing nothing when it gave none. It is taken out again once Raven has shut down. `RavenVulkan.withQueueLock { }` holds it around its block (released on a throw too), and throws `IllegalStateException` naming `application(vulkan = VulkanSetup.Raven)` when none is installed: under foundation's plain `application`, or after the module's has returned.
- **`ImageBitmap.invalidate()`** in `compose-raven-vulkan` (`VulkanImage.kt`), public, over the internal `textureChanged()`.
- **`samples/viewport-vulkan`**: its `QueueLock` and the opt-in to the internal API removed; `main` is `application(vulkan = VulkanSetup.Raven)`, the submit and `vkDeviceWaitIdle` run in `RavenVulkan.withQueueLock`, and the rendered image is redrawn with `invalidate()`. Its GPU test now runs through the module's `application`, as the sample does.
- **Tests**: `QueueLockTest` (4): throws with no lock installed; runs its block under the module's mutex (released after a throw); calls the app's lock and unlock around the block with `External`, and runs it without; `invalidate()` reads the size again after the texture changed behind the bitmap and its viewer draws a frame. With `RAVEN_GPU_TESTS=1` on this Mac (MoltenVK), the sample's `onAWindowBothViewsDraw` passes (run directly: a window, both views drawn, 426 ms) and the module's GPU tests pass. Every module's `macosArm64Test` passes.
- **Docs**: the spec's Vulkan section gains an *As built* note; the roadmap records batch 18 as proved by `samples/lottie` and `samples/viewport-vulkan`, and phase 5's implementation sequence as complete.

**Not checked here**: that `invalidate()` invalidates the viewer is checked by the frame drawn, not by watching Raven's invalidate call, which is behind a seam internal to compose-raven-ui.
