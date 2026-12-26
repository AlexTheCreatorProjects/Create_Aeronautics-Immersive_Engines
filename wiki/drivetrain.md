# Drivetrain

Reference pages: [simulation.drivetrain](reference/simulation.drivetrain.md) (the package comment has the full
equations), [simulation.gearbox](reference/simulation.gearbox.md), [simulation.propeller](reference/simulation.propeller.md),
[compat.create](reference/compat.create.md), [compat.sable](reference/compat.sable.md).

## Model in one paragraph

All drivetrain blocks joined through connected ports form one **rigid group** (`HighSpeedNetwork`). Every node turns
at a fixed multiple *k* of one reference speed; *k* comes from the gear ratios along the path. Shafts, gearboxes and
clutches are massless and lossless. Only `RotatingMember`s (engines and consumers) have inertia and torque. Each tick
`DrivetrainSolver` integrates the group: J_eq·dω/dt = Σ drive torque − Σ resisting torque, all reflected through *k*.
When groups join (a clutch engages, a block is placed), the new common speed conserves angular momentum. That is also
how a running engine can turn over another engine (bump start). Speeds are magnitudes: the rotation direction is
not modelled.

## Pieces

| Piece | Classes | Role |
|---|---|---|
| Block contract | `DrivetrainBlock`, `PortLayouts` | A block says which faces connect and with what ratio (pure, so the rules are unit-testable) |
| Discovery | `NetworkTopology`, `LevelTopologyView` | Bounded breadth-first walk over connected ports; never loads chunks |
| Cache and tick | `HighSpeedNetworkManager`, `NetworkEvents` | Per-level cache. Members `touch` it in their tick; `LevelTickEvent.Post` steps every touched network once |
| Solver | `DrivetrainSolver` | Explicit Euler with sub-steps |
| Members | `RotatingMember`, `DrivetrainMemberHost` | Engines and consumers (propellers, dynamometer, converter) |
| Display | `DisplayedSpeed`, `NetworkDiagnostics`, `AnalyzerInfoProvider` | Client animation speed, Drivetrain Analyzer readout |

**Invalidation:** blocks call `invalidate` on placement, removal and state changes; engines call it when their
structure forms or breaks; chunk unloads drop affected networks. As a backstop, networks are re-checked every
`networkValidationIntervalTicks` (config). Frozen or jammed networks retry every 20 ticks.

**Freezing:** a member that is not touched in a tick (unloaded, removed) freezes its whole group for that tick, so
nothing runs away while half a network is missing.

## Blocks

| Block | Notes |
|---|---|
| High-Speed Shaft | ratio 1, straight through |
| High-Speed Gearbox | turns the power around a corner (`HighSpeedGearboxBlock`) |
| High-Speed Clutch | redstone-controlled break in the group (`ClutchControlMode`) |
| High-Speed Automatic Clutch | trips on overspeed or overload and reconnects (`AutomaticClutchLogic`); own screen |
| Mechanical / Advanced Gearbox | 3×3×N multiblocks (`GearboxKind`, `GearboxControllerBlockEntity`). The mechanical one picks compound ratios (`CompoundGearSelector`); the advanced one is a CVT (`CvtRatioControl`). Both have a built-in clutch (`ClutchCoupling`, `ClutchMode` STANDARD / HEAVY_DUTY) between two separate networks: input and output |
| High-Speed Converter | the only link to Create rotation (`ConverterMath`) |
| High-Speed Large Propeller | `PropellerRotor` + `PropellerMath`; Sable propeller with blade fatigue |
| Gigantic Propeller | 3×3×3 housing; rotor item (`GiganticRotor`) mounted in the controller; fatigue = item durability |
| Creative Dynamometer | test load with a settable torque; reads power |
| Creative Energy Source | FE for testing starters and the Electric Engine |

## Safe speeds and wear

Every node has a safe speed limit. `HighSpeedNetwork` counts nodes above it; propellers accumulate blade fatigue
above their limit, and gearbox clutches heat up and can seize when they slip for too long under load.

## Gearboxes in detail

A gearbox is two networks joined by `ClutchCoupling`. Each tick the gearbox controller:

1. updates the clutch: engaged, slipping or locked, from the speed difference and the transmissible torque;
2. steps the ratio control (`RatioControl`): it shifts towards the ratio that brings the output to the target RPM
   set in the GUI, with hysteresis;
3. touches both networks; the clutch torque acts as a load on the input side and a drive on the output side.

The clutch mode matters for big engines: HEAVY_DUTY engages at low speed with a high torque capacity, which is
how the Gigantic Marine Diesel is turned over and run.
