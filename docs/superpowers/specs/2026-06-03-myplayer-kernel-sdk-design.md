# MYPlayer Kernel SDK Design

## Goal

Refactor `/Users/lijian/CatVod/CatPawLocal/play/MYPlayer` into a player SDK that LeeBox can consume for runtime player-kernel switching.

## Chosen Approach

Use MYPlayer as the SDK boundary. Keep its existing `BaseVideoView`, `IMediaPlayer`, `PlayerFactory`, and render-view architecture, then add the media capabilities LeeBox currently gets from Media3.

This keeps LeeBox integration small: LeeBox will later choose a kernel, build a player request from its existing `PlaySpec`, and let MYPlayer handle per-kernel differences.

## SDK API Changes

MYPlayer will add typed playback models in `lib_player_base`:

- `PlayRequest`: URL, headers, MIME type, subtitles, DRM, start position, live flag, metadata fields.
- `SubtitleSource`: external subtitle URI and label/language/MIME/selection flag.
- `PlayerDrmConfig`: DRM UUID, license URI, request headers, multi-session and force-default-license options.
- `PlayerTrack`: stable track descriptor for UI lists and persisted choices.
- `PlayerTrackSelection`: selected track group/index per media type.
- `PlayerKernel`: stable kernel enum.

`IMediaPlayer` will gain default methods for `PlayRequest`, subtitle, DRM, track enumeration, track selection, and track reset. Unsupported kernels will safely return empty results.

## Exo Kernel Changes

`ExoMediaPlayer` will be the first fully capable implementation:

- Build Media3 `MediaItem` from `PlayRequest`.
- Pass request headers to HTTP data sources.
- Apply MIME type.
- Apply external subtitles.
- Apply DRM config.
- Convert Media3 `Tracks` into MYPlayer `PlayerTrack`.
- Select and reset tracks through Media3 `TrackSelectionParameters`.
- Notify track changes through `OnPlayerEventListener`.

## Kernel Registry

`lib_player_kernel` will add `PlayerKernelRegistry`:

- Map `EXO`, `IJK`, `MPV`, `SYSTEM`, and `VLC` to factories.
- Detect optional kernels by class availability.
- Expose available kernels for integration UI.
- Return Exo as fallback when a requested optional kernel is unavailable.

LeeBox first integration should enable `EXO`, `IJK`, and `MPV`; VLC remains optional because MYPlayer documents mpv/VLC native library conflict.

## Non-Goals

- Do not replace LeeBox playback UI during MYPlayer refactor.
- Do not make IJK/mpv claim full DRM or Media3 track support in the first pass.
- Do not wire LeeBox settings until MYPlayer compiles and exposes the SDK surface.

## Verification

Run MYPlayer Gradle builds after the refactor:

- `./gradlew :lib_player_base:assembleDebug`
- `./gradlew :lib_player_kernel:assembleDebug`
- `./gradlew app:assembleDebug`

The current MYPlayer app has only an `abi` flavor dimension, so `app:assembleDebug` and `app:assembleArm64Debug` cover the mpv-linked local demo variant.
