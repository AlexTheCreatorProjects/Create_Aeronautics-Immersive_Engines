# `net.alexthecreator.immersive_engines.menu`

## AutomaticClutchMenu

*class* `extends AbstractContainerMenu` · [source](../../src/main/java/net/alexthecreator/immersive_engines/menu/AutomaticClutchMenu.java)

Automatic clutch settings GUI (common side). Typed values are sent as vanilla menu-button clicks (VarInt ids):
`id = field × ID_FIELD_STRIDE + value`. The server re-checks the menu, distance and block entity and clamps
the values, so a modified client cannot set anything out of range.

<details><summary>Public members (16)</summary>

- `DATA_THRESHOLD` *(static)* — int
- `DATA_RECONNECT` *(static)* — int
- `DATA_ENGAGED` *(static)* — int
- `DATA_SPEED` *(static)* — int
- `DATA_COUNT` *(static)* — int
- `ID_FIELD_STRIDE` *(static)* — int
- `FIELD_THRESHOLD` *(static)* — int
- `FIELD_RECONNECT` *(static)* — int
- `buttonId(field, value)` *(static)*
- `stillValid(player)`
- `clickMenuButton(player, id)`
- `quickMoveStack(player, index)`
- `thresholdRpm()`
- `reconnectRpm()`
- `engaged()`
- `speedRpm()`

</details>

## EngineControllerMenu

*class* `extends AbstractContainerMenu` · [source](../../src/main/java/net/alexthecreator/immersive_engines/menu/EngineControllerMenu.java)

Engine controller GUI menu (common side). No item slots. Values are synced by vanilla data slots, which are sent as
16-bit shorts, so every value is scaled to stay within ±32767 (units in the constant names).
Player actions use vanilla menu-button clicks: the server checks the open menu id and `stillValid` before
calling `clickMenuButton`, which then re-validates the controller block entity itself.

<details><summary>Public members (58)</summary>

- `DATA_STATE` *(static)* — int
- `DATA_NOTICE` *(static)* — int
- `DATA_RPM` *(static)* — int
- `DATA_THROTTLE_PCT` *(static)* — int
- `DATA_TEMP_DECI_C` *(static)* — int
- `DATA_TORQUE_DECI_NM` *(static)* — int: Gross combustion torque (before friction/load)
- `DATA_POWER_DECA_W` *(static)* — int: Gross combustion power
- `DATA_FUEL_MB` *(static)* — int
- `DATA_FUEL_CAPACITY_MB` *(static)* — int
- `DATA_ENERGY_FE` *(static)* — int
- `DATA_ENERGY_CAPACITY_FE` *(static)* — int
- `DATA_LOAD_DECI_NM` *(static)* — int
- `DATA_FUEL_RATE_CENTI_MB_S` *(static)* — int
- `DATA_FLAGS` *(static)* — int: bit 0: formed, bit 1: structure available (complete and loaded), bit 2: throttle controlled by redstone
- `DATA_RUN_MINUTES` *(static)* — int: Lifetime running time, whole minutes
- `DATA_STARTS` *(static)* — int: Lifetime successful starts (state reached RUNNING)
- `DATA_FUEL_USED_L` *(static)* — int: Lifetime fuel burnt, whole litres (1 L = 1000 mB)
- `DATA_NET_STATUS` *(static)* — int: 0 = no drivetrain network cached, else HighSpeedNetwork.Status ordinal + 1
- `DATA_NET_NODES` *(static)* — int
- `DATA_NET_MEMBERS` *(static)* — int
- `DATA_POWER_PORTS` *(static)* — int: Formed Engine Ports in power-output mode
- `DATA_RS_START_SIGNAL` *(static)* — int: Strongest start/stop signal, −1 = no such port
- `DATA_RS_THROTTLE_SIGNAL` *(static)* — int: Strongest throttle signal, −1 = no such port
- `DATA_RS_OUTPUT_PORTS` *(static)* — int: Formed redstone-output ports
- `DATA_CONDITION_PERMILLE` *(static)* — int: Engine condition, 0..1000 (‰).
- `DATA_OIL_PERMILLE` *(static)* — int: Oil life, 0..1000 (‰).
- `DATA_COOLANT_IN_MB` *(static)* — int: External cooling: coolant tank mB, hot coolant tank mB, heat carried off in daW.
- `DATA_COOLANT_OUT_MB` *(static)* — int
- `DATA_EXT_COOLING_DECA_W` *(static)* — int
- `DATA_COUNT` *(static)* — int
- `UPGRADE_SLOT_X` *(static)* — int
- `UPGRADE_SLOT_Y` *(static)* — int
- `UPGRADE_SLOT_STEP` *(static)* — int
- `INVENTORY_X` *(static)* — int
- `INVENTORY_Y` *(static)* — int
- `engineType()` — Client and server: the engine type, or null if the controller is gone.
- `stillValid(player)`
- `clickMenuButton(player, id)`
- `quickMoveStack(player, index)`
- `installedUpgrades()` — Upgrades currently in the upgrade slots (client: as synced).
- `setUpgradesPageVisible(visible)` — Client: called by the screen when the page changes.
- `state()`
- `notice()`
- `rpm()`
- `throttlePercent()`
- `temperatureC()`
- `torqueNm()`
- `powerKw()`
- `fuelMb()`
- `fuelCapacityMb()`
- `energyFe()`
- `energyCapacityFe()`
- `loadNm()`
- `fuelRateMbPerSec()`
- `isFormed()`
- `isStructureAvailable()`
- `isThrottleRedstoneControlled()`
- `value(index)` — Raw synced value (telemetry page).

