# `net.alexthecreator.immersive_engines.compat.computercraft`

## AutomaticClutchPeripheral

*class* `implements IPeripheral` · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/computercraft/AutomaticClutchPeripheral.java)

Peripheral type `ie_automatic_clutch`. Speeds in RPM; the setters clamp like the GUI.

<details><summary>Public members (8)</summary>

- `getType()`
- `getTarget()`
- `equals(other)`
- `isEngaged()`
- `getThreshold()` — Disengages above this speed.
- `setThreshold(rpm)`
- `getReconnect()` — Re-engages below this speed.
- `setReconnect(rpm)`

</details>

## ClutchPeripheral

*class* `implements IPeripheral` · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/computercraft/ClutchPeripheral.java)

Peripheral type `ie_clutch` on the High-Speed Clutch (a block without a block entity, so it is read from the
world each call). setEngaged works in manual mode, exactly like right-clicking it; in redstone mode the redstone
signal decides (a computer can still drive it through its redstone outputs, or switch it to manual with setMode).

<details><summary>Public members (6)</summary>

- `getType()`
- `equals(other)`
- `isEngaged()`
- `getMode()` — "manual" or "redstone".
- `setMode(mode)` — "manual" or "redstone" (redstone: the clutch follows its signal immediately, powered = disengaged).
- `setEngaged(engaged)` — Manual mode only (redstone mode: the signal decides).

</details>

## ComputerCraftCompat

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/computercraft/ComputerCraftCompat.java)

Optional CC: Tweaked integration (verified against CC: Tweaked 1.122.0 for MC 1.21.1 / NeoForge, API
`cc.tweaked:cc-tweaked-1.21.1-core-api` + `-forge-api`): peripherals on the engine controller
(`ie_engine`), both gearbox controllers (`ie_gearbox`), the propellers (`ie_propeller`,
`ie_gigantic_propeller`) and the clutches (`ie_clutch`, `ie_automatic_clutch`), exposed through CC's NeoForge block
capability `PeripheralCapability#get()`.

**Isolation:** this package is the only code that references CC classes. It is entered only through
`registerCapabilities`, which `IECapabilities` calls only when `ModList.isLoaded("computercraft")`;
without CC these classes are never loaded, so the mod loads normally (verified with `-Pie_cc_runtime=false`).

<details><summary>Public members (3)</summary>

- `MOD_ID` *(static)* — String
- `peripheralType(level, pos)` *(static)* — Peripheral type exposed at `pos` (any side), or null.
- `registerCapabilities(event)` *(static)*

</details>

## EnginePeripheral

*class* `implements IPeripheral` · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/computercraft/EnginePeripheral.java)

Peripheral type `ie_engine` on an engine controller. All functions run on the server main thread
(`mainThread = true`); commands go through the same server-side paths as the GUI (start re-validates the
structure, throttle is refused while a redstone throttle port controls it). Units: RPM, °C, mB, FE, N·m, kW.

<details><summary>Public members (19)</summary>

- `getType()`
- `getTarget()`
- `equals(other)`
- `isFormed()`
- `getState()` — "stopped", "cranking", "running", "stopping", "stalled" or "faulted".
- `getNotice()` — Last notice (e.g.
- `getRpm()`
- `getThrottle()` — 0..1
- `setThrottle(throttle)` — Sets the throttle (0..1, clamped).
- `start()` — Requests a start.
- `stop()`
- `getTemperature()`
- `getCondition()` — Engine condition in percent (100 = new, 0 = seized).
- `getOilLife()` — Oil life in percent (100 = fresh oil).
- `getFuel()`
- `getFuelCapacity()`
- `getEnergy()`
- `getLoad()` — Torque delivered into the drivetrain, N·m (negative when driven).
- `getPower()` — Shaft output power, kW.

</details>

## GearboxPeripheral

*class* `implements IPeripheral` · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/computercraft/GearboxPeripheral.java)

Peripheral type `ie_gearbox` on both gearbox controllers. Main-thread functions; units RPM, kW.

<details><summary>Public members (11)</summary>

- `getType()`
- `getTarget()`
- `equals(other)`
- `getKind()` — "mechanical" or "advanced".
- `isFormed()`
- `getTargetRpm()`
- `setTargetRpm(rpm)` — Target output speed, 0..10000 RPM (clamped).
- `getRatio()` — Output speed / input speed.
- `getInputRpm()`
- `getOutputRpm()`
- `getLoss()`

</details>

## PropellerPeripheral

*class* `implements IPeripheral` · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/computercraft/PropellerPeripheral.java)

Peripheral types `ie_propeller` (High-Speed Large Propeller) and `ie_gigantic_propeller` (Gigantic
Propeller controller). Main-thread functions; units RPM, pN, m/s. Thrust direction: "pull" (air drawn in through the
front, the ship is pulled towards the front) or "push".

<details><summary>Public members (15)</summary>

- `getType()`
- `getTarget()`
- `equals(other)`
- `getRpm()` — Input shaft speed.
- `getRotorRpm()` — Rotor speed (after the gigantic hub's reduction gear; equal to getRpm() for the large propeller).
- `getThrust()` — Thrust as applied to the ship (less while the ship moves along the thrust axis), pN.
- `getStaticThrust()` — Thrust with the ship standing still, pN.
- `getAirflow()`
- `getWear()` — Blade wear, 0..100 % (breaks at 100).
- `getSafeRpm()`
- `isOnShip()`
- `getThrustDirection()`
- `setThrustDirection(direction)` — "pull" or "push".
- `isFormed()` — Gigantic propeller: housing complete.
- `getRotorRadius()` — Gigantic propeller: mounted rotor radius in blocks, or nil without a rotor (the large propeller: 4).

</details>

