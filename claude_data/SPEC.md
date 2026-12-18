# SPEC.md — Create Aeronautics: Immersive Engines

## 1. Vision

Create **Create Aeronautics: Immersive Engines**, a Minecraft 1.21.1 NeoForge addon focused on immersive, mechanically plausible engines and a dedicated high-speed drivetrain for Create Aeronautics airships and sublevels.

The intent is not to make another simple engine block that outputs ordinary Create rotation. Engines should have meaningful starting procedures, fuel and power delivery, RPM, torque, temperature, cooling, maintenance, sound, wear, failure states, and physical consequences. The high-speed drivetrain should be its own coherent network, with carefully defined conversion points into Create.

This is a staged project. Build a sound foundation first, then implement and verify one subsystem at a time.

## 2. Target environment and dependencies

- Minecraft 1.21.1
- NeoForge 21.1.x, pinned to the exact compatible version chosen by the starting template and dependency matrix
- Java 21
- Create Aeronautics and its matching Sable dependency/API, using exact compatible versions verified during implementation
- Create, at a version compatible with the selected Aeronautics/NeoForge combination
- Optional Create: Powergrid compatibility for electric starting, only if it can be integrated safely without making Powergrid a required dependency

Do not update Minecraft, NeoForge, Java, Create, Aeronautics, or Sable independently without checking compatibility and obtaining user approval where the change affects the agreed target.

## 3. Global design principles

1. **Immersion over convenience:** engines have operating states and meaningful mechanical behavior, not just a configurable RPM output.
2. **Separate simulation from presentation:** server-authoritative engine/network logic; client-side models, screens, sounds, and effects.
3. **Separate networks:** IE-RPM is an addon-owned high-speed network, independent of Create rotation. The converter is the explicit bridge.
4. **Real compatibility:** use actual target-version APIs. No guessed method names or fake Sable integration.
5. **Multiblock forming (user decision 2026-12-14, Prerelease10, Immersive Engineering style):** forming turns every member into a generic **Multiblock Part** block (small block entity: multiblock id + offset from the controller; blockstate: structure facing) that draws its slice of the multiblock model, its hand-written hitbox, and drops/mines like its original block. Disassembly restores the exact blocks of the multiblock's **NBT structure file** (`data/immersive_engines/structure/multiblock/<id>.nbt`), which is also the layout and must be matched exactly (blockstates, e.g. facing). Controllers and Engine Ports stay their own blocks (state/function). Supersedes the earlier "keep constituent blocks visible" goal.
6. **Incremental implementation:** compile and test after each subsystem; keep `PROGRESS.md` honest.
7. **Server safety:** no client-only classes on dedicated-server code paths; synchronize only the state needed by clients.

## 4. Engine architecture

### 4.1 Shared engine controller

Create a shared Java `EngineController` base abstraction/class for common engine behavior. Specific engine controllers should extend or compose this shared logic rather than duplicating it.

Every engine type has its own Engine Controller block and GUI. The controller is the interaction/configuration point for that engine and exposes relevant operating information such as state, RPM, load/output, fuel, temperature, and faults, as appropriate to that engine.

The implementation should keep clear boundaries between:
- engine definition/configuration (type-specific limits and behavior);
- runtime state (current RPM, temperature, fuel, starter state, faults, etc.);
- multiblock validation/structure state;
- power/fuel/energy input and output;
- GUI and client presentation.

The exact class and block-entity arrangement should follow NeoForge 1.21.1 patterns and the actual project architecture. The named `EngineController` is a design requirement, not permission to invent unsupported framework APIs.

