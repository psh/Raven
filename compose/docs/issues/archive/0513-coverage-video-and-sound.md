---
status: closed
---

# Coverage: video and sound

Raven 0.3.1 plays media with the system's frameworks (AVFoundation on macOS, Media Foundation,
GStreamer): media players, short sounds, and a VideoView (`R_WIDGET_VIDEO_VIEW`) showing a
player's picture with its controls and full screen. Bind them.

**Depends on:** [Merge Raven 0.3.1 into compose-raven](0509-merge-raven-0-3-1-into-compose-raven.md).

46 functions (`raven_controls.h`, "VIDEO AND SOUND"). `Rtest_set_fake_media` (a player that plays
nothing, for headless tests) is in the C test API, never mapped by
[0509](0509-merge-raven-0-3-1-into-compose-raven.md), but the tests here can call it.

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

- [x] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../../api-coverage.md#ceiling) as not needed).
- [x] Tests for what each binding does, headless over `Rtest_set_fake_media` (state, position,
      events, the view's controls and full screen).
- [x] A sample shows it: `samples/music` plays its tracks through the player, if it fits. (It doesn't: see the resolution.)
- [x] [`api-coverage.md`](../../api-coverage.md) updated when it closes: the header row, the widget
      types, the totals and the ceiling.

## Resolution

Built on 2026-12-13.

- **`MediaPlayer`**: snapshot state brought up to date by the player's events (`Rmedia_player_set_event_callback`,
  a `StableRef` as its user data) and by its own commands: `state` (`MediaState`: `Empty`, `Loading`,
  `Paused`, `Playing`, `Ended`, `Error`), `position`, `duration`, `videoSize`, `hasAudio`, `error`,
  `source`. `volume` (0 to 1), `muted`, `loop` and `rate` (0.25 to 4) are set on it, and kept until
  its player is there. `open(source)` takes a path or an address (`://`: `load_url`); `close`,
  `play`, `pause`, `stop`, `seek`. `MediaPlayer.isSupported` and `backendName`.
- **`rememberMediaPlayer()`**: a player of its own (`Rmedia_player_create`), destroyed when it leaves
  the composition, for sound alone.
- **`VideoView(source, modifier, state, autoplay, controls = true, contentScale, fullscreen,
  onFullscreenChange)`**: the source opened through the view (`Rvideo_view_load_file` /
  `load_url`, after `autoplay`), null closing it; `ContentScale` as an `Image`'s stretch. Its
  `VideoViewState` has the view's `player` (a `MediaPlayer` on `Rvideo_view_get_player`) and
  `controlsVisible`, read each frame. Full screen is the app's, controlled: with
  `onFullscreenChange` the controls have the button (`Rvideo_view_set_fullscreen_callback`, only
  while there is a handler), and `fullscreen` is what it shows. The binding's own writes aren't
  reported back.
- **`Sounds.play(path, volume)`** gives a `Sound` (`isPlaying`, `stop()`, which destroys its player
  while it is valid); `Sounds.stopAll()`.
- **`raven.def`** includes `raven_testing.h`, so the tests can switch Raven's fake media on
  (`Rtest_set_fake_media`); the header stays never mapped, as no main source calls it.
- **Not needed** (`never-mapped.txt`): `Rvideo_view_create` (every widget is made with
  `Rwidget_create`), and 7 getters (`get_volume`, `is_muted`, `get_loop`, `get_rate`,
  `get_autoplay`, `get_controls`, `get_stretch`). **Written off**: `Rmedia_player_get_texture` and
  `get_frame_count`: a `VideoView` draws the pictures, and drawing them anywhere else needs the
  texture asked for each frame drawn, which waits for an app that does it.
- **Tests**: `MediaTest` (5), over the fake media (a 2 s clip of 160 x 120): a player loaded,
  played, sought, at its end, stopped and closed; what is set reaching a view's player, and a loop
  never ending; a view's source opened, changed with autoplay and closed, its controls and
  stretch; full screen controlled; sounds played and stopped.
- **No sample**: `samples/music` is a music player without sound (its tracks are made up, with no
  files to play), so it has nothing to give a player; none was changed.
- `api-coverage.md`: 1,293 of the 1,325 functions a Compose binding can use (98%), 59 of 62
  widget types.
