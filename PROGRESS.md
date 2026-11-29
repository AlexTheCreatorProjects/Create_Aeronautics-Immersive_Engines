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
| Create | **Target: 6.0.10** (user decision 2026-11-29). Not yet declared as a dependency, not cached. | user |
| Create Aeronautics / Sable | Not yet chosen or declared. Not in local Gradle cache. | — |

Git: branch `main`, remote `origin` (GitHub; never pushed by Claude). Latest commit: see `git log` (Stage 0 commit "Stage 0: clean repository foundation").

## Stage status

| Stage | Status | Notes |
|---|---|---|
| 0. Repository cleanup and baseline | **Implemented & build-verified** | See below. |
| 1. Registrations and datagen | **Implemented, build/datagen verified, client loads resources** | See below. Placed-block visuals still need manual check. |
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

## Stage 1 summary

Registered content (all IDs/names per SPEC §10):

| ID | Kind | Class / state |
|---|---|---|
| `simple_4_stroke_i4_gasoline_engine` | **Item** (stack 1), no behavior | Engine identity item — the engine is a multiblock, not a block. Role (blueprint/manual/etc.) to decide in Stage 2/3. **Confirm with user.** |
| `simple_4_stroke_i4_gasoline_engine_controller` | Block + item | `HorizontalFacingBlock` (`facing`, faces player) |
| `engine_crankcase`, `engine_cylinder`, `engine_cylinder_head`, `engine_fuel_tank` | Block + item | plain `Block` |
| `engine_maintenance_hatch` | Block + item | `HorizontalFacingBlock` |
| `high_speed_shaft` | Block + item | `HighSpeedShaftBlock` (`axis`, 6x6 px box shape, noOcclusion) |
| `high_speed_gearbox` | Block + item | plain `Block` |
| `high_speed_clutch`, `high_speed_automatic_clutch` | Block + item | `RotatedPillarBlock` (`axis`). Engaged state deferred to Stage 4. |
| `high_speed_converter` | Block + item | `FacingBlock` (6-way `facing`; front = IE-RPM side, back = Create side) |
| `high_speed_large_propeller`, `large_propeller_mount` | Block + item | `FacingBlock` |

- All blocks: `MapColor.METAL`, strength 3.5/6, metal sound, require correct tool. Creative tab lists every mod item; icon = controller.
- **No block entities, menus, sounds or recipes yet** — nothing needs them before Stages 2–4/7. Recipes **intentionally pending** (need design decisions and likely Create ingredients). `ModRecipeProvider` remains empty.
- Datagen providers: blockstates + block/item models, item models, en_us language (new `ModLanguageProvider`; the hand-written lang file was removed), loot tables (all drop self), block tags (`mineable/pickaxe`, `needs_iron_tool`). Item tags provider still empty (nothing needed).
- Generated output: 13 blockstates, 29 models (15 block + 14 item), 1 lang, 13 loot tables, 2 tags. Committed under `src/generated/resources`.
- **All textures are TEMPORARY placeholders** (19 procedurally generated 16x16 PNGs in `src/main/resources/assets/create_aeronautics_immersive_engines/textures/{block,item}`). Every block/item art remains to be done; filenames are stable so art can be swapped in place. The large propeller is currently a plain cube — its real (large, multi-block-sized) model is future work.

## Verified results (2026-11-29, Stage 1)

| Check | Result |
|---|---|
| `./gradlew runData --offline` | **Passed**; 7 providers, 58 files written |
| Reference check (scratch script over generated + main assets) | 83 mod model/texture references, **0 missing**; all 14 items have item models |
| `./gradlew build --offline` | **Passed**; jar has 77 asset files, no `.cache` |
| `./gradlew runClient --offline` | **Client launched**, reached resource load (block atlas built, sound engine started); **no model/texture warnings** for this mod in the log. Closed by Claude; no world was loaded. |
| In-game behavior (placing blocks, orientations, drops, names) | **Not verified** — user manual test |
| Unit/game tests | None exist |

Stage 0 results: `clean build --offline` passed; mods.toml ranges confirmed; user confirmed the client starts and lists the mod as 0.0.1.

## Known risks / items to verify

- Exact Create, Create Aeronautics and Sable versions/coordinates/repositories — none cached; adding them will require a download (ask the user first).
- Sable public API for applying thrust to an Aeronautics sublevel.
- Create kinetic/stress API in the resolved version.
- `build.gradle` has `idea { downloadSources/downloadJavadoc = true }` — IntelliJ Gradle sync may download source/javadoc jars (mobile-data consideration; left unchanged).
- Role of the `simple_4_stroke_i4_gasoline_engine` item is a provisional choice (see Stage 1 table).
- `FacingBlock` placement uses the player's look direction; propeller/mount may later want clicked-face placement.

## Next action

Stage 2: `prompts/02-multiblock-framework.md`. First action: read the prompt, then decide the I4 structure layout using the five structural blocks + controller registered in `block/ModBlocks.java`.