</details>

## GearboxMenu

*class* `extends AbstractContainerMenu` · [source](../../src/main/java/net/alexthecreator/immersive_engines/menu/GearboxMenu.java)

Gearbox GUI (common side): one number field, the target output RPM, sent as a vanilla menu-button click whose id is
the value (0..`GearboxMath#MAX_TARGET_RPM`); the server re-checks menu, distance and block entity and clamps.
Values are synced as 16-bit data slots.

<details><summary>Public members (17)</summary>

- `DATA_TARGET` *(static)* — int
- `DATA_INPUT_RPM` *(static)* — int
- `DATA_OUTPUT_RPM` *(static)* — int
- `DATA_RATIO_MILLI` *(static)* — int: Ratio × 1000
- `DATA_STAGE1` *(static)* — int: Stage indices into GearboxMath.STAGE_PAIRS, −1 for the CVT
- `DATA_STAGE2` *(static)* — int
- `DATA_LOSS_W` *(static)* — int
- `FLAG_HEAVY_CLUTCH` *(static)* — int: Bit 0 formed, bit 1 available, bit 2 advanced (CVT), bit 3 target out of range, bit 4 heavy-duty clutch
- `BUTTON_CLUTCH_MODE` *(static)* — int: Button id that switches the clutch mode (ids 0..MAX_TARGET_RPM set the target).
- `DATA_FLAGS` *(static)* — int
- `DATA_CLUTCH` *(static)* — int: GearboxControllerBlockEntity.ClutchState ordinal
- `DATA_COUNT` *(static)* — int
- `stillValid(player)`
- `clickMenuButton(player, id)`
- `quickMoveStack(player, index)`
- `value(index)`
- `hasFlag(bit)`

</details>

## GiganticPropellerMenu

*class* `extends AbstractContainerMenu` · [source](../../src/main/java/net/alexthecreator/immersive_engines/menu/GiganticPropellerMenu.java)

Gigantic Propeller GUI (common side): the rotor slot (changeable only while the input is stopped; checked on the
server from live block entity data), the thrust-direction toggle (vanilla menu button `BUTTON_TOGGLE_DIRECTION`)
and live values synced as 16-bit data slots.

<details><summary>Public members (19)</summary>

