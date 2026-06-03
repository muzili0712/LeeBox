# TV UI Redesign A Design

## Scope

This design covers the first TV-only redesign prototype for LeeBox. Mobile UI remains unchanged. Live playback, video playback, and playback control overlays remain unchanged in this phase.

The prototype is available at:

- `docs/ui-prototype/tv-ui-redesign-a.html`

## Direction

Use a left navigation rail plus a recommendation-first home screen. This matches TV usage better than the current top-toolbar and list-heavy structure because the main paths are visible at all times, focus travel is short, and the first screen can show both content and operational shortcuts.

## Screens

The prototype includes five non-playback TV screens:

- Home: continue watching, quick entries, recommendations, recent progress.
- VOD: left category list and six-column poster wall.
- Search: large search field, on-screen keyboard, hot words, and result cards.
- Keep: shared layout for favorites, history, and following.
- Settings: two-column settings layout with menu on the left and details on the right.

## Interaction Model

Navigation uses one persistent left rail. Each rail item maps to one top-level screen and has a strong focused/selected state. Content cards, action buttons, keyboard keys, category chips, and settings rows share the same focus treatment so the TV remote behavior can be translated later into Leanback selectors and XML drawables.

The intended default focus is:

- Home: continue play primary action.
- VOD: selected category, then poster wall.
- Search: search field or first keyboard key.
- Keep: first content card.
- Settings: first settings row.

## Visual System

The visual system uses dark translucent surfaces, amber focus color, compact 8dp-like radius, and high-contrast text. Poster cards are intentionally simple placeholders in the HTML prototype; Android implementation should bind real poster images through existing adapters.

## Android Implementation Notes

The later Android implementation should stay inside `app/src/leanback` and avoid `app/src/mobile`.

Likely implementation targets:

- `app/src/leanback/res/layout/activity_home.xml`
- `app/src/leanback/res/layout/activity_vod.xml`
- `app/src/leanback/res/layout/activity_search.xml`
- `app/src/leanback/res/layout/activity_keep.xml`
- `app/src/leanback/res/layout/activity_collect.xml`
- `app/src/leanback/res/layout/activity_setting.xml`
- TV adapter layouts such as `adapter_func.xml`, `adapter_vod.xml`, and settings/list row adapters.

Shared drawables and colors should be added under `app/src/leanback/res`, not shared with mobile unless explicitly needed later.

## Non-Goals

- No mobile UI changes.
- No playback engine changes.
- No live/video control overlay redesign.
- No data model, spider, API, or database changes.

## Self Review

- No placeholder implementation decisions remain.
- Scope is limited to TV non-playback UI.
- The HTML prototype and this design agree on the five-screen structure.
- Future Android implementation can be planned as isolated Leanback resource and adapter work.
