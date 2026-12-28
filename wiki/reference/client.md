# `net.alexthecreator.immersive_engines.client`

## IEClientEvents

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/IEClientEvents.java)

CLIENT ONLY mod-bus registrations (screens, renderers, extra models, fluid rendering). Never loaded on a server.

<details><summary>Public members (9)</summary>

- `addPacks(event)` *(static)* — The built-in "Dark GUI" resource pack (off by default; see `GuiSkin`).
- `registerReloadListeners(event)` *(static)*
- `registerScreens(event)` *(static)*
- `registerRenderers(event)` *(static)*
- `clientSetup(event)` *(static)* — Flywheel visual for engine moving parts; the BER above stays as the fallback.
- `registerGeometryLoaders(event)` *(static)* — Split structure models (one cell of a whole-engine model per block).
- `registerAdditionalModels(event)` *(static)*
- `registerClientExtensions(event)` *(static)* — Fluids reuse the vanilla water textures, tinted (TEMPORARY; swap for own textures later).
- `registerItemColors(event)` *(static)* — Coolant buckets (NeoForge dynamic bucket model): the fluid layer is tinted only through this item colour handler.

</details>

## ImmersiveEnginesClient

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/ImmersiveEnginesClient.java)

Client-only mod entry point: registers the client extensions, config screen and other things that must never load on a dedicated server.

## MultiblockProblemHighlights

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/MultiblockProblemHighlights.java)

CLIENT ONLY. Shows the blocks that keep a multiblock from forming as particle outlines (dust along the 12 block edges):
green = missing (empty position), red = wrong block or wrong way round. Shown for `DURATION_TICKS` after a
failed form attempt; replaced by the next attempt at the same controller.

On an Aeronautics ship the positions are inside the ship's plot; every edge point is mapped into the world with
Sable's projectOutOfSubLevel, so the outlines follow the ship's position *and rotation*. Cost: at most
`MAX_BLOCKS` blocks × `POINTS_PER_BLOCK` particles every `INTERVAL_TICKS` ticks.

<details><summary>Public members (2)</summary>

- `show(payload)` *(static)*
- `onClientTick(event)` *(static)*

</details>