**Decided (Prerelease11): engine types.** Every engine is an `EngineType` (`api/engine`), registered with `EngineTypes.register` from a mod constructor (the mod's own in `IEEngineTypes`): controller block (an `EngineControllerBlock` sharing the controller block entity, whose valid blocks are all registered controllers), structure + port slots (registered with `IEMultiblocks.register`), `EngineDefinition` + runtime factory, fuel tag (or none) and output (`SHAFT` = drivetrain member; `NONE` = not on the drivetrain, the controller steps it itself — for a future TurboFan/TurboJet, which turns fuel into thrust). Options in the definition: no starter (`starterStallTorqueNm = 0`: starts only while the drivetrain turns it past its firing speed, e.g. the planned gigantic engine) and no throttle plate (`throttleFlowRpm = 0`: diesel fuel-quantity control). Engine Fuel Tanks hold every engine fuel (`#immersive_engines:engine_fuel`); each engine burns and accepts only its own and reports WRONG_FUEL otherwise. Planned types: Gas (I4, done), Diesel (I4, done), Electric (needs an energy-driven runtime instead of fuel), TurboFan/TurboJet (thrust output, not yet).

**Decided (Prerelease11): Simple 4 Stroke I4 Diesel Engine** (`simple_4_stroke_i4_diesel_engine`, controller `simple_4_stroke_i4_diesel_engine_controller`, fuel Diesel): same layout and port slots as the gasoline I4 for now; compression ignition, all-speed governor (lever = target speed), 230 N·m @ 2000 RPM, limiter 4200–4500, ≈ 30 % less fuel per kWh, heavier crank. Formed look, sounds and Ponder are the gasoline I4's until the user makes its own.

**Decided (Prerelease12): Gigantic Marine Diesel** (`gigantic_marine_diesel`, controller `gigantic_marine_diesel_controller`, fuel Diesel): the user's 4 × 7 × 11 structure with 4 fuel tanks and a scaffolding walkway; Engine Port slots all around the bottom layer. Very slow (idle 120, governed ≈ 540 RPM) with enormous torque (12 000 N·m), large resistance and flywheel, high fuel use and heat (several Radiators needed at full load). No starter: another engine must turn it (through a gearbox) past 60 RPM, and it keeps needing that for the long cold-diesel ignition delay (3× the I4's). Gearboxes have a player-set **clutch mode**: Standard (fast engines) or Heavy duty (engages from 150 input RPM, 15 000 N·m, low shift points) for this engine.

### 4.2 Engine operating model

The long-term engine simulation should support, where relevant to the engine type:
- RPM and torque;
- mechanical power output;
- load and available power;
- fuel consumption and delivery;
- starting and stopping sequences;
- electric starter energy consumption (FE);
- temperature and cooling;
- stall conditions;
- maintenance and wear;
- failures and damage;
- engine-specific audio and state feedback.

Use consistent units and document conversion formulas. Do not claim physically exact simulation unless the model supports that claim. Keep calculations server-authoritative and avoid ticking expensive logic unnecessarily.

### 4.3 Starters

An engine may be started by:
- an electric starter consuming FE; or
- mechanical input from another running engine, where supported by the drivetrain design.

Powergrid compatibility is optional. The engine must still function with ordinary NeoForge energy capabilities or the project's chosen baseline energy integration if Powergrid is absent. Inspect actual APIs before implementation.

**Decided (Prerelease3.1 / 3.2):** with Power Grid installed the **Engine Port in energy mode is wireable directly** and is then the only electric input by default: two light-wire terminals (+/−) on its outer face (wires drop when the port leaves energy mode or the engine unforms) and a **12 V starter circuit** — charger 1.44 Ω behind a relay (pulls in at 9 V, drops out below 7.5 V, opens when the buffer is full), counted power capped at its 100 W rating, 90 % of that reaches the starter buffer on a physical scale of 0.6 J per FE (12 V: 7.5 FE/tick, one start ≈ 15–20 s, full buffer ≈ 2¼ min); everything else plus an always-on 72 Ω relay coil is heat in Power Grid's thermal model, so over-voltage destroys the port (24 V while charging ≈ 20 s, ≈ 100 V+ even idle). Plain FE and Power Grid's Device Connector only with config `powerGrid.allowPlainFe = true`. The engine refuses to start without energy for its minimum crank and stalls at once (NO_ENERGY) if the starter runs dry below firing speed. Model in `simulation/electric/StarterCircuit`, glue in `compat/powergrid`.

**Superseded in 3.2 (connector now only with `allowPlainFe = true`) — Prerelease3:** electric starting through Create: Power Grid also works with Power Grid's own **Device Connector** on an Engine Port in energy mode (or the controller): it bridges the electrical network into the existing FE starter buffer — no own connector, consumer or bridge, no compile dependency. Config `powerGrid.allowPlainFe` (common, default false): with Power Grid installed, engine FE inputs accept energy only through a Device Connector (and this mod's Creative Energy Source); without Power Grid plain FE always works.

