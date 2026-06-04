# MYPlayer Kernel SDK Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Refactor MYPlayer so LeeBox can later switch playback kernels through a stable SDK surface.

**Architecture:** Add typed playback request and capability models to `lib_player_base`, implement the full capability set in the Exo kernel, and add a registry in `lib_player_kernel` for stable kernel selection. Existing IJK/mpv/system kernels keep working through default fallback methods.

**Tech Stack:** Android Java 11, Media3 ExoPlayer, MYPlayer `IMediaPlayer`/`BaseVideoView`/`PlayerFactory`.

---

### Task 1: Base SDK Models

**Files:**
- Create: `/Users/lijian/CatVod/CatPawLocal/play/MYPlayer/lib_player_base/src/main/java/com/leeleo/player/base/player/PlayRequest.java`
- Create: `/Users/lijian/CatVod/CatPawLocal/play/MYPlayer/lib_player_base/src/main/java/com/leeleo/player/base/player/SubtitleSource.java`
- Create: `/Users/lijian/CatVod/CatPawLocal/play/MYPlayer/lib_player_base/src/main/java/com/leeleo/player/base/player/PlayerDrmConfig.java`
- Create: `/Users/lijian/CatVod/CatPawLocal/play/MYPlayer/lib_player_base/src/main/java/com/leeleo/player/base/player/PlayerTrack.java`
- Create: `/Users/lijian/CatVod/CatPawLocal/play/MYPlayer/lib_player_base/src/main/java/com/leeleo/player/base/player/PlayerTrackSelection.java`
- Create: `/Users/lijian/CatVod/CatPawLocal/play/MYPlayer/lib_player_base/src/main/java/com/leeleo/player/base/player/PlayerKernel.java`

- [ ] Add immutable value objects with builders for playback URL, headers, MIME, subtitles, DRM, tracks, and kernel enum.
- [ ] Compile `:lib_player_base:assembleDebug`.

### Task 2: Extend IMediaPlayer Events And Capabilities

**Files:**
- Modify: `/Users/lijian/CatVod/CatPawLocal/play/MYPlayer/lib_player_base/src/main/java/com/leeleo/player/base/player/IMediaPlayer.java`
- Modify: `/Users/lijian/CatVod/CatPawLocal/play/MYPlayer/lib_player_base/src/main/java/com/leeleo/player/base/player/OnPlayerEventListener.java`

- [ ] Add default `setDataSource(PlayRequest request)` delegating to the existing URI/header/MIME API.
- [ ] Add default subtitle, DRM, track list, track select, and track reset methods.
- [ ] Add default `onTracksChanged(List<PlayerTrack> tracks)` event.
- [ ] Compile `:lib_player_base:assembleDebug`.

### Task 3: Wire PlayRequest Through BaseVideoView

**Files:**
- Modify: `/Users/lijian/CatVod/CatPawLocal/play/MYPlayer/lib_player_core/src/main/java/com/leeleo/player/core/BaseVideoView.java`

- [ ] Add `setPlayRequest(PlayRequest request)`.
- [ ] Keep existing `setUrl(String, Map<String, String>)` by building a `PlayRequest`.
- [ ] During cache proxy rewrite, clone `PlayRequest` with the proxied URI and preserve headers/MIME/subtitles/DRM.
- [ ] Call `mMediaPlayer.setDataSource(request)` instead of the older URI overload.
- [ ] Compile `:lib_player_core:assembleDebug`.

### Task 4: Implement Exo PlayRequest, DRM, Subtitle, And Tracks

**Files:**
- Modify: `/Users/lijian/CatVod/CatPawLocal/play/MYPlayer/lib_player_kernel/src/main/java/com/leeleo/player/kernel/exo/ExoMediaPlayer.java`

- [ ] Build Media3 `MediaItem` from `PlayRequest`.
- [ ] Convert `SubtitleSource` to `MediaItem.SubtitleConfiguration`.
- [ ] Convert `PlayerDrmConfig` to `MediaItem.DrmConfiguration`.
- [ ] Convert Media3 `Tracks` to `PlayerTrack` and emit `onTracksChanged`.
- [ ] Implement `selectTrack(PlayerTrackSelection)` and `resetTracks()`.
- [ ] Compile `:lib_player_kernel:assembleDebug`.

### Task 5: Add Kernel Registry

**Files:**
- Create: `/Users/lijian/CatVod/CatPawLocal/play/MYPlayer/lib_player_kernel/src/main/java/com/leeleo/player/kernel/PlayerKernelRegistry.java`

- [ ] Map stable `PlayerKernel` enum values to existing factories.
- [ ] Detect optional mpv/VLC availability by class lookup.
- [ ] Return Exo fallback for unavailable kernels.
- [ ] Compile `:lib_player_kernel:assembleDebug`.

### Task 6: Verify Demo Build

**Files:**
- No source changes unless compile errors reveal integration gaps.

- [ ] Run `./gradlew app:assembleDebug`.
- [ ] Run `./gradlew app:assembleArm64Debug` because the current app has only an `abi` flavor dimension.
- [ ] Record any unsupported capability limitations for LeeBox integration.
