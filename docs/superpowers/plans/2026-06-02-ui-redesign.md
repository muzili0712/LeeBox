# Mobile And TV UI Redesign Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Redesign the mobile and TV UI while preserving current playback/configuration behavior and keeping a clean path to restore the previous UI.

**Architecture:** Keep the existing Java Activity/Fragment business logic and replace presentation through isolated resources, reusable shapes, styles, and focused layout edits. Legacy layouts are not deleted; large replacements should be copied to `*_legacy.xml` before rewriting. Global wallpaper remains active through `CustomWallView`, so redesigned roots must use transparent or semi-transparent dark surfaces instead of opaque black backgrounds.

**Tech Stack:** Android XML layouts, Java, ViewBinding, Material Components, Leanback, existing `mobile` and `leanback` source sets.

---

### Task 1: Shared Redesign Foundation

**Files:**
- Modify: `app/src/mobile/res/values/colors.xml`
- Modify: `app/src/mobile/res/values/styles.xml`
- Modify: `app/src/leanback/res/values/colors.xml`
- Modify: `app/src/leanback/res/values/styles.xml`
- Create: `app/src/mobile/res/drawable/shape_ui_surface.xml`
- Create: `app/src/mobile/res/drawable/shape_ui_surface_round.xml`
- Create: `app/src/mobile/res/drawable/shape_ui_selected.xml`
- Create: `app/src/leanback/res/drawable/shape_ui_surface.xml`
- Create: `app/src/leanback/res/drawable/shape_ui_selected.xml`

- [ ] Add semi-transparent dark surface colors and reusable text styles.
- [ ] Create reusable rounded surface and selected-state drawables.
- [ ] Verify wallpaper still shows behind redesigned pages.
- [ ] Run `zsh gradlew :app:assembleMobileArm64_v8aDebug`.
- [ ] Run `zsh gradlew :app:assembleLeanbackArm64_v8aDebug`.

### Task 2: Mobile Home And Navigation

**Files:**
- Modify: `app/src/mobile/res/layout/activity_home.xml`
- Modify: `app/src/mobile/res/layout/fragment_vod.xml`
- Modify: `app/src/mobile/res/layout/fragment_type.xml`
- Modify: `app/src/mobile/res/layout/adapter_vod.xml`
- Modify: `app/src/mobile/res/layout/adapter_vod_rect.xml`
- Modify: `app/src/mobile/res/layout/adapter_vod_list.xml`
- Modify: `app/src/mobile/java/com/fongmi/android/tv/ui/activity/HomeActivity.java`

- [ ] Keep the current bottom navigation model.
- [ ] Make root surfaces wallpaper-compatible.
- [ ] Reduce mobile typography density across home lists.
- [ ] Style movie cards with consistent rounded dark overlays.
- [ ] Verify home, live entry, history/favorite entry, and my entry still route correctly.

### Task 3: Mobile Live Page

**Files:**
- Copy before rewrite: `app/src/mobile/res/layout/activity_live.xml` to `app/src/mobile/res/layout/activity_live_legacy.xml`
- Modify: `app/src/mobile/res/layout/activity_live.xml`
- Modify: `app/src/mobile/res/layout/adapter_group.xml`
- Modify: `app/src/mobile/res/layout/adapter_channel.xml`
- Modify: `app/src/mobile/res/layout/adapter_epg_data.xml`
- Modify: `app/src/mobile/java/com/fongmi/android/tv/ui/activity/LiveActivity.java` only if layout IDs require binding-safe wiring

- [ ] Match the provided screenshot structure: top playback area, channel control card, two-column group/channel panel.
- [ ] Keep existing playback, group selection, channel selection, EPG, cast, lock, pass, and config flows.
- [ ] Use semi-transparent panels so wallpaper remains visible outside the player/panels.
- [ ] Verify live channel switching and group focus.

### Task 4: Mobile History, Favorites, Search, Details

**Files:**
- Modify: `app/src/mobile/res/layout/activity_history.xml`
- Modify: `app/src/mobile/res/layout/activity_keep.xml`
- Modify: `app/src/mobile/res/layout/activity_search.xml`
- Modify: `app/src/mobile/res/layout/fragment_search.xml`
- Modify: `app/src/mobile/res/layout/activity_video.xml`
- Modify: `app/src/mobile/res/layout/adapter_history.xml` if present, otherwise existing history card adapter layouts
- Modify: `app/src/mobile/res/layout/adapter_search.xml`
- Modify: `app/src/mobile/res/layout/adapter_search_record.xml`

- [ ] Give history and favorites matching dark toolbar and grid card styling.
- [ ] Redesign search as a compact top search field plus history/hot words/results.
- [ ] Redesign video detail overlays without changing playback engine behavior.
- [ ] Verify delete/sync actions still work in history and favorites.
- [ ] Verify search from intent and manual search still work.

### Task 5: Mobile My And Settings

**Files:**
- Modify: `app/src/mobile/res/layout/fragment_my.xml`
- Modify: `app/src/mobile/res/layout/fragment_setting.xml`
- Modify: `app/src/mobile/res/layout/fragment_setting_player.xml`
- Modify: `app/src/mobile/java/com/fongmi/android/tv/ui/fragment/MyFragment.java`
- Modify: `app/src/main/java/com/fongmi/android/tv/Setting.java`

- [ ] Keep the current My page entry names.
- [ ] Ensure wallpaper change remains global through `Setting.putWall(...)` and `ConfigEvent.wall()`.
- [ ] Make old settings reachable from My > 设置.
- [ ] Keep theme mode persistence.
- [ ] Verify backup, restore, config subscription, wallpaper, local video, play link, and about actions.

### Task 6: TV UI Unification

**Files:**
- Modify: `app/src/leanback/res/layout/activity_home.xml`
- Modify: `app/src/leanback/res/layout/activity_search.xml`
- Modify: `app/src/leanback/res/layout/activity_keep.xml`
- Modify: `app/src/leanback/res/layout/activity_collect.xml`
- Modify: `app/src/leanback/res/layout/activity_setting.xml`
- Modify: `app/src/leanback/res/layout/adapter_func.xml`
- Modify: `app/src/leanback/res/layout/adapter_vod.xml`
- Do not rewrite: `app/src/leanback/res/layout/activity_live.xml` except for shared colors if needed.

- [ ] Keep TV live UI effectively unchanged.
- [ ] Apply consistent cards, typography, and focus selected states to TV home/search/history/favorites/settings.
- [ ] Preserve D-pad focus behavior.
- [ ] Verify leanback build.

### Task 7: Final Verification

**Files:**
- Review all modified files with `git diff`.

- [ ] Run `zsh gradlew :app:assembleMobileArm64_v8aDebug`.
- [ ] Run `zsh gradlew :app:assembleLeanbackArm64_v8aDebug`.
- [ ] Confirm no deleted legacy UI files.
- [ ] Confirm global wallpaper remains visible on redesigned non-player surfaces.
- [ ] Confirm restore path is documented through `*_legacy.xml` files and isolated new resources.
