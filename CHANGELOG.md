# Changelog

## 0.7.0

### Added
- Three new modules: FOV Changer (30-110), Fullbright (night vision), and No Hurt Cam (disables damage shake).
- Drag-slider interaction for NumberSetting with visual track, handle, and keyboard input.
- Shift+Click (×10 step) and Alt+Click (reset) shortcuts in module settings.
- "Reset all" button in module settings screen.
- FPS caching in Watermark and Performance Monitor to prevent "0 FPS" on first frames.
- Theme-aware panel backgrounds in HudDraw utility.

### Fixed
- Critical regex bug in Setting and Module ID validation that rejected IDs longer than 2 characters.
- ClientPreferences lazy initialization to prevent early FabricLoader access crashes.
- Auto Sprint state reset on module enable to prevent stuck sprint state.

### Improved
- Target Info to show "Armor: none" instead of "Armor 0" for unarmored players.
- NumberSetting precision with epsilon-based boundary snapping.
- NecrozScreen performance with cached filtered modules and scale-aware scroll step.
- Module.getSettings() with immutable snapshot caching to reduce allocations.
- HudEditorScreen with dynamic widget specs generated from registered HUD modules.
- Module.toId() with double-underscore normalization and trailing underscore removal.
- ClientPreferences.nextScale() with smooth cyclic transitions (0.85 → 0.95 → 1.05 → 1.20).
- ModuleSettingsScreen with adaptive panel sizing based on GUI scale.
- NecrozScreen with TAB key support to unfocus search field.

## 0.6.0

- Reworked HUD visuals into a consistent compact dark panel style with theme accents.
- Added per-widget HUD scaling (60%–180%) through the mouse wheel in HUD Studio.
- Improved HUD editor hit-testing, drag bounds, release handling, reset behavior and saved scale preferences.
- Added Auto Sprint as a registered Movement module with vanilla movement checks and an option to pause while using an item.
- Kept the runtime dependency set minimal: Fabric API and Fabric Loader are sufficient for the implemented features.

## 0.5.0

- Added a drag-and-drop HUD Studio, opened with Right Alt or from the main GUI.
- Added normalized HUD positions that adapt to scaled window resolution changes.
- Added optional 4-pixel snap grid (G) and reset layout (R).
- Added Keystrokes HUD for local movement and jump-key states.
- Added a target health bar and aligned target panel geometry.
- Reduced temporary collection creation in potion, armor and target HUD rendering.
- Deferred HUD layout persistence until editor close to avoid repeated file writes while dragging.
- Added HUD layout validation and screen-bound clamping.

## 0.4.0

- Added module browser, search, categories, themes, language and scale preferences.
- Added six initial HUD modules and the client event bus.