# `net.alexthecreator.immersive_engines.fluid`

## IEFluidTypes

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/fluid/IEFluidTypes.java)

Fluid type registrations (coolant, hot coolant): density, temperature, sounds. Their tint is set client-side in `IEClientEvents`.

<details><summary>Public members (4)</summary>

- `FLUID_TYPES` *(static)* — DeferredRegister<FluidType>
- `COOLANT` *(static)* — Supplier<FluidType>: Coolant: water-glycol-like, cold side of the external cooling loop.
- `HOT_COOLANT` *(static)* — Supplier<FluidType>: Hot Coolant: the same coolant after it took up an engine's heat (≈ 90 °C); a Radiator cools it back.
- `register(eventBus)` *(static)*

</details>

## IEFluids

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/fluid/IEFluids.java)

The mod's fluids: coolant and hot coolant (source + flowing, world block, bucket). There is no own
gasoline or diesel: engines burn other mods' fuels through the common fluid tags (see `IEFluidTagProvider`).

<details><summary>Public members (6)</summary>

- `FLUIDS` *(static)* — DeferredRegister<Fluid>
- `COOLANT` *(static)* — DeferredHolder<Fluid, BaseFlowingFluid.Source>
- `FLOWING_COOLANT` *(static)* — DeferredHolder<Fluid, BaseFlowingFluid.Flowing>
- `HOT_COOLANT` *(static)* — DeferredHolder<Fluid, BaseFlowingFluid.Source>
- `FLOWING_HOT_COOLANT` *(static)* — DeferredHolder<Fluid, BaseFlowingFluid.Flowing>
- `register(eventBus)` *(static)*

</details>

