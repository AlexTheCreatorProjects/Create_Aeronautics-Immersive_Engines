# Stage 1 — Content registrations and data-generation foundation

Read `CLAUDE.md`, `SPEC.md`, and `PROGRESS.md`. Confirm Stage 0 is complete and the baseline is understood. Work only on this stage.

## Goal

Establish clean, extensible NeoForge registrations and real data-generation support for the initial content catalogue. This stage is about registered content and assets, not the engine/network gameplay systems.

## Initial catalogue

Use these exact registry IDs and display names from `SPEC.md`:

- `simple_4_stroke_i4_gasoline_engine` — Simple 4 Stroke I4 gasoline Engine
- `simple_4_stroke_i4_gasoline_engine_controller` — Simple 4 Stroke I4 gasoline Engine Controller
- `high_speed_shaft` — High-Speed Shaft
- `high_speed_gearbox` — High-Speed Gearbox
- `high_speed_automatic_clutch` — High-Speed Automatic Clutch
- `high_speed_clutch` — High-Speed Clutch
- `high_speed_converter` — High-Speed Converter
- `high_speed_large_propeller` — High-Speed Large Propeller
- `large_propeller_mount` — Large Propeller Mount
- `engine_crankcase` — Engine Crankcase
- `engine_cylinder` — Engine Cylinder
- `engine_cylinder_head` — Engine Cylinder Head
- `engine_maintenance_hatch` — Engine Maintenance Hatch
- `engine_fuel_tank` — Engine Fuel Tank

## Tasks

1. Inspect the template's registration and datagen patterns before adding code. Use the idiomatic NeoForge 1.21.1 approach already supported by the project.
2. Create organized registration classes for blocks, items, block items, block entities, menus/screens only where appropriate, sounds, and other registries. Avoid registering gameplay systems prematurely.
3. Register the initial blocks/items with correct properties and sensible initial block states. Use block entity types only where the intended behavior actually requires them.
4. Establish datagen providers for translations, blockstates, block/item models, item models, block/item tags, loot tables, recipes, and data maps where they are useful and supported by the template. Do not add empty providers solely to inflate the architecture.
5. Provide valid starter assets for each registered block/item. If final art is unavailable, use clearly identified temporary simple models/textures that are valid and easy to replace; do not leave broken model references. Tell the user which art remains temporary.
6. Add language entries for all display names. Keep registry IDs independent from translated display names.
7. Ensure block loot tables, item forms, tags, and basic recipes are valid where required. Do not invent balancing recipes that need design decisions; mark those as pending if necessary.
8. Add only dependencies that are required now. Do not add Create/Aeronautics/Sable until verified version/API discovery is the focus of a later stage.
9. Run datagen and inspect generated resources. Run build and fix issues introduced by this stage.

## Constraints

- Do not implement multiblock logic, RPM simulation, drivetrain behavior, thrust, or engine GUI behavior here.
- Do not create arbitrary extra structural block types beyond the five listed in `SPEC.md` without user approval.
- Keep registration code easy to extend and avoid giant registration methods.

## Acceptance criteria

- All listed initial content has stable registrations and correct names.
- Required block/item models and blockstates resolve with no missing references.
- Loot/tags/recipes/translations are generated or clearly documented as intentionally pending.
- Datagen and Gradle build succeed.
- `PROGRESS.md` updated with exact results and temporary asset limitations.

## Report to user

List registered content, generated resources, exact datagen/build commands and outcomes, whether you launched the client, and a short manual test checklist (for example, load a test world and verify blocks/items appear and have models). Stop after Stage 1.
