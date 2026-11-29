# PROGRESS.md — Current implementation handover

> Claude must keep this current. Do not treat planned items as implemented.

## Current project baseline (verified locally 2026-11-29)

| Item | Value | Source |
|---|---|---|
| Project | Create Aeronautics: Immersive Engines | `gradle.properties` |
| Mod ID | `create_aeronautics_immersive_engines` | `gradle.properties`, main class |
| Java package | `net.alexthecreator.create_aeronautics_immersive_engines` | `src/main/java` |
| Minecraft | 1.21.1, mods.toml range `[1.21.1]` | `gradle.properties` |
| NeoForge | 21.1.265, mods.toml range `[21.1.0,21.2)` | `gradle.properties` |
| FML loader | 4.0.45 (resolved), range `[4,)` | `build/moddev` classpath |
| ModDevGradle | 1.0.14 | `build.gradle` |
| Gradle wrapper | 8.9 (bin), cached locally | `gradle-wrapper.properties` |
| Parchment | 2024.07.28 for MC 1.21 | `gradle.properties` |
| JDK | Temurin 21.0.11 | `java -version` |
| Template | Kaupenjoe NeoForge-Tutorial-1.21.X `11-datagen` (upstream used NeoForge 21.1.42; this project bumped to 21.1.265 before Stage 0) | upstream `gradle.properties` compared |
| Create / Aeronautics / Sable | **Not yet chosen or declared.** Not in local Gradle cache. | — |

Git: branch `main`, remote `origin` (GitHub; never pushed by Claude). Latest commit: see `git log` (Stage 0 commit "Stage 0: clean repository foundation").

## Stage status

| Stage | Status | Notes |
|---|---|---|
| 0. Repository cleanup and baseline | **Implemented & build-verified** | See below. |
| 1. Registrations and datagen | Not started | `prompts/01-registrations-and-datagen.md` |
| 2. Multiblock framework | Not started | |
| 3. Engine framework and I4 behavior | Not started | |
| 4. IE-RPM network | Not started | |
| 5. Create integration | Not started | |
| 6. Aeronautics/Sable propeller | Not started | |
| 7. Maintenance, sound, failures, testing | Not started | |
| 8. Integration review and release | Not started | |

## Stage 0 summary

- Template was already renamed (mod ID, package, metadata) and tutorial blocks/items were already removed before Stage 0.
- Removed: leftover `assets/tutorialmod/` namespace (lang moved to `assets/create_aeronautics_immersive_engines/lang/en_us.json`, empty texture dirs deleted); empty demo handlers in main class (`onServerStarting`, `addCreative`, `NeoForge.EVENT_BUS.register(this)`).
- Kept: Gradle wrapper/build/settings, run configs (client, server, gameTestServer, data), all datagen providers (`datagen/*`, empty), `ModBlocks`/`ModItems`/`ModCreativeModeTabs`/`ModTags` registration skeletons, `ClientModEvents` hook.
- `build.gradle`: excluded `src/generated/resources/.cache/**` from packaged resources (it was ending up in the jar).
- `gradle.properties`: `minecraft_version_range=[1.21.1]`, `neo_version_range=[21.1.0,21.2)`.
- `.gitignore`: added logs, crash reports, heap dumps, alternate run dirs, `.claude/settings.local.json`, `.mcp.json`, `.env*`, keystores, Windows clutter.
- Licensing: `LICENSE.md` (code MIT, assets ARR — owner's choice) unchanged. `TEMPLATE_LICENSE.txt` now holds both the NeoForged MDK MIT notice and the Kaupenjoe MIT notice (Copyright (c) 2024 Kaupenjoe, verified from upstream `LICENSE`). README has attribution + non-endorsement statement.
- `README.md` is now a project README; the Claude kit README moved to `prompts/README.md`.
- Note: `@EventBusSubscriber` in FML 4.0.45 auto-routes mod-bus events; `bus = ...` is deprecated — do not add it.

## Verified results (2026-11-29)

| Check | Result |
|---|---|
| `./gradlew clean build --offline` | **Passed** (jar contains only classes, lang, mods.toml) |
| Processed `neoforge.mods.toml` | Ranges `[1.21.1]` / `[21.1.0,21.2)` confirmed |
| `./gradlew runData --offline` | **Passed**; 6 providers ran, 0 files generated (no content registered yet — expected) |
| Unit/game tests | None exist |
| Client launch | **Not run** in Stage 0 |
| In-game behavior | Not verified |

## Known risks / items to verify

- Exact Create, Create Aeronautics and Sable versions/coordinates/repositories — none cached; adding them will require a download (ask the user first).
- Sable public API for applying thrust to an Aeronautics sublevel.
- Create kinetic/stress API in the resolved version.
- `build.gradle` has `idea { downloadSources/downloadJavadoc = true }` — IntelliJ Gradle sync may download source/javadoc jars (mobile-data consideration; left unchanged).
- Client launch untested since Stage 0 changes.

## Next action

Stage 1: `prompts/01-registrations-and-datagen.md`. First action: read the prompt and the empty registration/datagen skeletons in `block/`, `item/`, `datagen/`.