**Decided (Prerelease4): engine-driven Alternator** (Create: Power Grid only; not registered without it) — a high-speed drivetrain member (shaft in at the back) and a real Power Grid source (+/− terminals on the front, any wire): regulated 14 V from 1500 RPM (less below), internal resistance 0.033 Ω so it never delivers more than 1.5 kW, rectifier (no reverse current), efficiency 0.8. The electrical load is shaft torque (E/ω)·I/η, so mechanical input = electrical output / efficiency and a load slows the engine; one alternator (≈ 2 kW max at the shaft) cannot stall the I4, several or a weaker engine can. Overload heats it (Power Grid thermal model). Model `simulation/electric/AlternatorModel`, glue `compat/powergrid/AlternatorBlockEntity`; placeholder model and recipe.

**Decided (Prerelease5): engine upgrades and energy input.** The engine controller accepts no energy itself; the starter buffer is fed only through an Engine Port in energy mode (FE, or Power Grid wiring) or the Built-In Alternator upgrade. Controller GUI page "Upgrades" (page buttons left of the panel) has 3 upgrade slots, one upgrade type per slot (max 3 types), per-type limits: **Insulation** (up to 4; −15 % engine sound each, −4 % cooling each), **Air Cooling** (1; +50 % cooling), **Turbocharger** (1; ≈ +22 % torque at idle fading to the redline, fuel −12 % at part load to +25 % at full load, +15 % heat, +30 % wear and oil use, no own sound), **Built-In Alternator** (1; constant 120 W shaft load while running, recharges the starter at ≈ 8 FE/tick). Upgrades stay in the controller item. Model `simulation/engine/EngineUpgrades`.

