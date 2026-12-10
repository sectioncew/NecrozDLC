# NECROZDLC

Client-side Fabric project for Minecraft 1.21.4, Java 21, Yarn mappings.
The project is distributed as a single Fabric mod JAR; no separate launcher is required.

**Current version: 0.7.0**

## Core

- Ordered module registry with duplicate-ID/name checks and an immutable cached tick snapshot.
- Central registration of built-in modules before configuration restore.
- Isolated module ticking and HUD rendering: a failing module is logged and disabled without stopping unrelated modules.
- Validated Boolean, Number and Mode settings, automatically persisted by the configuration manager.
- Versioned JSON config with a size limit, per-setting validation, refusal to overwrite malformed/unsupported files, and atomic replacement where supported.
- UI preferences are stored separately from module settings.
- Lazy-initialized ClientPreferences singleton with thread-safe double-checked locking.

## Modules

### Movement
- **Auto Sprint** — requests ordinary vanilla sprint while moving forward and while common vanilla restrictions permit it. The option to pause while using an item is enabled by default. It does not modify packets or bypass server checks.

### Player
- **FOV Changer** — adjusts the player's field of view within safe bounds (30-110).

### Render
- **Fullbright** — applies night vision effect for better visibility in dark areas.
- **No Hurt Cam** — disables camera shake when taking damage, with optional view bobbing disable.

### HUD
- **Watermark** — NECROZDLC mark, version and current FPS (cached to prevent 0 FPS on first frames).
- **Coordinates** — XYZ and dimension.
- **Potion HUD** — active effects and remaining time.
- **Target Info** — visible name, health, armor (or "none"), held item and synchronized armor summary for a player under the crosshair.
- **Armor Status** — local armor durability.
- **Performance Monitor** — FPS (cached) and approximate Java heap use.
- **Keystrokes** — local movement and jump-key state.

## GUI and HUD

- Right Shift opens the module GUI; Right Alt opens HUD Studio.
- Search, category tabs, click-to-toggle, right-click module settings, six themes, RU/EN labels and adjustable GUI scale.
- Module settings screen features drag-slider for numbers, Shift+Click for ×10 step, Alt+Click for reset, keyboard input, and "Reset all" button.
- HUD widgets use a consistent dark panel style with theme-aware backgrounds.
- In HUD Studio, left-click and drag a widget to move it. Scroll over a widget to resize it from 60% to 180%. Right-click a widget to reset its size. G toggles 4-pixel grid snapping; R resets saved positions and sizes.
- HUD positions use normalized coordinates and survive resolution changes. Layout movement is held in memory during dragging and saved on release/close; size changes are saved immediately.

## Build and test

Use JDK 21 and Gradle 8.12 from the project directory:

```bash
java -version
gradle --version
gradle --no-daemon clean build
```

The remapped mod JAR is generated in `build/libs/`. Open the project in IntelliJ IDEA as a Gradle project and run `gradle runClient` to test in Minecraft 1.21.4.

This source archive intentionally does not contain Gradle Wrapper scripts/JAR. Generate a wrapper on a development PC with an installed Gradle distribution by running `gradle wrapper`.

## Architecture and safety notes

- Register built-in modules in `NecrozDLCClient.registerBuiltInModules()` before `ConfigManager.load(...)`. The module GUI, config persistence, tick dispatch and HUD dispatch all use the central registry.
- Keep tick and render methods lightweight. Avoid blocking I/O, network calls and repeated temporary allocations in hot paths.
- Fabric API and Fabric Loader are the only declared runtime mod dependencies. No extra library was added because the implemented features do not require one.
- Mixins remain intentionally absent: the current features can use Fabric API and normal client APIs. Add a Mixin only for a documented hook that cannot be implemented safely through the supported API.
- The client must never collect or transmit account tokens, passwords, browser data or cookies. Configuration files contain preferences only. Do not add runtime code downloading, arbitrary script execution, hidden persistence or unexplained network connections.
- A public client JAR cannot be made impossible to reverse engineer or modify. Release checksums and signed artifacts help verify official distributions but are not perfect anti-tamper protection.

## Verification status for this source archive

The JSON resources parse successfully and Java source passed a syntax-oriented parser check. A full Gradle compile and Minecraft runtime test were not possible in the editing environment because it has no Gradle executable/wrapper and no network access to resolve dependencies. Do not treat this archive as a verified release until `gradle clean build` and an in-game test pass on a development machine.

## Known limitations

- HUD Studio previews widget bounds and labels rather than rendering the exact live HUD inside the editor.
- Per-widget opacity/color controls, undo/redo history, named profiles, and automated in-game integration tests are not included yet.
- Auto Sprint is a simple local convenience module; server rules and Minecraft's own sprint restrictions still apply.