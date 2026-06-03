# TV UI Leanback Redesign A Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Apply the approved TV-only left-navigation/recommendation-first UI direction to Leanback non-playback screens.

**Architecture:** Keep existing Leanback Activity, Fragment, adapter, and ViewBinding contracts. Implement the redesign through scoped `app/src/leanback` resources: reusable drawables/colors, container layout updates, and adapter card styling. Do not modify `app/src/mobile`, playback screens, player engines, spider/API code, or database code.

**Tech Stack:** Android XML layouts, Leanback widgets, Material text/image views, existing Java ViewBinding.

---

### Task 1: Leanback Visual Foundation

**Files:**
- Modify: `app/src/leanback/res/values/colors.xml`
- Modify: `app/src/leanback/res/drawable/shape_ui_surface.xml`
- Modify: `app/src/leanback/res/drawable/shape_ui_selected.xml`
- Create: `app/src/leanback/res/drawable/shape_tv_panel.xml`
- Create: `app/src/leanback/res/drawable/shape_tv_panel_soft.xml`
- Create: `app/src/leanback/res/drawable/shape_tv_focus.xml`
- Create: `app/src/leanback/res/drawable/selector_tv_card.xml`

- [x] Add TV-specific dark translucent panel colors and amber focus colors.
- [x] Keep surface radii compact so cards fit TV density.
- [x] Add `selector_tv_card.xml` for reusable card focus styling.
- [x] Run `zsh gradlew :app:assembleLeanbackArm64_v8aDebug` and expect resource compile to succeed.

### Task 2: Top-Level TV Containers

**Files:**
- Modify: `app/src/leanback/res/layout/activity_home.xml`
- Modify: `app/src/leanback/res/layout/activity_vod.xml`
- Modify: `app/src/leanback/res/layout/activity_collect.xml`
- Modify: `app/src/leanback/res/layout/activity_keep.xml`

- [x] Apply the A-direction structure visually: stronger TV shell, persistent top identity/status area where current Java wiring already supports it, and larger content gutters.
- [x] Preserve all existing ids: `toolbar`, `logo`, `title`, `clock`, `recycler`, `pager`, `progressLayout`, and `result`.
- [x] Keep playback/live layouts unchanged.
- [x] Run `zsh gradlew :app:assembleLeanbackArm64_v8aDebug` and expect ViewBinding generation to succeed.

### Task 3: Search, Settings, And Cards

**Files:**
- Modify: `app/src/leanback/res/layout/activity_search.xml`
- Modify: `app/src/leanback/res/layout/activity_setting.xml`
- Modify: `app/src/leanback/res/layout/adapter_func.xml`
- Modify: `app/src/leanback/res/layout/adapter_vod.xml`
- Modify: `app/src/leanback/res/layout/adapter_vod_list.xml`
- Modify: `app/src/leanback/res/layout/adapter_type.xml`

- [x] Make search match the prototype: left input/keyboard panel and right history/hot word/results area with panel surfaces.
- [x] Make settings read as grouped TV rows while preserving every existing id used by Java.
- [x] Restyle function cards, VOD cards, list cards, and type chips with the shared TV focus selector.
- [x] Run `zsh gradlew :app:assembleLeanbackArm64_v8aDebug` and expect build success.

### Task 4: Review And Verification

**Files:**
- Review: all modified `app/src/leanback` resources.

- [x] Run `git diff -- app/src/leanback`.
- [x] Confirm no `app/src/mobile` tracked diff was modified by this task.
- [x] Run `zsh gradlew :app:assembleLeanbackArm64_v8aDebug`.
- [x] Report exact verification result and any remaining risks.

## Self Review

- The plan covers the approved A-direction screens: home, VOD, search, keep/collect, and settings.
- The plan avoids mobile, live playback, video playback, and playback controls.
- The plan preserves existing binding ids before asking Android to compile.
- No placeholders or future-only implementation steps remain.