- `DATA_INPUT_RPM` *(static)* — int
- `DATA_ROTOR_RPM` *(static)* — int
- `DATA_THRUST_10PN` *(static)* — int
- `DATA_FLAGS` *(static)* — int
- `DATA_COUNT` *(static)* — int
- `FLAG_FORMED` *(static)* — int
- `FLAG_LOCKED` *(static)* — int
- `FLAG_ON_SHIP` *(static)* — int
- `FLAG_PUSH` *(static)* — int
- `BUTTON_TOGGLE_DIRECTION` *(static)* — int
- `ROTOR_SLOT_X` *(static)* — int
- `ROTOR_SLOT_Y` *(static)* — int
- `INVENTORY_Y` *(static)* — int
- `stillValid(player)`
- `clickMenuButton(player, id)`
- `quickMoveStack(player, index)` — Shift-click: rotor slot ↔ player inventory.
- `value(index)`
- `hasFlag(flag)`
- `isLocked()` — The input shaft turns: the rotor cannot be changed.

</details>

## IEMenuTypes

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/menu/IEMenuTypes.java)

Menu type registrations for every screen of the mod (engine controller, gearbox, automatic clutch, gigantic propeller, maintenance, port mode).

<details><summary>Public members (8)</summary>

- `MENUS` *(static)* — DeferredRegister<MenuType<?>>
- `ENGINE_CONTROLLER` *(static)* — Supplier<MenuType<EngineControllerMenu>>
- `GEARBOX` *(static)* — Supplier<MenuType<GearboxMenu>>
- `AUTOMATIC_CLUTCH` *(static)* — Supplier<MenuType<AutomaticClutchMenu>>
- `GIGANTIC_PROPELLER` *(static)* — Supplier<MenuType<GiganticPropellerMenu>>
- `MAINTENANCE` *(static)* — Supplier<MenuType<MaintenanceMenu>>: Universal engine maintenance screen.
- `PORT_MODE` *(static)* — Supplier<MenuType<PortModeMenu>>: Engine Port mode screen.
- `register(eventBus)` *(static)*

</details>

## MaintenanceMenu

*class* `extends AbstractContainerMenu` · [source](../../src/main/java/net/alexthecreator/immersive_engines/menu/MaintenanceMenu.java)

Universal engine maintenance screen, opened from any engine's Maintenance Hatch: every part's
condition with a repair button (one Engine Repair Kit from the inventory each), the oil with a change button (one
Engine Oil), and the exhaust deposits (burnt off by running hard, no repair). The server re-checks everything.

<details><summary>Public members (14)</summary>

- `DATA_PARTS` *(static)* — int: Part conditions in per mille, `EnginePart` order; -1 = the engine has no such part.
- `DATA_OIL` *(static)* — int
- `DATA_DEPOSITS` *(static)* — int: Deposits in per mille; -1 = no deposits (electric).
- `DATA_TEMPERATURE` *(static)* — int
- `DATA_FLAGS` *(static)* — int: Bit 1: engine active (cranking, running, stopping).
- `DATA_COUNT` *(static)* — int
- `FLAG_ACTIVE` *(static)* — int
- `BUTTON_CHANGE_OIL` *(static)* — int: Button ids: `EnginePart` ordinal = repair that part; this = change the oil.
- `writeOpenData(buf, controller)` *(static)* — Open-menu packet: the controller position, then every data value (read by the client constructor).
- `stillValid(player)`
- `clickMenuButton(player, id)`
- `quickMoveStack(player, index)`
- `value(index)`
- `isActive()`

</details>

## PortModeMenu

*class* `extends AbstractContainerMenu` · [source](../../src/main/java/net/alexthecreator/immersive_engines/menu/PortModeMenu.java)

Engine Port mode screen: one button per `EnginePortMode`, opened by right-clicking an Engine
Port of an assembled engine. No slots and no synced data: the screen reads the current mode from the client's block
state; a button click (id = mode ordinal) is re-checked and applied by the server (`EnginePortBlock#applyMode`).

<details><summary>Public members (5)</summary>

- `pos()`
- `currentMode()` — The port's current mode as this side sees it, or null if the block is gone.
- `stillValid(player)`
- `clickMenuButton(player, id)`
- `quickMoveStack(player, index)`

</details>

