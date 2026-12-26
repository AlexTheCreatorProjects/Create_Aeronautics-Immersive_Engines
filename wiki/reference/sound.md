# `net.alexthecreator.immersive_engines.sound`

## IESounds

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/sound/IESounds.java)

Sound events. Files and subtitles are mapped in `assets/<mod>/sounds.json`.

  
- Loops (client, `client/EngineSoundSet`, driven by the synced engine state, RPM and load):
      starter, three firing layers recorded at `LOW_BASE_RPM`/`MID_BASE_RPM`/`HIGH_BASE_RPM`
      (crossfaded; pitch = rpm / base, which Minecraft limits to 0.5–2), and a mechanical coast layer.
  
- One-shots (played by the server on state changes and service actions).

<details><summary>Public members (19)</summary>

- `SOUNDS` *(static)* — DeferredRegister<SoundEvent>
- `LOW_BASE_RPM` *(static)* — double: Engine speed each firing loop was synthesised at (pitch 1.0).
- `MID_BASE_RPM` *(static)* — double
- `HIGH_BASE_RPM` *(static)* — double
- `COAST_BASE_RPM` *(static)* — double
- `ENGINE_LIVE` *(static)* — DeferredHolder<SoundEvent, SoundEvent>: Live synthesized engine sound (streamed; its sounds.json file is only a silent stand-in).
- `ENGINE_STARTER` *(static)* — DeferredHolder<SoundEvent, SoundEvent>
- `ENGINE_LOW` *(static)* — DeferredHolder<SoundEvent, SoundEvent>
- `ENGINE_MID` *(static)* — DeferredHolder<SoundEvent, SoundEvent>
- `ENGINE_HIGH` *(static)* — DeferredHolder<SoundEvent, SoundEvent>
- `ENGINE_COAST` *(static)* — DeferredHolder<SoundEvent, SoundEvent>
- `ENGINE_CATCH` *(static)* — DeferredHolder<SoundEvent, SoundEvent>
- `ENGINE_SHUTDOWN` *(static)* — DeferredHolder<SoundEvent, SoundEvent>
- `ENGINE_STALL` *(static)* — DeferredHolder<SoundEvent, SoundEvent>
- `ENGINE_OVERHEAT` *(static)* — DeferredHolder<SoundEvent, SoundEvent>
- `ENGINE_SEIZE` *(static)* — DeferredHolder<SoundEvent, SoundEvent>
- `SERVICE_OIL` *(static)* — DeferredHolder<SoundEvent, SoundEvent>
- `SERVICE_REPAIR` *(static)* — DeferredHolder<SoundEvent, SoundEvent>
- `register(eventBus)` *(static)*

</details>

