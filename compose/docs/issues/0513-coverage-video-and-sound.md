---
status: open
---

# Coverage: video and sound

Raven 0.3.1 plays media with the system's frameworks (AVFoundation on macOS, Media Foundation,
GStreamer): media players, short sounds, and a VideoView (`R_WIDGET_VIDEO_VIEW`) showing a
player's picture with its controls and full screen. Bind them.

**Depends on:** [Merge Raven 0.3.1 into compose-raven](archive/0509-merge-raven-0-3-1-into-compose-raven.md).

46 functions (`raven_controls.h`, "VIDEO AND SOUND"). `Rtest_set_fake_media` (a player that plays
nothing, for headless tests) is in the C test API, never mapped by
[0509](archive/0509-merge-raven-0-3-1-into-compose-raven.md), but the tests here can call it.

## Players

`Rmedia_is_supported`, `Rmedia_get_backend_name`, `Rmedia_player_create`, `destroy`, `is_valid`,
`load_file`, `load_url`, `close`, `get_source`, `play`, `pause`, `stop`, `seek`, `get_state`,
`get_position`, `get_duration`, `get_video_size`, `has_audio`, `get_error`, `set_volume`,
`get_volume`, `set_muted`, `is_muted`, `set_loop`, `get_loop`, `set_rate`, `get_rate`,
`get_texture`, `get_frame_count`, `set_event_callback`.

## Sounds

`Rsound_play`, `Rsound_stop_all`.

## The view

`Rvideo_view_create`, `get_player`, `load_file`, `load_url`, `set_autoplay`, `get_autoplay`,
`set_stretch`, `get_stretch`, `set_controls`, `get_controls`, `are_controls_visible`,
`set_fullscreen_callback`, `set_fullscreen`, `is_fullscreen`.

Proposed: `rememberMediaPlayer()` giving a `MediaPlayer` (observable `state`, `position`,
`duration`, `videoSize`, `error`; `play`, `pause`, `seek`, `volume`, `muted`, `loop`, `rate`),
disposed with the composition, its events turned into snapshot state; `VideoView(player | source,
modifier, autoplay, contentScale, controls, fullscreen, onFullscreenChange)`; the player's texture
drawn as an `ImageBitmap` for an app's own surface; `playSound(path, volume)`.

## Deliverables

- [ ] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../api-coverage.md#ceiling) as not needed).
- [ ] Tests for what each binding does, headless over `Rtest_set_fake_media` (state, position,
      events, the view's controls and full screen).
- [ ] A sample shows it: `samples/music` plays its tracks through the player, if it fits.
- [ ] [`api-coverage.md`](../api-coverage.md) updated when it closes: the header row, the widget
      types, the totals and the ceiling.
