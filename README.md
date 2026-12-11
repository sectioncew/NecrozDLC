# NECROZDLC

Client-side Fabric mod for Minecraft **1.21.4** (Java 21, Yarn mappings). Distributed as a single Fabric mod JAR — no separate launcher required.

**Current version:** `0.7.0`

---

## Core

- Ordered module registry with duplicate-ID/name checks and an immutable cached tick snapshot.
- Central registration of built-in modules before configuration restore.
- Isolated module ticking and HUD rendering — a failing module is logged and disabled without affecting unrelated modules.
- Validated `Boolean`, `Number` and `Mode` settings, automatically persisted by the configuration manager.
- Versioned JSON config with:
  - size limit,
  - per-setting validation,
  - refusal to overwrite malformed/unsupported files,
  - atomic replacement where supported.
- UI preferences stored separately from module settings.
- Lazy-initialized `ClientPreferences` singleton with thread-safe double-checked locking.

## Modules

### Movement

| Module | Description |
| --- | --- |
| **Auto Sprint** | Requests ordinary vanilla sprint while moving forward and while common vanilla restrictions permit it. The "pause while using an item" option is enabled by default. Does not modify packets or bypass server checks. |

### Player

| Module | Description |
| --- | --- |
| **FOV Changer** | Adjusts the player's field of view within safe bounds (30–110). |

### Render

| Module | Description |
| --- | --- |
| **Fullbright** | Applies the night vision effect for better visibility in dark areas. |
| **No Hurt Cam** | Disables camera shake on damage, with optional view bobbing disable. |

### HUD

| Module | Description |
| --- | --- |
| **Watermark** | NECROZDLC mark, version and current FPS (cached to prevent 0 FPS on first frames). |
| **Coordinates** | XYZ and dimension. |
| **Potion HUD** | Active effects and remaining time. |
| **Target Info** | Visible name, health, armor (or `"none"`), held item and synchronized armor summary for the player under the crosshair. |
| **Armor Status** | Local armor durability. |
| **Performance Monitor** | FPS (cached) and approximate Java heap usage. |
| **Keystrokes** | Local movement and jump-key state. |

## GUI and HUD

- **Right Shift** opens the module GUI; **Right Alt** opens HUD Studio.
- Module GUI includes:
  - search,
  - category tabs,
  - click-to-toggle,
  - right-click module settings,
  - six themes,
  - RU/EN labels,
  - adjustable GUI scale.
- Module settings screen supports:
  - drag-slider for numbers,
  - `Shift+Click` for ×10 step,
  - `Alt+Click` for reset,
  - keyboard input,
  - **Reset all** button.
- HUD widgets use a consistent dark panel style with theme-aware backgrounds.
- **HUD Studio** controls:
  - Left-click + drag — move a widget.
  - Scroll over a widget — resize from 60% to 180%.
  - Right-click a widget — reset its size.
  - `G` — toggle 4-pixel grid snapping.
  - `R` — reset saved positions and sizes.
- HUD positions use normalized coordinates and survive resolution changes. Layout movement is held in memory during dragging and saved on release/close; size changes are saved immediately.

## Build and Test

Use **JDK 21** and **Gradle 8.12** from the project directory.

```bash
java -version
gradle --version
gradle --no-daemon clean build
