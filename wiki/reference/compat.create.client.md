# `net.alexthecreator.immersive_engines.compat.create.client`

## CreateClientCompat

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/create/client/CreateClientCompat.java)

CLIENT ONLY. Create-side rendering of the High-Speed Converter, registered the way Create registers its motor
(Flywheel visual with `SHAFT_HALF`, vanilla renderer skipped while visualized; renderer as fallback).

<details><summary>Public members (2)</summary>

- `registerRenderers(event)` *(static)*
- `clientSetup(event)` *(static)*

</details>

## HighSpeedConverterRenderer

*class* `extends KineticBlockEntityRenderer<HighSpeedConverterBlockEntity>` · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/create/client/HighSpeedConverterRenderer.java)

CLIENT ONLY. Rotating Create half shaft on the converter's Create side (same as Create's motor). Used when Flywheel
visualization is unavailable; otherwise the Flywheel visual registered in `CreateClientCompat` draws it.

