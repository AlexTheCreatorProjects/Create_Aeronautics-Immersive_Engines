# `net.alexthecreator.immersive_engines.compat.powergrid`

## AlternatorBlockEntity

*class* `extends SmartBlockEntity implements DrivetrainMemberHost, AnalyzerInfoProvider, IElectricEntity, IElectric` · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/powergrid/AlternatorBlockEntity.java)

Alternator block entity (loaded only with Create: Power Grid; APIs verified against Power Grid 0.6.2 NeoForge 1.21.1).
Both a high-speed drivetrain member and a Power Grid electrical source; the numbers are in `AlternatorModel`.

**Circuit:** two terminals (+ = 0, − = 1, front face, any wire) with a Power Grid `VoltageSourceCoupling`
between them — the same element Power Grid's batteries and creative source use. Its voltage is the regulated EMF, its
series resistance the internal resistance while the rectifier conducts and `AlternatorModel#BLOCKING_OHM` (with
0 V) while it blocks.

**Coupling the two solvers** (one tick of lag each way, each tick's energy counted once): every server tick this
block entity first reads the electrical result Power Grid solved with the EMF it set last tick (current, terminal
voltage), turns it into heat (Power Grid's `ThermalBehaviour`) and into the shaft torque for the next drivetrain
step (`(E/ω)·I/η`, using the speed that EMF was computed from, so torque × ω = E·I/η exactly), then sets the
next EMF from the drivetrain's latest speed and decides the rectifier state. An electrical load therefore brakes the
engine; more demand than the engine can deliver slows and can stall it.

<details><summary>Public members (17)</summary>

- `addBehaviours(behaviours)`
- `buildCircuit(builder)`
- `tick()`
- `remove()`
- `drivetrainMember()`
- `afterDrivetrainStep()`
- `rpm()`
- `outputCurrent()`
- `terminalVoltage()`
- `powers()`
- `loadTorqueNm()`
- `isConducting()`
- `temperature()`
- `addAnalyzerLines(lines)`
- `terminalCount()`
- `terminal(state, index)`
- `accepts(wireStack)` — Any Power Grid wire: it is a power source (up to ≈ 100 A), not a small device.

</details>

## ElectricEnginePortBlockEntity

*class* `extends EnginePortBlockEntity implements IElectricEntity, IElectric` · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/powergrid/ElectricEnginePortBlockEntity.java)

Engine Port wired directly into Create: Power Grid (loaded only when Power Grid is installed, see
`PowerGridCompat`). APIs verified against Power Grid 0.6.2 (NeoForge 1.21.1): modelled on its own
`ElectricBlockEntity` / `HeaterBlockEntity`, which this class cannot extend (it must stay an Engine Port).

**Terminals:** two light-wire terminals (+ / −, Power Grid's default "devices take light wires" rule) on the
outer face of a **formed** port in **ENERGY_INPUT** mode, at the bottom corners left and right of the stub.
In any other state there are no terminals, and wires still attached are dropped (mode change, unforming).

**Circuit:** the 12 V starter circuit of `StarterCircuit` — a `SwitchedWire` of
`StarterCircuit#CHARGER_OHM` (plus the always-connected relay coil, `StarterCircuit#COIL_OHM`) between the
terminals; the switch is the relay. Each server tick (after Power
Grid solved the previous one): the drawn power goes into the engine's starter buffer (FE on this mod's own
physical scale `StarterCircuit#JOULES_PER_FE`, capped at its rating), the rest and the coil power are heat for
Power Grid's `ThermalBehaviour`; then the relay is set for the
next tick from the terminal voltage and whether the engine can take energy. Too much voltage overheats the port and
Power Grid destroys it (explosion if its `explosiveDeconstruction` config is on), which unforms the engine.

<details><summary>Public members (8)</summary>

- `addBehaviours(behaviours)`
- `buildCircuit(builder)`
- `tick()`
- `remove()`
- `isRelayClosed()` — For GameTests and goggles-style readouts: relay state of the starter circuit.
- `temperature()` — Port temperature in °C (Power Grid thermal model), or NaN when Power Grid's overheating is off.
- `terminalCount()`
- `terminal(state, index)`

</details>

## PowerGridBlockEntityFactory

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/powergrid/PowerGridBlockEntityFactory.java)

Factory for the block entities that implement Power Grid interfaces (`ElectricEnginePortBlockEntity`,
`AlternatorBlockEntity`). A separate class on purpose: `PowerGridCompat` is loaded with or without Power
Grid, and verifying a method that returns a Power Grid-implementing class could load it (and its missing Power Grid
interfaces). This class is only loaded when `PowerGridCompat#isLoaded()` is true.

## PowerGridClimate

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/powergrid/PowerGridClimate.java)

