# Client

Everything here is client-only (`CLIENT ONLY` in the class comments) and is registered from `client.IEClientEvents`
and `client.ImmersiveEnginesClient`. Reference pages: [client](reference/client.md),
[client.render](reference/client.render.md), [client.render.model](reference/client.render.model.md),
[client.render.animation](reference/client.render.animation.md), [client.render.rotor](reference/client.render.rotor.md),
[client.screen](reference/client.screen.md), [client.sound](reference/client.sound.md),
[simulation.audio](reference/simulation.audio.md).

## Split models

A formed structure is drawn by **one** whole-structure model (an OBJ in
`assets/immersive_engines/models/block/formed/<dir>/`), cut into one cell per block at bake time:

- `SplitCellGeometry` (loader `immersive_engines:split_cell`): bakes the whole model once, keeps the faces whose
  centre lies in its cell (`multiblock.SplitCells`), moves them into the block and rotates them by the blockstate.
  The result is ordinary chunk geometry, so light, AO, breaking cracks and Sable ships work as for any block.
- **Faces are not clipped.** A face crossing a cell border is drawn by the cell that holds its centre, so long faces
  must be split at block borders in the model. The scratch generator does this automatically.
- `MultiblockPartGeometry` (loader `immersive_engines:multiblock_part`, file `models/block/multiblock_part.json`):
  the one model of every Multiblock Part. Its `split_models` map says which whole model each multiblock uses. Per
  block it picks the cell from the part's block entity (multiblock + offset) through model data.
- Controllers use generated cell models (`block/formed/<dir>/cell/0_0_0`, from `IEBlockStateProvider.splitPart`).
- A cell that is not a structure member (air) is never drawn, so geometry outside the member cells is invisible.

| Structure | Model | Made by |
|---|---|---|
| I4 gasoline / diesel | `formed/i4/gasoline`, `formed/i4/diesel` | generator |
| Gigantic Marine Diesel | `formed/marine/marine` | generator (staircase included) |
| Electric Engine | `formed/electric/electric` | generator |
| Turbofan | `formed/turbofan/turbofan` (+ `moving/` fan parts) | generator |
| Radiator | `formed/radiator/radiator` | the user, by hand |

## Formed Engine Ports

`EnginePortGeometry` (loader `immersive_engines:engine_port`) bakes one model per `EnginePortKind`, each with the
blockstate rotation plus its own extra `y`. `EnginePortBakedModel` picks the model from the port's block entity kind
(model data `KIND`); the blockstate chooses the formed facing and the mode look. Full-block ports (marine, electric,
turbofan) are a whole casing block with the stub or pipe (`formed/port_full_pipe.json`).

## Moving parts and animation

- `EngineFlywheelApi` is the one place to declare an engine's moving parts and how they move (`PartAnimation`,
  fed by `EngineAnimationContext`: synced RPM and crank angle). The mod's own declarations are in `IEEngineAnimations`.
- With Flywheel active (the default with Create), `EngineMovingPartsVisual` draws them as instances
  (`EngineVisuals` registers the visuals). Otherwise `EngineAnimationRenderer` is the block entity renderer fallback.
  Both use `MovingPartTransform`, so they match.
- Propeller rotors: `RotorVisual` (Flywheel) or `RotorRenderer` (fallback), placement in `RotorTransform`, model
  parts in `RotorModels`.
- Create-side converter shaft: `compat.create.client.HighSpeedConverterRenderer`.
- Gearbox casings connect like Create's Andesite Casing (`CasingConnectedTextures`).

## Screens

Every screen has a server-side menu in `menu/` (registered in `IEMenuTypes`). Values reach the client through menu
data slots or the open-menu packet; clicks go back as `clickMenuButton(id)` and are validated on the server.

| Screen | Menu | Opened by |
|---|---|---|
| `EngineControllerScreen` | `EngineControllerMenu` | right-clicking a formed engine controller |
| `MaintenanceScreen` | `MaintenanceMenu` (data in the open packet: no flicker) | right-clicking a Maintenance Hatch |
| `PortModeScreen` | `PortModeMenu` | right-clicking an Engine Port of an assembled engine |
| `GearboxScreen` | `GearboxMenu` | gearbox controller |
| `AutomaticClutchScreen` | `AutomaticClutchMenu` | automatic clutch |
| `GiganticPropellerScreen` | `GiganticPropellerMenu` | gigantic propeller controller |

Goggle overlays (Create's `IHaveGoggleInformation`) are implemented on the block entities; shared line helpers are
in `block.entity.GoggleLines`.

## Sound

Driven only by the server-synced state, RPM and load (`EngineSounds`; no client simulation). Two modes, chosen in the client config (`IEClientConfig.engineAudio`):

- **LIVE** (default): `InlineFourSynth` (pure, `simulation.audio`) computes the engine sound sample by sample from the
  crank motion, with an `EngineVoice` (api.engine) per engine type (gasoline, diesel, marine diesel, electric, turbine).
  `EngineSynthStream` and `EngineSynthSound` stream it through Minecraft's streaming channel.
- **SAMPLES**: `EngineLoopSound` layers (starter, firing low/mid/high crossfaded by RPM, coast) from the files in
  `assets/immersive_engines/sounds/`, plus one-shots on state changes. `tools/sounds/SoundSynth.java` is the offline generator of those files
  (WAV; encode to Ogg).

The Insulation upgrade lowers the volume.

## Other client pieces

- `MultiblockProblemHighlights`: particle outlines of wrong or missing blocks after a failed form attempt.
- Coolant fluid looks and the dynamic bucket tint (`DynamicFluidContainerModel.Colors`) are registered in
  `IEClientEvents`.

## GUI skin

All screens draw through `GuiSkin` (`client/screen`): `panel`, `slot`, `sunken`, `bar`, `separator`, and the text
colours `text`, `label`, `good`, `warn`, `bad`. On every resource reload it reads
`assets/immersive_engines/gui_skin.json`:

```json
{
  "panel": {"texture": "minecraft:textures/gui/demo_background.png", "texture_width": 256, "texture_height": 256, "width": 248, "height": 166, "border": 4},
  "slot": {"texture": "minecraft:textures/gui/sprites/container/slot.png", "width": 18, "height": 18, "border": 1},
  "colors": {"text": "#202020", "label": "#404040", "good": "#005C00", "warn": "#844400", "bad": "#990000"}
}
```

`panel` and `slot` are the `width × height` region at the texture's top left, drawn nine-sliced (corners kept,
`border` pixels wide; edges and centre stretched, blended so translucency works). Colours are `#RRGGBB` or
`#AARRGGBB`. An invalid file logs a warning and falls back to the vanilla look.

The built-in resource pack **Immersive Engines: Dark GUI** (`src/main/resources/resourcepacks/dark_mode`, off by
default, enabled in Options → Resource Packs) overrides the file with `textures/gui/dark/panel.png` (translucent
dark panel, grey 1 px border) and `slot.png`, and light text: the mod's earlier dark look. Any other resource pack
can override `gui_skin.json` the same way. Vanilla screens are not affected.