**Decided (Prerelease6, revised Prerelease7): external cooling.** Optional: an engine with Engine Ports in the External Cooling group (sub-modes Hot Coolant Out, Cold Coolant In; last in the mode cycle) takes Coolant in and returns Hot Coolant (400 J per mB; 400 W/K against coolant at ambient + 10 °C on top of its own cooling, ≈ 32 kW at 110 °C — one radiator holds a turbocharged, insulated I4 at full power). The **Radiator** (3×3×3: Radiator Controller front-centre, two Engine Ports on the back face — top centre Hot Coolant in, bottom centre Coolant out — 24 Engine Casings, shown as a split OBJ model) cools 300 W/K × (90 °C − ambient) × airflow, 21 kW at 20 °C in still air. **Airflow:** on a moving Sable sub-level, air-side cooling (the engine's own and the radiator) × (1 + min(v, 60 m/s) / 30 m/s). Create pumps and pipes move the fluids; Coolant is mixed in a Create mixer (water + sugar + lapis). Create goggles show port modes and radiator status. Model `simulation/engine/ExternalCooling`.

## 5. Multiblock engines

Use an Immersive Engineering-like approach where formation primarily changes the multiblock's state/model/behavior while constituent blocks remain present and identifiable. Jade should still be able to identify individual constituent blocks. Do not collapse the whole structure into one invisible entity or erase part identities without a demonstrated technical need.

If a required structural part is broken, invalidate the structure immediately and disassemble/stop the engine safely. Do not leave a ghost formed engine running after a required block is removed.

The first engine is a simple inline-four gasoline engine. The initial structural vocabulary should be limited to the engine controller plus no more than five additional structural component block types unless the user approves expansion:

| Display name | Registry ID | Role (initial intent) |
|---|---|---|
| Engine Casing | `engine_casing` | Generic structural part (replaced the Engine Crankcase, user decision 2026-12-01); lower engine block and port slots |
| Engine Cylinder | `engine_cylinder` | Cylinder body; multiple positions may be used in the structure |
| Engine Cylinder Head | `engine_cylinder_head` | Upper cylinder/head component |
| Engine Maintenance Hatch | `engine_maintenance_hatch` | Maintenance/service access point |
| Engine Fuel Tank | `engine_fuel_tank` |
| Engine Casing | `engine_casing` |
| Engine Port | `engine_port` |
| Drivetrain Analyzer | `drivetrain_analyzer` | Fuel storage/supply component |

Do not add one block type per decorative detail. Reuse block states, block-entity data, or model variants where appropriate.

## 6. First engine: I4 gasoline

**Structure id (multiblock definition, not an item):** `simple_4_stroke_i4_gasoline_engine`. The standalone engine item was **removed in Stage 7**; the in-game guide is the Create Ponder scene on the controller (user-authored).

**Controller display name:** `Simple 4 Stroke I4 gasoline Engine Controller`

**Controller registry ID:** `simple_4_stroke_i4_gasoline_engine_controller`

The initial engine should establish the reusable engine architecture. It should eventually have:
- a validated multiblock layout;
- a controller and useful GUI;
- gasoline fuel storage/delivery;
- electric starter using FE;
- optional supported mechanical starting from another engine;
- RPM, torque, load, and power output;
- operating temperature and cooling behavior;
- start, running, stopping, stalled, and fault states;
- appropriate sound/state feedback;
- safe shutdown when the multiblock becomes invalid.

**Engine ports (user decision 2026-11-30):** engine multiblocks have optional port slots. A slot normally holds an Engine Casing (decorative engine part) and may instead hold an Engine Port, whose mode is cycled by right-click once the engine is assembled (user decision 2026-12-04; the formed look shows the mode group): power output to the drivetrain, fuel input, starter-energy input; redstone control is planned. The I4 is 3 wide: eight floor-level slots, four on each side of the crankcase row. Engine power output is only through ports in power-output mode.

**Stopping (user decision 2026-11-30):** "Stop" cuts fuel. An engine that is off but still turned by the drivetrain shows "stopped" (not "stopping") and remains a large load (pumping/compression); damage from this is a Stage 7 topic.

Values, recipes, balance, and exact structure dimensions may be chosen during implementation, but document them and keep them configurable/data-driven where there is a clear benefit. Do not block the architecture on premature balancing.

## 7. High-speed IE-RPM network

**Rotation direction is not modelled in this mod** (user decision 2026-11-30): speeds are magnitudes only.

Create an addon-owned high-speed mechanical network using **IE-RPM** as the internal terminology/unit. It is separate from Create's rotational network and may support speeds up to approximately **10,000 IE-RPM**. The exact safe limits are component-specific and should be defined explicitly.

The network needs a graph/connection model that supports propagation of rotational speed and mechanical load/available power in a deterministic, server-authoritative way. Define how shafts, gearboxes, clutches, engines, and consumers connect and how unloaded/overloaded networks behave. Avoid scanning the entire world every tick; use cached graph/topology and invalidate it when relevant blocks change.

### 7.1 High-Speed Shaft

- Display name: `High-Speed Shaft`
- Registry ID: `high_speed_shaft`
- Visually a simple straight box/shaft.
- Does not need a rotation animation.
- Connects only through opposite faces along its axis.

### 7.2 High-Speed Gearbox

- Display name: `High-Speed Gearbox`
- Registry ID: `high_speed_gearbox`
- Routes/takes connections on all six sides.
- Like Create's gearbox: pure power routing, **1:1 on every face, no speed change** (user decision 2026-11-30). Speed changes are done by the separate ratio gearboxes (7.2a).

### 7.2a Mechanical and Advanced Gearbox (ratio gearboxes, Stage 7)

- Blocks: only the two controllers `mechanical_gearbox_controller`, `advanced_gearbox_controller` (user decision 2026-12-03: no new craftable blocks). The body is built from Create's **Andesite Casing**, swapped on assembly for the hidden, item-less `gearbox_casing` (same look with connected textures, drops Andesite Casing) and swapped back on disassembly (user decision 2026-12-04). Input and output are **Engine Ports** in any mode; on a gearbox the mode is irrelevant and cannot be changed.
- Mechanical: 3×3×5 multiblock (5 long). Advanced (CVT): 3×3×3. The controller sits in the middle of a long side face; input = centre of the end face on the controller's left, output = centre of the end face on its right. Internal gears are never rendered.
- **Built-in centrifugal clutch with freewheel** (Stage 7.1): input and output are separate drivetrains. The clutch engages from 1000 input RPM (full 250 N·m at 2500), never drives an output that runs faster than r × input (the output coasts on its own and never keeps the engine turning), and governs the output speed: if the gears would drive it past the limit (CVT: the target; mechanical: 1.2 × target), the clutch slips to hold the limit smoothly (Stage 7.3). Target 0 = neutral.
- The player types a target output RPM (0..10000). Mechanical: two compound stages from 16:48 … direct … 48:16 (ratio 1/9..9), best ratio in log space with 4 % hysteresis and a 1 s shift dwell. Advanced: continuous 0.25..4, follows in small steps. The advanced gearbox's only penalty is its crafting cost.
- Convention: ratio = output speed / input speed; τ_out = (τ_in − τ_loss) / r; loss = per meshing stage 0.5 N·m + 0.15 N·m per 1000 input RPM (load-independent; see `GearboxMath`).
- Unreachable targets saturate at the end of the range.

### 7.3 High-Speed Clutch

- Display name: `High-Speed Clutch`
- Registry ID: `high_speed_clutch`
- Manually connects/disconnects its drivetrain path.

### 7.4 High-Speed Automatic Clutch

- Display name: `High-Speed Automatic Clutch`
- Registry ID: `high_speed_automatic_clutch`
- Automatically disconnects when its configured RPM threshold is exceeded.
- Define reconnect behavior/hysteresis to prevent rapid oscillation; expose configuration only if it can be made clear and reliable.

### 7.5 High-Speed Converter

- Display name: `High-Speed Converter`
- Registry ID: `high_speed_converter`
- Explicitly converts between IE-RPM and Create rotational speed.
- Must obey the target Create API's supported speed/stress/load mechanics and must not change or bypass Create's global speed limit.
- Define how input RPM, output RPM, torque, and available power map across the conversion boundary. Account for ratios and losses consistently.
- Verify actual Create API and stress behavior in the targeted version. Do not assume a generic kinetic block API exists.
- **Decisions (user, 2026-12-01):** one direction only (high-speed → Create; Create never drives the high-speed side); one fixed speed formula, no selectable ratio, capped at Create's max (256 by default); visible Create half shaft on the Create side; Create rotation-direction selector on the converter's sides (like the windmill bearing); it never disconnects on overstress (Create load may stall the engine), the state is only shown by the Drivetrain Analyzer; a converter that nothing drives stops instantly.

## 8. Aeronautics propeller integration

### High-Speed Large Propeller

- Display name: `High-Speed Large Propeller`
- Registry ID: `high_speed_large_propeller`
- Must produce actual thrust for an Aeronautics airship/sublevel using the correct Sable/Aeronautics physics integration.
- Thrust should scale sensibly with IE-RPM and available mechanical power, subject to defined limits.
- Define a maximum safe RPM. Overspeed should accumulate damage; once the damage threshold is reached, the propeller breaks abruptly (no break animation) and is replaced with the mount block.
- The server must own the break/damage decision to avoid desynchronization or client cheating.
- **Implemented decisions (Stage 6, 2026-12-02):** front (FACING) = blade side, high-speed port on the back face; a Create-style **thrust direction selector** on the four sides ("pull towards the front" / "push towards the back", user request); thrust through Sable's `BlockEntitySubLevelPropellerActor` API (Sable required, Aeronautics not required to load); safe limit 6000 RPM, permanent fatigue above it, replaced by the mount at the limit. Model and units: see `PropellerMath`.

### Large Propeller Mount

- Display name: `Large Propeller Mount`
- Registry ID: `large_propeller_mount`
- Replacement block left behind when the propeller breaks.

Do not implement fake thrust by moving a normal entity or adding a client-only visual effect. Inspect the actual Sable/Aeronautics API and reference projects. Confirm that the force is applied to the correct sublevel/ship physics body and that it behaves correctly on a dedicated server and in multiplayer.

## 9. Maintenance, sound, and failure behavior

Long-term features include:
- engine-specific, state-aware audio (starting, idle, running/load changes, shutdown, stall/fault);
- temperature buildup and cooling;
- maintenance hatch/service interactions;
- wear and maintenance intervals or condition values;
- stalls and other operating failures;
- overload/overspeed consequences, including abrupt propeller failure as specified;
- persistence and synchronization of relevant state.

Avoid a single global sound loop or client-only simulation that disagrees with server state. Audio should reflect server-synchronized engine state and be stopped/updated on unload, shutdown, and invalidation.

### 9.1 Implemented model (Stage 8)

- **Condition** (1 = new … 0 = seized) and **oil life** (1 = fresh … 0) per engine, in `engine/EngineMaintenance` (formulas in its Javadoc). They wear only while the crank turns. Wear scales with duty = (0.25 + 0.75·load)·clamp(rpm/peak-torque rpm, 0.2, 1.6). Full load costs ≈ 2.5 %/h condition and ≈ 25 %/h oil. Wear is up to 6× faster with oil below 20 %, +20 %/K above 110 °C, and 1 %/s per 10 % over the redline. An overheat shutdown costs 5 % once.
- **Effects:** torque falls to 75 % at 0 % condition, but stays full down to 50 % condition. Friction rises up to 2× (×1.3 with empty oil), and the extra friction work heats the engine. A worn engine cranks slower and may fail to start. At 0 % the engine **seizes**: it faults, the crank brakes hard, and it needs a repair to ≥ 10 % before it will start.
- **Cooling:** at rest the engine cools at 60 % of the running rate (no pump or fan flow). The ambient temperature is a fixed 20 °C; biome temperature is not used, because sub-level positions make biome lookups unreliable.
- **Service** at the formed engine's **Maintenance Hatch** (right-click), only with the engine stopped. The engine must also be at or below 60 °C for a repair. **Engine Oil** resets oil life and returns the glass bottle. An **Engine Repair Kit** restores 25 % condition. An empty hand shows a service report. Refused actions do not consume the item. Both recipes can be toggled in the config (`recipes.engineOil`, `recipes.engineRepairKit`).
- **Overspeed ownership:** engine overspeed wear belongs to the engine. Propeller overspeed fatigue belongs to the propeller. The automatic clutch only trips; gearbox and shaft safe-RPM limits are diagnostics only. Nothing double-counts.
- **Audio:** the server plays one-shots on state transitions (catch, shutdown, stall, overheat, seize, service). The client keeps one set of looping layers per engine, built from synced RPM, state and load: starter, low/mid/high firing layers crossfaded by RPM and pitched by RPM/base, plus a coast layer. The loops stop when the engine is silent, removed, out of range or the level changes. Sounds are synthesized by `tools/sounds/SoundSynth.java` (no samples).

## 10. Content catalogue and exact names

Use these exact initial display names and registry IDs unless the user changes them:

| Display name | Registry ID |
|---|---|
| High-Speed Shaft | `high_speed_shaft` |
| High-Speed Gearbox | `high_speed_gearbox` |
| Mechanical Gearbox Controller | `mechanical_gearbox_controller` |
| Advanced Gearbox Controller | `advanced_gearbox_controller` |
| Gearbox Casing | `gearbox_casing` |
| High-Speed Automatic Clutch | `high_speed_automatic_clutch` |
| High-Speed Clutch | `high_speed_clutch` |
| High-Speed Converter | `high_speed_converter` |
| High-Speed Large Propeller | `high_speed_large_propeller` |
| Large Propeller Mount | `large_propeller_mount` |
| Simple 4 Stroke I4 gasoline Engine Controller | `simple_4_stroke_i4_gasoline_engine_controller` |
| Engine Cylinder | `engine_cylinder` |
| Engine Cylinder Head | `engine_cylinder_head` |
| Engine Maintenance Hatch | `engine_maintenance_hatch` |
| Engine Fuel Tank | `engine_fuel_tank` |

Registry IDs use lowercase snake_case. Keep display names separate from IDs. Add translations through language resources, not hardcoded UI strings.

## 11. Expected development order

The user will provide staged prompts one at a time. The intended order is:

1. Repository cleanup, template audit, version/license setup, baseline build and progress tracking.
2. Core registrations, assets, recipes/tags/loot tables and datagen foundation.
3. Reusable multiblock framework and I4 structure validation/formation/disassembly.
4. Engine controller architecture, GUI foundation, engine simulation interfaces and I4 operating behavior.
5. Standalone IE-RPM network and high-speed component behavior.
6. Create converter and Create interoperability.
7. Sable/Aeronautics propeller thrust and overspeed break behavior.
8. Maintenance, sound, wear, failure handling, balancing, and broad integration testing.

The stages are a planning sequence, not a promise that each subsystem is trivial. Adjust implementation details only when necessary and record the reason.

## 12. Definition of done

A feature is not done merely because it has a registered block or a compiling placeholder. The relevant stage's acceptance criteria must be met, its behavior must be implemented, appropriate checks must run, and any unverified in-game behavior must be clearly handed to the user for manual testing.
