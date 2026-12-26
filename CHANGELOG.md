# Changelog

## 0.0.6 — 2026-12-26

### Added

- **Learn tab** with video and article lessons loaded from `assets/lessons.json`.
- Lesson search, topic/type/level filters, featured lesson, continue watching and watch-progress tracking.
- YouTube lesson player with fullscreen support and timestamp chapters.
- Lesson bookmarks, including saving lessons to bookmark categories.
- "Open Dough Maker" shortcut on dough lessons and "Up next" lesson suggestions.
- Unit tests for lesson data and watch-progress rules.

### Changed

- Bottom-bar arch geometry and selected-tab label alignment refined.
- Bookmarks header alignment adjusted.
- Settings privacy copy now explains that YouTube videos and thumbnails load from YouTube.
- README updated for the current feature set and 0.0.6.

### Fixed

- Lesson bookmarks now open the lesson from Bookmarks and category pages.
- Lesson navigation and bookmark wiring completed so the app builds and runs.

### Notes

- Learn lesson content is still placeholder data: video IDs are empty and article bodies are placeholders.
- Recipe-step timers are stored in recipe data but are not yet connected to the Dough Maker timer engine.
- New Recipe still starts with blank ingredient rows and a blank step that must be filled in or removed before saving.
