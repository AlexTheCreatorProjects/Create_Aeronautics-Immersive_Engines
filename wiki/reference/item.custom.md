# `net.alexthecreator.immersive_engines.item.custom`

## DrivetrainAnalyzerItem

*class* `extends Item` · [source](../../src/main/java/net/alexthecreator/immersive_engines/item/custom/DrivetrainAnalyzerItem.java)

Drivetrain Analyzer: right-click any block to read its high-speed drivetrain data (speed, safe limit, network size,
status; port mode for Engine Ports) into chat. Server-side readout, on demand only.

<details><summary>Public members (2)</summary>

- `appendHoverText(stack, context, tooltipComponents, tooltipFlag)`
- `onItemUseFirst(stack, context)` — Runs before the clicked block's own interaction, so analysing a clutch or port does not toggle it.

</details>

## EngineServiceItem

*class* `extends Item` · [source](../../src/main/java/net/alexthecreator/immersive_engines/item/custom/EngineServiceItem.java)

Consumable used on an engine's Maintenance Hatch (Engine Oil, Engine Repair Kit). The service itself is done by the
hatch (`MaintenanceHatchBlock`); this class only carries the usage tooltip.

<details><summary>Public members (1)</summary>

- `appendHoverText(stack, context, tooltipComponents, tooltipFlag)`

</details>

## EngineUpgradeItem

*class* `extends Item` · [source](../../src/main/java/net/alexthecreator/immersive_engines/item/custom/EngineUpgradeItem.java)

An engine upgrade: goes into one of the engine controller's upgrade slots (GUI page "Upgrades"). What it
does is in `simulation/engine/EngineUpgrades`; this class only names its type.

<details><summary>Public members (4)</summary>

- `TOOLTIP` *(static)* — String
- `type()`
- `typeOf(stack)` *(static)* — The upgrade type of a stack, or null if it is not an engine upgrade.
- `appendHoverText(stack, context, tooltip, flag)`

</details>

## GiganticRotorItem

*class* `extends Item` · [source](../../src/main/java/net/alexthecreator/immersive_engines/item/custom/GiganticRotorItem.java)

A rotor for the Gigantic Propeller (put into the controller's rotor slot). Its durability is the blade fatigue:
0 damage = new, `MAX_DAMAGE` = shattered. The rotor keeps its fatigue when taken out.

<details><summary>Public members (6)</summary>

- `MAX_DAMAGE` *(static)* — int
- `rotor()`
- `fatigueOf(stack)` *(static)* — Blade fatigue stored in a rotor stack (0 = new, `PropellerMath#FATIGUE_LIMIT` = broken).
- `damageFor(fatigue)` *(static)* — Item damage for a fatigue value (rounded down, so a rotor never looks more damaged than it is).
- `descriptionKey(rotor)` *(static)* — Translation key of the rotor's item name.
- `isRepairable(stack)`

</details>

## LargePropellerItem

*class* `extends BlockItem` · [source](../../src/main/java/net/alexthecreator/immersive_engines/item/custom/LargePropellerItem.java)

Item of the High-Speed Large Propeller. A propeller broken out of the world keeps its blade fatigue
(`IEDataComponents#BLADE_FATIGUE`); it is shown like durability (bar + tooltip line) but is not item damage,
so new propellers still stack.

<details><summary>Public members (5)</summary>

- `fatigueOf(stack)` *(static)* — Blade fatigue carried by the stack, 0 for a new propeller.
- `isBarVisible(stack)`
- `getBarWidth(stack)`
- `getBarColor(stack)`
- `appendHoverText(stack, context, tooltipComponents, tooltipFlag)`

</details>

