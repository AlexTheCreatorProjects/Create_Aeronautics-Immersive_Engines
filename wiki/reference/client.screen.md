# `net.alexthecreator.immersive_engines.client.screen`

## AutomaticClutchScreen

*class* `extends AbstractContainerScreen<AutomaticClutchMenu>` · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/screen/AutomaticClutchScreen.java)

CLIENT ONLY. Automatic clutch settings: two number fields (disengage above / re-engage below, RPM) and an
Apply button (Enter also applies). The server clamps the values; the fields show what the server accepted after
applying. TEMPORARY look: flat panels.

<details><summary>Public members (2)</summary>

- `keyPressed(keyCode, scanCode, modifiers)`
- `render(graphics, mouseX, mouseY, partialTick)`

</details>

## EngineControllerScreen

*class* `extends AbstractContainerScreen<EngineControllerMenu>` · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/screen/EngineControllerScreen.java)

CLIENT ONLY. Engine controller GUI: shows the synced engine values and sends button clicks (validated server-side).
TEMPORARY look: flat panels drawn with fills, no texture yet.

<details><summary>Public members (1)</summary>

- `render(graphics, mouseX, mouseY, partialTick)`

</details>

## GearboxScreen

*class* `extends AbstractContainerScreen<GearboxMenu>` · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/screen/GearboxScreen.java)

CLIENT ONLY. Gearbox GUI: target output RPM field (Apply / Enter) and the live ratio, speeds and loss.
TEMPORARY look: flat panels.

<details><summary>Public members (2)</summary>

- `keyPressed(keyCode, scanCode, modifiers)`
- `render(graphics, mouseX, mouseY, partialTick)`

</details>

## GiganticPropellerScreen

*class* `extends AbstractContainerScreen<GiganticPropellerMenu>` · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/screen/GiganticPropellerScreen.java)

CLIENT ONLY. Gigantic Propeller GUI: rotor slot, thrust-direction toggle and live values. TEMPORARY look: flat
panels (same style as the gearbox GUI).

<details><summary>Public members (1)</summary>

- `render(graphics, mouseX, mouseY, partialTick)`

</details>

## GuiSkin

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/screen/GuiSkin.java)

The look of the mod's screens: panel and slot textures (nine-sliced, so any size keeps their borders) and the text
colours, read from `assets/immersive_engines/gui_skin.json` on every resource reload. The mod's own file uses
Minecraft's grey container textures; the built-in "Dark GUI" resource pack (`resourcepacks/dark_mode`)
replaces it with dark textures and light text. Other resource packs can do the same.

<details><summary>Public members (2)</summary>

- `FILE` *(static)* — ResourceLocation
- `RELOAD_LISTENER` *(static)* — ResourceManagerReloadListener: Re-reads `FILE` after every resource reload (registered in `IEClientEvents`).

</details>

## MaintenanceScreen

*class* `extends AbstractContainerScreen<MaintenanceMenu>` · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/screen/MaintenanceScreen.java)

CLIENT ONLY. Universal engine maintenance screen: one row per part the engine has (condition bar and
a Repair button), the oil (Change button) and the exhaust deposits (no button: burnt off by running hard).

<details><summary>Public members (1)</summary>

- `render(graphics, mouseX, mouseY, partialTick)`

</details>

## PortModeScreen

*class* `extends AbstractContainerScreen<PortModeMenu>` · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/screen/PortModeScreen.java)

CLIENT ONLY. Engine Port mode screen: a low, wide panel with one button per mode in two rows
(top: power, fuel, energy, cooling, air; bottom: redstone control and output), each run of buttons under its group's
name and colour, and a description of the hovered (else the current) mode underneath. The current mode is framed.

<details><summary>Public members (1)</summary>

- `render(graphics, mouseX, mouseY, partialTick)`

</details>

