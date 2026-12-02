---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: []
assignee: paul
---

# Opt-in modules: graphics extras

## Question

Which graphics extras to design: a `MetalViewport` convenience on macOS, zero-copy GL textures (`GL_EXT_memory_object`) on Linux, a Vulkan-headers cinterop for `compose-raven-vulkan`, and the two gaps [samples/viewport-vulkan](archive/0220-samples-viewport-vulkan.md) found: a queue lock for Raven's own device (only `VulkanSetup.External` takes one) and a public redraw for a bitmap whose Vulkan image changed (`textureChanged` is internal). From [compose-raven phase 5 spec](maps/0204-compose-raven-phase-5-spec.md#not-yet-specified).

## Resolution

Resolved on 2026-12-01, with the user, in one round. No Raven change: Raven already takes queue lock callbacks for its own device before `Rinit`, which the sample does by hand, so the fog of graphics extras' Raven side clears.

- **The queue lock for Raven's own device**: `application(vulkan = VulkanSetup.Raven)` installs a mutex of the module's own before Raven starts; `RavenVulkan.withQueueLock { }` holds it around the app's submits and `vkDeviceWaitIdle`. With `External` it calls the app's callbacks; after foundation's plain `application` it throws, naming the module's overload.
- **`ImageBitmap.invalidate()`**, public in `compose-raven-vulkan` over the internal `textureChanged()`, called after each submit. `Viewport` keeps no `realtime` flag, as [The editor's scene viewport](0101-the-editors-scene-viewport.md) decided.
- **Out of scope**: a `MetalViewport` convenience (Metal works through `NativeViewport` and `platform.Metal`, and nothing needs a wrapper); zero-copy OpenGL textures (`GL_EXT_memory_object`: GL on Linux goes with phase 4's Linux build, and macOS's GL 4.1 lacks it; `OpenGLTexture`'s read-back covers it); and Vulkan bindings shipped with the module (apps bring their own, `samples/viewport-vulkan` the worked example).
- **Proved by `samples/viewport-vulkan`**, moved onto both, with no new sample.
- **The map closes** with this ticket: phase 5 is wholly designed. Its remaining fog, all waiting for an app or sample, moves to the roadmap's Beyond phase 5.
- Written into spec section 8 (`compose-raven-vulkan`) and section 10 ([samples/viewport-vulkan](../../spec.md#samplesviewport-vulkan-phase-5)). Filed as [Vulkan: the queue lock and invalidate](../0407-vulkan-the-queue-lock-and-invalidate.md), after samples/lottie.