Power Grid's biome-dependent ambient temperature. Loaded only when Power Grid is installed (see
`AmbientTemperature`). Verified in Power Grid 0.6.2:
`public static float ThermalBehaviour.getAmbientTemperature(Level, BlockPos)` = 13.65 × biome base temperature
+ 7.1, in °C — the same value its own electric parts cool towards.

<details><summary>Public members (1)</summary>

- `ambientC(level, pos)` *(static)*

</details>

## PowerGridCompat

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/powergrid/PowerGridCompat.java)

Optional Create: Power Grid integration (verified against Power Grid 0.6.2 for NeoForge 1.21.1, Modrinth version
`jCkPHjmP`, sources of branch `architectury-1.21.1/dev`).

**This class references no Power Grid class** (it is loaded with or without Power Grid). Two ways in:

  
- **Direct wiring:** with Power Grid the Engine Port block entity type creates
      `ElectricEnginePortBlockEntity` (through `newEnginePort` → `PowerGridBlockEntityFactory`, so that class
      and its Power Grid interfaces load only when Power Grid is present): two light-wire terminals on the outer face
      of a formed port in energy mode, a 12 V starter circuit (`simulation/electric/StarterCircuit`) and Power
      Grid's thermal behaviour.
  
- **Device Connector** (no own code):

Power Grid's own Device Connector already bridges its electrical network to
any block offering a receiving `Capabilities.EnergyStorage.BLOCK` on the face it is placed against
(`DeviceConnectorBlock#canSurvive` → `DeviceConnectorBlockImpl.hasEnergyStorage(level, neighbour,
facing.getOpposite())` + `canReceive()`, and the neighbour's collision shape must cover a 4×4 px bar on that
face). Its `BridgeElectricBehaviour` acts as a resistor between its two terminals whose resistance follows the
FE the neighbour still accepts, and pushes the converted energy with `receiveEnergy` every tick (it also needs
the neighbour to have a block entity — the Engine Port has one). The Engine Port in ENERGY_INPUT mode and the engine
controller already offer that capability, so the connector works with them as they are.

This class only adds the config rule `powerGrid.allowPlainFe` (default false): while Power Grid is installed,
engine FE inputs answer only towards a Device Connector, so ordinary FE cables cannot start engines. The check is by
block id; while a connector is being placed its position is still empty, so empty/replaceable neighbours are allowed
too (the connector checks `canSurvive` before it exists).

<details><summary>Public members (7)</summary>

- `MOD_ID` *(static)* — String
- `DEVICE_CONNECTOR` *(static)* — ResourceLocation
- `isLoaded()` *(static)*
- `newEnginePort(pos, state)` *(static)* — Called only when `isLoaded()`: the wireable port.
- `newAlternator(pos, state)` *(static)* — Called only when `isLoaded()` (the alternator is only registered then).
- `isDeviceConnector(state)` *(static)*
- `mayOfferEnergy(level, pos, side)` *(static)* — Whether an engine FE input at `pos` may answer a capability query from `side`.

</details>

## PowerGridTestSupport

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/powergrid/PowerGridTestSupport.java)

GameTest helpers that need Power Grid classes. Call only when `PowerGridCompat#isLoaded()` (the GameTest class
itself must not reference Power Grid types, or it could not load without Power Grid).

<details><summary>Public members (13)</summary>

- `placeCreativeVoltageSource(level, pos, volts)` *(static)* — Places Power Grid's Creative Voltage Source (terminal 0 = +, 1 = −) and sets its voltage.
- `setVoltage(level, pos, volts)` *(static)*
- `wire(level, a, terminalA, b, terminalB)` *(static)* — Runs a copper wire between two block terminals the way the wire item does (no player: nothing is consumed).
- `wire(level, a, terminalA, b, terminalB, wireItem)` *(static)* — As above with another Power Grid wire item, e.g.
- `relayClosed(level, port)` *(static)* — Relay state of a wireable port, or null if the block entity is not one.
- `isWireablePort(level, port)` *(static)*
- `hasTerminal(level, port, index)` *(static)* — Whether the port at `port` currently offers terminal `index` (formed, energy mode).
- `connectionCount(level, port)` *(static)* — Number of wire endpoints attached to the port's terminals.
- `temperature(level, port)` *(static)*
- `placeCreativeResistor(level, pos, ohms)` *(static)* — Places Power Grid's Creative Resistor (terminals 0 / 1) with the given resistance.
- `alternator(level, pos)` *(static)* — Alternator readings: {rpm, output current A, terminal voltage V, load W, mechanical W, load torque N·m, conducting 1/0}, or null if there is no alternator.
- `placeLightFixture(level, pos, bulbItem)` *(static)* — Places Power Grid's Light Fixture and screws in a bulb item (e.g.
- `filamentCurrent(level, pos)` *(static)* — Current through a light fixture's filament (A), or NaN.

</details>

