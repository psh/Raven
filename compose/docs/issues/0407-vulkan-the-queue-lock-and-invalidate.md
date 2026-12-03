---
status: open
---

# Vulkan: the queue lock and invalidate

Close the two gaps `samples/viewport-vulkan` found in `compose-raven-vulkan`: a queue lock for Raven's own device, and a public redraw for a bitmap whose Vulkan image changed on the GPU. Spec: [8: Custom drawing, viewports and effects](../spec.md#custom-drawing-viewports-and-effects-phase-3) and section 10's [samples/viewport-vulkan](../spec.md#samplesviewport-vulkan-phase-5). Planned in [Opt-in modules: graphics extras](archive/0309-opt-in-modules-graphics-extras.md).

**Depends on:** [samples/lottie](archive/0406-samples-lottie.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `application(vulkan = VulkanSetup.Raven)` installs a mutex of the module's own with `Rvulkan_set_queue_lock_callbacks` before Raven starts.
- [ ] `RavenVulkan.withQueueLock { }`: holds that mutex; with `VulkanSetup.External`, calls the app's `lockQueue`/`unlockQueue` (nothing when it gave none); after foundation's plain `application`, throws `IllegalStateException` naming the module's overload.
- [ ] `ImageBitmap.invalidate()` in `compose-raven-vulkan`, public, over the internal `textureChanged()`: the size read again, every widget showing the bitmap drawn again.
- [ ] `samples/viewport-vulkan` moved onto both: its `QueueLock` and its opt-in to `textureChanged` removed, its submits and `vkDeviceWaitIdle` in `withQueueLock`.
- [ ] Headless tests: `withQueueLock` throws after plain `application` and runs its block after the module's; the app's callbacks called with `External`; `invalidate()` redraws a viewer. With `RAVEN_GPU_TESTS=1`, the sample's two views still draw.
- [ ] The spec's sections checked against what was built; batch 18 checked as proved by `samples/lottie` and `samples/viewport-vulkan`.
