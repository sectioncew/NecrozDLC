# Security policy

## Scope

NECROZDLC is a client-side Minecraft mod. It must not collect, transmit, log, or persist Minecraft session tokens, passwords, browser data, cookies, or other account secrets.

## Defensive controls

- Configuration files contain presentation and module preferences only; never place credentials in them.
- JSON input is parsed as data, validated by setting types, and unsupported/corrupt files are not silently overwritten.
- Configuration writes use a temporary sibling file and atomic replacement where the filesystem supports it.
- Do not add runtime code downloading, arbitrary script execution, hidden persistence, process injection, or unexplained network connections.
- Keep dependencies declared in Gradle. Review dependency changes and avoid loading external JARs from user-writable folders.
- Publish SHA-256 checksums for every official release. Sign release artifacts with a key stored outside the source repository and verify signatures before distribution.

## Limitations

A public client-side JAR cannot be made impossible to reverse engineer or modify. Integrity checks can help users distinguish official builds from altered copies, but they cannot prevent all repackaging. Do not promise perfect anti-tamper protection.

## Reporting

Report suspected vulnerabilities privately to the project maintainers before public disclosure.


## HUD editor safety

The HUD editor stores normalized widget positions and bounded per-widget scale values in the local UI preferences file. It does not execute scripts, load plugins, access credentials, or make network requests. Dragging is kept in memory and preferences are saved on editor close to avoid unnecessary disk activity.

## 0.6.0 controls

- Auto Sprint uses local movement input and the normal player sprint state; it does not send custom packets or attempt to evade server validation.
- HUD layout and scale values are clamped to finite, bounded ranges before use.
- The module registry rejects duplicate module IDs and names. Settings reject duplicate IDs within a module and validate values before persistence.
- The current runtime dependency set is intentionally limited to Fabric Loader and Fabric API. Do not add libraries unless a concrete feature requires them and their provenance has been reviewed.
