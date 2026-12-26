# PROGRESS.md — Current implementation handover

> Claude must keep this current. Do not treat planned items as implemented.

## Current project baseline (verified locally 2026-11-29)

| Item | Value | Source |
|---|---|---|
| Project | Create Aeronautics: Immersive Engines | `gradle.properties` |
| Mod ID | `immersive_engines` | `gradle.properties`, main class |
| Java package | `net.alexthecreator.immersive_engines` | `src/main/java` |
| Minecraft | 1.21.1, mods.toml range `[1.21.1]` | `gradle.properties` |
| NeoForge | 21.1.265, mods.toml range `[21.1.0,21.2)` | `gradle.properties` |
| FML loader | 4.0.45 (resolved), range `[4,)` | `build/moddev` classpath |
| ModDevGradle | 1.0.14 | `build.gradle` |
| Gradle wrapper | 8.9 (bin), cached locally | `gradle-wrapper.properties` |
| Parchment | 2024.07.28 for MC 1.21 | `gradle.properties` |
| JDK | Temurin 21.0.11 | `java -version` |
| Test deps | JUnit 5.10.2 (BOM) via `mavenCentral()`, test scope only; now cached | `build.gradle` |
| Template | Kaupenjoe NeoForge-Tutorial-1.21.X `11-datagen` (upstream NeoForge 21.1.42; bumped to 21.1.265 before Stage 0) | upstream compared |
| Create | **6.0.10-281** (slim) + Ponder 1.0.82, Flywheel 1.0.6, Registrate MC1.21-1.3.0+67; declared and cached (Stage 5), required in mods.toml | Create tag `mc1.21.1-6.0.10` |
| Sable | **2.0.6** (API `sable-common` compileOnly; mod `sable` required in mods.toml) | Stage 6 |
| Create Aeronautics | **1.3.3** bundle, dev runtime only (`localRuntime`), not required | Stage 6 |
| Create: Power Grid | **0.6.2** NeoForge (Modrinth version `jCkPHjmP`) + Architectury API 13.0.12+neoforge: compileOnly (Prerelease3.1, `compat/powergrid` only) + dev runtime, never bundled, optional (`-Pie_powergrid_runtime=false`) | Prerelease3 / 3.1 |

Git: branch `main`, remote `origin` (GitHub). **First full push 2026-12-07** (Prerelease2 commit `5eaed32` + merge `3be6a80` of an old remote-only `.gitignore` commit; local file was already a superset). History before `b3af28c` contains the old Claude files (now public on GitHub if the repo is public). See `git log` for the latest stage commit.

**Push rule (user, 2026-12-07):** after a commit, push `main` to `origin` automatically, but **only if the user said in the current session that they are on Wi-Fi** (Claude cannot detect the connection type). Otherwise leave the push pending and say so. Never force-push.

## Package layout (grouped by layer 2026-12-04; ponder moved and datagen renamed in Prerelease2)

