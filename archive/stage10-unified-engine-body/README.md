# Stage 10 prototype: unified engine body (archived, not compiled)

Moved out of `src/` on 2026-12-05 (user decision). The `.java.txt` files are the last versions of:

- `FormedRenderHook` (package `multiblock`): let the client hide the chunk geometry of formed blocks via `getRenderShape` → INVISIBLE.
  It was used by `MultiblockPartBlock`, `HorizontalMultiblockPartBlock` and `EngineControllerBlock`.
- `UnifiedEngineBody` (package `client/render`): drew every formed I4 block's baked blockstate model from the controller's Flywheel visual (`EngineMovingPartsVisual`).
  Client config `render.unifiedEnginePrototype`.

Why it was dropped (see PROGRESS.md, Stage 10/10.1):
- No breaking cracks except on the controller.
- Flat per-block light.
- Invisible members when the controller's chunk is unloaded on the client.
- Its only benefit, the body vibration, was rejected (blurry, caused dizziness).

The full working state is commit `0b1e959` (with vibration) and `a8945a7` (without).