Root `net.alexthecreator.immersive_engines`:
- Minecraft-facing: `block/{custom,entity}`, `item/custom`, `fluid`, `menu`, `component` (data components), `network` (IENetwork payloads, e.g. multiblock problem highlights), `sound` (IESounds), `config` (IEConfig COMMON, IEClientConfig CLIENT), `multiblock`, `advancement` (custom triggers), `util`.
- **`simulation/`**: the model code, mostly pure Java: `engine`, `gearbox`, `drivetrain` (solver, topology, manager, events), `propeller`, `audio` (InlineFourSynth).
- **`client/`**: `screen` (GUIs), `sound` (EngineSounds, loop/synth voices), `render` (renderers, Flywheel visuals, connected textures, `model` split-cell loader, `rotor`), `render/animation` (**EngineFlywheelApi** + this mod's declarations), plus the client entry point and `IEClientEvents`.
- `compat/{computercraft,create,sable,ponder}` (`compat/ponder`: user-authored Ponder scenes + `IEPonderInstructions`), `datagen` (all classes `IE*`), `gametest`.

All paths in this file use the current layout (old names were rewritten in Prerelease2). Classes mentioned only as history (e.g. `ModTooltips`, `UnifiedEngineBody`) no longer exist. Registry IDs, NBT and assets never changed with these moves.

## Stage status

| Stage | Status | Notes |
|---|---|---|
| 0. Repository cleanup and baseline | **Implemented & build-verified** | |
| 1. Registrations and datagen | **Implemented; user confirmed all content shows in-game** | Placeholder art. |
| 2. Multiblock framework | **Implemented; user verified in-game, incl. 2.1 transformation and 2.2 chunk-rendered formed model** | |
| 3. Engine framework and I4 behavior | **Implemented; 29 unit tests + 18 GameTests pass** | GUI, gasoline rendering and the pulley animation not yet seen in-game. |
| 4. IE-RPM network | **Implemented incl. 4.1/4.2 feedback rounds; 56 unit tests + 27 GameTests pass** | Not seen in-game by Claude. Adds testing block Creative Dynamometer. |
| 5. Create integration | **Implemented incl. 5.1 feedback; 64 unit tests + 31 GameTests pass; client launched with Create** | Converter is one-way (high-speed → Create). Engine guide via Create **Ponder** still open (see decisions). |
| 6. Aeronautics/Sable propeller (`prompts/new/06`) | **Implemented; 71 unit tests + 36 GameTests pass (incl. real Sable assembly + thrust); client launched with Sable + Aeronautics** | Not tested by a player on an Aeronautics-assembled ship yet. |
| 7. Drivetrain and ports (`prompts/new/07`) | **Implemented incl. 7.1–7.3 feedback (clutch/freewheel + speed governor, hidden Gearbox Casing with connected textures, port mode rules/models, sorted lang); 91 unit tests + 49 GameTests pass (with and without CC)** | 7.3 not seen in-game. Ponder part done by the user. |
| 8. Immersion and failures (`prompts/new/08`) | **Implemented incl. 8.1 (live synthesized engine audio); 108 unit tests + 53 GameTests pass (with and without CC); client reached resource load** | Sounds synthesized and encoded to OGG. Not seen in-game. |
| 9. Flywheel moving-part renderer (`prompts/new/09`) | **Implemented (prototype adopted, BER kept as fallback); 112 unit tests + 54 GameTests pass; client reached resource load** | Pulley via Flywheel not seen in-game by Claude. |
| 10. Block-independent multiblock rendering (`prompts/new/10`) | **Feasibility done: keep chunk rendering. 10.1: vibration removed, data-driven hitboxes. 10.2: split-OBJ engine model implemented (slot property + own loader), prototype archived; 124 unit tests + 56 GameTests pass; client reached resource load** | Split engine model not seen in a world by Claude. Placeholder OBJ. |
| 11. Gigantic propeller (`prompts/new/11` + user requests) + 11.1/11.2 fixes | **Implemented: rotor visuals (large 4, gigantic 8/16), 3×3×3 gigantic propeller (6 facings via definition flag), rotor items + GUI slot; 133 unit tests + 66 GameTests pass after 11.2 (fuel port pipes, clutch seizing, engine kept on break, mount in housing, wash, CC peripherals)** | Rotors/GUI not seen in a world by Claude. Placeholder art. |
| Prerelease1 (small finalisation passes) | **Implemented; see section** | Several Prerelease stages before 12. |
| Prerelease2 (user task list) | **Implemented; user confirmed in game (2026-12-08)** | Advancements, datagen rename, Ponder speed instruction, EngineFlywheelApi. Nothing of it seen in game by Claude. |
| Prerelease2.1 (mod ID → `immersive_engines`) | **Implemented; 136 unit tests + 67 GameTests pass** | Internal rename only; old worlds lose IE content. |
| Prerelease3 (optional Create: Power Grid) | **Implemented (no Power Grid code needed); 136 unit tests + 70 GameTests pass with and without Power Grid; client reached resource load with it** | Wires/current not verified in game. Alternator: recommendation only. |
| Prerelease3.1 (wireable Engine Port, 12 V starter circuit) | **Implemented; 141 unit tests + 73 GameTests pass with and without Power Grid (incl. real wiring at 12 V / 6 V / 1000 V); client reached resource load** | Terminals and hand wiring not seen in game. |
| Prerelease3.2 (Power Grid feedback: explosions, wires, no-energy start, balancing) | **Implemented; 143 unit tests + 75 GameTests pass with and without Power Grid** | Device Connector now refused by default. 10 V observation not reproduced. Not seen in game. |
| Prerelease4 (Alternator, Power Grid only) | **Implemented; 149 unit tests + 78 GameTests pass with and without Power Grid; client reached resource load** | Placeholder model/recipe. Not seen in game. |
| Prerelease5 (engine upgrades, no power into controllers; user list "Prerelease4") | **Implemented; 155 unit tests + 82 GameTests pass with and without Power Grid; client reached resource load** | Placeholder icons/recipes. GUI not seen in game. |
| Prerelease5.1 (upgrade GUI limit fix, text wrap) | **Implemented; 155 unit + 83 GameTests pass with and without Power Grid** | Not seen in game. |
| Prerelease6 (external cooling: Radiator, coolant ports, coolant fluids) | **Implemented; 159 unit + 85 GameTests pass with and without Power Grid; client reached resource load** | Placeholder OBJ/textures/recipes. Not seen in a world. Push pending (mobile data). |
| Prerelease7 (Ponder lang, cooling buff + airflow, goggles, pipe fix, ports moved) | **Implemented; 162 unit + 86 GameTests pass with and without Power Grid; client reached resource load** | Not seen in a world. Push pending (mobile data). |
| Prerelease7.1 (user Radiator OBJ: flip_v, offset, UV fix) | **Implemented; 163 unit tests; client reached resource load** | Not seen in a world. |
| Prerelease7.2 (user Radiator port models) | **Implemented; 163 unit + 87 GameTests (with and without Power Grid); client reached resource load** | Not seen in a world. |
| Prerelease8 (fluids no longer wash blocks away, Radiator click messages removed, port rotation, controller texture, Ponder tag descriptions restored) | **Implemented; 163 unit + 89 GameTests (with and without Power Grid)** | Client not launched; not seen in a world. |
| Prerelease10.1 (smooth lighting on formed OBJ multiblocks) | **Implemented; build + 163 unit tests** | Client not launched; lighting not seen in a world. |
| Prerelease10.2 (multiblock layouts from NBT structure files, exact blockstate matching) | **Implemented; 166 unit + 89 GameTests (with and without Power Grid)** | Messages for a wrong facing not seen in game. |
| Prerelease10.3 (IE-style Multiblock Parts: conversion on forming, exact restore from the structure file) | **Implemented; 166 unit + 90 GameTests (with and without Power Grid, incl. real Sable assembly + rotated disassembly); client reached resource load without model errors** | Formed look, hitboxes, Ponder transform and gearbox connected textures not seen in a world. Old saved formed structures must be re-formed. |
| Prerelease10.4 (10.3 feedback: Ponder parts visible, port kind in the block entity, clutch textures, propeller fatigue item + repair, analyzer limits) | **Implemented; 166 unit + 91 GameTests (with and without Power Grid); client reached resource load without mod warnings** | Not seen in a world or Ponder. Ponder scene 2 schematic must be re-exported by the user. Gearboxes/radiators formed before 10.4 must be re-formed. |
| Prerelease10.5 (clutch overheating with 2 I4 + large propeller, port looks, casing joints, propeller goggles) | **Implemented; 168 unit + 91 GameTests (with and without Power Grid)** | Client not launched for this stage. Not seen in a world. Gearboxes formed before 10.5 need re-forming for the casing joints. |
| Prerelease11 (Diesel engine + engine type API: no-shaft-output and starterless engines, per-engine fuels) | **Implemented; 175 unit + 94 GameTests (with and without Power Grid)** | Client not launched. Not seen in a world. Diesel uses the gasoline I4's formed model, sounds and animation (TEMPORARY); its controller front texture is a recoloured placeholder; no Ponder scene and no recipe (the gasoline controller has none either). |
| Prerelease11.1 (diesel feedback: wrong fuel shown, hitbox, diesel sound, slower cold start) | **Implemented; 177 unit + 94 GameTests (with and without Power Grid)** | Client not launched; sound not listened to. |
| Prerelease11.2 (ambient temperature from Cold Sweat → Power Grid → 15 °C; engines heat players with Cold Sweat; wrong-fuel text line removed; no 0 °C before the first step) | **Implemented; 177 unit + 96 GameTests in 4 setups (Cold Sweat + Power Grid, each alone, neither)** | Client not launched; heat felt in-game not checked. |
| Prerelease11.3 (redstone temperature from ambient, fuel bar colour back, longer cold diesel starts, whole engine radiates heat, Diesel Generators fuels, gameTestAll task) | **Implemented; 177 unit + 97 GameTests in 4 setups via `gameTestAll`** | Client not launched; heat and start times not checked in a world. |
| Prerelease11.4 (radiators heat players with Cold Sweat, bucket sounds for other mods' fluids, own Gasoline and Diesel removed) | **Implemented; 177 unit + 98 GameTests in 4 setups via `gameTestAll`** | Client not launched. Without a mod providing c: fuels (Diesel Generators) the engines have no fuel; 43 fuel GameTests then fail by design (mod loads fine). |
| Prerelease12 (Gigantic Marine Diesel; gearbox clutch mode Standard / Heavy duty; driven starts take the ignition delay) | **Implemented; 184 unit + 101 GameTests in 4 setups via `gameTestAll`** | Client not launched; sound, look, start-up chain (I4 → gearbox → marine) and radiator count not tried in a world. No formed model, Ponder, recipe or formed hitbox yet; controller front texture is a copy of the diesel I4's (TEMPORARY). |
| Prerelease12.1 (marine fixes: driven start from any turning speed, no snapping of slowly accelerating shafts to 0, front/back port look, shorter no-starter text) | **Implemented; 185 unit + 102 GameTests in 4 setups** | Client not launched. Formed marine ports need re-forming in old worlds to get the turned look. |
| Prerelease12.2 (redstone control ports read all sides, unassembled ports not clickable, clutch tooltip line break, massive marine detonation sound) | **Implemented; 185 unit + 103 GameTests in 4 setups** | Client not launched; sound not listened to. |
| Prerelease12.3 (no speed from clutch toggling, decompressed marine while stopped, hotter marine) | **Implemented; 185 unit + 104 GameTests in 4 setups** | Client not launched; the user's 3 diesels → CVT → clutch → marine setup not rebuilt in a test. |
| Prerelease12.4 (marine sound: detonation blast removed, a heavier diesel voice instead) | **Implemented; build 185 unit** | GameTests not re-run (sound only); not listened to. |
| Prerelease12.5 (Electric Engine 3×3×3, Turbofan 3×2×2 with Sable thrust, generated textured models for marine / electric / turbofan, full-block port look) | **Implemented; build 188 unit, gameTestAll 107/107 ×4 (one setup re-run after a Create registry flake), runData OK** | Client never launched: models, textures, fan animation, sounds and Sable thrust in flight unverified. IEAdvancements not touched (user WIP). |
| Prerelease12.6 (tester round: plate bedplate + Create pipe on full ports, andesite CT fix, seized clutch cools, "Energy" wording, quieter/cheaper electric, per-engine upgrades, electric energy-use line, turbofan N1 speeds + heavy spool, z-fight fix, advancement criteria + translations) | **Implemented; build 189 unit, gameTestAll 107/107 ×4, runData OK** | Client never launched. Old formed gearboxes lose andesite CT until re-formed (new `andesite` part state). |
| Prerelease12.7a (preferred fuels kerosene/heavy oil, gear stage line + specific fuel use removed, per-part maintenance + universal maintenance screen + exhaust deposits, optional air in / exhaust out ports) | **Implemented; build 195 unit, gameTestAll 107/107 ×4, runData OK** | Client never launched; maintenance screen, air/exhaust with a real air mod (e.g. TFMG) unverified; TFMG fluid ids not checked. |
| Prerelease12.7 (art pass: generated textures for every block and item except the user's Radiator, own formed models for the gasoline and the diesel I4, own alternator and gigantic propeller controller textures, advancement background) | **Implemented; build OK, gameTestAll 107/107 ×4, runData OK** | Client never launched; none of the new art seen in game. |
| Prerelease12.7.1 (feedback: diesel I4 cylinder z-fighting, maintenance screen layout, hatches on the Electric Engine and Turbofan, tinted coolant buckets, 10 textures reverted to the user's with drafts in `art/drafts/`, user's giga_prop advancement) | **Implemented; build OK, gameTestAll 107/107 ×4, runData OK** | Client never launched. |
| Prerelease12.7.2 (Engine Port mode screen, maintenance screen flicker + item-aware buttons + red deposits bar, I4 skirt slit next to ports, no gearbox port message) | **Implemented; build OK, gameTestAll 107/107 ×4, runData OK** | Client never launched. |
| Prerelease12.7.3 (marine diesel staircase: model, tread texture, step hitboxes; Ponder camera move + full-block ports in the marine scene) | **Implemented; build OK, gameTestAll 107/107 ×4, runData OK** | Client never launched. |
| ReleaseCandidate1 (developer wiki, imports instead of qualified names, stage notes removed from comments, debug logging removed, README compat, marine Ponder lang) | **Implemented; build OK, gameTestAll 107/107 ×4, runData OK** | Client never launched. |
| ReleaseCandidate2 (recipes for every block/item with one config switch each; Creative Energy Source + Creative Dynamometer removed, GameTests use a propeller load) | **Implemented; build OK, runData OK (32 recipes), gameTestAll 106/106 ×4** | Client never launched; recipes not checked in game. |
| 12 (`prompts/new/12`) | Not started | Old `prompts/old/06–08` are superseded; do not use. |

## Prerelease12 summary (Gigantic Marine Diesel, 2026-12-18)

- **Structure** `gigantic_marine_diesel` (user's file, renamed from `gigantic_diesel.nbt`; the diamond block replaced by `gigantic_marine_diesel_controller` facing west via the scratch NBT tool). Controller one block above the floor in the middle of the front face; body right −5..5, up −1..5, back 0..3; 4 fuel tanks (32 000 mB) and an Andesite Scaffolding walkway at back −1. Port slots (`IEMultiblocks.MARINE_PORT_SLOTS`, 24): whole bottom layer (up −1): front right −5..3 (not behind the tanks), back right −5..5, both ends back 1..2. `MultiblockMember.Ignored` now also ignores `STABILITY_DISTANCE` and `BOTTOM` (scaffolding).
- **Engine** `EngineDefinitions.GIGANTIC_MARINE_DIESEL`: idle 120, governed to ≈ 540, redline 600, 12 000 N·m @ 350 RPM, 300 kg·m², friction 300 N·m + 12 N·m/(rad/s), pumping 250 N·m, no starter (minFiring 60), BSFC 215, heat to coolant 0.30, own cooling 600 W/K, 600 kJ/K. Unit-tested: driven start 181 ticks at 20 °C, idle 121, top 539, 10 000 N·m at 462 RPM = 484 kW, 38.6 mB/s, overheats after ≈ 390 s at full load with its own cooling only. `ExternalCooling.sizeScale` (own cooling / 160 W/K, min 1; marine 3.75) scales the coolant loop's draw, so radiators (21 kW each at 20 °C) are the limit: about 5–6 for full load.
- **Driven start (all starterless engines):** `requestStart` at ≥ minFiring → CRANKING (no torque, no energy) instead of straight RUNNING; below 0.8 × minFiring during it → STALLED / NO_STARTER. `CompressionIgnitionEngineController(def, ignitionDelayScale)`; marine 3× (`IEEngineTypes.MARINE_IGNITION_DELAY_SCALE`).
- **Gearbox clutch mode** (user decision: a GUI switch instead of sizing the clutch from the engines): `simulation/gearbox/ClutchMode` STANDARD (old values, unchanged behaviour) / HEAVY_DUTY (engages 150, 15 000 N·m from 350 input RPM, shift points × 0.09, heat limit/cooling/seized grip × 60). Saved as `ClutchMode` NBT, button in `GearboxScreen` (GUI 24 px taller), menu button id `MAX_TARGET_RPM + 1`, flag bit 16, analyzer line. Threaded through `GearboxMath` overloads, `RatioControl.tick(..., mode)`, `ClutchCoupling.setMode`.
- **Sound** `InlineFourSynth.Voice.MARINE_DIESEL` (long pulses, big pipes, 380 Hz muffler, 48 Hz chamber). Still the I4 synth (4 pulses per 2 revolutions).
- **Tests:** `MarineDieselTest` 4, `ClutchModeTest` 3, `DieselEngineTest` driven-start expectation updated; GameTests `MarineDieselGameTests` 3 (forms with bottom-layer ports and a re-supported scaffolding, rejects a port in layer 2, diesel only + 32 000 mB) on new template `empty_13x9x7`.
- **Results 2026-12-18:** `runData --offline` OK; `build --offline` 184/184; `gameTestAll --offline` 101/101 in all 4 setups. Client not launched.
- **12.1 (user feedback):** (1) the marine diesel did not take drivetrain power: a stopped engine snapped speeds below 1 RPM back to 0 every tick, and the 300 kg·m² flywheel gains less than that per tick at first; now it snaps to 0 only while slowing down (`EngineController.endStep`; gearbox input/output likewise). Even then one I4 (lugging at ≈ 1500 RPM on the Standard clutch, 760 N·m out at 1/9) only reached 52 RPM against the full pumping loss, so a starterless start can now be requested at any turning speed: CRANKING is decompressed (no pumping loss), it fires past 60 RPM after the ignition delay, and fails when it stops turning or at the crank timeout. GameTest `anI4StartsTheMarineDieselThroughAGearbox` (I4 → Mechanical Gearbox, target 100 → marine end port): marine fires and idles at 121 RPM with the gearbox freewheeling. (2) Engine ports on the structure's front/back faces form as new kind `EnginePortKind.ENGINE_CROSS` (ordinal 4, set per position by `IEMultiblocks.withPortSlots`): the engine look turned 90° (pipes 180°), hitbox piece "4". (3) NO_STARTER text "No starter: turn it to start". (4) Radiator heat GameTest threshold 0.3 → 0.15 (it was 0.29 once: biome temperature, pig wandering).
- **12.2 (user feedback):** redstone control ports take the strongest signal from any side except neighbouring Engine Ports (`EngineControllerBlockEntity.controlSignal`, GameTest `redstoneControlPortTakesSignalsFromAnySide`); unformed Engine Ports pass right-clicks (no swing, no message); clutch-mode tooltip has a line break before "Heavy duty" (keeps the user's §l formatting); `InlineFourSynth.Voice` got a `blast` parameter (0 for the I4s): per firing a sine thump falling 78 → 33 Hz (≈ 60 ms) plus a 140 Hz low-passed noise rumble, decaying ≈ 0.22 s, scaled by combustion strength; `MARINE_DIESEL` retuned (170° pulses, 11/34 ms pipes, 300 Hz muffler, 42 Hz chamber, blast 1.0). Heat GameTests spawn the pig without AI (it wandered out of range: flaky).
- **12.3 (user report: toggling a manual clutch behind a CVT added ~40 000 RPM each time):** the gearbox clutch's filtered load estimates came from the old network (marine flywheel) and were applied to the 0.02 kg·m² output alone. `ClutchCoupling` resets its estimates when jIn or jOut jumps by more than 2×; `RotatingMember.maxDrivenRpm()` (gearbox output: ratio × input, limited by the guard unless seized) is a hard ceiling in `DrivetrainSolver.step` (capped drivers stop at it, others may go on). Starterless engines have no pumping loss while not active (decompressed: easier to spin the flywheel up). Marine heat to coolant 0.30 → 0.50 (overheats in ≈ 180 s at full load with own cooling only). GameTest `togglingAClutchOnTheMarineDieselCreatesNoSpeed` (15 toggles, max output 334 RPM = drive speed). A CVT in Standard can still overheat spinning the marine up: use Heavy duty.
- **12.4:** user did not want the detonation sound: `Voice.blast` and its synth code removed; `MARINE_DIESEL` = the diesel voice made heavier (155° pulses, 7/21 ms pipes, 480 Hz muffler, 62 Hz chamber ×0.75, clatter 1.2, puff 0.32).

## Prerelease12.5 summary (2026-12-22)

- **Electric Engine** (`electric_engine.nbt`, controller middle of the front face, body right −1..1, up −1..1, back 0..2; Engine Port slots in the end-face centres right ±1): `ElectricMotorController` (starts at once, never stalls, 200 N·m at 0 RPM falling, redline 6500, ≈48 kW). `EngineType.electric(100)`: one fuel unit = 100 FE from the energy buffer (`energyBuffer(30_000, 3_000)` per type). Empty buffer → notice NO_ENERGY, no torque. Synth `Voice.Kind.ELECTRIC`.
- **Turbofan** (`turbofan.nbt`, 3 long × 2×2 face, controller bottom-middle front, 1 fuel tank, port slots back face middle): `Output.NONE`, `ThrustModel(10000 RPM, 24000, 120 N·m, 140 m/s)` loads the engine and gives thrust; `EngineControllerBlockEntity` implements Sable `BlockEntityPropeller` + `BlockEntitySubLevelPropellerActor` (exhaust = structure right side, push towards the intake on the left). Diesel fuel, electric starter. Synth `Voice.Kind.TURBINE`. Fan moving part `formed/turbofan/moving/fan` via `IEEngineAnimations`.
- **Models**: generated by scratch `Gen.java` (not in repo): blocky split OBJ + 16×16 textures under `textures/block/formed/{marine,electric,turbofan}` and shared `formed/*.png`; registered in `multiblock_part.json` `split_models`, controllers via `splitPart`/`splitFor`. Hitboxes stay full cubes.
- **Port kinds** `ENGINE_FULL` / `ENGINE_FULL_CROSS`: ports in solid walls (all `withPortSlots` engines) look like a casing cube with the mode-coloured stub.
- Builds/tests ran in a git worktree with the committed `IEAdvancements.java` because the user's WIP version does not compile yet. **TODO**: add ELECTRIC_ENGINE and TURBOFAN to `IEAdvancements` ENGINES once the user's advancement work lands.

## Prerelease12.6 summary (2026-12-22)

- Marine bedplate and all full-block ports use `textures/block/formed/plate.png`; fuel/coolant full ports carry a Create pipe (`models/block/formed/port_full_pipe.json`, hand-written).
- `MultiblockPartBlock.ANDESITE` (true only for parts that were Create Andesite Casings); Create casing connectivity for parts keys on it, so engine parts no longer join andesite casings.
- `ClutchCoupling`: no slip heat while seized (welded), so a seized clutch always cools.
- Electric: 1 FE = 10 J (≈ 260 FE/t at 48 kW), synth much quieter; GUI shows "Energy use" instead of the fuel line. `EngineType.allowsUpgrade`: Insulation + Air Cooling on every engine; no Turbocharger on electric/turbofan, no Alternator on electric.
- Turbofan: RPM = fan N1: idle 1000, full ≈ 4000, redline 4600, inertia 4 kg·m² (start ≈ 4 s, spool to full ≈ 7 s, run-down ≈ 23 s), `ThrustModel(4000, 24000, 380, 140)`, quieter turbine synth.
- Advancements (user's tree): criteria simple/advanced gearbox formed, `engine_serviced` trigger (new, oil / repair from the Maintenance Hatch), large prop = placed High-Speed Large Propeller; translations added; new engines count for engine_assembled.

## Prerelease12.7 summary (2026-12-23, user: one of the last versions before 1.0)

- `EngineType.fuel(preferred, fallback)` + `activeFuel()`: marine burns `#immersive_engines:heavy_oil` (#c:heavy_oil), turbofan `#immersive_engines:kerosene` (#c:kerosene) when any mod fills them, else diesel.
- Removed: gearbox GUI gear-stage row, engine telemetry "Specific fuel use" (code + lang), the hatch's action-bar service report.
- Maintenance: `EnginePart` {ENGINE_BLOCK (old condition), COOLING (worn fast within 15 K of overheat, −10 % per overheat), FUEL_SYSTEM (worn faster with deposits; torque and fuel economy), STARTER (worn by cranking)} + oil + exhaust deposits (build up when idling/low load, ≈45 min to full = −12 % torque / +15 % fuel; burn off in ≈90 s above 70 % load and 60 % peak-torque speed). Electric: no fuel system, starter or deposits. Saved as Engine/Cooling, FuelSystem, Starter, Deposits.
- Universal `MaintenanceMenu`/`MaintenanceScreen` (empty hand on any formed Maintenance Hatch): repair a part with one kit from the inventory (+25 %), change oil with one Engine Oil; kit used on the hatch repairs the most worn part.
- Air/exhaust: port group AIR (AIR_INPUT, EXHAUST_OUTPUT), offered only when `#immersive_engines:intake_air` or `#immersive_engines:exhaust` has a fluid (#c:air, tfmg:air / #c:exhaust, #c:carbon_dioxide, tfmg:carbon_dioxide, all optional). `AirExhaust` buffers (air 4000, exhaust 8000 mB; 20 mB per mL fuel each). Torque × (1 + airBoost × air share): default 5 %, marine 35 %, turbofan 40 %. Exhaust overflow vents.

- Art pass (12.7): scratch generators `Art.java` (16×16 block/item/GUI textures) and `Gen.java` (formed OBJ models; now also `formed/i4/gasoline` and `formed/i4/diesel` + their `formed/i4/*` textures). The I4 placeholder OBJ is gone; each I4 has its own split model (`DIESEL_I4_SPLIT`, cells in `formed/i4_diesel/cell`). Kept untouched: the user's Radiator model and textures. All generated art may be replaced by hand-made art freely (same file names).

- 12.7.1: every engine has a Maintenance Hatch (Electric: centre of the back face; Turbofan: above the controller; Marine and I4s already had one); already formed Electric Engines and Turbofans must be re-formed with the hatch. Coolant buckets get `DynamicFluidContainerModel.Colors` (were untinted grey). User kept their own textures for oil, repair kit, all upgrades, high-speed gearbox, propeller blade and creative energy source; the generated versions are in `art/drafts/` (Art.java now writes those there).

- 12.7.3: the user moved the marine diesel layout one block out (new column at the old x = −1 in the NBT) for a staircase of copycat steps on industrial iron up to the walkway. Gen.java `marine()` draws it (treads `formed/marine/tread`, green stringer, hazard nosings; run `java Gen.java <root> marine` to rebuild only the marine model and tread texture); `formed_shapes/multiblock/gigantic_marine_diesel.json` gives the steps a half-block hitbox. Ponder `EngineScenes.marineDiesel`: the camera move is done by moving everything shown as one section 4 down and back (no camera API, as in Create's ElevatorScenes); `transformEngine` now sets the Engine Port kind (was always ENGINE → I4 side ports in the marine scene). Unforming probably drops a copycat step's material (unchecked).
- ReleaseCandidate2: `IERecipeProvider` has a recipe for every block and item (Alternator: hand-written JSON, Power Grid only; Coolant: Create mixing). Recipe switches come from `IEConfig.RECIPE_KEYS` (snake_case key → camelCase config name); a new recipe = key in that list + `.save(enabled(recipeOutput, "<key>"))`. First-pass balance: Engine Casing ×4 (iron sheets + andesite alloy), controllers = casing + precision mechanism + electron tube + type part. The Creative Energy Source and Creative Dynamometer are gone (blocks, BE, model, textures, lang; the user's drafts in `art/drafts` kept). With Power Grid, plain FE is now refused on every side unless `allowPlainFe`. GameTests use `gametest/TestLoad` (a High-Speed Large Propeller as a quadratic load); the duplicate "chained gearboxes into a dynamometer" test was dropped (106 tests).
- ReleaseCandidate1: `wiki/` (hand-written guides + `wiki/reference/` generated from the Javadoc by `tools/wiki/WikiGen.java`, run `java tools/wiki/WikiGen.java .` after changing class comments). All fully qualified names in code were moved to imports (scratch tool; none left). Stage/version notes ("PrereleaseX", "Stage N", "12.7.1") were removed from all comments; write new comments without them. Removed the high-speed network build/re-check debug log and the GameTest measurement info logs (kept: warnings/errors, "skipped: Power Grid not installed"). Every class now has a class comment. Ponder lang for the marine scene added (every scene text needs `immersive_engines.ponder.<scene>.header/text_N`).
- 12.7.2: right-click on an assembled engine's Engine Port opens `PortModeMenu`/`PortModeScreen` (button per mode, group captions, description of the hovered mode; button id = mode ordinal, applied by `EnginePortBlock.applyMode` on the server); sneak + right-click still steps to the next sub-mode. Gearbox and radiator ports ignore clicks (gearbox message removed). `MaintenanceMenu` sends its data in the open packet (no flicker).

## User decisions

- Create target version **6.0.10**.
- Engine guide = **Create Ponder** scenes (user-authored); the standalone `simple_4_stroke_i4_gasoline_engine` item was removed in Stage 7.
- **Lang: hand-written** (user decision 2026-12-01). `src/main/resources/assets/immersive_engines/lang/en_us.json` is edited by hand; `ModLanguageProvider` was removed (datagen no longer writes lang). Add a key there whenever code adds a translatable text.
- Tooltips: user-written with `appendHoverText` (Kaupenjoe style, see `DrivetrainAnalyzerItem`); the `ModTooltips` system from 5.2 was removed.
- High-Speed Gearbox = 1:1 router (ratio gearboxes are separate multiblocks since Stage 7); **no rotation direction, ever**; I4 3 wide with 8 optional Engine Port slots; stopped-but-driven engine stays a big load, shows "stopped"; Drivetrain Analyzer for diagnostics; automatic clutch configured by typed values (all 2026-11-30).
- **Animations are authored by the user** (animated textures and moving parts). Claude provides the infrastructure (synced state/RPM, client crank angle, moving-part table + renderer); see Stage 3 summary.

## Stage 0 summary (repository foundation)

- Removed leftover `tutorialmod` assets and empty demo handlers; kept all template infrastructure (wrapper, runs, datagen).
- `gradle.properties` ranges pinned; `.cache` excluded from the jar; `.gitignore` extended (logs, local agent config, secrets, OS clutter).
- Licensing: `LICENSE.md` (code MIT, assets ARR) unchanged; `TEMPLATE_LICENSE.txt` holds NeoForged MDK + Kaupenjoe MIT notices; README attribution + non-endorsement.
- `@EventBusSubscriber` in FML 4.0.45 auto-routes mod-bus events; `bus = ...` is deprecated — do not add it.

## Stage 1 summary (registrations and datagen)

- 13 blocks + block items and 1 item, IDs/names per SPEC §10. Shaft/clutches have `axis`; converter/propeller/mount 6-way `facing`; controller/hatch horizontal `facing`.
- Datagen: blockstates/models, item models, en_us lang, self-drop loot, `mineable/pickaxe` + `needs_iron_tool`. Output committed in `src/generated/resources`.
- Recipes **intentionally pending** (need design decisions, likely Create ingredients). No sounds/menus yet.
- **All textures are TEMPORARY placeholders** (procedurally generated 16x16 PNGs; 20 incl. the Stage 2 formed controller front). Large propeller is a plain cube for now.

## Stage 2 summary (multiblock framework + I4 structure)

### I4 layout (`multiblock/IEMultiblocks.java`)

**Since Stage 4.1: 3 wide x 3 high x 6 deep, 23 blocks** — the 15 blocks below plus 8 floor-level port slots (right=±1, up=0, back=1..4) that hold an Engine Casing or an Engine Port (see Stage 4.1). Controller-local coords `(right, up, back)`; `back` = away from the controller's front.

```
Side view (controller front on the left, facing the player):
  up=2   .   H   H   H   H   .
  up=1   F   C   C   C   C   .
  up=0   K   B   B   B   B   M
 back=   0   1   2   3   4   5
K controller · B Engine Casing x4 (lower block; crankcase removed 2026-12-01) · C cylinder x4 · H cylinder head x4 · F fuel tank (on top of K)
M maintenance hatch — its front must point rearwards (away from the engine)
```

### Architecture (package `multiblock`)

| Class | Role |
|---|---|
| `StructureOrientation` | Pure local↔world math + inverse candidate origins (unit-tested). |
| `StructureValidator` | Pure bounded validation loop: VALID / INVALID / UNKNOWN (unloaded). A definite mismatch beats unloaded. |
| `MultiblockMember`, `MultiblockDefinition` | Data-only layout (offset, block supplier, optional state rule). |
| `IEMultiblocks` | Layout definitions (I4 only). |
| `FormedState` | Value of the `formed` blockstate property: `none` or the engine facing (`north/east/south/west`). |
| `MultiblockFormation` | World side: `FORMED` property + `isFormed`, `validate`, `tryForm`, `release`, `findOwner`. Never reads/writes unloaded chunks. |
| `MultiblockParts` | Shared part behavior: `onRemove` → owner lookup → controller recheck; random-tick self-heal of ownerless formed parts. |
| `MultiblockController` | Interface for controller BEs: `onMemberChanged`, `onUnformed`. |
| `block/custom/MultiblockPartBlock`, `HorizontalMultiblockPartBlock` | Part blocks: ordinary blocks + `formed` state, **no block entity**. |
| `block/custom/EngineControllerBlock` | Controller block (`facing`, `formed`), right-click = form/status, release on removal/rotation. |
| `block/entity/EngineControllerBlockEntity`, `IEBlockEntities` | BE type `engine_controller`; server ticker re-validates every 20 ticks while formed; `isStructureAvailable()`. Persists nothing. |
| `gametest/MultiblockGameTests` | 12 GameTests (dev-only registration). Template `data/.../structure/empty_5x5x9.nbt` (all air, generated). |

### Behavior

- **Source of truth** = `formed` blockstate on controller and parts (saved with chunk, synced by vanilla; client never decides).
- **Form**: right-click the controller (empty hand or any item that doesn't act on its own). On failure the chat says which block was expected where and what was found, or that a part belongs to another engine, or that part of it is unloaded.
- **Invalidate**: any state change of a formed part (break, replace, explosion, piston, `/setblock`) triggers `onRemove` → owner lookup (≤ members-of-that-type × 4 positions) → controller re-validates → if invalid: `onUnformed()` + release all loaded parts in the same tick; players within 16 blocks get "Engine structure broken!". Removing or rotating the controller releases all parts.
- **Backstop**: formed controllers re-validate every 20 ticks (15 block reads). Unloaded members → structure paused (`isStructureAvailable()=false`), never destroyed.
- **Duplicates**: formation refuses a part already owned by another live formed controller; ownerless formed parts are claimable and self-heal via random tick.
- **Wrong orientation** (2.1): if the right block is present but faces the wrong way, the message says so explicitly, with the current and required compass direction and a relative hint ("away from the engine, towards its rear"). Members declare orientation as `MultiblockMember.RelativeFacing` (FRONT/BACK/LEFT/RIGHT relative to the controller).
- **Transformation** (IE-style; 2.1 used a BER, replaced in 2.2): when formed, every block stays a real, normal block (collision, per-block outline, mining, drops, Jade unchanged), but its `formed=<engine facing>` blockstate selects its piece of the engine model (`models/block/formed/i4/*.json`, generated, TEMPORARY placeholder geometry) rotated to the engine facing. The formed engine is therefore part of normal chunk rendering: vanilla smooth lighting, ambient occlusion and block-breaking cracks work, and there is no per-frame renderer. Formed blocks stop occluding neighbour faces, stop blocking light and do not darken neighbour AO (per-state overrides). No client-only code and no extra networking.
- Trade-off: a piece is chosen by block type (+ engine facing), not by slot — since 5.1 blocks with the `piece` property (Engine Casing) can differ per slot. Fine for the I4 (all lower casings/cylinders/heads identical). A future engine needing different pieces for the same block type, or reusing these parts in another engine type, needs an extra blockstate property or another mechanism. Moving parts (crankshaft etc.) will need a separate renderer (BER or Flywheel) later.
- Jade sees the normal blocks (no integration needed; Jade is not installed here, so not verified by Claude).

## Stage 3 summary (engine framework + I4)

### Architecture (separated concerns)

| Area | Classes |
|---|---|
| Engine runtime (pure Java, unit-tested) | `simulation/engine/EngineController` (abstract shared lifecycle + physics; step API used by the drivetrain solver), `SparkIgnitionEngineController` (gasoline ignition rule), `EngineDefinition` (+ `EngineDefinitions.GASOLINE_I4`), `EngineState`, `EngineNotice`, `EngineUnits`, `EngineEnvironment` |
| MC glue | `simulation/engine/IEEngineTypes` (controller block → engine instance) |
| Structure | unchanged `multiblock/*`; `EngineControllerBlockEntity#onUnformed` → `engine.onStructureLost()` |
| Storage | `FuelTankBlock` + `FuelTankBlockEntity` (8000 mB `FluidTank`, gasoline tag only, fluid capability, bucket interaction); `EngineEnergyStorage` (20 000 FE, 1000 FE/insert, insert-only) on the controller |
| Capabilities | `block/entity/IECapabilities`: `Capabilities.EnergyStorage.BLOCK` on controller, `Capabilities.FluidHandler.BLOCK` on fuel tank |
| Fuel | `fluid/IEFluidTypes`, `IEFluids` (gasoline source/flowing), `IEBlocks.GASOLINE` (LiquidBlock), `IEItems.GASOLINE_BUCKET`; tag `immersive_engines:gasoline` (data-pack extensible) |
| GUI | `menu/EngineControllerMenu` + `IEMenuTypes` (common; vanilla data slots, 16-bit scaled values; vanilla menu-button clicks, validated server-side); `client/screen/EngineControllerScreen` (client only, placeholder look) |
| Sync / animation | BE update packet carries only state + RPM (on change: state change or >2 % / >10 RPM, max every 4 ticks); client integrates `getCrankAngle(partialTick)`; `client/render/animation/IEEngineAnimations` table + `client/render/EngineAnimationRenderer` (BER) draw moving parts; demo: crank pulley (`models/block/formed/i4/moving/crank_pulley.json`) |

### State machine

STOPPED/STALLED/FAULTED —start→ CRANKING —rpm ≥ 600 (after ≥ 10 ticks)→ RUNNING. CRANKING —100 ticks→ STALLED (NO_FUEL / NO_ENERGY / START_FAILED). RUNNING —rpm < 350→ STALLED (OUT_OF_FUEL / STALLED); —T ≥ 120 °C→ FAULTED (restart only below 90 °C). CRANKING/RUNNING —stop→ STOPPING —rpm 0→ STOPPED. Structure lost → STOPPED immediately (rpm 0, output 0). Unloaded member → frozen (no tick, notice). Start refused if no FE (and no mechanical cranking), not formed, or unavailable.

### Units and model (documented in `EngineUnits`, `EngineController`, `EngineDefinition`)

RPM / rad/s, N·m, W (P = τ·ω), kg·m², mB = mL, °C, FE (not converted to J). J·dω/dt = τ_comb + τ_starter + τ_ext − τ_friction − τ_pumping − τ_load (Euler, 4 substeps/tick). **Heavy crank (2026-11-30, user feedback "should feel like a gas engine"): J = 1.2 kg·m²** (was 0.25); τ_pumping = closed-throttle engine braking (1 − throttle opening)·(20 N·m + 12 N·m per 1000 RPM), full when shut off, none while cranking, so the coast-down stays ≈ 12–13 s; idle governor base raised 0.1 → 0.4 to hold idle. Start ≈ 2.5 s, idle → 5900 RPM unloaded ≈ 6 s (was 0.65 s / 1.35 s). Idle fuel ≈ 0.25 mB/s. τ_comb = max(throttle, idle governor) · 140 N·m · parabolic curve (peak 4000 RPM) · soft limiter (fades to 0 over 6200–6500 RPM; a hard cut caused GUI flicker, fixed after user report). Fuel = BSFC 300 g/kWh × combustion work / 0.74 g/mL. Thermal: C·dT/dt = 0.3·P_comb − 140 W/K·(T − 20 °C), C = 24 000 J/K. Starter: 60 N·m stall torque, 400 RPM no-load, 100 FE/tick. Results: idle ≈ 770 RPM; no load, full throttle ≈ 6300 RPM, ≈ 14 kW combustion, ≈ 1.5–2 mB/s (all friction, shaft output 0); full load (e.g. dynamometer) ≈ 60–70 kW, ≈ 8 mB/s; full load overheats after ≈ 3–4 min. NOT a realistic engine simulation.

### Interfaces for later stages

- Superseded in Stage 4: the engine is a `simulation/drivetrain/RotatingMember` (adapter in the controller BE) stepped by `DrivetrainSolver`; `EngineOutput`/`MechanicalStarterInput` were removed.

### Not implemented / limitations (Stage 3)

- Since Stage 4 the engine can be loaded in-game (Creative Dynamometer).
- Ambient temperature fixed at 20 °C; no maintenance/wear (Stage 7); no sounds (Stage 7).
- Fuel in a fuel tank is lost when the tank block is broken. Energy input only on the controller block.
- **Creative Energy Source** (`creative_energy_source`, testing block added on user request): infinite FE, pushes 1000 FE/tick into every adjacent energy-capable block via scheduled ticks (no block entity). Placeholder texture. Consider hiding/removing before release.
- GUI shows gross combustion torque/power and a separate shaft output (torque delivered into the drivetrain × ω; negative while being driven).
- GUI is a placeholder (flat panels, text); gasoline uses tinted vanilla water textures.
- Moving parts drawn by the BER have per-part flat-ish lighting (Flywheel is the planned upgrade once Create is a dependency).
- Engines formed before Stage 3 load fine (new NBT fields default safely).

## Stage 4 summary (IE-RPM high-speed network) — 2026-11-30

### Model (package `simulation/drivetrain`, documented in `simulation/drivetrain/package-info.java`)

- **IE-RPM** = rev/min of the component's own shaft (engine crank RPM = its output IE-RPM). Torque N·m, power W, inertia kg·m². Speeds are magnitudes; **rotation direction is not modelled**.
- Every set of connected components is one **rigid group**: node speed = k × reference speed (k from gear ratios). Shafts, gearboxes and clutches are massless and lossless; only members (engines, consumers) have inertia/torque.
- `DrivetrainSolver`: J_eq = Σ J·k², J_eq·dω/dt = Σ k·τ_drive − Σ k·τ_resist (4 Euler substeps/tick; static hold at rest). Member shaft torque = drive − resist − J·k·α (exact for rigid coupling; shown in the engine GUI as "Shaft output").
- **Multiple engines** add torque (no averaging). A stopped engine on the group is dragged along (a load). **Joining groups** (clutch engaged, block placed) = angular-momentum-conserving common speed ω = Σ k·J·ω / Σ k²·J. A turning engine can be **bump-started** without FE (start allowed when rpm ≥ minFiringRpm). The electric starter cannot crank against a second stopped engine or a constant brake → open the clutch to start (documented, tested).
- Statuses: OK (simulated), JAMMED (loop with inconsistent ratios → locked, engines stall), INCOMPLETE (reaches an unloaded position → frozen), TOO_LARGE (> 4096 nodes → frozen), MEMBER_UNAVAILABLE (a member's BE not touched this tick, e.g. lazy chunk / engine structure unavailable → frozen). Frozen engines show notice "Drivetrain paused".
- Safe limits: shafts/gearboxes/clutches 10 000 IE-RPM (`HighSpeedAxisBlock.SAFE_RPM`), engine port = redline. Overspeed is only **reported** in diagnostics; consequences are Stage 7.

### Components

| Block | Rule |
|---|---|
| `high_speed_shaft` | Ports only on the 2 faces along AXIS, 1:1. |
| `high_speed_gearbox` | **Reverted in 4.1**: plain block, 6 faces, 1:1 (Create-style router). Topology still supports per-face speed factors for a possible future ratio part. |
| `high_speed_clutch` | New `engaged` blockstate (default true). Right-click toggles. Disengaged = two independent nodes. |
| `high_speed_automatic_clutch` | `engaged` blockstate + BE (`automatic_clutch`: disengage speed, re-engage speed, ticks in state). Trips above the disengage speed; re-engages when both sides < re-engage speed **and** ≥ 20 ticks open. Right-click opens a GUI with two number fields (disengage 100–10 000, default 6000; re-engage 0..disengage−100, default 5400), sent as vanilla menu-button clicks and clamped server-side. |
| Engine output | **Since 4.1**: through Engine Ports in POWER_OUTPUT mode (outer face). The controller is a hub node rigidly linked to all its output ports (`Component.links`), so every output port is the same crankshaft. The hatch no longer outputs. |
| `creative_dynamometer` (NEW, TESTING) | Constant-torque brake, 6 ports 1:1, BE stores brake + rpm. Right-click +20 N·m / sneak −20 (0–400), action bar shows brake/IE-RPM/kW. Placeholder texture (copy of creative energy source). Remove/hide before release. |

Diagnostics: **Drivetrain Analyzer** item (4.1) — right-click any block: coloured chat readout (speed, safe limit, network size, member count, status; port mode). Runs before the block's own interaction (`onItemUseFirst`). Components no longer print anything on right-click.

### Topology, caching, invalidation (`NetworkTopology`, `HighSpeedNetworkManager`, `NetworkEvents`)

- Discovery: bounded BFS from a member's port node, fixed `Direction.values()` order, never loads chunks; a node already reached with a different k → JAMMED. Pure + unit-tested via `PortLayouts` (the real port rules).
- Cache per `ServerLevel` (in memory, nothing saved; blockstates are the source of truth): by node position, by member, by chunk.
- Ticking: member BEs `touch()` each tick → `LevelTickEvent.Post` → find/build network → step each network once. Engines are no longer stepped in their BE tick; a lone engine is a one-member network.
- Invalidation: drivetrain blocks on place/remove/any state change (incl. clutch toggles) drop networks at the position and its 6 neighbours; engines on form/unform; `ChunkEvent.Unload` drops networks with nodes in the chunk; backstop rediscovery every 100 ticks (OK) / 20 ticks (frozen/jammed/incomplete). `LevelEvent.Unload` drops the manager.
- Debug: one `LOGGER.debug` line per network build; no per-tick logging.
- `EngineOutput` / `MechanicalStarterInput` were removed (replaced by `RotatingMember` + rigid coupling). `EngineController.tick()` remains for standalone use/tests and is verified to match the solver exactly.

### Limitations / not verified

- No rotation direction (user decision: never), no shaft inertia, no gear losses, no clutch slip, no component damage (Stage 7).
- Unloaded-chunk / lazy-chunk behaviour is only unit-tested at topology level (INCOMPLETE) — **not exercised in-game**.
- Performance: not measured. Cost per tick is O(members) per network; rediscovery is O(nodes) every 100 ticks or on change.
- Shaft/clutch visuals don't show engaged state (user authors visuals).

## Stage 4.1 (user feedback round, 2026-11-30)

| Change | Details |
|---|---|
| Gearbox reverted | 1:1 on all six faces, no axis (see table above). |
| Engine Casing (`engine_casing`) | New decorative engine part (`MultiblockPartBlock`). Fills the I4's 8 port slots by default. Crankcase kept. |
| Engine Port (`engine_port`) | `MultiblockPartBlock` + `mode` blockstate: `power_output` (drivetrain, outer face), `fuel_input` (fluid capability → engine's fuel tank), `energy_input` (FE capability → controller starter buffer). Right-click cycles; action bar shows the mode. Works only while formed; mode/formed changes invalidate capability cache and drivetrain. Redstone mode planned, not implemented. Slots: `IEMultiblocks.PortSlot` (offset + outward face); members accept alternatives (`MultiblockMember.alternatives`, `oneOf`). Swapping casing↔port breaks the structure → re-form at the controller. |
| Formed models | New TEMPORARY pieces `formed/i4/side_casing`, `formed/i4/side_port` (symmetric: one model serves both sides). Placeholder textures `engine_casing.png` (copy of crankcase), `engine_port.png` (copy of clutch end). |
| Drivetrain Analyzer (`drivetrain_analyzer`) | Item; coloured readout. Placeholder texture (copy of the engine item). |
| Automatic clutch GUI | `AutomaticClutchMenu` / `AutomaticClutchScreen` (client only). Logic now takes an explicit re-engage speed (`AutomaticClutchLogic.clampThreshold/clampReconnect`). |
| Throttle response (bug) | Was max(throttle, governor) with a 0.4 idle opening → no reaction below 40 %. Now opening = throttle + governor·(1 − throttle) and part throttle is **air-flow limited**: fill = min(1, opening·6500 / rpm) (`EngineDefinition.throttleFlowRpm`, `cylinderFill`), pumping uses (1 − fill). Governor base 0.04, gain 0.3. Simulated unloaded: idle ≈ 780, 10 % ≈ 1800, 20 % ≈ 3400, 40 % ≈ 5300, 100 % ≈ 6300 RPM; WOT/loaded behaviour unchanged. |
| Stop while driven | Engine stays a big load (user choice), but STOPPING → STOPPED with notice "Engine off - being turned by the drivetrain" as soon as it receives > 1 N·m from the drivetrain. |
| Engine GUI | Panel 244 px wide, value column at x = 124 (was 100, touched "Combustion torque"). |

Results (2026-11-30): `runData --offline` passed; `build --offline` passed; `test --offline` **56/56** (19 engine, 13 multiblock, 11 topology, 9 solver, 4 clutch logic); `runGameTestServer --offline` **26/26** (7 network: port→gearbox→shaft drives dyno + shaft break, side-on shaft, casing/fuel port don't output, two output ports = one crank with summed load, fuel+energy input ports, manual clutch, automatic clutch). Client **not launched** by Claude; GUIs, analyzer colours and new models not seen.

## Stage 4.2 (user feedback round 2, 2026-11-30)

- **Bug: automatic clutch briefly re-engaged** when a neighbouring clutch was toggled (only when adjacent). Cause: invalidation dropped the networks around the toggled block; the automatic clutch's BE ticked before the manager rebuilt them and read 0 RPM on both sides. Fix: `HighSpeedNetworkManager.networkFor(node)` rebuilds and caches on demand (also member-less networks, never stepped) and a new network starts at the members' momentum-conserving speed (`initialReferenceRpm`). Regression GameTest `engagingAManualClutchNextToATrippedAutomaticClutchDoesNotReconnectIt` (verified to fail with the old lookup).
- **Model texture bleeding** ("animated lava/snow" on the port stub): elements outside 0..16 got default UVs outside the sprite. `IEBlockStateProvider.box()` now writes clamped UVs (also fixed the latent case on the formed cylinder, y = −2). Port stub rebuilt: 6x6 at normal shaft height (y/z 5..11), exactly 16 px long, shaft texture; port skirt inset 1 px (x 1..15) to avoid z-fighting.
- Analyzer: unattached parts show "Speed: 0 RPM"; clutch side headers capitalized ("West Side").
- Player-visible text uses "RPM", never "IE-RPM" (code/docs keep the IE-RPM term).
- Automatic clutch GUI: wider (224 px), fields at x = 156, no label overlap.
- `DrivetrainAnalyzerItem` moved to `item/custom` (convention: custom item classes live in `item/custom`).
- `structure/empty_5x5x9.nbt` had been re-saved by the IDE: decompressed content identical (tag order only); restored to the committed bytes.

Results: `runData`, `build`, `test` **56/56**, `runGameTestServer` **27/27** (all `--offline`). Client not launched by Claude.

## Stage 5 summary (High-Speed Converter / Create interop) — 2026-12-01

### Dependencies (verified)

| Item | Value | Evidence |
|---|---|---|
| Create | `com.simibubi.create:create-1.21.1:6.0.10-281:slim` (transitive=false), repo `https://maven.createmod.net` | Create tag `mc1.21.1-6.0.10` gradle.properties; maven-metadata.xml (6.0.10-281 = last 6.0.10 build, next is 6.0.11-282) |
| Ponder | `net.createmod.ponder:ponder-neoforge:1.0.82+mc1.21.1` | same tag |
| Flywheel | api 1.0.6 compileOnly, `flywheel-neoforge-1.21.1:1.0.6` runtimeOnly | same tag |
| Registrate | `com.tterrag.registrate:Registrate:MC1.21-1.3.0+67`, repo `https://maven.ithundxr.dev/snapshots` | same tag |
| mods.toml | `create` **required**, `[6.0.10,6.1)`, ordering AFTER | — |
| Create Aeronautics | not a build dependency yet. Newest NeoForge 1.21.1 release 1.3.3+mc1.21.1 requires Create (unpinned); Aeronautics 1.1.0 changelog: "Update to Create 6.0.10" | Modrinth API |

Create is NOT provided transitively by anything; declared explicitly. API verified from the Create 6.0.10 sources jar (GeneratingKineticBlockEntity, KineticNetwork stress = Σ per-RPM value × |RPM|, CKinetics.maxRotationSpeed default 256, DirectionalKineticBlock, IBE).

### Converter (`compat/create/`)

- `HighSpeedConverterBlock` extends Create `DirectionalKineticBlock`, `IBE`, our `DrivetrainBlock`. FACING = Create shaft side; opposite face = high-speed port. Never a Create shaft on the high-speed side, never a high-speed part on the Create side.
- `HighSpeedConverterBlockEntity` extends Create `GeneratingKineticBlockEntity`, is a `RotatingMember` (inertia 0.05). One direction only: high-speed → Create.
- `ConverterMath` (pure, unit-tested): Create RPM = min(floor(IE-RPM / ratio), Create maxRotationSpeed); ratios 8/16/24/32/48/64:1, default 32 (6300 → 196). **1 su = 8 W**, η = 0.95, rated 200 N·m: capacity su = η·200·ω/8; load τ = su_used·8/(η·ω) ≤ 200 N·m; stress split across sources by capacity.
- Speed pushed to Create only on integer change, max every 10 ticks (to 0 immediately); capacity re-pushed on >2 % change. Removal = Create's normal BE removal + drivetrain invalidation.
- Right-click: cycle ratio (sneak: status only); action bar shows ratio, input RPM, Create RPM, load.
- No moving visual (full-cube block hides a half shaft). Placeholder textures unchanged.

### Results

`dependencies` resolved online (approved); `runData --offline` passed (lang only); `build --offline` passed; `test` **63/63** (+7 `ConverterMathTest`); `runGameTestServer --offline` **30/30** with Create loaded (new: converter drives Create shaft + encased fan at the expected speed ≤ max, fan stress loads the engine ≈ 5 N·m, removing the converter stops the Create shaft and unloads the engine; idle converter leaves Create still). **Client launched by Claude with Create 6.0.10: reached resource loading (sound engine, 2048x1024 block atlas), no missing models, no errors from this mod**; closed afterwards. Not seen in-game: goggles readout, behaviour with real Create machines under overstress, multiple sources.

## Stage 5.1 (user feedback round, 2026-12-01)

- **Crankcase removed** from the mod (block, item, lang, texture, models). The I4's lower row is now **Engine Casing** (`EngineCasingBlock`, look `PIECE_LOWER`), which does **not** accept a port; only the 8 side slots do. New generic mechanism: `MultiblockMember.piece` → `MultiblockFormation.PIECE` blockstate (set on formation), so one block type can have different formed looks per slot (`formed/i4/lower_casing`, `formed/i4/side_casing`). Old worlds lose placed crankcase blocks.
- **Converter**: fixed formula Create RPM = min(floor(IE-RPM / 25), Create max) — no ratio cycling (right-click does nothing now). Create **rotation-direction selector** (Create `ScrollOptionBehaviour<WindmillBearingBlockEntity.RotationDirection>`, `CenteredSideValueBoxTransform` on the 4 sides). Visible **Create half shaft** (Flywheel `OrientedRotatingVisual.of(SHAFT_HALF)` + `KineticBlockEntityRenderer` fallback, in `compat/create/client`); block model body 12 px so the shaft shows. **Massless** high-speed member: the solver stops a group with zero total inertia at once, so a converter nothing drives (and its Create side) stops instantly. **Trip**: Create side overstressed, or engine side below 600 IE-RPM under load → no power, Create side 0, auto-retry after 5 s. Analyzer shows connected / idle / tripped (reason, retry countdown), Create RPM, stress/capacity, load (`AnalyzerInfoProvider` hook keeps the network package Create-free). Create never drives the high-speed side.
- Two-engine chain: user reports it works now (GameTest `loadBehindAStoppedEngineLoadsTheDrivingEngine` also passes).

Results: `runData` ok; `build` ok; `test` **64/64**; `runGameTestServer` **31/31** (new: port rejected under the cylinders; converter stops instantly when its drive is cut and resumes when reconnected); client launched to resource load with Create, no errors.

## Stage 5.2 (user feedback round, 2026-12-01)

- Port slots are chosen explicitly in one place: `IEMultiblocks.I4_LAYOUT` (`Layout` builder: `casing(...)` = no port, `portSlot(..., outward)` = casing or port). The drivetrain's port-slot list is derived from it.
- Converter: **no trip/disconnect any more** (user decision) — an overstressed Create network keeps loading the engine (up to 200 N·m) and can stall it; the analyzer only reports connected / idle / overstressed. Speed updates calmer (`ConverterMath.shouldPushSpeed`: start/stop at once, ≥ 3 RPM changes every ≥ 10 ticks, small drifts every 40 ticks) to reduce Create network re-propagation.
- Converter shaft rendered black: block used a full-cube shape (counted as solid for lighting). Now Create's `AllShapes.CASING_12PX` like the model. Converters placed before this keep stale light until re-placed.
- Tooltips: `item/ModTooltips.add(item, Component...)` + `define()` for the user's lines; client `ModTooltipEvents` appends "Hold [Shift] for more" to every item of the mod (lines or "No details yet." while Shift is held).

Results: `runData` ok, `build` ok, `test` **64/64**, `runGameTestServer` **31/31**, client loaded to resource load without errors (tooltips/shaft lighting not seen by Claude).

## Stage 6 summary (Sable/Aeronautics large propeller) — 2026-12-02

Prompt: `prompts/new/06-aeronautics-propeller.md` (prompts were reorganised into `prompts/old/` (original plan, do not use 06–08) and `prompts/new/` (06–12, current plan)).

### Dependencies (verified from artifacts)

| Item | Value | Evidence |
|---|---|---|
| Sable API (compile) | `dev.ryanhcode.sable:sable-common-1.21.1:2.0.6` + `dev.ryanhcode.sable-companion:sable-companion-common-1.21.1:1.6.0`, `compileOnly`, repo `https://maven.ryanhcode.dev/releases` (exclusiveContent) | maven-metadata (2.0.6 = latest), `.module` file, `-sources.jar` read |
| Sable (runtime, dev) | `maven.modrinth:sable:2.0.6+mc1.21.1` (`localRuntime`), mod id `sable`, needs NeoForge ≥ 21.1.228; jar-in-jar: rapier native physics, veil 4.3.2, companion 1.6.0 | Modrinth API + jar `neoforge.mods.toml` |
| Create Aeronautics (runtime, dev only) | `maven.modrinth:create-aeronautics:1.3.3+mc1.21.1` (`localRuntime`; bundle of aeronautics, simulated, offroad 1.3.3; they require create ≥ 6.0.10, sable [2.0.0,3.0.0), NeoForge ≥ 21.1.247) | jar metadata |
| mods.toml | **`sable` required**, `[2.0.6,3.0.0)`, ordering AFTER. Aeronautics is NOT required (only Sable's API is used); players need Aeronautics/Simulated to build ships. | — |
| Reference sources read | aeronautics-common 1.3.2 + simulated-common 1.3.2 `-sources.jar` (maven.ryanhcode.dev; 1.3.3 sources not published) | — |

Downloads this stage (user on Wi-Fi, approved in chat): Sable sources/jars, Aeronautics bundle (~50 MB total), Aeronautics/Simulated sources.

### Sable API used (verified in sable-common 2.0.6 sources)

- `dev.ryanhcode.sable.api.block.propeller.BlockEntityPropeller`: `getBlockDirection()`, `getThrust()` [pN], `getAirflow()` [m/s], `isActive()`; defaults `getScaledThrust()` = −thrust × airflow scaling × air pressure, `getAirflowScaling()`, `getCurrentAirPressure()`.
- `...propeller.BlockEntitySubLevelPropellerActor` (extends `api.block.BlockEntitySubLevelActor`): default `sable$physicsTick(ServerSubLevel, RigidBodyHandle, double)` queues a point force at the block centre into `ForceGroups.PROPULSION`: force = normal(FACING) × getScaledThrust() × dt.
- Registration: `LevelPlot#onBlockChange` registers any block entity implementing `BlockEntitySubLevelActor` in a sub-level plot. Physics substeps run inside `SubLevelPhysicsSystem#tick` (container tick) on the **server thread**. Client never applies force.
- Units: mass kpg (default block = 1 kpg), force pN, default gravity 11 m/s² → one block weighs 11 pN. Aeronautics andesite propeller = 256 pN at Create 256 RPM.
- Tests use `SubLevelAssemblyHelper.assembleBlocks` / `moveBlocks` (public API; same calls Simulated's Physics Assembler makes) and `PhysicsPipeline.teleport/getLinearVelocity`.

### Assembly findings (from `SubLevelAssemblyHelper.moveBlocks`, then tested)

Sub-level blocks live in reserved plot chunks of the **same** ServerLevel. Assembly: for each block, save BE with `saveWithFullMetadata`, place the state in the plot with `LevelChunk#setBlockState(…, isMoving=true)` (Sable suppresses `onPlace`), load the BE from the NBT, then remove all old blocks. Our old-position hooks unform/release the *old* copy only; the plot copy keeps `formed`, BE state (fuel, RPM, temperature, throttle, thrust setting, fatigue). Disassembly does the same with `state.rotate(rotation)`.
- **Bug found & fixed:** formed blocks did not rotate their `formed=<engine facing>` property, so a rotated disassembly left wrong formed pieces. `MultiblockFormation.rotateFormed/mirrorFormed`, used by `MultiblockPartBlock` and `HorizontalFacingBlock` (controller, hatch).
- No architectural change was needed to keep engines across assembly.

### Propeller (`simulation/propeller/` pure, `compat/sable/` Sable+Create glue)

| Class | Role |
|---|---|
| `simulation/propeller/PropellerMath` | Pure model + constants (documented units). |
| `simulation/propeller/PropellerRotor` | `RotatingMember`: inertia 0.8 kg·m², load Q(n), per-substep fatigue. |
| `compat/sable/HighSpeedLargePropellerBlock` | `FacingBlock` + Create `IBE` + `DrivetrainBlock`; FACING = front (blades), **port on the back face**, safe limit 6000. |
| `compat/sable/HighSpeedLargePropellerBlockEntity` | Create `SmartBlockEntity`, `DrivetrainMemberHost`, `AnalyzerInfoProvider`, Sable `BlockEntityPropeller` + `BlockEntitySubLevelPropellerActor`. Thrust-direction selector, sync, overspeed replacement, client blade-angle hook. |

- **Model** (gameplay calibration, not validated aerodynamics): T = 3000 pN·(n/5000)², Q = 100 N·m·(n/5000)², airflow = 30 m/s·n/5000; thrust and airflow capped at 7500 RPM, load not capped. Power decides speed through the solver. Measured with the real solver: **one I4 at full throttle settles at 5249 RPM → 3306 pN, 110 N·m, 60.6 kW**. Sable then scales thrust by air pressure (1.5 at y ≈ −58) and by the ship's speed vs airflow (thrust fades as the ship approaches the airflow speed).
- **Thrust direction selector (user request; 2026-12-02 changed to match Aeronautics' propeller bearing):** Create `ScrollOptionBehaviour<ThrustDirection>` in a `DirectionalExtenderScrollOptionSlot` on the 4 sides, icons `I_REFRESH`/`I_ROTATE_CCW`, labels "Pull air when clockwise" (default = pulls towards the front) / "Push air when clockwise" (pushes towards the back). "Clockwise" is only the label; rotation direction is not modelled. Saved with the BE; survives assembly. Sign for Sable: positive `getThrust()` pushes towards −FACING.
- **Overspeed:** fatigue += (n/6000 − 1)·1/s above 6000 RPM, never decays, saved in NBT (not synced). At 1.0 the BE's own tick (never inside the drivetrain step) does one `setBlock` to `large_propeller_mount` with the same FACING: no drops, no break particles; vanilla item-break sound. Two I4s on one propeller reach ≈ 6220 RPM and break it after ≈ 41 s (unit test).
- **Placement:** `FacingBlock` (propeller and mount) now places with its back against the clicked block (front = clicked face); sneak = reversed.
- **Analyzer:** thrust (Sable-scaled when on a ship) + direction, "Not on a ship: no thrust is applied", airflow, load N·m/kW, blade fatigue %.
- **Client sync:** RPM only (on start/stop at once, else > 2 % / 10 RPM change, max every 4 ticks); `getBladeAngle(partialTick)` for the user's future renderer. No renderer/animation yet; model is still the placeholder cube.
- **Starting note:** the electric starter can crank the I4 with one propeller attached (unit test), but **not with four** (`START_FAILED`, inertia) → start first, then couple (clutch).

### Results (2026-12-02)

| Check | Result |
|---|---|
| `compileJava` (online once to resolve Sable/Modrinth deps, then `--offline`) | passed |
| `test --offline` | **71/71** (new: `PropellerMathTest` 5, `PropellerDrivetrainTest` 2) |
| `runData --offline` | passed, no generated-file changes |
| `build --offline` | passed |
| `runGameTestServer` (with Sable 2.0.6 + Aeronautics 1.3.3 loaded) | **36/36** (new `PropellerGameTests` 5: ground propeller loads the engine and signs its thrust; fatigue replacement with mount, no drops, engine unloaded; **real Sable assembly** of a running engine with 4 propellers — engine stays formed and RUNNING with RPM/temperature kept, propellers registered as Sable actors, no stale network at old positions — then in free air: pull → **+4.60 blocks in 10 ticks (v_y +10.8 m/s)**, push → **−5.82 blocks (v_y −14.9 m/s; free fall alone ≈ −1.4)**; rotated (180°) disassembly keeps the engine formed with rotated `formed` values) |
| `runClient --offline` | **Client launched with Sable + Aeronautics to resource load** (sound engine, 2048x1024 block atlas), no ERROR lines; closed by Claude. No world opened. |
| In-game ship test by a player | **Not done** — GameTests used Sable's API directly, not Aeronautics' Physics Assembler block. |

Known limitations: thrust acts at the block centre (single point, no disk area); no propeller visuals/animation (user-authored later); value box icons are Create's up/down "priority" arrows; GameTest physics run at random coordinates ~10⁷ (ship from the ground just tips, so the test lifts it into free air first).

## Stage 7 summary (drivetrain control and ports, `prompts/new/07`) — 2026-12-03

Ponder (task 12) was done by the user: entry points are `client/ImmersiveEnginesClient` (`@Mod(dist = CLIENT)`, `PonderIndex.addPlugin(new IEPonderPlugin())` in client setup), `compat/ponder/IEPonderPlugin`, `IEPonderScenes` (scene on the I4 controller), `IEPonderTags` (tag `immersive_engines:engine`), `compat/ponder/scenes/EngineScenes`; structure NBTs in `assets/<modid>/ponder/`. Claude authored no scenes.

### Gearboxes (`simulation/gearbox/` pure + unit-tested, `block/entity/GearboxControllerBlockEntity`)
- **Mechanical** 3×3×5, **Advanced (CVT)** 3×3×3 (Stage 7 used a `gearbox_casing` block — replaced in 7.1 by Andesite Casing + Engine Ports, see 7.1). The controller is in the middle of a long side face; input = centre of the end face on the controller's left, output = on its right (`IEMultiblocks.gearboxInput/Output`). Uses the same multiblock framework; casings get `PIECE` body/input/output.
- **Drivetrain integration:** the controller is a hub node linked 1:1 to the input/output casing nodes; the **ratio is the output port's speed factor** (`LevelTopologyView.gearboxConnection`). The hub is a `RotatingMember` at input speed (0.05 kg·m², spin loss). A ratio change calls `invalidate(controller)`; the rebuilt network starts at the momentum-conserving common speed (synchroniser-like: a shift can cost kinetic energy, never creates it). CVT changes are rate-limited (every 5 ticks, deadband 0.5 %) to bound rebuilds.
- **Convention:** r = n_out / n_in; τ_out = (τ_in − τ_loss)/r; P_out = P_in − P_loss. Loss = per meshing stage 0.5 N·m + 0.15 N·m/1000 RPM on the input (≈ 1.2 % of the I4 at full load). It is **load-independent** (the rigid-group solver does not know which members are downstream), documented in `GearboxMath`.
- **Compound selection:** 2 stages × {16:48, 20:40, 24:36, 28:35, direct, 35:28, 36:24, 40:20, 48:16} → distinct products 1/9..9. The best ratio is chosen in log space, with ties going to fewer meshes (1:1 = both stages locked, lossless). Hysteresis 0.04 (log) and 20-tick dwell. Below 50 input RPM nothing shifts. Target 0 → lowest ratio (never disconnects). Unreachable target → saturates and the GUI/analyzer shows "out of range".
- **CVT:** 0.25..4, steps ≤ 0.08 (log) every 5 ticks; one meshing stage of loss (same as mechanical's single stage); its only penalty is the recipe.
- GUI (`GearboxMenu`/`GearboxScreen`): target field + Apply/Enter (button id = value, server clamps), ratio, stages, input/output RPM, loss. Analyzer lines. Face speed shown by the analyzer now includes the port's speed factor.

### Engine telemetry and redstone
- Engine controller GUI has two pages (Control / Telemetry): running time, successful starts, gasoline burnt, specific fuel use, drivetrain status/size, port counts, redstone signals, structure state. Persisted in NBT `Telemetry`. No manager item.
- **Port modes** (right-click = next group, sneak + right-click = sub-mode): power, fuel, energy, **redstone control** (start/stop, throttle), **redstone output** (running, RPM, load, temperature, fuel). Saved blockstate names unchanged for old modes.
- Start/stop: **edge-triggered** on the strongest start/stop signal (rising = start, falling = stop; steady = nothing, so no retry spam). The baseline is saved, so reloading does not fire. Throttle: **level-based** signal/15; while a throttle port is formed, GUI/computer throttle commands are refused (GUI buttons greyed).
- Outputs: recomputed every 4 ticks, written only on change. A `POWER`-only change skips network invalidation and structure re-checks (`EnginePortBlock.isStructuralChange`), so there is no notification loop. Mappings: see `EnginePortMode`/`EngineRedstone`.

### Config (`config/IEConfig`, COMMON, `config/immersive_engines-common.toml`)
- `recipes.*`: `drivetrainAnalyzer`, `gearboxCasing`, `mechanicalGearbox`, `advancedGearbox` (default true). Applied via the recipe condition `immersive_engines:recipe_enabled` at datapack (re)load (`/reload` after changing).
- `validation.periodicNetworkValidation` (true) / `networkValidationIntervalTicks` (100); `periodicStructureValidation` (true) / `structureValidationIntervalTicks` (20). Disabling only removes the periodic backstop. Event-driven invalidation and recovery retries of frozen/unavailable networks and structures always stay active.

### Other
- **Recipes** (first time the mod has any; FIRST-PASS balance, Create ingredients): analyzer, gearbox casing ×4, mechanical gearbox (cogwheels + Create gearbox), advanced gearbox (precision mechanisms + electron tubes + brass casing).
- **Gasoline tag:** fuel acceptance already checks the tag `IETags.Fluids.GASOLINE`. A second tagged fluid (flowing gasoline) is GameTested.
- **I4 item removed** (`simple_4_stroke_i4_gasoline_engine` item, its model and texture). Migration: old stacks of that item in existing worlds become air on load (vanilla behaviour for missing item IDs); no blocks are affected. The multiblock id of the same name is unchanged.
- **Registration classes renamed** to `IEBlocks`, `IEItems`, `IEBlockEntities`, … (commit `d7db260`); registry IDs unchanged.
- **ComputerCraft (optional):** CC: Tweaked **1.122.0** (`cc.tweaked:cc-tweaked-1.21.1-core-api`/`-forge-api` compileOnly from `maven.squiddev.cc`; full mod as dev `localRuntime`, disable with `-Pie_cc_runtime=false`). `compat/computercraft/` only, registered via `PeripheralCapability.get()` only if `ModList.isLoaded("computercraft")`; `computercraft` is an `optional` dependency in mods.toml. Peripherals: `ie_engine` (isFormed, getState, getNotice, getRpm, get/setThrottle, start → true or false + reason, stop, getTemperature, getFuel, getFuelCapacity, getEnergy, getLoad, getPower) and `ie_gearbox` (getKind, isFormed, get/setTargetRpm, getRatio, getInputRpm, getOutputRpm, getLoss). All `mainThread = true`.
- Placeholder art (TEMPORARY): controller fronts are copies (I4 controller / converter front), sides use Create's andesite casing texture; the formed gearbox keeps the normal block looks.

### Results (2026-12-03)

| Check | Result |
|---|---|
| `compileJava --offline` | passed (CC API downloaded once with user approval) |
| `runData --offline` | passed: 4 recipes (+ advancements) with the config condition, gearbox blockstates/models/loot, stale I4 item model removed |
| `test --offline` / `build --offline` | **85/85**, build passed (new: `GearboxMathTest` 10 incl. solver power balance, `EngineRedstoneTest` 3, topology ratio-port test) |
| `runGameTestServer --offline` (CC loaded) | **45/45** (new `DrivetrainControlGameTests` 9: mechanical reduction to target with output = ratio × input and loss > 0; CVT within 3 % of target; casing break unforms; redstone start edge / no restart on steady signal; redstone throttle owns throttle; running output = 15 then 0, engine stays formed; recipes loaded; flowing gasoline accepted; `ie_engine` peripheral present) |
| `runGameTestServer --offline -Pie_cc_runtime=false` | **45/45**, CC not in the mod list → mod loads without CC |
| Client launched | **No** (not run this stage) |
| In-game | **Not verified** by Claude: GUIs, port cycling, gearbox models, recipes in JEI/crafting, CC on a real computer |

Not tested automatically: disabling the periodic validation toggles (logic in `StructureCheckSchedule`/`HighSpeedNetworkManager.isDue`; event-driven paths covered by existing tests).

## Stage 7.1 (user feedback round, 2026-12-03)

User report after testing Stage 7: (1) the gearbox couples both sides, so a fast propeller keeps the engine turning and it takes very long to stop; (2) RPM, at least the propeller's, drops very slowly; (3) no new blocks — build gearboxes from Andesite Casings and Engine Ports; (4) connecting the propeller kills the engine instantly; (5) the CVT first jumps ~2000 RPM over the setting and damages the propeller.

Causes found and changes:
- **(1)(4)(5) Rigid gearbox.** Stage 7 put the ratio into the rigid network (port speed factor). A ratio change rebuilt the network with momentum sync, which forced the engine to the propeller's speed. A connection was a rigid momentum share (engine 0.3 kg·m² vs propeller 0.8 → the engine dropped below stall). The CVT moved towards target/idle at idle, so full throttle overshot. **Now:** input and output are **separate networks** joined by a **built-in centrifugal clutch with freewheel and overspeed guard** (`simulation/gearbox/ClutchCoupling`, `GearboxMath.couplingTorqueOutNm`):
  - The clutch torque is computed once per tick before stepping: the lock torque comes from the estimated other torques plus half the slip, limited by the capacity (0 below 1000 input RPM, 250 N·m at 2500+).
  - It is 0 when the output overruns (freewheel) or exceeds 1.2 × target. Target 0 = neutral.
  - Members: the controller (input side: inertia, spin loss, clutch reaction) and the **output Engine Port position** (output side; resolved by `LevelTopologyView.memberHost`). The manager now looks members up through the view and gained `effectiveInertiaAt`.
  - Ratio changes no longer touch the topology. The CVT updates every tick (step ≤ 0.05 log).
  - GUI/analyzer show the clutch state (open/freewheeling, slipping, engaged) and gear + slip loss.
- **(2) Propeller coast-down.** Aerodynamic drag ∝ n² nearly vanishes at low speed (≈ 7 min to stop). Added **4 N·m bearing friction** and reduced the rotor inertia **0.8 → 0.4 kg·m²**: it coasts from 5000 RPM to rest in ≈ 14 s and from 1000 RPM in ≈ 8 s. The engine's own coast-down (≈ 12 s from full speed, user-set earlier) is unchanged.
- **(3) No new blocks.** `gearbox_casing` block, texture, models, loot, recipe and config key removed. Gearbox = controller + Create **Andesite Casing** + 2 **Engine Ports** (power mode) at the end-face centres.
  - Engine Port gained `piece` (0 engine look, 1 = plain port when formed into a gearbox). Its owner can be an engine or a gearbox.
  - Andesite Casings have no formed state or change callback, so a gearbox re-checks its structure every 20 ticks **even if `periodicStructureValidation` is false** (`StructureCheckSchedule.alwaysPeriodic`). Breaking a casing unforms within ≤ 1 s. Two gearboxes could share casings (not detectable without a formed state).
  - Datagen now passes `--existing-mod create` (the controller model uses Create's andesite casing texture).
- A direct rigid shaft between a running engine and a stopped propeller is still a momentum share. With the lighter rotor the I4 at 2000 RPM drops to ≈ 860 RPM instead of ≈ 550, but it can still stall. Use a gearbox (its clutch takes the load up gradually) or a clutch.

Results (2026-12-03): `build --offline` incl. **90/90** unit tests (new `GearboxMathTest` clutch tests: capacity, freewheel, guard/neutral, locked power balance in two coupled groups, slip take-up instead of momentum drop, freewheel coast); `runData --offline` passed; `runGameTestServer --offline` **47/47** with CC and **47/47** with `-Pie_cc_runtime=false` (new/changed: clutch open at idle + freewheel after engine stop; CVT does not overshoot on full throttle; andesite casing break unforms via periodic check; propeller tests use the new friction). Client **not launched**; not seen in-game.

## Stage 8 summary (immersion and failures, `prompts/new/08`) — 2026-12-04

### Audit (before changes)
Already present: the temperature model (C·dT/dt = k_heat·P − k_cool·ΔT), overheat FAULTED at 120 °C with restart below 90 °C, stall, out of fuel, start failure / no energy. Overspeed: the propeller owns its fatigue (SAFE_RPM 6000). The automatic clutch only trips; gearbox and axis SAFE_RPM are diagnostics only. **No duplicate damage**, and the new engine overspeed wear belongs to the engine alone.

### Maintenance (`simulation/engine/EngineMaintenance`, pure, unit-tested; formulas in its Javadoc and SPEC §9.1)
- Condition and oil life, both 0..1, saved in the BE NBT (`Condition`, `OilLife`; old saves load as 1.0) and in `EngineController.Snapshot` (an 8-arg compatibility constructor was kept).
- Wear and oil use only while the crank turns. Full load ≈ 2.5 %/h condition (≈ 40 h of life) and ≈ 25 %/h oil (≈ 4 h per fill). Wear is up to 6× with oil < 20 % and +20 %/K above 110 °C; overspeed costs 1 %/s per 10 % over the redline; an overheat shutdown costs 5 % once. **FIRST-PASS balance.**
- Effects: torque × (0.75 … 1), full down to 50 %. Friction × up to 2 (× 1.3 more with empty oil) heats the engine and slows cranking, which can make the start fail. 0 % = **SEIZED** (new `EngineNotice.SEIZED`): faulted, crank friction × 15, no start below 10 %.
- Cooling at rest is 60 % of the running rate (`STOPPED_COOLING_FRACTION`). Ambient stays a fixed 20 °C (no biome lookup, because sub-level positions are unreliable).

### Service
- `MaintenanceHatchBlock` (new class, **same block id**): when it is formed into an engine, right-click with **Engine Oil** (oil = 100 %, returns a glass bottle) or an **Engine Repair Kit** (+25 % condition). Both need the engine stopped; a repair also needs ≤ 60 °C. Refused actions keep the item and show the reason. An empty hand shows a report (condition, oil, temperature, hours, advice). A loose hatch says "Assemble the engine first".
- Items `engine_oil`, `engine_repair_kit` (`item/custom/EngineServiceItem`, shift tooltip). **Textures are TEMPORARY** (generated placeholders). Recipes (FIRST-PASS): oil = glass bottle + 2 dried kelp + coal/charcoal (shapeless); kit = `SNS/ACA` (S Create iron sheet, N iron nugget, A andesite alloy, C cogwheel). Config toggles `recipes.engineOil` / `recipes.engineRepairKit`.
- GUI: telemetry rows "Engine condition" and "Oil life". The control page shows a worn / oil-due warning when there is no notice. CC peripheral (optional): `getCondition()`, `getOilLife()` in percent.

### Sound (`sound/IESounds`, `client/sound/EngineSounds`, `client/sound/EngineLoopSound`, `assets/<modid>/sounds.json`)
- **Server:** one-shots on state transitions in `afterDrivetrainStep`: cranking → running = catch, → stopping = shutdown, → stalled = stall, → faulted = overheat or seize. Also a stall when the structure breaks while running, and service sounds. Played once per transition, never every tick.
- **Client:** one set of 5 looping `AbstractTickableSoundInstance` layers per engine, created when the engine becomes audible and reused while it runs (no per-tick restarts). The layers are starter; low / mid / high firing layers recorded at 800 / 2400 / 4800 RPM, crossfaded equal-power in log RPM (1150–1550 and 3400–4600), pitch = rpm/base clamped 0.5–2, volume from the synced load; and a coast layer. Load is synced in the BE update tag (`SyncLoad`, 0.08 steps). Loops stop after 40 silent ticks, on BE removal or unload (`setRemoved`), on a level change, or beyond 56 blocks.
- **Sound files are synthesized** by `tools/sounds/SoundSynth.java` (dev tool, not in the jar). It models I4 firing pulses in order 1-3-4-2, exhaust pipe resonances, a muffler, valve ticks and intake noise. Loops are rendered periodically, so the seams are click-free (checked). Run `java tools/sounds/SoundSynth.java <outdir>`: deterministic, 48 kHz mono WAV.
- **OGG files (2026-12-04):** encoded with OggEnc 2.88 (libvorbis 1.3.7, `-q 6`, user-supplied `oggenc2.exe`, not part of the repo) into `assets/<modid>/sounds/engine/*.ogg` and `sounds/service/*.ogg` (12 files, ≈ 340 KB). Client relaunched: no missing-sound warnings, sound engine started. Minecraft decodes sounds when they first play, so playback itself is **not verified**. To change a sound: edit SoundSynth, run `java tools/sounds/SoundSynth.java build/sounds-wav`, then `oggenc2 -q 6` each WAV into the same paths.

### Results (2026-12-04)

| Check | Result |
|---|---|
| `runData --offline` | passed: item models and recipes (+ advancements) for oil and repair kit |
| `test --offline` / `build --offline` | **104/104**, build passed (new `EngineMaintenanceTest` 13: rates, oil and heat factors, overspeed, condition effects, clamping, seize → repair → start, service rules, one-time overheat damage, worn engine weaker and hotter, cooling at rest, snapshot persistence) |
| `runGameTestServer --offline` (CC) | **53/53** (new `MaintenanceGameTests` 4: kit + oil through the real hatch with consumption and bottle return, refused while running, loose hatch does nothing, NBT save/load of condition/oil). The dedicated server loads without client classes. |
| `runGameTestServer --offline -Pie_cc_runtime=false` | **53/53** |
| `runClient --offline` | First launch **crashed during mod loading** (Create/Registrate "unused register callbacks" → `neoforge:swim_speed` unbound). The same crash is in two crash reports from 2026-12-03, before Stage 8, and most launches succeed, so it is an intermittent race in Create's parallel registration, not this stage. **Second launch reached "Sound engine started" and texture atlas creation**; the only mod warnings were the expected missing `.ogg` files. Title screen and world **not** checked by Claude. |
| In-game | **Not verified**: service, GUI rows, audio (needs the OGGs), seize behaviour. |

### Manual test checklist (Stage 8)
1. **Start:** fuel + energy, start → a starter whine, then the "catch" one-shot, then idle loop (needs OGGs). Telemetry shows Engine condition 100 %, Oil life 100 %.
2. **Load:** full throttle into a propeller/dynamometer → the sound rises smoothly through the layers with no audible restarts. Oil life drops slowly (≈ 0.4 %/min at full load).
3. **Overheat:** hold full load until 120 °C → overheat sound, FAULTED, condition −5 %. Restart refused until < 90 °C.
4. **Service:** right-click the hatch with Oil while running → "Stop the engine first", item kept. Stop it and use Oil → oil 100 %, bottle returned. Use a Repair Kit hot (> 60 °C) → "Too hot". Cool and use it → +25 %. Empty hand → report.
5. **Seize:** (e.g. via CC/NBT set condition low) drive over the redline → seize sound, notice "Seized", the crank stops hard, start refused. Repair → starts again.
6. **Stall / shutdown:** stop → shutdown one-shot, the coast layer fades. Overload at idle → stall sound. Break a block while running → stall sound, the loops end.
7. **Audio cleanup:** walk > 56 blocks away, change dimension, unload the chunk, or break the controller → no lingering loops. Two engines run independently.
8. **Clutches / propeller:** overspeeding a propeller still damages only the propeller. An automatic clutch trip causes no engine damage. Gearboxes unchanged.
9. **Save/reload:** wear an engine (condition/oil < 100 %), reload the world → same values.

## Stage 8.1 (user feedback round, 2026-12-04)

User report: "High-speed network built" log spam with nothing placed. The starter was too loud and unrealistic, all engine sounds should be quieter, the distance fade was too abrupt (full volume right inside the radius), and the failed-start "bonk" was too loud. Reference: realenginesimulator.com (firing-event synthesis, no recordings). The user chose live synthesis and asked to keep the sample infrastructure for now.

- **Live engine audio (default):** `simulation/audio/InlineFourSynth` (pure Java, unit-tested), the client stream `client/sound/EngineSynthStream` (`AudioStream`, 44.1 kHz mono, 75 ms chunks → ≈ 0.2–0.3 s latency), and `client/sound/EngineSynthSound` (streamed tickable sound with `getStream` overridden; sounds.json `engine_live` uses `"stream": true` and a silent stand-in file `engine/live.ogg`).
  - The model: crank angle with compression-stroke speed dips (strong while cranking), I4 firing order 1-3-4-2, load-scaled blowdown pulses lasting 120° of crank with turbulence noise, weak compression puffs without combustion, per-cylinder spread and cycle jitter, and header/tail-pipe comb resonators. Then a muffler low-pass, a chamber resonance, DC removal, intake hiss, quiet valve ticks and the starter motor (hum, pinion mesh, brushes), finished with tanh saturation.
  - Offline levels: cranking ≈ −27 dBFS, idle ≈ −26, cruise 3000 ≈ −17, full 5500 ≈ −11, peak ≤ −6 dBFS. The dev render is `build/synth-drive-cycle.wav` (not committed).
  - A starved stream (game stall > ≈ 0.3 s) is restarted after a 10-tick grace.
- **Client config** `config/immersive_engines-client.toml` (`IEClientConfig`, CLIENT): `audio.engineAudio` = `LIVE` | `SAMPLES` (the old loops are kept and work as before), `audio.engineVolume` 0–1 (default 0.7).
- **Distance fade:** both modes use attenuation `NONE` plus our own gain: 1 up to 3 blocks, then (1 − u)^2.5 to 0 at 48 blocks (≈ −15 dB at half range). OpenAL still pans.
- **One-shots:** the server now plays only overheat/seize (volume 0.7, ranges 24/32) and service. Catch / shutdown / stall are client-side and played only in SAMPLES mode (the live synth makes them itself). Running → stalled stalls; **a failed start (cranking → stalled) makes no sound**. The stall sound on structure loss was removed. The sample starter volume went from 0.55 to 0.3.
- **Log spam:** `HighSpeedNetworkManager.build` logs at DEBUG only when a network really changed. Periodic re-checks (every 100 ticks per network by default; retries of frozen networks every few ticks) that find the same nodes, members and status, and lookups of positions that are not drivetrain parts, now log at TRACE.

Results: `build --offline` incl. **108/108** unit tests (new `InlineFourSynthTest` 4: silence at rest, loudness order with starter ≤ 1.5× idle and headroom, determinism, decay after shutdown). `runGameTestServer --offline` **53/53** with CC and **53/53** without (the dedicated server does not load the client sound classes). `runClient --offline`: loaded resources with no warnings from this mod and created the client config. **Not heard by Claude**; in-game sound is unverified.

## Stage 8.2 (user requests, 2026-12-05)

- **Creative Energy Source model:** the user's hand-written `models/block/creative_energy_source.json` (Create creative casing + `creative_energy_source_icon` overlay, cutout) is now used; datagen references it with `getExistingFile` instead of generating a `cube_all` (the stale generated model was deleted; it caused a duplicate-resource `processResources` failure).
- **High-Speed Clutch redstone control:** new blockstate property `mode` = `manual` (default) | `redstone` (`ClutchControlMode`). Sneak + right-click (empty hand) switches mode. Manual: right-click toggles. Redstone: no signal = engaged, any signal (power > 0) = disengaged; right-click only shows "Controlled by redstone". Switching to redstone applies the current signal immediately. Automatic Clutch unchanged.
- Results: `runData --offline` passed; `build --offline` passed, **108/108** unit tests; `runGameTestServer --offline` **54/54** (new `redstoneClutchFollowsSignal`). Not seen in-game by Claude.

## Stage 9 summary (Flywheel moving-part renderer, `prompts/new/09`) — 2026-12-05

**Decision: migrate (prototype done, default on).** The existing moving-part table maps 1:1 onto Flywheel 1.0.6; the BER stays as the fallback. No new dependency (Flywheel is already compileOnly API + runtime, and ships inside Create, a required mod).

### Verified API (from the cached `flywheel-neoforge(-api)-1.21.1-1.0.6-sources.jar`, not later versions)
- `AbstractBlockEntityVisual<T>` + `SimpleDynamicVisual#beginFrame(DynamicVisual.Context)` (`partialTick()`, `limiter()`); `InstanceTypes.TRANSFORMED` → `TransformedInstance#setTransform(PoseStack)/setVisible/setChanged/delete`; `Models.partial(PartialModel.of(rl))`; `SimpleBlockEntityVisualizer.builder(type).factory(..).skipVanillaRender(..).apply()`; `LightUpdatedVisual#updateLight` + `setSectionCollector`; `collectCrumblingInstances`.
- Same pattern as Create 6.0.10's `SteamEngineVisual` (crank-angle-driven transformed partials) and our converter's `OrientedRotatingVisual` registration.
- **Lifecycle:** the visual is created when the BE's chunk section is compiled (`SectionCompilerMixin` → `VisualizationHelper.tryAddBlockEntity`), which is also where `skipVanillaRender` is decided. `beginFrame` may run on worker threads, never during a level tick. Visuals are recreated on renderer/resource reload; `PartialModel` uses `ModelResourceLocation.standalone`, the same key `EngineFlywheelApi.registerAdditional` already registers, so baked models resolve after reload.
- **Fallback:** `VisualizationManagerImpl.supportsVisualization` is false when the backend is off, for server levels and for non-client levels → `VisualizationManager.get` is null → the BE stays in the vanilla list and `EngineAnimationRenderer` draws the parts. Config `render.flywheelMovingParts=false` (client, restart) skips registering the visualizer at all.
- **Dedicated server:** all Flywheel references are in `client/render` classes reached only from `IEClientEvents` (`Dist.CLIENT`) via `FMLClientSetupEvent#enqueueWork`.

### Files
- `client/render/MovingPartTransform` — the single transform (slot offset, facing yaw, pivot rotation) used by **both** paths, so they cannot drift. Animation data (`EngineFlywheelApi`) unchanged.
- `client/render/EngineMovingPartsVisual` — one `TransformedInstance` per table part; reads the live blockstate each frame (hides instances when unformed); per-part flat light from each part's slot; light sections of every part slot; distance-limited updates far away.
- `client/render/EngineVisuals` — registration (+ config switch). `EngineAnimationRenderer` now delegates to `MovingPartTransform`.
- `config/IEClientConfig` — `render.flywheelMovingParts` (default true).

### Differences vs. BER (known)
- Flywheel lighting = flat packed light per instance + its own diffuse shading; the BER used per-part light + entity-style shading. Expect a slightly different shade, not smooth AO in either.
- Light sections are taken from the facing at creation; a controller that changes facing while loaded relights correctly but may miss light updates from a newly covered section until the chunk is rebuilt (formed engines cannot rotate in practice).

### Results (2026-12-05)
- `build --offline` passed, **112/112** unit tests (new `MovingPartTransformTest` 4: angle formula, pivot fixed for all facings, slot centre for all facings, north = pure translation).
- `runGameTestServer --offline` **54/54** (dedicated server; no Flywheel/client class loading errors).
- `runClient --offline`: reached resource load (sound engine started, block atlas built); no errors/warnings from this mod (client config auto-corrected with the new key). **No world was entered: the pulley rendered by Flywheel was not seen by Claude.**

### Manual test (user)
1. Form an I4, start it: the crank pulley turns as before (same position, pivot, speed).
2. Video Settings → Flywheel backend `Off` (or `/flywheel backend off`): pulley still turns (BER fallback). Switch back to instancing/indirect: still turns, no doubled pulley.
3. Break a casing (unform): pulley disappears; re-form: it reappears. Mine the controller: block-break cracks appear on the pulley.
4. F3+T (resource reload): pulley still renders.
5. Optional: `render.flywheelMovingParts=false` in the client config, restart: BER only.

### Engine vibration (user idea, not implemented)
The engine body is chunk geometry (Stage 2.2), so it cannot be shaken cheaply; shaking only the pulley would just look detached. With Flywheel the cost of a per-frame jitter matrix is negligible, but only once the body itself is instanced — that is Stage 10's block-independent rendering question. Cheap alternatives that need a user decision: a tiny camera shake near running engines, or idle-vibration particles.

### Follow-up scope
New moving parts (pistons, cams, belts) need only table entries (or a `MovingPart` extension for non-rotary motion, implemented once in `MovingPartTransform`). Remove the BER only if the fallback is ever judged unnecessary (not recommended: backend "off" exists).

## Stage 10 summary (block-independent multiblock rendering feasibility, `prompts/new/10`) — 2026-12-05

**Recommendation: keep the current per-component chunk rendering (no migration). The unified render stays an opt-in experiment (`render.unifiedEnginePrototype`, client, default false).** Migrate later only if the user values whole-body motion (vibration) more than breaking cracks and smooth lighting, and only after the crack gap is solved.

### Mechanisms checked (exact versions)
- **Current (Stage 2.2):** every member block's `formed=<facing>` blockstate selects its piece model → normal chunk geometry. No client code.
- **Unified visual (prototype):** member blocks keep everything except `getRenderShape` → INVISIBLE (only while the prototype is active); the controller's Flywheel 1.0.6 visual (Stage 9) draws each member's own baked blockstate model (`BakedModelBuilder(BlockModelShaper#getBlockModel(state))`, cached per state with `RendererReloadCache`) at its slot, plus a shared vibration offset.
- **Rejected without prototype:** a BER drawing the whole engine (tried in 2.1, replaced in 2.2: per-frame cost, no AO, no cracks, no fallback benefit); a single proxy block entity owning the structure (does not survive partial moves; the controller BE already plays this role and Stage 6 showed Sable moves BEs by save/load).
- **Evidence:** `BlockRenderDispatcher#renderBreakingTexture` draws cracks only for `RenderShape.MODEL` (MC 1.21.1 sources); Flywheel collects crumbling instances only for the visual at the broken block entity's position; Flywheel's `BakedModelBufferer` also skips non-MODEL states (so `Models.block` cannot be used for hidden blocks); `BlockStateBase#getRenderShape` is not cached; `BackendManagerImpl` re-chooses the backend in `allChanged`, which also recompiles chunks. **Sable 2.0.6 (runtime jar, bytecode):** Flywheel compat mixins (`BlockEntityStorageMixin` with per-sub-level embeddings, `AbstractBlockEntityVisualMixin` redirecting `relight`'s light lookup, `tryAddFlywheelVisual` for sub-level BEs) → block-entity visuals are embedded in moving sub-levels. The prototype relights through the visual's own `relight(...)` so that redirect applies.

### Comparison

| Aspect | Current chunk pieces | Unified Flywheel body (prototype) |
|---|---|---|
| Rendering | Static chunk mesh, no per-frame work | Instanced; whole engine can move (vibration) |
| Lighting | Vanilla smooth light + AO | Flat light per block (Flywheel per-instance light) — visibly worse |
| Breaking cracks | All blocks | **Controller only** (regression; fix needs a custom crack overlay/mixin) |
| Selection outline / collision | Real block shapes | Unchanged (GameTest) |
| Jade / pick block / drops / hardness | Real blocks | Unchanged (GameTest; Jade not installed, identity checked) |
| Break → unform | Yes | Unchanged (GameTest) |
| Chunk unload | Each block renders itself | Controller chunk unloaded on the client while a member chunk is loaded → that member is **invisible** (render-distance edge). Unloaded members are skipped, never ghosted. |
| Save / reload | Blockstate only | Unchanged; the prototype saves nothing |
| Multiplayer | Synced blockstates | Same; purely client-side, per-client setting, no packets |
| Sable sub-level | Verified (Stage 6 GameTests, client not seen) | Server side identical; client relies on Sable's Flywheel embedding — **not tested in a running client** |
| Flywheel backend off | n/a | Hook disabled (`BackendManager.isBackendOn()`), chunk pieces come back after the backend switch's chunk rebuild |
| Cost | None per frame | ~24 instance matrices per engine per frame (distance-limited), ≤ 24 block-state reads per engine per tick |
| Art authoring | One model per piece (by block type) | Same models; a single unified model would be possible later |

### Prototype (reversible, off by default)
- `multiblock/FormedRenderHook` (common): `renderShape(state, normal)`; the predicate stays `false` unless client code installs one. Used by `MultiblockPartBlock`, `HorizontalMultiblockPartBlock`, `EngineControllerBlock#getRenderShape`. Dedicated server: never installed.
- `client/render/UnifiedEngineBody`: hides only formed I4 blocks (controller + I4 members, not Engine Ports formed into a gearbox), only with the config on and a live backend; one instance per slot from the client block state each tick; deleted/swapped when a block changes or unloads.
- `client/render/EngineVibration` (pure): idle 0.010 blocks, +0.020 at full load, 0.012 while cranking, 0 otherwise; body and moving parts shake together. Only active with the prototype (shaking only the pulley would look detached).
- `EngineMovingPartsVisual` now also `SimpleTickableVisual`; light sections include the body slots.
- Known prototype limitations: block-state reads happen in Flywheel's tick plan (may be off-thread; reads only); integrated server shares the static hook (render shape only, which no server logic here uses).

### Results (2026-12-05)
- `build --offline` passed, **114/114** unit tests (new `EngineVibrationTest` 2).
- `runGameTestServer --offline` **55/55** (new `hiddenFormedBlocksStayRealBlocks`, own batch: render shape INVISIBLE while collision, outline, hardness, identity, drops and break-unform are unchanged; hook restored).
- `runClient --offline`: reached resource load, no errors from this mod. **No world entered; the prototype was not seen by Claude** and not tested on a Sable sub-level in a client.

### Manual test (user, optional)
1. Client config `render.unifiedEnginePrototype = true`, restart. Form an I4: it looks the same (flatter light); start it: the whole engine shakes slightly, more under load.
2. Mine a cylinder: compare cracks (none on non-controller parts — expected regression); it drops, the engine unforms and blocks show their normal models.
3. Flywheel backend off: engine still visible (chunk pieces). Back on: drawn by the visual again.
4. Optional: assemble it on an Aeronautics ship and look for missing/misplaced pieces.
5. Set it back to `false` (default) afterwards if you dislike the regressions.

### Follow-up scope if migrating later
Crack overlay for hidden members (mixin or custom destruction-progress renderer, medium risk); smoother light (Flywheel `ShaderLightVisual`, medium); keeping members visible when only the controller chunk is unloaded (needs per-member fallback, hard). Estimate: a full stage, mostly client rendering with no automated proof.

## Stage 10.1 (user feedback round, 2026-12-05)

- **Vibration removed** (user: blurry at real speeds, causes dizziness): `EngineVibration` + test deleted; the opt-in unified body (`render.unifiedEnginePrototype`, off) still exists without it and now has no benefit over chunk rendering — candidate for deletion.
- **Data-driven formed hitboxes** (`multiblock/FormedShapeData` pure + unit-tested, `multiblock/FormedShapes` cache): optional file per block type `src/main/resources/data/immersive_engines/formed_shapes/<block>.json` with `"default"` and/or `"pieces": {"<piece>": …}`; a shape is `"boxes": [[x1,y1,z1,x2,y2,z2], …]` (pixels) or `"model": "<model id>"` (element from/to boxes of that model, parents followed, element rotations ignored). Authored facing NORTH like the formed models, rotated like blockstate `y`; clamped to 0–16; no file/no matching shape = full cube; unformed blocks never change. Read from the mod jar (classpath), so server and clients match; not datapack-overridable. Malformed file → logged error, full cubes. Used by `getShape` (outline; collision derives from it) of `MultiblockPartBlock` (if `usesFormedAppearance`), `HorizontalMultiblockPartBlock`, `EngineControllerBlock`, `GearboxControllerBlock`.
  - Shipped: all I4 blocks point at their current formed piece models (controller → front_cover, cylinder, cylinder_head, fuel_tank, hatch → rear_cover, casing → side_casing / piece 1 lower_casing, engine port piece 0 → side_port; gearbox port pieces stay cubes). **Gameplay change:** formed I4 collision now follows the placeholder art (e.g. cylinder heads are 5 px tall).
- **Immersive Engineering approach (researched, 1.21.1 branch, 13 source/JSON files on GitHub):** one OBJ per multiblock, parsed by NeoForge's `neoforge:obj`, wrapped in IE's own `immersiveengineering:basic_split` geometry loader (`inner_model`, `split_parts` = cell offsets, `dynamic`) which cuts the quads into cells (external `malte0811.modelsplitter`); every formed IE block has a block entity that provides its cell via `ModelData` (`SUBMODEL_OFFSET`). IE hitboxes are hand-written Java per position (`ArcFurnaceShapes`, `if (pos.equals(...)) return Shapes.or(...)`), i.e. the big-switch style the user rejected.
  - Verified locally in NeoForge 21.1.265: `neoforge:obj` loader (`model`, `automatic_culling`, `shade_quads`, `flip_v`, `emissive_ambient`, `mtl_override`), `IGeometryLoader`, `ModelEvent.RegisterGeometryLoaders#register`.
  - **Assessment: possible and sensible, adapted.** Our parts have no block entity, so select the cell with a new `slot` blockstate property set at formation (rotation/mirroring and Sable assembly already carry blockstates, Stage 6) instead of IE's BE + ModelData. A small own geometry loader (`inner_model` + `part`) bakes the inner OBJ once and keeps the quads of one cell (centroid assignment, no clipping library). Everything stays chunk-rendered (smooth light, AO, cracks, Sable). OBJ is needed because JSON block models are limited to −16..32 and the engine is 3×3×6. Cost: one stage (loader + slot property + datagen + tests), medium-low risk; more block states (e.g. casing 5×4×24). Usable today without code: any formed piece model can already be an OBJ per piece (`"loader": "neoforge:obj"`), but then its hitbox needs `"boxes"` (the `"model"` source reads JSON elements only).
- Results: `build --offline` passed, **118/118** unit tests (new `FormedShapeDataTest` 6, incl. every shipped file loads; `EngineVibrationTest` removed); `runGameTestServer --offline` **56/56** (new `formedBlocksUseDataDrivenHitboxes`: unformed cube → formed cylinder outline and collision 3..13×1..15 px → released cube). Not seen in-game by Claude.

## Stage 10.2 (split-OBJ engine model, user request 2026-12-05)

- **Unified body prototype removed from the build, not deleted:** `UnifiedEngineBody` and `FormedRenderHook` moved to `archive/stage10-unified-engine-body/*.java.txt` (+ README there); `render.unifiedEnginePrototype` config, `getRenderShape` overrides and the `hiddenFormedBlocksStayRealBlocks` GameTest removed; `EngineMovingPartsVisual`/`EngineVisuals` back to their Stage 9 form.
- **Slot property:** `MultiblockFormation.SLOT` (`slot`, 0..15) only on blocks implementing the marker `multiblock/SlottedMultiblockPart` (controller excluded; Engine Casing, Cylinder (`EngineMemberBlock`), Cylinder Head, Fuel Tank, Maintenance Hatch). Set by `tryForm` from `MultiblockDefinition#slotOf(memberIndex, block)` = index among the layout members accepting that block type (declaration order); `memberForSlot` is the inverse; release/unformed = 0. Engine Ports and gearbox blocks have no slot (state count; ports keep per-mode piece models).
- **Split model loader** (client, `client/render/model/SplitCellGeometry` + `SplitCellBakedModel`, registered in `IEClientEvents#registerGeometryLoaders`): `{"loader": "<modid>:split_cell", "model": "<whole model>", "cell": [right, up, back]}`. Bakes the whole model unrotated once, keeps every quad whose centroid (pushed 0.001 inward along its face normal, `multiblock/SplitCells`, pure) lies in the cell, moves it into 0..1 and applies the blockstate rotation. All quads unculled; render type/particle/AO from the whole model. Own implementation, no IE code.
- **Whole engine model:** `assets/<modid>/models/block/formed/i4/engine.json` (hand-written, `neoforge:obj`, `automatic_culling: false`, texture variables casing/panel/tank/head/cylinder/plug/hatch) → `engine_placeholder.obj` + `.mtl` (**TEMPORARY**, generated by a scratch script from the old placeholder boxes, cylinders reaching 2 px into the lower casing, UVs clamped to 0..16 (unclamped UVs sampled neighbouring atlas sprites = the grey faces the user saw); an 8-sided cylinder/round tank/exhaust demo was tried and reverted (user: looks like over-realistic old mods, keep blocky Minecraft style); replace with real art, keep the file name or change `engine.json`). Model space: controller cell = 0..1 (block units), engine facing NORTH, back = +Z, engine right = −X, up = +Y. Faces are not clipped: split faces at block borders.
- **Datagen:** 24 cell models `models/block/formed/i4/cell/<x>_<y>_<z>.json` (m = minus; layout offset), blockstates `formed=<dir>,slot=<n>` → cell, rotated. Removed the 7 old per-type formed piece models (front_cover, fuel_tank, lower_casing, cylinder, cylinder_head, rear_cover, side_casing); kept `side_port` (Engine Port) and the moving pulley.
- **Hitboxes are hand-written boxes only** (user decision 2026-12-05, "custom, not adaptable"): the briefly added `"split"` (OBJ-derived) and the 10.1 `"model"` (JSON-element-derived) sources were removed; every `formed_shapes/*.json` lists `"boxes"` (current placeholder sizes). Art changes never change collision.
- **Known limitations:** `mirrorFormed`/mirroring does not swap slots (engine is not mirror-symmetric in data; fine while the layout is symmetric left/right); a face spanning cells is drawn by one block (vanishes if that block is broken — it unforms anyway); one render type per whole model; hitboxes must be updated by hand when the art changes a lot.
- **IE license check:** IE 1.21.1 `LICENSE` = "Blu's License of Common Sense": ideas/inspiration explicitly free; credit required when copying code; redistribution/monetising of IE code not allowed. We copied no code or assets (different design: blockstate slot + centroid assignment vs. IE's BE ModelData + polygon-clipping `modelsplitter`). Decision: credit for the idea added to `README.md` Attribution (courtesy, not an obligation).
- **Results (2026-12-05):** `compileJava --offline` passed; `runData --offline` passed (29 written, 7 stale removed); `build --offline` passed, **124/124** unit tests (new `SplitCellsTest` 4; after removing derived hitboxes **121/121**); `runGameTestServer --offline` **56/56** (new `formationAssignsSlotsForTheSplitModel`: every slotted member's slot maps back to its own position, hand-written side-casing hitbox 16×9×16 px, slot reset on release; existing cylinder hitbox test unchanged); `runClient --offline` reached resource load (sound engine started), **no ERROR lines and no model warnings** in the log. **No world entered: the split engine was not seen by Claude.**

### Manual test (user)
1. Form an I4 facing each of the 4 directions: it must look like before (same placeholder shapes/textures), no missing or doubled pieces, no pieces shifted by a block.
2. Smooth lighting/AO normal; mine a cylinder: breaking cracks on it; engine unforms, blocks show normal models.
3. Hitboxes: outlines are the hand-written boxes (e.g. head 5 px tall, side skirts 9 px).
4. Replace `engine_placeholder.obj` with an own Blockbench OBJ export (same model space, texture names via `#var` in the MTL or `engine.json`), F3+T: it appears split correctly; no grey faces.

## Stage 11 summary (gigantic propeller + rotor visuals, `prompts/new/11` + user requests) — 2026-12-06

User scope (overrides the prompt's "feasibility only"): spinning rotor on the existing large propeller (4-block radius); gigantic propeller with two attachable rotors (16 and 32 blocks radius), switchable by items in an inventory slot. User decisions during the stage: rotor art as plain **JSON** models (no OBJ); vertical placement via a **flag on the gigantic propeller's multiblock definition**, not a general rework of all multiblocks.

### Go/no-go (prompt questions)
- **3×3×3 chosen** over 3×3×4: the extra depth adds no function (the reduction gear is modelled, not built) and costs 9 more blocks. Controller in the centre of the **back** face, input = its back face (like the large propeller), 26 casings in front; rotor drawn 0.5 block in front of the cube. Six facings (lift rotor = UP).
- **32-block radius: GO as a visual + scaled force model; NOT a 32-block physical body.** Thrust is one server-side force at the controller centre on the rotor axis (same Sable actor path as Stage 6; same line of action as a disk force, so no wrong torque). No per-block simulation, no collision: blades pass through blocks/terrain/entities (documented limitation). Cost: one Flywheel instance per hub/blade segment (4 × 31 + 1 = 125 for the 32-block rotor), culled per instance with the transformed bounding sphere (verified in Flywheel 1.0.6 `instance/cull/transformed.glsl`), no server cost beyond the existing propeller.
- **Model** (`simulation/propeller/PropellerSpec`, pure, unit-tested): large propeller unchanged (now `PropellerSpec.LARGE`, `PropellerMath` delegates). Gigantic rotors scaled with T ∝ n²D⁴, Q ∝ n²D⁵, s = R/4, built-in hub reduction g = s^(5/3) (10.08:1 and 32:1) so the **input-side load equals the large propeller's** at every speed; thrust ×s^(2/3) (×2.52, ×4.0), airflow ÷s^(2/3) (Sable fades thrust as ship speed approaches airflow → big rotors lift heavy slow ships), input-side inertia 0.4·s^(2/3) (1.0 / 1.6 kg·m²), safe input 6000 RPM (hub gearbox). Gameplay calibration, not validated aerodynamics. Bare hub (no rotor or not formed): friction 2 N·m, 0.2 kg·m², no thrust.

### Implementation
- **Multiblock flag:** `MultiblockDefinition#allowsVertical` (only `IEMultiblocks.GIGANTIC_PROPELLER`); `FormedState` gained UP/DOWN; `StructureOrientation` vertical frame (back = −facing, up = NORTH, right = back × up; unit-tested); `MultiblockFormation.controllerFacing` reads HORIZONTAL_FACING or FACING; owner lookup tries 6 facings only for flagged definitions. Vertical layouts must be symmetric about the axis (Y-rotating a ship keeps UP/DOWN). Side effect: existing formed blocks have 2 extra (unused) `formed` values → more blockstates (e.g. Engine Casing 320 → 384); datagen regenerated.
- **Blocks/items:** `gigantic_propeller_controller` (`compat/sable/GiganticPropellerControllerBlock`, FacingBlock + FORMED, drive port on the back, works formed or not), `gigantic_propeller_casing` (`block/custom/GiganticPropellerCasingBlock`, stays a full cube), items `gigantic_rotor_16` / `gigantic_rotor_32` (`item/custom/GiganticRotorItem`, durability = blade fatigue, kept when removed; shatters at the limit, housing stays). Lang added by hand. TEMPORARY textures (copies/reuse of propeller textures).
- **Controller BE** (`compat/sable/GiganticPropellerBlockEntity`): `PropellerRotor` whose spec follows the mounted rotor (only while formed), one-slot `ItemStackHandler`, Sable `BlockEntityPropeller` + actor, analyzer lines, structure checks like the gearbox, client sync (RPM + rotor id). `Clearable`: Sable assembly clears the old copy (verified in `SubLevelAssemblyHelper` 2.0.6: save → `Clearable.tryClear` → remove with isMoving), and drops are skipped for moves → no rotor duplication (GameTest).
- **GUI** (`menu/GiganticPropellerMenu`, `client/screen/GiganticPropellerScreen`): rotor slot (locked while the input turns, server-checked), thrust-direction button (vanilla menu button), input/rotor RPM, applied thrust, status. Flat placeholder look.
- **Rotor visuals** (`client/render/rotor/`): `RotorModels` table (hub + one 1-block blade segment repeated outwards; JSON models in `assets/.../models/block/rotor/*.json`, hand-written, explicit 0..16 UVs), `RotorTransform` (shared), `RotorVisual` (Flywheel, rebuilt when the rotor kind changes), `RotorRenderer` (fallback BER, bounding box = rotor disk, view distance 256). `compat/sable/PropellerRotorHost` is the common hook (kind, facing, angle). Large propeller: always shows its 4-block rotor; displayed speed = real × 0.05, gigantic × 0.5 (strobing at real speed).

### Results (2026-12-06)
- `compileJava`, `build --offline`: passed, **128/128** unit tests (new `PropellerSpecTest` 6; `StructureOrientationTest`: vertical-rejection test replaced by 2 vertical-frame tests).
- `runData --offline`: passed (21 written: new blockstates/models/loot/item models, formed=up/down variants, tags).
- `runGameTestServer --offline`: **61/61** (new `GiganticPropellerGameTests` 5: forms facing UP + unforms on casing break; missing casing → Mismatch; I4 drives a 16-block rotor: **5181 RPM input, 514 RPM rotor, 8115 pN vs 3221 pN for the large propeller at that speed, 111 N·m = same load**, slot locked while turning, no thrust once a casing breaks; overspeed fatigue → item damage 500 at 50 %, rotor destroyed at 100 %, housing kept; **real Sable assembly** (engine → shafts → gearbox → gigantic propeller UP): rotor item moved with the controller, none dropped, actor registered, ship of 53 kpg (583 pN) rose **2.59 blocks in 10 ticks** (free fall −1.4) with raw 7220 pN scaled to 696 pN by Sable as the climb speed approached the rotor's ~12 m/s airflow).
- `runClient --offline`: client reached the title screen (sound engine started), no model/loading errors in the log (only unrelated vanilla goat-horn sound warnings). No world opened: rotors, GUI and placement **not seen in-game by Claude**.

### Known limitations / not verified
- Blades have no collision and pass through blocks; nothing checks clearance (32-block rotor on a small ship clips through it).
- Force at a single point (controller centre on the axis); rotor torque reaction on the ship not modelled (as for the large propeller).
- One flat light value for the whole rotor (from the block at the rotor centre).
- Rotor visual in a Sable sub-level relies on Sable's Flywheel embedding (Stage 10 evidence), not seen in a client.
- The starter could crank one I4 with the 16-block rotor directly coupled (GameTest); the 32-block rotor is heavier (1.6 kg·m²) — use a clutch if starting fails.

### Manual test (user)
1. Place a High-Speed Large Propeller, drive it: a 4-blade rotor (4 blocks) spins in front of its front face, all 6 facings.
2. Build the gigantic housing: controller (back face against the drive shaft), 26 casings forming a 3×3×3 cube in front of it; right-click the controller → "formed". Try facing UP (place it on top of a shaft end).
3. Right-click again → GUI: put a Gigantic Rotor (16) in the slot; the rotor appears in front of the cube. Start the engine: it spins; slot shows locked; thrust value in the GUI.
4. Stop, swap to the 32-block rotor: bigger rotor, slower. Toggle the thrust direction button.
5. Break a casing: rotor disappears, "housing broken". Break the controller: rotor item drops.
6. Optional: on an Aeronautics ship (Physics Assembler), a rotor facing UP should lift it; watch for missing visuals.

## Stage 11.1 (user feedback on Stage 11) — 2026-12-06

- **Rotors:** the 32-block rotor is replaced by an **8-block** one (`gigantic_rotor_8`, `GiganticRotor.RADIUS_8`: reduction 3.17:1, thrust ×1.59; model `rotor/gigantic_blade_8.json`). The Stage 11 text above about the 32-block rotor is historical. The user saw the 16-block rotor in game ("looks insane").
- **Bare hub** (`PropellerSpec.HUB_ONLY`): friction 6 N·m + windage 10 N·m at 5000 RPM, 0.1 kg·m² → a free hub coasts from 5000 RPM to rest in ≈ 6 s (was almost a minute).
- **Slow normal wear** for all propellers: `PropellerMath.WEAR_LIFETIME_HOURS = 24` hours of running at the safe speed (proportional to speed, none while stopped, none for a bare hub); overspeed fatigue unchanged. Gigantic rotors show it as item durability. Analyzer fatigue colour: green < 50 %, yellow < 80 %, red. Large propellers still turn into a mount at the limit (no repair).
- **Gigantic GUI:** status line moved under the title, rotor slot/values/button and the inventory moved down (no overlap).
- **Gigantic controller placement inverted:** the front faces into the clicked block; sneak to face away.
- **Form feedback:** messages show world coordinates on ships (`multiblock/FormFeedback.shown`, Sable `projectOutOfSubLevel`; were plot coordinates in the millions). A failed form attempt now highlights every problem block with Create's outliner for 5 s (green = missing, red = wrong block/orientation; `MultiblockFormation.problems`, packet `network/MultiblockProblemsPayload`, client `client/MultiblockProblemHighlights`; on ships the boxes follow the ship but stay axis-aligned). First custom packet: `network/IENetwork`.
- **Engine audio on ships:** the live synth voice was restarted about twice a second on a sub-level (gaps, firing pattern reset). Cause: Sable replaces sounds played in a plot by its own delegate, so `SoundManager#isActive(ourSound)` was always false and our starvation check restarted the voice. Now starvation = the stream was not read for 1 s (`EngineSynthStream#lastReadNanos`). Volume/range were fine (Sable redirects `Entity#distanceToSqr`). Not heard by Claude.
- **Chained gearboxes flickering (reproduced):** engine → advanced gearbox → advanced gearbox → load, while the engine revs up: the 0.07 kg·m² network between the gearboxes jumped 50–120 RPM every tick. Cause: when the CVT stepped its ratio down, the output overran the drive speed by a few RPM and the freewheel gave 0 torque for the whole tick. Fix in `GearboxMath.couplingTorqueOutNm`: the freewheel is decided for the end of the tick (a slightly overrunning output still gets at most its own load torque, never more), and `ClutchCoupling` smooths its torque estimates (0.35). GameTests `chainedGearboxesRunSmoothlyInto{ADynamometer,ALargePropeller,AGiganticPropellerHub}` fail with the old code (117 RPM/tick) and pass with the new (0.0).
- **Gearbox output without load:** kept its last speed forever once the clutch freewheeled (no drag) → output bearing drag 0.5 N·m + 0.1 N·m/1000 RPM (`GearboxControllerBlockEntity.OUTPUT_DRAG_*`). GameTest `gearboxOutputWithoutLoadFollowsTheInput` checks it follows the input and stops after the engine stops.
- **Casing hitboxes vs Ponder:** checked: the hand-written boxes match the current model for both pieces (side = 9 px slab, lower = 14 px); PIECE values unchanged since Stage 5.1. The Ponder scene looks wrong because it sets FORMED/PIECE but not the Stage 10.2 `slot` property, so every casing shows the slot-0 cell (a lower casing). Not fixed (user: don't fix the Ponder).
- Results: `build --offline` 128/128 unit tests; `runData` (8-block item model, stale 32 removed); `runGameTestServer` **65/65**; `runClient --offline` reached the title screen with no errors in the log. Not verified in game by Claude: highlights, ship audio, GUI layout, placement, rotor wear, hub spin-down.

## Stage 11.2 (user feedback round) — 2026-12-06

- **Fuel port + Create pipes:** pumping into a fuel port did nothing. Cause: Create (6.0.10 `FluidPropagator.hasFluidCapability`, `FlowSource`) only connects pipes to positions with a block entity; the port had none. Added the data-less `EnginePortBlockEntity` (`IEBlockEntities.ENGINE_PORT`); the handlers stay block capabilities. Fuel-mode ports now show a Create fluid pipe (hand-written `models/block/formed/i4/side_port_fuel_pipe.json`, texture `create:block/pipes`, elements copied from Create's pipe item model) instead of the shaft stub. GameTest `createPipesConnectToAFuelPortAndFillTheTank`. Existing ports get the block entity when they are next placed/updated (an old port in a saved world may need re-placing — not verified).
- **Ponder:** `EngineScenes.formLikeTheGame` sets FORMED, PIECE and the Stage 10.2 SLOT from the multiblock definition (like `MultiblockFormation`), instead of hand-picked states. Not seen in the Ponder UI by Claude.
- **Bump start:** `EngineController.requestStart` goes straight to RUNNING (no cranking, no starter energy, no starter sound) when the crank already turns at ≥ `starterNoLoadRpm` (400 for the I4). Below that the starter cranks as before. Unit tests extended.
- **Thrust buff:** `DESIGN_THRUST_PN` 3000 → 6000, `DESIGN_AIRFLOW_MS` 30 → 60 (reference: Aeronautics' 12-sail bearing = sails^1.5 × RPM × 0.2 ≈ 2.1 kpN for 6656 su ≈ 53 kW at our 8 W/su; ours now 6 kpN at ≈ 52 kW). Higher airflow also keeps thrust on a climbing ship.
- **"8 and 16 block rotors give the same thrust":** not a spec bug (the spec is swapped correctly). On a ship the shown thrust is Sable's *scaled* thrust: while the ship climbs, Sable reduces thrust as the ship's speed approaches the airflow, so at a steady climb both settle at ≈ the ship's weight. The 16-block rotor has the lower airflow, so it does not climb faster. The analyzer now also shows the static thrust (ship standing still), where the 16 is clearly stronger.
- **Force display:** `PropellerMath.formatForce` (pN below 1000, then kpN / MpN, 3 significant digits) in the gigantic GUI and both analyzers; CC returns plain pN.
- **Gearbox clutch can now let the engine die:** slip power heats the clutch (`GearboxMath.CLUTCH_HEAT_LIMIT_J` 300 kJ, cooling 3 kW + 2 %/s). At the limit it **seizes**: grips with 2000 N·m at any speed and no longer governs, so an overload drags the engine down and stalls it; it frees itself at 30 % heat. The user's case (≈ 12 kW of slip) seizes after ≈ 40 s. Heat is saved; the analyzer shows clutch heat and SEIZED; the GUI shows SEIZED. New `ClutchCouplingTest` (3 tests). Behaviour in the reported 9000 RPM setup not reproduced in game by Claude.
- **Engine kept when the controller is broken:** the controller item carries the engine (data component `engine_state`: condition, oil, telemetry, starter charge; state normalised to stopped, a hot faulted engine stays faulted) via `collectImplicitComponents` + loot `copy_components`; restored on placement. Item tooltip shows condition, oil, running time, starts and fuel burnt ("New engine" without data).
- **Gigantic housing:** the centre of the front face (2 blocks in front of the controller) is now a **Large Propeller Mount facing out** (25 casings + mount). `MultiblockMember` orientation checks support six-way `FACING`; wrong-facing mount → wrong-orientation message (new up/down direction words). The mount carries `FORMED` (look unchanged) so breaking it unforms the housing at once. GameTest extended.
- **Ship mass:** IE blocks added to Sable's own mass tags (datagen): `#sable:heavy` (2 kpg: engine parts, gearbox controllers, converter, mount, gigantic casing), `#sable:super_heavy` (4 kpg: gigantic controller), `#sable:light` (0.5 kpg: high-speed shaft); the rest keep Sable's default 1 kpg. Format verified in Sable 2.0.6 (`physics_block_properties`, `sable:mass`).
- **Propeller wash** (`compat/sable/PropellerWash`, modelled on Aeronautics' `PropellerActorBehaviour`, read with javap): Create air particles over the rotor disk flowing downstream, and entities in the stream (cylinder of rotor radius, length ≤ 24 blocks) pushed along it — server for mobs/items, client for the own player; creative-flying and spectators ignored. Sub-level aware (projected per point). Cost: one entity query per spinning propeller per tick, ≤ 6 particles/tick. Gigantic thrust direction now synced to the client. Not seen in game by Claude; look and push strength may need tuning.
- **Multiblock problem highlight:** Create outliner replaced by dust-particle edge outlines (green missing, red wrong), every point projected through Sable, so they follow ship rotation. ≤ 48 blocks × 44 particles every 4 ticks for 5 s.
- **Direction button:** labels now "Pull (thrust towards the front)" / "Push (thrust towards the back)" (keys unchanged).
- **CC: Tweaked:** new peripherals `ie_propeller`, `ie_gigantic_propeller` (rpm, rotor rpm, thrust, static thrust, airflow, wear, safe rpm, on ship, get/set thrust direction "pull"/"push", formed, rotor radius), `ie_clutch` (isEngaged, get/setMode, setEngaged in manual mode only — in redstone mode the signal decides), `ie_automatic_clutch` (thresholds). GameTest checks the types when CC is present.
- **Log analysis (`run/logs`):** nothing broken from this mod besides the already-removed `gigantic_rotor_32` item id (stale save data); no lag warnings; network rebuilds a few times a minute (fine).
- **Open note (not fixed, cause unknown):** once, after breaking and replacing the engine, a power port's output did not update. Not reproduced; no fix attempted (user: notes only).
- Results: `build --offline` **133/133** unit tests; `runData --offline` (port/mount blockstates, controller loot, Sable tags); `runGameTestServer --offline` **66/66**; `runClient --offline` reached resource load (block atlas, sound engine) with no errors from this mod. Nothing of 11.2 verified in game by Claude.

## File layout: Claude files (Prerelease1, 2026-12-06, user decision)

- Everything Claude-related lives in `claude_data/`: `CLAUDE.md` (operating policy), `SPEC.md`, `PROGRESS.md` (this file), `STARTUP.md`, `prompts/` (was the root `prompts/` folder), `archive/` (Stage 10 prototype).
- Since 2026-12-09 `claude_data/PROGRESS.md` and `claude_data/SPEC.md` are **tracked and pushed** (user reads them on GitHub); the rest of `claude_data/`, the root `CLAUDE.md` and `.claude/` stay excluded (`.gitignore`). Older versions of all Claude files are in history up to commit `b3af28c`.
- The root `CLAUDE.md` is a git-ignored stub (`@claude_data/CLAUDE.md` import) because Claude Code only loads `CLAUDE.md` from the project root. `README.md` no longer points at SPEC/PROGRESS.
- Kept in Git: `tools/sounds/SoundSynth.java` (generates the mod's sound assets), licenses, Gradle files.

## Stage Prerelease1 (small finalisation passes before Stage 12) — 2026-12-06

"Prerelease" stages finalise small parts that got too little attention in the big stages; several will come before Stage 12.
- **Gigantic GUI:** "Direction:" label on the left, the button fills the rest of the row and shows only "Pull (forward)" / "Push (backward)" (own short GUI keys; the large propeller's scroll option keeps the long labels).
- **Clutch heat stuck at 90 %:** heat settles where slip power = cooling, (P − 3 kW) / 2 %/s ≈ 270 kJ for the reported ≈ 8.4 kW, i.e. just below the 300 kJ limit. Now limit 200 kJ, cooling 1.5 kW + 0.5 %/s (exponential part reduced), release at 40 %. 8.4 kW seizes after ≈ 30 s, 12 kW after ≈ 20 s; 30 kW for 5 s (a load spinning up) does not. New test `moderateSustainedSlipStillSeizes`.
- **Propeller particles 15–20 blocks away:** Create's `AirParticle` sits at lerp(start, target, (age/lifetime)^drag); with drag 0 every particle jumped to the far end of the stream on its first tick. Now drag 0.75 and a particle speed that follows the airflow (0.2–1.5 blocks/tick). Not seen in game by Claude.
- User renamed `EngineScenes.formLikeTheGame` → `transformEngine` (kept).
- Results: `build --offline` **134/134** unit tests; `runGameTestServer --offline` **66/66**. Client not launched for this pass (GUI and particle changes not seen by Claude).

## Stage Prerelease2 (user task list) — 2026-12-07

- **Datagen naming:** the `Mod*` prefix was Kaupenjoe-template legacy. Renamed (git mv): `IEBlockLootTableProvider`, `IEBlockStateProvider`, `IEBlockTagProvider`, `IEFluidTagProvider`, `IEItemModelProvider`, `IEItemTagProvider`, `IERecipeProvider`, `IEDataGenerators`, and `client/ModClientEvents` → `IEClientEvents`.
- **Advancement background not found** (`latest.log`: `FileNotFoundException: …:textures/gui/advancements/background`): in 1.21.1 the advancement screen binds the background as a plain texture, so the id needs the full path **with `.png`**. Fixed in `datagen/IEAdvancements` (user's file). Description colour moved from `§6` in lang to `withStyle(GOLD)`. Lang: root "Immersive Engines" / "Pistons, crankshafts and a whole lot of torque"; new "Some Assembly Required" / "Bring an engine to life: build its structure and right-click the Engine Controller".
- **Engine assembly advancement:** new trigger `immersive_engines:multiblock_formed` (`advancement/MultiblockFormedTrigger`, registered in `advancement/IECriteriaTriggers`, optional condition `"multiblock": <definition id>`), fired from the `onUse` of the engine, gearbox and gigantic-propeller controllers when the result is `Formed`. Advancement `immersive_engines/engine_assembled` (OR over the `ENGINES` list in `IEAdvancements`, now the I4). GameTest `formingTheEngineGrantsEngineAssembledAdvancement` (forms directly and fires the trigger: a never-logged-in test player has no network channels, so `onUse`'s feedback packets cannot be sent; the `onUse` call itself is code inspection only).
- **Ponder drivetrain speed:** `compat/ponder/IEPonderInstructions.setDrivetrainSpeed(scene, selection, rpm)` (like Create's `setKineticSpeed`) and `setEngineState(scene, pos, state)`. Ponder levels are client-side (`WrappedLevel` copies `isClientSide` of the real level, verified in Ponder 1.0.82 sources), so the BEs' client tickers run; the instruction sets the client copy via new `simulation/drivetrain/DisplayedSpeed` (engine controller, large and gigantic propeller) — no torque or load involved ("unlimited torque"). Converters get Create speed `ConverterMath.createRpm(rpm, 256)` through the `Speed` NBT like Create does. Not propagated: select every block that should turn. Propeller wash particles also work there (Sable projection returns the input for levels without sub-levels). Not yet used in a scene; not seen in a Ponder by Claude.
- **EngineFlywheelApi** (`client/render/animation/`): declarative builder for moving parts — `engine(id).visualSpeed(f).part(model, right, up, back).spinWithCrank(…)/animate(step)/whileCranking(step)/whileRunning(step)/whileState(step, states…)/visibleOnlyWhileCranking()/hiddenWhileCranking()/visibleWhen(pred).add()`. Steps are `PartAnimation` lambdas `(EngineAnimationContext ctx, PoseStack pose)`; ready-made `spinWithCrank`, `slideWithCrank` (pistons), `easeInWhile` (e.g. starter pinion engaging). Context: crank angle (true + visual), synced state, **seconds in state** (new client counter in the controller BE), RPM, load. Mod's own parts declared in `IEEngineAnimations.register()` (client mod constructor, before model baking; later declarations are ignored with a warning). Replaces `EngineMovingParts` (deleted); both the Flywheel visual and the BER use it, with per-part per-frame visibility.
- **State-only texture animations:** vanilla `.mcmeta` textures always run, so: put the animated faces in their own part model with `visibleOnlyWhileCranking()` (and its static counterpart as a part with `hiddenWhileCranking()`); the texture does not restart when shown. Chunk-rendered formed geometry cannot be hidden per frame.
- **External engine cooling:** argued, **not implemented** (user: "dont implement yet"). Claude's view: worth doing only as an optional upgrade that raises the sustained-power ceiling (built-in cooling stays sufficient for normal use), with heat rejection tied to airflow (airspeed, propeller wash) so aircraft design matters, visible feedback (temperature, steam), and no coolant-consumption chores at first. Possible shape: radiator block(s) + a `coolant` port mode, water or any fluid via Create pipes.
- Results: `compileJava --offline` OK; `runData --offline` (2 files written: root + engine_assembled advancements); `build --offline` **136/136** unit tests (`MovingPartTransformTest` rewritten for the API + 2 new); `runGameTestServer --offline` **67/67**. Client **not launched** by Claude: advancement tab/background, Ponder instruction and animation API not seen in game.

## Stage Prerelease2.1 (mod ID rename, user request) — 2026-12-08

- User confirmed Prerelease2 works in game ("everything works, at least what I see").
- **Mod ID `create_aeronautics_immersive_engines` → `immersive_engines`**, package `net.alexthecreator.create_aeronautics_immersive_engines` → `net.alexthecreator.immersive_engines`, `mod_group_id` likewise, main classes `CreateAeronauticsImmersiveEngines(Client)` → `ImmersiveEngines(Client)`. Display name, lang **values** and registry paths unchanged; lang keys follow the ID. Checked first: no Modrinth project `immersive_engines`/`immersive-engines`.
- Moved with git mv: main/test Java packages, `assets/` + `data/` in `src/main` and `src/generated`. All text files replaced (incl. README, `tools/sounds/SoundSynth.java`). The Ponder schematic `simple_4s_i4_gas.nbt` stores block ids → rewritten with a proper NBT walker (9 strings; file re-parses). GameTest structure NBTs contain no ids.
- Dev run config copied to the new names (`run/config/immersive_engines-{client,common}.toml`; old files left in place). Config file names, data component ids and the advancement ids change with the mod ID.
- **Old worlds:** blocks, items, block entities and items with IE data components saved under the old ID are gone in existing saves (no registry aliases added; pre-release, user decision pending if ever needed).
- Results: `runData --offline` (all 143 generated files identical to before apart from the ID); `build --offline` **136/136**; `runGameTestServer --offline` **67/67**. Client not launched by Claude.

## Stage Prerelease3 (optional Create: Power Grid) — 2026-12-08

Also in this pass (user requests): **JEI removed** (user's uncommitted experiment lines, the template's commented JEI example, `jei_version`, the blamejared repo; a Javadoc mention reworded). `settings.gradle` now sets `rootProject.name = 'immersive_engines'` (before, Gradle/IntelliJ used the folder name; `mod_name` stays the in-game display name). IntelliJ needs a Gradle reload.

**Dependency (verified):** Create: Power Grid **0.6.2** NeoForge 1.21.1 = Modrinth version **`jCkPHjmP`**, requires Create + **Architectury API 13.0.12+neoforge**. `maven.modrinth:power-grid:0.6.2` resolves to the **Forge 1.20.1** upload (same version number; NeoForge skipped it: "for Minecraft Forge"), so the version id is pinned in `gradle.properties`. Both are `localRuntime` only (dev runtime, not published, not bundled), switch off with `-Pie_powergrid_runtime=false`. No compileOnly: no Power Grid class is referenced. `neoforge.mods.toml`: `powergrid` optional `[0.6.2,)`. Power Grid logs "Native backend failed to load" in dev (falls back to its Java solver; its own issue).

**Device Connector works with the Engine Port as is** (verified in the released jar's bytecode + `architectury-1.21.1/dev` sources; tag `v0.6.2` is the 1.20.1 build):
- `DeviceConnectorBlock.canSurvive`: neighbour (in FACING) must give `Capabilities.EnergyStorage.BLOCK` from `facing.getOpposite()` with `canReceive()`, and its **collision shape** must cover a 4×4 px bar through that face (`canSupport`). The formed port's stub box `[0,5,5,16,11,11]` covers it on the stub's outer faces (not on top). `neighborChanged` re-checks → the connector **drops** when the port leaves ENERGY_INPUT or the engine unforms.
- `BridgeElectricBehaviour` + NeoForge `FEBridgeEnergyStorage`: the connector is a resistor between its two terminals; `manageWire` sets R so the drawn power matches the FE still missing in its buffer (cap `V × forgeEnergyPerVolt`; 1000 Ω when full), `charge` converts I²R × `forgeEnergyPerWatt` into FE, `moveEnergy` pushes with `receiveEnergy` into the neighbour each tick (needs the neighbour to have a BE — the port has one). Energy is conserved and limited by our buffer (1000 FE/tick, 20 000 FE).
- **Config** `powerGrid.allowPlainFe` (COMMON `immersive_engines-common.toml`, default **false**): new `compat/powergrid/PowerGridCompat.mayOfferEnergy` (block-id checks only) on both FE capabilities (port ENERGY_INPUT, controller). With Power Grid and false, they answer only towards a Device Connector, an empty/replaceable neighbour (the connector checks `canSurvive` before it exists) or this mod's Creative Energy Source; null side refused. Without Power Grid or with true: unchanged. Applies to newly connected blocks (other mods cache capabilities).
- Files: `compat/powergrid/PowerGridCompat` (new), `block/entity/IECapabilities`, `config/IEConfig`, `gametest/PowerGridGameTests` (new), `gametest/EngineGameTests` (`energy()` uses the buffer directly when plain FE is refused), `build.gradle`, `gradle.properties`, `settings.gradle`, `neoforge.mods.toml`. No new blocks, models or port modes.

**Results (2026-12-08):** `build --offline` **136/136** unit tests; `runGameTestServer --offline` **with Power Grid 70/70** (3 new: connector stands on the energy port's outer face and the port's FE reaches the starter buffer / not extractable / stone neighbour refused; connector drops after mode → FUEL_INPUT; cannot attach to POWER_OUTPUT or unformed port); **without Power Grid 70/70** (3 Power Grid tests log "skipped", no `patryk3211` class in the log). Jar contains only our `PowerGridCompat`. `runClient --offline` with Power Grid reached the block atlas + sound engine, no errors from either mod (closed by Claude). **Not verified:** wiring both connector terminals to a Power Grid source, current/voltage behaviour, the starter running on grid power, breaking a wire stopping supply — manual in-game checks.

**Alternator recommendation (not implemented):**
- Pure model `simulation/electric/AlternatorModel` (unit-tested): EMF E = k·ω with a regulator (field reduced so E ≤ nominal voltage; E falls below nominal under cut-in RPM), internal resistance R, rectifier (no reverse current = no motoring), current/power limit, efficiency η for non-copper losses.
- Power Grid side only in `compat/powergrid/`: block, BE and item registered **only when Power Grid is loaded** (the BE must be a Create `SmartBlockEntity` implementing Power Grid's `IElectricEntity` with an `ElectricBehaviour`, so it cannot exist without Power Grid; both sides need Power Grid anyway). `buildCircuit` adds two external nodes (terminals from `TerminalBoundingBox`) and a `VoltageSourceCoupling` subclass modelled on Power Grid's `GeneratorCoupling`: `preSolve` sets voltage from the last drivetrain ω, `postUpperSolve` reads the converged current (averaged over `getMultiTick()` substeps). Needs `compileOnly` on the pinned jar.
- Drivetrain side: the BE is a `DrivetrainMemberHost`; its `RotatingMember.resistTorqueNm` = (E·I)/(η·ω) from the last solve, i.e. k_eff·I/η, which stays finite at low ω (no P/ω blow-up) and gives mechanical input = electrical output / η by construction (E·I includes I²R losses). Over-demand slows and can stall the engine through the normal solver.
- Synchronisation: one-tick lag in both directions (electrical solve tick N uses ω after drivetrain tick N−1; drivetrain tick N uses I from electrical tick N−1), which double-counts nothing because each tick's energy is computed once from one (E, I) pair. Damping: rotor inertia ≫ dt plus optional low-pass on the torque; paused/unloaded electrical network → torque 0. Verify energy conservation in a GameTest with a known resistor load (P_mech − P_el/η ≈ 0).

## Stage Prerelease3.1 (Power Grid: direct wiring, real starter circuit) — 2026-12-09

User feedback on Prerelease3: it works, but (1) it cannot be overpowered, (2) any voltage works (very low = just slow, 10 kV = fine), (3) needing a Device Connector confuses new players; wire directly like Power Grid's creative sources / light fixture. Alternator and Stage 12: not yet.

- **Wireable Engine Port.** `EnginePortBlockEntity` is now a Create `SmartBlockEntity` (still no data; Create is required). With Power Grid the `engine_port` block entity type creates `compat/powergrid/ElectricEnginePortBlockEntity` (via `PowerGridCompat.newEnginePort` → package-private `ElectricEnginePorts`, so the Power Grid-implementing class is never verified/loaded without Power Grid). It implements Power Grid's `IElectricEntity` + `IElectric` (Power Grid's wire item and terminal highlight look up `IElectric` on the block entity first — `IElectric.getAt` — so the port **block** class is unchanged) and carries `ElectricBehaviour` + `ThermalBehaviour` like Power Grid's own `ElectricBlockEntity`. The port block ticks only when Power Grid is loaded.
- **Terminals:** + (red) / − (blue) light-wire terminals (Power Grid's normal device rule: copper / golden / insulated copper wire) at the bottom corners of the outer face, left and right of the stub, only while the port is formed and in ENERGY_INPUT. Outer face from the engine's port slot (`EnginePortBlock.outerFace`).
- **12 V starter circuit** (`simulation/electric/StarterCircuit`, pure, 5 unit tests): 1.44 Ω (100 W at 12 V = the buffer's 1000 FE/tick at Power Grid's default 10 FE/W), Power Grid `SwitchedWire` as relay: pulls in ≥ 9 V, drops out < 7.5 V, open when the buffer cannot take energy. 90 % of the drawn power → starter buffer, the rest + everything the buffer refuses → heat (`ThermalBehaviour.applyTickPower`), energy conserved. Thermal: 40 J/°C, 60 W continuous (`ThermalBehaviour.forMaxPower`), overheat 175 °C (Power Grid default). Result: 12 V battery ✓; < 9 V nothing; 16 V slowly overheats; 24 V overheats in about half a minute; kV at once → Power Grid destroys the port (explosion if its `explosiveDeconstruction` is on), the engine unforms. If Power Grid's `overheating` config is off there is no thermal behaviour (excess is only wasted).
- Device Connector path and `powerGrid.allowPlainFe` unchanged.
- Build: `compileOnly` Power Grid (pinned `jCkPHjmP`) + Architectury, `transitive = false`, still not bundled (jar has no `org/patryk3211` class).
- GameTests (`PowerGridGameTests`, Power Grid helpers in `compat/powergrid/PowerGridTestSupport`): real Creative Voltage Source + two copper wires (`WireItem.connect`, no player): **12 V** → buffer ≥ 10 000 FE, port < 100 °C; **6 V** → relay open, 0 FE; **1000 V** → port destroyed.
- **Results:** `build --offline` **141/141** unit tests; `runGameTestServer --offline` **with Power Grid 73/73**, **without 73/73** (6 Power Grid tests skipped, no Power Grid class loaded); `runClient --offline` with Power Grid reached block atlas + sound engine, no errors. **Not seen in game:** terminal positions/highlight, wiring by hand, battery behaviour, the explosion.
- **Docs now in Git:** `.gitignore` tracks `claude_data/PROGRESS.md` and `claude_data/SPEC.md` (user: push important docs to read while travelling); the rest of `claude_data/` stays local.

**Power Grid's temperature system (explained, 0.6.2 `ThermalBehaviour` / `BaseWireEntity`):** devices with a thermal behaviour have a temperature T, a thermal mass m (J/°C) and a dissipation factor k (W/°C). Each tick T rises by (heat power / 20) / m — for most devices the I²R of their internal wire — and falls by k·c·(T − ambient)/20/m, where ambient = 13.65 × biome base temperature + 7.1 °C and c is a cooling multiplier (Create fan air currents add to it). Rated "max power" = k·(overheat − ambient); `forMaxPower` picks k so that power settles 25 °C below the overheat temperature (default 175 °C). When T ≥ overheat and still rising for more than 2 ticks the device overheats: callback, "blow up" advancement, then explosion (config `explosiveDeconstruction`, default on) or just breaking the block; falling temperature while overheated is forgiven (clamped to overheat + 10). Smoke particles start 50 °C below overheat. Wires have their own version (config `wireOverheating`): I²R heating, dissipation, and an overheated wire is dead. All of it can be switched off with Power Grid's `overheating` config.

## Stage Prerelease3.2 (Power Grid feedback round) — 2026-12-09

User feedback on 3.1: (1) the port overheats but never explodes, (2) wires stay connected when the port mode is cycled, (3) with the buffer empty the engine still "cranks" (sound) instead of saying "not enough power" at once, (4) 12 V fills the buffer in a second (enough for 4 starts) — needs balancing, (5) charging only started at 10 V.

- **(1)** Cause: the buffer filled within ~1 s, the relay opened, heating stopped and the port cooled before Power Grid's overheat check (needs the temperature still rising) could fire. Now the charger counts at most its rated 100 W (more voltage charges no faster; the rest is heat: 24 V ≈ 310 W) and an always-connected relay coil (72 Ω, 2 W at 12 V) heats with V²/R even with the relay open. Results: 24 V while charging → destroyed in ≈ 20 s; ≈ 100 V+ destroys an idle port with a full buffer; kV at once.
- **(2)** The port calls Power Grid's `ElectricBehaviour.breakConnections()` when it stops being a formed ENERGY_INPUT port (mode cycled, engine unformed); wires drop like when the block is broken.
- **(3)** `EngineController`: starting needs energy for the minimum crank (`starterEnergyPerTick × minCrankTicks`, I4: 1000 FE), otherwise NO_ENERGY at once; while CRANKING below `minFiringRpm` without starter energy it stalls at once with NO_ENERGY (no more cranking sound until the 100-tick timeout). Applies to every energy source. Unit tests updated/added.
- **(4)** Direct wiring uses a physical energy scale instead of Power Grid's FE conversion: `StarterCircuit.JOULES_PER_FE = 0.6` (I4 starter 100 FE/tick ≈ 1.2 kW). 12 V → 90 W useful → 7.5 FE/tick: a typical start (≈ 2 000–3 000 FE) in ≈ 15–20 s, a full buffer (20 000 FE ≈ 12 kJ) in ≈ 2¼ min. Because Power Grid's Device Connector would bypass this at up to 1000 FE/tick, the default config (`powerGrid.allowPlainFe = false`) now refuses it as well: with Power Grid installed, engines take electricity only by direct wiring (plus this mod's Creative Energy Source); `allowPlainFe = true` re-enables FE cables and connectors.
- **(5)** Not reproduced: the GameTest at 9.5 V (creative source, copper wire) charges; pull-in is 9 V, drop-out 7.5 V. Wire resistance (copper 0.0015 Ω) is negligible against 1.44 Ω. Possibly the source used sagged under load (e.g. a partly charged acid battery) — needs the user's setup.
- **Results:** `build --offline` **143/143** unit tests; `runGameTestServer --offline` **with Power Grid 75/75** (Power Grid tests: plain FE + connector refused; 12 V rate 1000–1500 FE after 200 ticks and < 60 °C; 9.5 V charges; 6 V nothing; 24 V charging destroys the port; 200 V idle with full buffer destroys it; 1000 V at once; mode change drops the wires), **without 75/75** (8 skipped). Client not relaunched for this round (no client code changed). Not seen in game by Claude.

## Stage Prerelease4 (Alternator, Create: Power Grid only) — 2026-12-10

User confirmed Prerelease3.2 works in game, asked for the alternator (architecture as recommended in Prerelease3).

- **Model** `simulation/electric/AlternatorModel` (pure, 6 unit tests): regulated EMF `E = min(k·ω, 14 V)` (14 V from 1500 RPM; charges a 12.6 V battery from ≈ 1350 RPM), internal resistance 0.033 Ω = 14²/(4·1500 W) so no load can take more than 1.5 kW (max power transfer), rectifier (conducts only while delivering; a higher network voltage opens it — never a motor), efficiency 0.8. Powers: generated E·I, load = E·I − I²R, mechanical = E·I/η, heat = copper + other losses (energy conserved). Shaft torque `(E/ω)·I/η` with the ω the EMF came from → torque × ω = mechanical power exactly, finite at low speed. Friction 0.1 N·m, inertia 0.05 kg·m². Thermal: 450 W continuous, 2000 J/°C.
- **Registration only with Power Grid:** `IEBlocks.ALTERNATOR` (block + item) and `IEBlockEntities.ALTERNATOR` are null without it (no registry entries). `block/custom/AlternatorBlock` has no Power Grid types (horizontal facing, `DrivetrainBlock`: shaft port on the back face, safe 10 000 RPM). `compat/powergrid/AlternatorBlockEntity` (created via `PowerGridCompat.newAlternator` → `PowerGridBlockEntityFactory`, renamed from `ElectricEnginePorts`): Create `SmartBlockEntity`, `DrivetrainMemberHost`, Power Grid `IElectricEntity` + `IElectric` (+ / − terminals on the front face, any wire), `VoltageSourceCoupling` between the terminals (internal resistance while conducting, 1000 Ω / 0 V while blocking), Power Grid `ThermalBehaviour`, drivetrain analyzer lines (output V/A/W, shaft N·m/W, rectifier, temperature).
- **Solver coupling** (one tick lag each way): each server tick read the last Power Grid solve (current = −`getCurrent()`, terminal voltage), compute powers/heat/torque for the next drivetrain step, then set the next EMF from the latest shaft speed and the rectifier state.
- **Data without Power Grid:** recipe and loot table are hand-written in `src/main/resources` with `neoforge:conditions` `mod_loaded powergrid` (NeoForge 1.21.1 loot tables support conditions — patched `LootDataType`); the alternator is excluded from loot datagen and listed as **optional** (`"required": false`) in the pickaxe / iron-tool tags — a required unknown entry made Minecraft drop those whole tags without Power Grid (caught by the no-Power-Grid GameTest run's log). Blockstate/models are generated (unused without Power Grid). TEMPORARY placeholder look (cube: energy-port texture on the terminal face, converter textures elsewhere) — user makes the real model. Lang: block name, tooltip (appendHoverText), analyzer lines. Recipe (TEMPORARY): iron, Power Grid copper wire, High-Speed Shaft, Andesite Casing, redstone.
- **GameTests** (`AlternatorGameTests`, Power Grid access through `PowerGridTestSupport`): engine (throttle 0.5) → gearbox → shaft → alternator → 12.6 V creative source as battery: measured **5769 RPM, 12.86 V, 34.8 A, 447 W into the battery, 608.6 W from the shaft (= 14 V × 34.8 A / 0.8), 1.01 N·m; engine carries 1.37 N·m** (alternator + friction + gearbox losses). Standing alternator on a 12.6 V source: rectifier blocks, 0 A, not turned. Dead short (0 V source, iron wire) at idle: 120 A, 13.3 N·m, engine pulled from 800 to **741 RPM**. Not reproducible: stalling the I4 with one alternator (≈ 2 kW max shaft power vs several kW at idle, 60–70 kW full load) — several alternators or a weaker engine can. Copper wire (80 A) **burns through on a short** (Power Grid wire overheating); a creative resistor could not be wired from code (Power Grid side), so the load tests use voltage sources.
- **Results:** `runData --offline` OK; `build --offline` **149/149** unit tests; `runGameTestServer --offline` **with Power Grid 78/78**, **without 78/78** (11 skipped, no tag/loot errors, no Power Grid class); jar has no Power Grid classes; `runClient --offline` with Power Grid reached the block atlas, no model/texture errors. **Not seen in game by Claude.**

## Stage Prerelease5 (engine upgrades; user list titled "Prerelease4") — 2026-12-10

Before: user confirmed the alternator works (a 120 V bulb is just a tiny load: GameTest measured 0.099 A / 1.4 W at 14 V); readout now shows EMF + RPM and small currents with 3 decimals (commit `15096eb`, which by accident also contains two 4-line Ponder class stubs the user's IDE had staged — user's real Ponder work stays uncommitted; from now on Claude commits with explicit paths only).

- **Upgrades model** `simulation/engine/EngineUpgrade` (types, max count) + `EngineUpgrades` (pure, 6 unit tests in `EngineUpgradesTest`): Insulation ×1–4: sound × 0.85ⁿ, cooling −4 %/upgrade (balancing: traps heat). Air Cooling ×1: cooling × 1.5. Turbocharger ×1: torque × (1 + 0.25·(1 − rpm/redline)) (≈ +22 % at idle), fuel/work × 0.88 at ≤ 40 % load → × 1.25 at ≥ 80 %, heat × 1.15, wear and oil × 1.3, no sound. Built-in Alternator ×1: constant 120 W shaft load while RUNNING (torque capped below idle speed), 80 % of the work → starter buffer at 0.6 J/FE ≈ 8 FE/tick.
- **Engine integration** (`EngineController`): `setUpgrades`; torque factor in combustion torque; alternator torque in the resist torque and its shaft work → `EngineEnvironment.receiveStarterEnergy` (new default method); fuel factor by load; heat and cooling factors; `EngineMaintenance.update(..., wearFactor)`.
- **Slots** `block/entity/EngineUpgradeInventory` (server + client menu): 3 slots, upgrades only, one type per slot (so max 3 types; no turbo in several slots), per-type limit (Insulation 4, others 1); not a capability. Saved in the controller's NBT → travels with the controller item (engine_state component). Insulation count synced to clients for the sound (`SyncInsulation`); applied in `EngineLoopSound`, `EngineSynthSound` and the one-shots.
- **GUI** (`EngineControllerScreen` / `EngineControllerMenu`): page buttons Control / Telemetry / Upgrades moved to the **left, outside the panel**; page 3 shows the 3 upgrade slots, a summary of the installed effects and the player inventory (slots only active on that page; shift-click both ways).
- **Items**: `insulation_upgrade`, `air_cooling_upgrade`, `turbocharger_upgrade`, `alternator_upgrade` (`item/custom/EngineUpgradeItem`, tooltip via appendHoverText), TEMPORARY generated placeholder textures, recipes from Create parts with config switches (`recipes.insulationUpgrade` …).
- **No power into controllers**: the engine controller's FE capability is gone (gearbox/gigantic controllers never had one). The starter buffer is fed only by an energy-mode Engine Port (FE, Power Grid wiring, Creative Energy Source next to the port) or the built-in alternator. Test `controllerRefusesEnergyButAnEnergyPortTakesIt` replaces the old controller-charging test.
- **Results:** `runData --offline` (4 item models, 4 recipes + advancements); `build --offline` **155/155** unit tests; `runGameTestServer --offline` **with Power Grid 82/82**, **without 82/82** (new `EngineUpgradeGameTests`: slot rules, persistence, built-in alternator recharges 2 500–3 500 FE over 400 running ticks); `runClient --offline` reached the block atlas without errors (closed). **GUI page, sound reduction and upgrade feel not seen in game by Claude.**

## Stage Prerelease5.1 (upgrade feedback) — 2026-12-10

- **4 of every upgrade fit through the GUI:** NeoForge 21.1.265's `SlotItemHandler.getMaxStackSize(stack)` is `min(item stack size, handler.getSlotLimit(slot))` and ignores `getStackLimit`, so the GUI used the slot limit 4 for every type (only automated `insertItem` respected the per-type limit — that is all the earlier GameTest checked). The menu's upgrade slot now overrides `getMaxStackSize(stack)` with `EngineUpgradeInventory.maxCount(stack)`. New GameTest `guiUpgradeSlotsEnforcePerTypeLimits` goes through the real menu slots (`safeInsert`): 6 insulation → 4, 4 turbos → 1, no second turbo slot.
- **Turbo stats ran past the GUI:** effect lines now wrap at the panel width (9 px rows) and the turbo text is shorter.
- **Converter item shows its shaft** (user request): datagen now builds `block/high_speed_converter_item` (the same 12 px body + a static copy of Create's `shaft_half` geometry with `create:block/axis` / `axis_top`, on the Create side = model UP) and the item model points at it; the placed block keeps its shaftless model (its shaft is Create's rotating partial). `runData` wrote only those 2 files; client loaded without missing textures. Not seen in game.
- Results: `build --offline` **155/155**; `runGameTestServer --offline` **83/83 with and without Power Grid**. Not seen in game by Claude.

## Stage Prerelease11.4 (user feedback on 11.3) — 2026-12-17

- **Radiators heat players (Cold Sweat):** new common interface `multiblock/HeatEmitter` (formed, `surfaceExcessK`, `heatShape`, facing, position), implemented by the engine (engine temperature − ambient) and the radiator ((90 °C Hot Coolant − ambient) × cooling / capacity). `compat/coldsweat/EngineBlockTemp` → `MultiblockHeatBlockTemp` (any HeatEmitter: controllers, parts, ports via `MultiblockFormation.findOwner`). GameTest `RadiatorGameTests.workingRadiatorWarmsNearbyEntities`.
- **Bucket sounds:** `util/FluidContainerSounds.interact` plays the vanilla bucket sounds when the fluid type defines none (Diesel Generators' fluids); used by the loose Engine Fuel Tank and the formed tank (which now also fills through the engine's filtered fuel input).
- **Own Gasoline and Diesel removed** (fluids, fluid types, buckets, liquid blocks, tints, models, lang). `#immersive_engines:gasoline` = optional `#c:gasoline`; `#immersive_engines:diesel` = optional `#c:diesel` + `#c:biodiesel`; nothing of ours in `c:` tags any more. Old worlds lose those fluids/buckets (prerelease). GameTests take their fuel from the tags (`gametest/TestFuels`), so they need Create: Diesel Generators (in the dev runtime by default).

## Stage Prerelease11.3 (user feedback on 11.2) — 2026-12-17

- **Redstone temperature output:** 0 at the ambient temperature (was a fixed 20 °C), 15 at overheating (`EngineRedstone.outputLevel(..., ambientC, ...)`).
- **Fuel bar:** normal colour again; the wrong-fuel flag (`DATA_FLAGS` bit 3, `isFuelWrong`) is removed. The amount shown still includes fuel the engine cannot burn; the notice says "Wrong fuel".
- **Diesel cold start:** ignition delay 10 ticks from 70 °C, 60 at 20 °C, +2 per K colder, at most 140 (−20 °C). Diesel starter 100 FE/tick, crank timeout 180 ticks (fits the 20 000 FE buffer).
- **Whole engine radiates (Cold Sweat):** `EngineBlockTemp` covers the controller, Multiblock Parts and Engine Ports of formed engines; only the engine block nearest to the entity heats it (no stacking), group cap 2.0 (two engines), own fade (Cold Sweat fade off). Verified Cold Sweat sums a BlockTemp's blocks and clamps to [min, max effect].
- **Create: Diesel Generators** (1.21.1-1.3.16, Modrinth `yzsE99E2`, dev runtime only, `-Pie_cdg_runtime=false`): no code dependency. Our `#gasoline` includes optional `#c:gasoline`, `#diesel` includes optional `#c:diesel` and `#c:biodiesel`; ours are added to `#c:gasoline` / `#c:diesel` for other mods. GameTest `otherModsFuelsAreAccepted`.
- **GameTest tasks:** `gameTestWithAllMods`, `gameTestWithoutPowerGrid`, `gameTestWithoutColdSweat`, `gameTestWithoutOptional` (each a separate `gradlew runGameTestServer` process; `--offline` passed on) and `gameTestAll` (all four in order), group verification. `./gradlew gameTestAll --offline`: 97/97 in each setup.

## Stage Prerelease11.2 (climate) — 2026-12-17

- GUI: the red "Wrong fuel" text line is gone again (normal Fuel line with the amount); the bar stays red and the notice says "Wrong fuel".
- **Ambient temperature** `compat/climate/AmbientTemperature` (+ per block entity `Cache`, refreshed every 100 ticks): Cold Sweat (planned, not wired) → Power Grid `ThermalBehaviour.getAmbientTemperature(level, pos)` (verified in 0.6.2: 13.65 × biome base temperature + 7.1 °C; via `compat/powergrid/PowerGridClimate`, loaded only with Power Grid; failures logged once, then skipped) → 15 °C. Used by the engine (thermal model, rest check, external cooling) and the radiator. `EngineControllerBlockEntity.AMBIENT_C` removed; `EngineRedstone` temperature output still scales from a fixed 20 °C.
- Tests: `ClimateGameTests` (Power Grid formula with it, 15 °C without), `RadiatorGameTests` cooling expectation now follows the ambient temperature.
- **Cold Sweat (optional, 2.4.5, Modrinth `LTu4f6QB`, compileOnly + dev runtime, `-Pie_coldsweat_runtime=false` to leave it out):** `compat/coldsweat/ColdSweatCompat` (no Cold Sweat refs; `init()` from the mod constructor), `ColdSweatHooks` (registers `EngineBlockTemp` on `BlockTempRegisterEvent`, game bus; ambient = `WorldHelper.getRoughTemperatureAt` converted MC→°C with `Temperature.convert`), `EngineBlockTemp` (controller block of a formed engine: 0.016 Cold Sweat units per K above ambient, max 1.0 ≈ 25 °C felt, full within ½ block, fading to 0 at 3–7 blocks; ignores Cold Sweat's dummy probe entities so it does not heat its own ambient). Ambient order: Cold Sweat → Power Grid → 15 °C.
- **0 °C before the first step fixed:** `EngineController.temperatureOr(ambient)`, `EngineControllerBlockEntity.engineTemperatureC()` used by the GUI, goggles, service messages, redstone and ComputerCraft.
- Tests: `ClimateGameTests.hotEngineWarmsNearbyEntities` (Cold Sweat only). GameTests run in 4 setups, 96/96 each.

## Stage Prerelease11.1 (user feedback on 11) — 2026-12-16

- **Wrong fuel in the GUI:** the fuel bar/text show what the tanks hold; if the engine cannot burn it, red "Wrong fuel: x / y mB" (flag bit 3 in `DATA_FLAGS`, `EngineControllerMenu.isFuelWrong`, lang `gui.immersive_engines.engine.fuel_wrong`).
- **Diesel hitbox:** `formed_shapes/simple_4_stroke_i4_diesel_engine_controller.json` and `formed_shapes/multiblock/simple_4_stroke_i4_diesel_engine.json` = copies of the gasoline I4's (same layout; redo when the diesel structure changes).
- **Diesel sound:** `InlineFourSynth.Voice` (pulse length, pipes, muffler, chamber, idle pulse, combustion clatter, intake, crank/run unevenness, compression puff, starter ratio); `GASOLINE` (unchanged sound) and `DIESEL` (clatter after each firing loudest at light load, deeper muffler, lumpier idle, constant intake roar, heavier slower cranking). Carried by `EngineType.sound` (builder `.sound(...)`), used by `EngineSynthSound`. Unit test `dieselClattersAtIdle`.
- **Slower diesel start:** `CompressionIgnitionEngineController` fires only after `ignitionDelayTicks(temperature)` of cranking (compression heat): 50 ticks at ≤ 20 °C, 10 from 70 °C. Cold start ≈ 3 s in total.
- **Torque jump when the lever is raised (question):** normal for the all-speed governor — full fuel until near the new target speed, then it backs off. Left as is.
- Ponder for the diesel: not done on purpose (the user will change its structure).

## Stage Prerelease11 (Diesel engine, engine type API) — 2026-12-16

- **Engine type API** (`api/engine/EngineType`, `EngineTypes`): a type = id, controller block, structure + port slots, `EngineDefinition` + runtime factory, fuel tag (nullable), output (`SHAFT` / `NONE`). `EngineTypes.register` (from a mod constructor) also registers the structure via the new `IEMultiblocks.register` (the multiblock list and port-slot map are now mutable; engines are no longer in the static list). The mod's types: `simulation/engine/IEEngineTypes` (`GASOLINE_I4`, `DIESEL_I4`), loaded by `IEEngineTypes.init()` in the mod constructor before registries fire. `IEBlockEntities.ENGINE_CONTROLLER` takes `EngineTypes.controllerBlocks()`. `EngineControllerBlockEntity` gets its type by block (`engineType()`), `definition()` = the type's structure.
- **No shaft output** (`Output.NONE`, groundwork for TurboFan/TurboJet): `LevelTopologyView` makes no engine hub and no output-port component for it; the controller calls `engine.tick(environment)` itself each tick (+ `afterDrivetrainStep`). Not exercised by a test (no such type yet).
- **No starter** (`starterStallTorqueNm = 0`, `EngineDefinition.hasStarter()`): `requestStart` refuses with new notice `NO_STARTER` below `minFiringRpm`, else goes straight to RUNNING (turned by the drivetrain). Unit-tested.
- **No throttle plate** (`throttleFlowRpm = 0`, `hasThrottlePlate()`): cylinder fill = the opening (fuel quantity), pumping loss independent of it. `EngineController.throttleOpening` → overridable `fuelOpening`.
- **Diesel** `CompressionIgnitionEngineController` (all-speed governor: lever → target speed idle..limiter start, fuel = `idleBaseThrottle + idleGovernorGain × relative under-speed`) and `EngineDefinitions.DIESEL_I4`: idle ≈ 700, 230 N·m @ 2000, limiter 4200–4500, inertia 1.6, BSFC 225 / 0.84, starter 110 N·m (120-tick crank timeout fits the 20 000 FE buffer). Measured (unit test): starts in 20 ticks, idle 697, half lever 2428 RPM unloaded / 2348 with 60 N·m, ≈ 51 kW @ 3250 RPM with 150 N·m (the gasoline I4 stalls at 150 N·m), ≈ 30 % less fuel per kWh, coast-down ≈ 20 s.
- **Fuels:** new fluid Diesel (+ flowing, bucket, block, tinted water texture), tags `#diesel` and `#engine_fuel` (= #gasoline + #diesel). Engine Fuel Tanks accept any engine fuel; the engine's fuel inputs (ports, formed tank) only its own; fuel of the wrong kind that came in with a tank stays (pumpable) and the engine reports new notice `WRONG_FUEL`. GUI texts no longer say "gasoline" (Fuel, Out of fuel, Fuel burnt).
- **Content:** `simple_4_stroke_i4_diesel_engine_controller` (lang, loot keeps the engine like the gasoline one, Sable heavy, mineable), structure `structure/multiblock/simple_4_stroke_i4_diesel_engine.nbt` = the gasoline I4 file with the controller swapped (binary palette edit; same layout), advancement "engine assembled" counts it, crank-pulley animation and split model reuse the I4's (TEMPORARY), placeholder controller front texture (gasoline one with red/blue swapped).
- **Tests:** `DieselEngineTest` (7: start/idle, governor, torque + fuel vs gasoline, no plate, no starter, starter validation, wrong fuel); `DieselEngineGameTests` (3: forms and runs on diesel and refuses gasoline; gasoline engine refuses diesel; gasoline from a tank is kept and reported as WRONG_FUEL). Checks: `runData`, `build --offline` (175 unit tests), `runGameTestServer --offline` 94/94 with and without Power Grid. Client **not** launched.

## Stage Prerelease10.5 (user feedback on 10.4) — 2026-12-16

- **Clutch seized with 2 I4 + large propeller at target 6000+:** the ratio went straight to target / input, which at idle is the top overdrive; the engines bogged at ~2200 RPM and the centrifugal clutch slipped at ~20 kW until it seized. Reproduced offline in `GearboxPropellerDrivetrainTest` (engines + gearbox + clutch + `PropellerRotor`, 60 s, both gearbox kinds, 1–2 engines). Fix in `GearboxMath.desiredRatio` (used by `selectCompoundIndex` and `nextCvtRatio`), automatic-gearbox style:
  - shift points on the input speed, scaled with the power demand of the engines on the input (`RotatingMember.powerDemand`, engine = throttle while RUNNING; `HighSpeedNetworkManager.powerDemandAt`): upshift 2000→5500 RPM, downshift 1500→4500 RPM from idle to full throttle; no engine on the input (gearbox behind a gearbox, creative source) = no shift points;
  - upshifts limited to output / downshift speed and to 80 % clutch load assuming propeller-like load (∝ n²): `cbrt(0.8·rating·r0²/T_out)`;
  - saturated clutch (`isClutchSaturated`: open, or at ≥ 98 % of its centrifugal capacity, judged by torque — a speed test made the CVT flicker in the chained-gearbox GameTests) → ratio at most output / input; mechanical forced downshifts skip the hysteresis.
  - `RatioControl.tick(input, output, outputTorque, demand, target)`. Results (2 I4, target 6200): mechanical 6215 RPM, 9 % heat; CVT 6200 RPM, 4 %. 1 I4 reaches ~5150 RPM (its power limit).
- **Radiator/gearbox ports looked like engine ports:** Create's `CTModel` wrapper around the whole port model rebuilt the model data and dropped the port kind. The CT wrapper now sits only on the gearbox looks inside `EnginePortGeometry`; `EnginePortBakedModel.getModelData` merges the child's data with the kind.
- **Andesite Casings joined every formed port:** Create's casing test sees only the blockstate, so the port got a boolean `gearbox` property (set with the kind by `MultiblockFormation.setFormed`, ignored by template matching and the blockstate file). Casings join only gearbox ports. Gearboxes formed before 10.5 need re-forming.
- **Large propeller goggles:** blade fatigue % (coloured) and a repair hint; fatigue now synced to the client (on every whole-percent change and after a repair). `GoggleLines` is public.
- Checks: `build --offline` (168 unit tests), `runGameTestServer --offline` 91/91 with and without Power Grid. `runData` run earlier in this stage (no generated changes). Client **not** launched.

## Stage Prerelease10.4 (user feedback on 10.3) — 2026-12-14

- **Ponder scene 1 invisible after assembling:** Ponder's level has no model-data manager, so parts got no block-entity data and drew nothing. `MultiblockPartBakedModel.getModelData` (and the new port model) now read the block entity directly when the data is missing. **Scene 2 (`engine_ports.nbt`) left as is on user request:** its schematic was saved with the old formed blockstates (`slot`/`piece`), so members load unformed; the user re-exports it from their world.
- **Engine Port `piece` removed from the blockstate:** what a formed port belongs to is `EnginePortKind` (ENGINE, GEARBOX_INPUT, GEARBOX_OUTPUT, RADIATOR) in `EnginePortBlockEntity` (saved as "Kind", synced, model data `KIND`), set by `MultiblockFormation.setFormed` before the `formed` change (so capability/drivetrain invalidation sees it), reset to ENGINE on release. Readers use `EnginePortBlock.kind/isGearboxPiece/isRadiatorPiece(level, pos, state)` (capabilities, radiator mode sync, Power Grid starter, drivetrain topology, goggles, click handling). Formed look: one generated model per mode, `models/block/formed/port/<mode>.json`, loader `immersive_engines:engine_port` (`EnginePortGeometry` / `EnginePortBakedModel`, kinds with optional extra y, e.g. the fuel pipe +90°); blockstate = `formed` × `mode`. Hitbox via `FormedShapes.shapeOrNull(state, piece)`; port is `dynamicShape` now. `MultiblockFormation.PIECE` property deleted (structure `piece` numbers stay as definition data). Create CT: ports join Andesite Casing whenever formed (the predicate only sees the blockstate; engine/radiator looks have no casing sprite, so only a neighbour's border can change — cosmetic). **Old worlds:** ports in gearboxes/radiators formed before 10.4 read as ENGINE kind → re-form those.
- **Clutch textures:** `high_speed_clutch_side_disengaged.png` / `high_speed_automatic_clutch_side_disengaged.png` (copies with a 2 px red line through the coloured band, TEMPORARY like the originals); blockstates switch on `engaged` (`IEBlockStateProvider.clutch`).
- **Large propeller fatigue kept + repairable:** `IEDataComponents.BLADE_FATIGUE` (double) is copied to the dropped item by the loot table (`collectImplicitComponents`) and applied on placement; `LargePropellerItem` (own BlockItem) shows it as a durability bar + tooltip line, unworn drops still stack. An Engine Repair Kit used on a stopped propeller removes 25 % of the fatigue limit (`HighSpeedLargePropellerBlockEntity.repair`, messages `propeller.repaired/repair_running/not_worn`, repair sound); the repair kit tooltip mentions it. Gigantic rotors unchanged (not repairable).
- **Analyzer:** parts that cannot overspeed (shafts, gearboxes, clutches, converter, alternator, dynamometer, gearbox multiblock) have `NetworkTopology.NO_LIMIT` (the old 10 000 RPM `SAFE_RPM` constants are deleted) and show "Speed: N RPM" without a limit (`analyzer.speed_no_limit`); engines and propellers keep their limit. Blade fatigue line of the large and gigantic propeller no longer repeats "safe up to" (the speed line shows the same 6000 RPM).
- **Results:** `runData --offline` (port/clutch blockstates, 13 port models, 4 clutch models, propeller loot); `build --offline` **166/166**; `runGameTestServer --offline` **91/91 with and without Power Grid** (new: propeller fatigue item round trip + repair kit via `useBlock`; gearbox test checks port kinds GEARBOX_INPUT/OUTPUT and the reset). `runClient --offline` reached the block atlas and sound engine with no mod warnings (closed by Claude). **Not seen in a world/Ponder.**

## Stage Prerelease10.3 (Multiblock Parts, IE style) — 2026-12-14

- **Forming** (`MultiblockFormation.tryForm`): every member except the controller and `FormedMemberBlock`s (= the Engine Port: modes, Create pipes, Power Grid wires) is replaced by **`multiblock_part`** (`block/custom/MultiblockPartBlock`, no item). Its only blockstate is `facing` (6-way structure facing, rotated by `rotate`/`mirror`, so Sable's rotated disassembly stays correct); its block entity `MultiblockPartBlockEntity` stores the multiblock id and the controller-local offset (saved + synced; model data for rendering). From these the part knows its controller (`originFor`) and its original block (`member.stateFor(facing)`). Controllers and ports keep `formed` (+ port `piece`). Contents are handed over via `MultiblockController.absorbMember` (then `Clearable.tryClear`, nothing spills).
- **Disassembly** (`release`): controller first, then every loaded part of this structure is set back to the exact structure-file state; `restoreMember` gives contents back, `afterRelease` drops the rest. Breaking/replacing a part (not moving it: `isMoving` = Sable/contraptions) calls the controller's `onMemberChanged` → validation fails → disassembly. The broken part drops its **original block's loot** (`getDrops` delegates, same tool); mining speed, harvest tool and pick-block also delegate. Parts never occlude/block light (shade 1.0), pistons cannot push them, `#sable:heavy`.
- **Orphans:** a part whose loaded controller no longer owns it turns back on random tick (`healOrphanedPart`); `tryForm` heals orphans in its layout first, so they are claimable. A part of another live structure → "already belongs to" message.
- **Formed validation** (`validate`): positions must hold this structure's part (id, offset, facing) or a formed matching `FormedMemberBlock`; `validateForForming` = the 10.2 exact match.
- **Controller hooks** (`MultiblockController` defaults): `absorbMember`, `restoreMember`, `afterRelease`, `useItemOnPart`, `useWithoutItemOnPart`, `partFluidHandler`. **Engine:** fuel moves from the Fuel Tank into the controller (`fuel` FluidTank, capacity = tanks × 8000 mB, saved, never on the controller item) and back on disassembly; fuel of a broken tank is lost (as before). The formed tank part exposes that fuel as a capability and takes buckets; the formed hatch part does service/report; a loose hatch says "Assemble the engine first".
- **Removed blockstates/blocks:** `slot` (and `SlottedMultiblockPart`), `piece` and `formed` on casing/cylinder/head/tank/hatch/gigantic casing/mount (now plain blocks; classes `EngineCasingBlock`, `EngineMemberBlock`, `GiganticPropellerCasingBlock`, `HorizontalMultiblockPartBlock`, `GearboxCasingBlock` deleted). Gearbox Andesite Casings are parts now (the `gearbox_casing` block, its `formedAs` swap, models, loot, tag entries and lang key are gone). The old member base class is now `FormedMemberBlock` (ports only). Only controller cells remain as generated split-cell models.
- **Rendering** (client): `models/block/multiblock_part.json` (hand-written, loader `immersive_engines:multiblock_part`, `split_models`: I4 + Radiator) → `MultiblockPartGeometry` bakes each whole model once per facing and splits all cells (`SplitCellGeometry.split`, shared with controllers, keeps the 10.1 AO fix); `MultiblockPartBakedModel` picks the cell from model data, or for multiblocks without a split model (gearboxes, gigantic propeller) delegates everything (quads, render types, AO, model data, particle) to the original block's model. Create CT: `multiblock_part` registered as an Andesite-Casing casing (gearbox casings join; an engine part touching a gearbox could too — cosmetic).
- **Hitboxes:** `data/immersive_engines/formed_shapes/multiblock/<id>.json` (`blocks` by structure-file block id, `positions` "right,up,back" override; else full cube) via `PartShapes`; per-block files kept for controllers/ports. The 5 old per-member files were merged into the I4 file (same boxes, lower casings as positions).
- **Ponder:** `EngineScenes.transformEngine` now places parts + their block-entity NBT (`util` parameter added). Not seen in a Ponder by Claude (Ponder must pass model data for the cells to show).
- **Old worlds:** formed structures saved before 10.3 have unformed-looking members (old properties dropped) and a formed controller; the first check releases them → re-form at the controller. Old `gearbox_casing` blocks are gone.
- **Results:** `runData --offline` (blockstates simplified, `multiblock_part` blockstate, 49 cell models + gearbox casing files removed, tags); `build --offline` **166/166**; `runGameTestServer --offline` **90/90 with and without Power Grid** (MultiblockGameTests rewritten: parts carry offset/original/controller, exact restore incl. hatch facing, original drops with a pickaxe, fuel 3000 mB tank → engine → tank, tank capability through the part, orphan heal + claim, per-position hitboxes; existing engine/gearbox/radiator/gigantic/maintenance/Sable tests adapted — the Sable test assembles a running engine onto a ship and disassembles it rotated 180°: parts keep their offsets, facing rotates to SOUTH, structure valid). `runClient --offline` reached the block atlas and sound engine with no model errors (closed by Claude). **Not seen in a world.**

## Stage Prerelease10.2 (structure files + exact matching) — 2026-12-14

- **Layouts are structure files now** (IE style): `src/main/resources/data/immersive_engines/structure/multiblock/<multiblock id>.nbt` (vanilla structure-template NBT, as a Structure Block saves it; also usable with `/place template immersive_engines:multiblock/<id>`). Exported once from the old Java layouts (identical positions and member order). Read from the mod jar (classpath) on first use by `multiblock/MultiblockTemplate`: exactly one controller, any horizontal facing (defines the front); air and structure voids = don't care; BE data/entities ignored; offsets normalised to controller-local (right, up, back) and states rotated to a north-facing controller.
- **Exact matching** (`MultiblockMember#matches`): same block and same blockstate as the file, rotated with the structure (`BlockState#rotate` for horizontal facings; direction/axis properties mapped through the vertical frame for UP/DOWN). Ignored runtime properties: formed, piece, slot, Engine Port mode, waterlogged, powered, enabled, lit. `alternatives` are accepted by block type (I4 port slots accept an Engine Port). A right block with a wrong direction property gives the "faces the wrong way" message with a relative hint (new lang keys `relative.up` / `relative.down`).
- **Code roles** (`MultiblockDefinition.builder`): `alternative(offset, block)`, `piece(offset|block, n)`, `formedAs(block, block)`, `vertical()`. Roles at offsets that the file does not have throw (protects against an edited file). `IEMultiblocks` keeps only these roles + `I4_PORT_SLOTS`. `MultiblockMember` lost `requiredFacing` (the file says it), `block()` returns the Block. `StructureOrientation` gained `toLocal`, `transform(direction, from, to)`, `rotation(from, to)` (3 unit tests).
- GameTests now build structures from `member.stateFor(facing)`.
- **Results:** `build --offline` **166/166** unit tests; `runGameTestServer --offline` **89/89 with and without Power Grid**. Client not launched.
- Tooling note: pipe Gradle output to a log file with `timeout`; a `gradlew … | grep` pipeline once kept waiting ~9 min after the build had finished (likely the daemon holding the pipe).

## Stage Prerelease10.1 (multiblock lighting fix) — 2026-12-14

Part of the user's Prerelease10 request (multiblock rewrite IE-style + "attempt fixing the lighting problem"), split into substages 10.1–10.4.

- **Cause found (NeoForge 21.1.265 sources):** the `neoforge:obj` loader builds quads with `QuadBakingVertexConsumer`, whose `hasAmbientOcclusion` defaults to false and is never set by `ObjModel`. For such quads `ClientHooks.calculateFaceWithoutAO` (called from `ModelBlockRenderer.renderModelFaceAO`) uses one brightness/light value for the whole face → every formed OBJ multiblock (I4 engine, Radiator) was flat-lit like pre-1.8 Minecraft. JSON models were not affected (their quads keep AO).
- **Fix:** `SplitCellGeometry` re-creates each cell quad with the whole model's AO flag (`whole.useAmbientOcclusion()`; JSON `"ambientocclusion"`, default true). Formed parts still return shade brightness 1.0 (they do not darken each other, so no dark holes); smooth light interpolation and AO from surrounding world blocks now apply.
- **Known limit:** a face that crosses a cell border is still drawn by one block; vanilla AO extrapolates for vertices outside that block, which can look slightly off — split long faces at block borders in Blockbench.
- **Results:** `build --offline` passed, **163/163** unit tests. Client not launched; not seen in a world by Claude.

## Stage Prerelease8 (user feedback round) — 2026-12-13

- **Fluids washed blocks away (bug):** vanilla `FlowingFluid.canHoldFluid` replaces any state that is not `blocksMotion()`, and `BlockBehaviour.calculateSolid` says "not solid" for custom/small collision shapes (formed hitboxes, shafts). Fix: `.forceSolidOn()` in `IEBlocks.metal()` and on `GEARBOX_CASING`. Hitboxes unchanged, no new block states (no waterlogging). New `gametest/FluidResistanceGameTests`: every state of every non-fluid block `blocksMotion()`; water in a stone basin spreads but leaves a High-Speed Shaft. **Negative check:** without `forceSolidOn` both fail (formed fuel tank, shaft replaced by water).
- **Radiator:** formed right-click on the controller and right-click on radiator ports now do nothing (`PASS`; goggles show the status). Removed lang keys `message.immersive_engines.radiator.status`, `status_unavailable`, `message.immersive_engines.engine_port.radiator` and `EnginePortBlock.MSG_RADIATOR`.
- **Radiator ports:** extra +180° Y rotation removed (the user re-authored the port models with the pipe on +Z / the back).
- **Radiator Controller (unformed):** every face except the front uses `radiator_casing` (orientable side/top; the parent uses top for the bottom).
- **Ponder tag descriptions** restored to the pre-Prerelease7 wording (titles unchanged): "Components which are part of an Engine", "How to use and maintain your Engine", "Components which can be used in a High-Speed Drivetrain".
- **Explained, not changed:** multiblock smooth lighting (formed parts return shade brightness 1.0 / light block 0 / empty occlusion so neighbours do not get dark holes; this also removes AO corner darkening, so formed engines look flat-lit). Immersive Engineering approach to OBJ models with vanilla-looking parts.
- **Results:** `runData --offline` OK (2 written: `engine_port` blockstate, `radiator_controller` model); `build --offline` **163/163** unit; `runGameTestServer --offline` **89/89 with and without Power Grid**. Client not launched.

## Stage Prerelease7.2 (user's Radiator port models) — 2026-12-13

- **User models** `models/block/formed/radiator/radiator_port_in.json` / `radiator_port_out.json` (Blockbench JSON, Create's `create:block/pipes` + `textures/block/radiator_port_in/out.png`); fixed their particle path (`immersive_engines:block/radiator_casing`). Authored with the pipe pointing north (−Z) → blockstate +180° (ports sit on the back face). Replaces the generated placeholder `formed/radiator/port`.
- **Which model where:** "in" (red marker, edge highlight and open face on top) = top port = Hot Coolant in; "out" (blue, bottom face) = bottom port = Coolant out — as the ports already worked. The user wrote "in is the bottom one"; the models only fit the other way (an "in" at the bottom would show its top face inside the cube and leave a hole underneath), so the roles were kept. Swapping = exchange `RADIATOR_INPUT` / `RADIATOR_OUTPUT` in `IEMultiblocks`.
- **No extra block states:** both radiator ports had identical states (piece 3; their mode is ignored), so the radiator now sets the port **mode** as a look selector: input → `COOLANT_HOT_OUT` (`RadiatorControllerBlockEntity.INPUT_PORT_MODE`), output → `COOLANT_COLD_IN` (`OUTPUT_PORT_MODE`); datagen picks "out" for the cold mode, "in" otherwise. Set after forming and on every valid structure check (`syncPortLooks`, so radiators formed earlier fix themselves); reset to POWER_OUTPUT after release (`resetPortLooks`, after release so no controller is notified). Capabilities check the radiator piece before the mode, so the modes change nothing else. (A fifth PIECE value would have cost ≈ 1,000 states.)
- **Datagen note:** one `runData` failed with an `ExceptionInInitializerError` → Create Registrate "Found unused register callbacks" during parallel mod loading, no frame from this mod; an identical rerun passed. Looks like a startup race in another mod — rerun if it happens.
- **Results:** `runData --offline` OK (2nd run); `build --offline` 163/163; `runGameTestServer --offline` **87/87 with and without Power Grid** (new: port looks applied after forming; reset to Power Output when broken); client reached resource load, no model errors. Not seen in a world by Claude.

## Stage Prerelease7.1 (user's Radiator OBJ from Blockbench) — 2026-12-13

- **User model** `models/block/formed/radiator/radiator.obj` + `.mtl`, texture `textures/block/formed/radiator/radiator.png` (128²), particle `radiator_casing`. The old placeholder OBJ is removed.
- **Blockbench OBJ rules** (record for every future split model): Blockbench writes UVs OpenGL-style → `"flip_v": true`; it centres the model on its block grid → a root `"transform": {"translation": [...]}` in the model JSON moves it into split-model space (controller cell 0..1). Radiator: `[0.5, -1, 1.5]` (export spans x −1.5..1.5, y 0..3, z −1.5..1.5 → x −1..2, y −1..2, z 0..3). NeoForge applies the root transform to OBJ models (`ObjModel` 21.1.265, `owner.getRootTransform()`).
- **"Z-fighting"** on the top of the front-right fin was a zero-height UV in the export (all four v = 0.9296875, so it samples a texel border and flickers); patched in the OBJ to the 1 px strip the other fins use. **Fix it in the .bbmodel too, or the next export brings it back.**
- `SplitCells.cellOf(..., minCell, maxCell)`: a face on the model's outer surface that faces inwards goes to the cell on its other side instead of being dropped (unit test). Safety net only: the user's model has no such face (an earlier count of 32 was a script error).
- **Results:** `build --offline` 163/163; client reached resource load, no error for the new radiator model. Not seen in a world by Claude.

## Stage Prerelease7 (Ponder translations, cooling buff + airflow, goggles, fixes) — 2026-12-12

User was on mobile data (Prerelease6 session; not changed since): committed locally only, **push pending**.

- **Ponder (user's scenes now committed):** every scene title/text and tag has an English entry in `en_us.json` (`immersive_engines.ponder.<scene>.header` / `.text_N`, `immersive_engines.ponder.tag.<tag path>` / `.description`); the default strings in code were reworded to match. Fixed: the High-Speed tag had the same id as the Using tag (`engine/operation`) → now `engine/high_speed_components`. `EnginePortMode.Group.COOLANT` moved to the **end** of the cycle (power → fuel → energy → redstone control → redstone output → external cooling), so `OperationScenes.portsUsage`'s cycle counts show the right modes again (Prerelease6 had put it before redstone control). **Text numbering:** adding/removing a `.text(...)` renumbers the later `text_N` keys.
- **Slot limit** `MultiblockFormation.MAX_SLOT` 31 → **127**. Cost check (all combinations of a block's properties are created at startup): slotted blocks went from 1,568 + 896 (hatch) to 6,272 + 3,584 states (+≈ 7,400; vanilla has ≈ 27,000 and Create many thousands), generated blockstate JSON ≈ 0.3 → 1.1 MB in `src/generated`. Linear and cheap; it would only get expensive if SLOT were combined with more properties (e.g. on the Engine Port with its 12 modes).
- **Cooling buff:** `ExternalCooling` 400 J/mB (was 200), engine loop 400 W/K (was 100), radiator now `300 W/K × (90 °C − ambient) × airflow` = 21 kW at 20 °C (was a flat 10 kW). Answer to "is coolant scaled with temperature": engine side yes (∝ engine T − coolant T), radiator now yes (∝ 90 °C − ambient; ambient is still a fixed 20 °C everywhere, no biome temperatures). Test: turbo + 4 Insulation I4 at full power for 15 min overheats without the loop, stays RUNNING < 100 °C with one radiator.
- **Airflow (Sable):** `compat/sable/AirSpeedSampler` (`Sable.HELPER.getContaining` + `getVelocityRelativeToAir`, sampled once a second; 0 off a sub-level). `ExternalCooling.airflowFactor(v) = 1 + min(v, 60)/30` (× 2 at 30 m/s, max × 3) multiplies the engine's own cooling (`EngineEnvironment.airSpeedMs`) and the radiator.
- **Telemetry:** coolant split into two rows (13 structure, 14 external cooling kW, 15 coolant cold / hot mB). Flicker: kW is averaged over ~1 s in `EngineController`; tank levels are averaged in the screen and shown in 10 mB steps with hysteresis.
- **Goggles (Create `IHaveGoggleInformation`):** Engine Port shows "Mode: <group>" and the sub-mode beneath (or gearbox note / radiator role + that tank); Radiator Controller shows cooling kW / capacity, airflow, both tanks (synced to the client every 10 ticks when changed). Formed radiator right-click → action bar instead of chat. Keys `gui.immersive_engines.goggles.*`.
- **Pipes on forming (bug):** members are formed before the controller, so the ports' neighbour updates found no formed owner → Create pipes stayed unconnected. `MultiblockFormation.refreshMembers` now invalidates capabilities and sends shape + neighbour updates around every member with a block entity after the controller is formed (all multiblocks). GameTest `formingConnectsAdjacentCreatePipes` (checked: fails without the fix).
- **Radiator ports moved** to the back face: top centre = Hot Coolant in, bottom centre = Coolant out (crafting-grid slots 2 / 8 seen from behind). Port model stub points out of the back; placeholder OBJ regenerated (scratch generator, port cells (0,±1,2) empty).
- **Results:** `runData --offline` OK; `build --offline` **162/162**; `runGameTestServer --offline` **86/86 with and without Power Grid**; `runClient --offline` reached block atlas + shaders, no model/texture errors (closed). **Not seen in a world by Claude:** goggle overlays, the moved ports and their pipes, the smoothed telemetry, airflow on a flying ship.

## Stage Prerelease6 (external cooling: Radiator, coolant ports, coolant fluids) — 2026-12-11

User was on mobile data: committed locally only, **push pending**.

- **Ponder translations (question):** Ponder 1.0.82 uses the strings in `.title(...)` / `.text(...)` only as defaults for data generation; in game it looks up translation keys (`PonderLocalization.getSpecific` → `I18n.get`): scene title `immersive_engines.ponder.<scene id>.header`, texts `immersive_engines.ponder.<scene id>.text_1`, `text_2`, … numbered in the order they are added in the scene (`PonderScene`: `textIndex` starts at 1), shared texts `immersive_engines.ponder.shared.<key>`, tags `immersive_engines.ponder.tag.<tag>` + `.description`. With the hand-written lang file, add these keys to `en_us.json` (and other languages); Create instead generates them in datagen with `PonderIndex.getLangAccess().provideLang(modid, consumer)`. Not implemented (user's Ponder work is uncommitted WIP).
- **Fluids** `coolant`, `hot_coolant` (source/flowing, liquid blocks, buckets, water textures tinted cyan / orange — TEMPORARY), like gasoline. Coolant recipe: Create mixing, 1000 mB water + 2 sugar + 1 lapis → 1000 mB (`data/immersive_engines/recipe/mixing/coolant.json`, format checked against Create 6.0.10's own mixing recipes).
- **Port modes:** new group COOLANT ("external cooling") between energy and redstone control, sub-modes `coolant_hot_out` (drain-only Hot Coolant) and `coolant_cold_in` (fill-only Coolant), Create-pipe look like the fuel port.
- **Model** `simulation/engine/ExternalCooling` (pure, `ExternalCoolingTest` 4 tests): coolant carries 200 J/mB; engine side takes 100 W/K × (T − (ambient + 10 °C)) on top of its own cooling (≈ 8 kW at 110 °C, enough to hold the I4 at full load) while it has Coolant and room for Hot Coolant; radiator rejects 10 kW (2.5 mB/tick). `EngineController.coolExternally` after the temperature update via new `EngineEnvironment.circulateCoolant` (default 0); `externalCoolingW()` for the GUI.
- **Engine:** `block/entity/CoolantLoop` (one-way input/output tanks + 1:1 transfer; shared with the radiator), 1000 mB each, saved with the engine (also in the controller item); telemetry line "External cooling: kW (coolant / hot mB)" (menu data 26–28).
- **Radiator** (`IEMultiblocks.RADIATOR`, `RadiatorControllerBlock` / `RadiatorControllerBlockEntity`): solid 3×3×3, controller in the front-face centre, input port (left, Hot Coolant in) and output port (right, Coolant out) in the side-face centres, 24 Engine Casings. Right-click forms; formed right-click shows the tanks; analyzer lines. Ports: `EnginePortBlock.PIECE_RADIATOR` (3), role by position, mode ignored (message). Casings: `EngineCasingBlock.PIECE_RADIATOR` (2), formed hitbox full cube. Recipe: copper sheets + iron bars + Engine Casing (config `recipes.radiatorController`).
- **Split OBJ:** `models/block/formed/radiator/radiator.json` + `radiator_placeholder.obj/.mtl` (TEMPORARY, generated: one quad per exposed cell face, grille front/back/top, casing sides/bottom, panel on the controller cell, port cells empty). Datagen `splitPart` now picks the I4 or radiator split model per state (`splitFor`). `MultiblockFormation.MAX_SLOT` 15 → **31** (24 casings; only slotted part blocks have the property, a few hundred states each). Placeholder textures `radiator_grille`, `radiator_controller_front`, `engine_port_coolant` (generated).
- **Results:** `runData --offline` OK (47 files written; 25 radiator cells); `build --offline` **159/159**; `runGameTestServer --offline` **85/85 with and without Power Grid** (new: radiator forms with slots > 15, one-way typed ports, cools ≈ 2.5 mB/tick, coolant conserved; full loop engine ↔ radiator with the test acting as pipes: hot engine cools faster, 1000 mB conserved); `runClient --offline` reached the block atlas and shaders with no model/texture errors (closed). **Not seen in a world by Claude:** the formed radiator look, pipes/pumps with real Create blocks.

## Verified results (2026-11-29, Stage 2)

| Check | Result |
|---|---|
| `./gradlew runData --offline` | **Passed**; 60 files in cache (4 written: lang, controller blockstate, formed model, item model) |
| Reference check (scratch script) | 94 mod model/texture references, **0 missing** |
| `./gradlew build --offline` (incl. `test`) | **Passed** |
| `./gradlew test` | **13/13 passed** (`StructureOrientationTest` 6, `StructureValidatorTest` 7). First run downloaded JUnit (user allowed downloads that day). |
| `./gradlew runGameTestServer --offline` (Stage 2) | **All 11 required GameTests passed** (formation, missing/wrong part, wrong hatch facing, break/replace part, remove/rotate controller, re-form after repair, stale part heal/claim, periodic check) |
| `./gradlew runClient --offline` | Stage 2: client launched to resource load, no warnings. **Not re-run for 2.1** (Claude cannot close the client window; auto-mode denies stopping the process). |
| User in-game test (Stage 2) | **Passed** — user reported everything works in-game. |
| **Stage 2.1 (2026-11-29)** | `runData --offline` passed (7 files written: 6 formed pieces + lang); reference check 110 refs / 0 missing; `build --offline` incl. 13 unit tests passed; `runGameTestServer --offline` **12/12 passed** (new: wrong-orientation result, formed blocks invisible/non-occluding/light-transparent, restored on release). Dedicated GameTest server did not load client classes. **Transformed rendering not seen by Claude** — user must verify. |
| **Stage 2.2 (2026-11-29)** | `formed` boolean → `FormedState` enum; BER/client package removed; `runData --offline` passed (6 blockstates rewritten, stale formed controller model removed); reference check 147 refs / 0 missing; `build --offline` incl. 13 unit tests passed; `runGameTestServer --offline` **12/12 passed**. **Not seen in-game by Claude.** |
| **Stage 3 (2026-11-29)** | `test --offline`: **29/29 passed**, 30/30 after the soft-limiter fix (17 `EngineControllerTest`, 13 multiblock). `runData --offline` passed (lang, fluid tag, gasoline blockstate/model, bucket model, pulley + front cover models). Reference check: 150 OK + 1 checker false positive (bucket `fluid` key). `build --offline` passed. `runGameTestServer --offline`: **18/18 passed** (19/19 after adding the Creative Energy Source test) (12 multiblock + 6 engine: start/run/structure-break stop, no-fuel stall, no-energy refusal, non-gasoline rejected, FE not extractable, persistence). Client **not launched** by Claude (cannot close it afterwards). |
| **Heavy-engine tuning (2026-11-30)** | `test --offline` **31/31 passed** (new `heavyCrankStartsAndRevsSlowlyButStillCoastsDownInReasonableTime`); `build --offline` passed; `runGameTestServer --offline` **19/19 passed**. Feel **not seen in-game by Claude**. |
| **Stage 4 (2026-11-30)** | `runData --offline` passed (gearbox axis models, dynamometer block/item/loot, lang, tags). `build --offline` passed. `test --offline` **53/53 passed** (18 engine, 13 multiblock, 10 `NetworkTopologyTest`, 8 `DrivetrainSolverTest`, 4 `AutomaticClutchLogicTest`). `runGameTestServer --offline` **24/24 passed** (5 new: shaft drives dynamometer + breaking it disconnects, side-on shaft does not connect, gearbox 2:1 speed/torque, manual clutch disconnect/reconnect, automatic clutch trip/re-engage). Client **not launched** by Claude. |
| In-game manual behavior | **Not verified by Claude** — see checklist in the Stage 2 report |
| Save/reload and chunk-unload behavior | **Not verified** (no automated test possible here); logic is unit-tested at validator level |

## Known risks / items to verify

- Sable is now a **required** mod (user may want it optional later; would need the propeller BE behind a separate class).
- Engine-on-ship behaviour verified via Sable API calls in GameTests, not via Aeronautics' Physics Assembler block in a real world.
- Starter cannot crank against several propellers (inertia) — gameplay note; a clutch is the intended workaround.
- GameTests + their template live in the main source set (registered only when GameTests are enabled; the 110-byte template ships in the jar).
- `StructureValidatorTest` keeps a manual copy of the I4 offsets (IEBlocks cannot load without the game bootstrap).
- `build.gradle` `idea { downloadSources/downloadJavadoc = true }` may download source jars on IntelliJ sync.


## Next action

ReleaseCandidate2: check the recipes in JEI/EMI (every block/item except the Alternator without Power Grid), and that `immersive_engines-common.toml` lists a switch per recipe (turn one off, /reload, recipe gone); old worlds with Creative Energy Source/Dynamometer blocks lose them (expected). ReleaseCandidate1: no gameplay change; check that the Ponder scenes show English texts (marine scene). Prerelease12.7.3: build the marine diesel with the staircase, form it, walk up the stairs to the walkway (steps half a block high), look at the stairs from all sides; open its Ponder scene (camera goes up 4 while the layers build, then back down; formed ports are full blocks). Prerelease12.7.2: right-click an engine port (screen, descriptions, current mode framed, air group only with an air mod), maintenance screen opens without flicker and greys Repair/Change oil without a kit/oil, no slit between a skirt port and the casing next to it, gearbox port click says nothing. Prerelease12.7.1: check the diesel I4 cylinders (no flicker), the maintenance screen (nothing overlaps), coloured coolant buckets, the hatch on the Electric Engine and Turbofan (re-form them), the giga_prop advancement when forming a gigantic propeller. Prerelease12.7 (art pass) committed. Check in game: every block and item has its new texture (no purple-black), both I4s look different when formed (gasoline: red valve cover, spark plugs; diesel: green, injectors) and the crank pulley still sits on the front; side Engine Ports still fit the skirts; alternator and gigantic propeller controller faces; the maintenance screen (empty hand on a formed hatch), deposits burning off at high load; air/exhaust ports only with an air mod (TFMG ids unverified). Next: 1.0 polish (user decides). Prerelease12.3: rebuild 3 diesels → CVT → manual clutch → marine; toggling must not add speed; use Heavy duty on the CVT. Prerelease12.2: listen to the marine diesel (detonations), redstone into a control port from above/below/sides, unassembled ports, clutch tooltip. Prerelease12.1: check the marine diesel starts from an I4 through a gearbox (rev the I4; request the start while it turns), front/back port stubs point out of the structure (re-form), the no-starter text fits. Prerelease12 (Gigantic Marine Diesel + gearbox clutch mode). Check in game: build the marine diesel from the structure (support the scaffolding walkway), form it, fill diesel; drive it with an I4 through a gearbox (Heavy duty clutch, low target, e.g. 100–150 RPM on the marine side) until it fires (≈ 9 s warm, longer cold), then run it into a second gearbox (Heavy duty) up to a propeller; count the radiators needed at full load; listen to the sound. Next: the user's formed model / hitboxes / Ponder for it. Prerelease11.1 committed and pushed (user on Wi-Fi 2026-12-16): check the wrong-fuel GUI line, the diesel hitbox, the diesel sound and its ≈ 3 s cold start. Prerelease11 committed and pushed (user on Wi-Fi 2026-12-16). 11 checks: the diesel controller and Diesel fluid/bucket appear; a diesel I4 forms (same layout as the gasoline one), takes only Diesel at its tank/ports, starts fast, its throttle sets a governed speed; a gasoline engine refuses Diesel; GUI fuel texts are neutral. Next: the user's diesel model/sounds/Ponder; Electric engine needs an energy-driven runtime; TurboFan needs a thrust output (Output.NONE + Sable force). Prerelease10.5 committed and pushed (user on Wi-Fi 2026-12-16), together with the user's Ponder scene edits and re-exported schematics. 10.5 checks: 2 I4 into a gearbox into a large propeller at 6200 RPM no longer overheats the clutch; radiator and gearbox ports show their own looks; Andesite Casings join only gearbox ports (re-form old gearboxes); goggles on a large propeller show blade fatigue. Next stage: Prerelease11 (Diesel engine + engine type groundwork). Prerelease10.1–10.4 committed and pushed (user on Wi-Fi 2026-12-14). 10.4 checks: Ponder engine scene shows the parts; gearbox/radiator ports look right after re-forming; disengaged clutches show the red line; a worn large propeller keeps its fatigue bar when broken and a repair kit fixes 25 %; analyzer on a shaft shows no limit. Check in game first: form the I4, Radiator, both gearboxes and the gigantic propeller (each facing); formed looks/lighting, hitboxes, breaking one part drops it and restores the rest exactly, fuel survives a disassembly, hatch service + tank buckets on the formed engine, gearbox casing connected textures, Ponder engine scene. Earlier: Prerelease8 (`25eccd5`). Check in game: water/lava next to formed engines, shafts and converters no longer destroys them; Radiator right-clicks are silent; port pipes point out of the back; controller sides are Radiator Casing. Earlier, still to check: the port models (top = in, bottom = out). Also check the Radiator model in game (offset, textures, the fixed fin). User should check: goggles on Engine Ports (mode + sub-mode) and the Radiator (cooling, tanks); Radiator ports now on the back face (top = Hot Coolant in, bottom = Coolant out); pipes connect when forming; telemetry rows 13–15 fit and stop flickering; a turbo I4 stays cool with one radiator; Ponder texts show the English lang entries. Next: wait for the user (planned: a gigantic engine). Suggested first action: `git log -3`, `git status`, this file.
