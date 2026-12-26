# `net.alexthecreator.immersive_engines.client.sound`

## EngineLoopSound

*class* `extends AbstractTickableSoundInstance` · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/sound/EngineLoopSound.java)

CLIENT ONLY. One looping layer of an engine's sound (see `EngineSounds`). Each tick it moves smoothly towards
the volume/pitch its `Mix` computes from the engine's synced state, so the 4-tick RPM sync does not step
audibly. Stops itself when the engine is removed, the level changes, or it has been silent for a while.

<details><summary>Public members (2)</summary>

- `canStartSilent()`
- `tick()`

</details>

## EngineSounds

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/sound/EngineSounds.java)

CLIENT ONLY. Engine sounds, driven purely by the server-synced state, RPM and load of each engine controller (no
client simulation). Two modes (`IEClientConfig#engineAudio()`):

  
- **LIVE** (default): one `EngineSynthSound` per engine, synthesized in real time by
      `InlineFourSynth` (starter, firing,
      coasting all come out of the same model).
  
- **SAMPLES**: one `EngineLoopSound` per layer: starter while CRANKING; firing low/mid/high crossfaded by
      RPM in log space, louder under load; coast while the crank turns without firing. Catch / shutdown / stall
      one-shots are played here on the synced state changes (the live synth makes those sounds by itself).

Voices are created once and only change parameters each tick (no restarts). They stop when the engine is silent for
`SILENT_TICKS_BEFORE_STOP`, when its block entity is removed or unloaded, when the level changes, or when the
player is out of range. A live voice whose stream starved (long game stall) is restarted. Attenuation is computed
here (`distanceGain`) rather than by OpenAL's linear roll-off, which sounds far too loud too far away.
Fault and service one-shots are played by the server.

<details><summary>Public members (2)</summary>

- `tick(engine)` *(static)* — From the controller's client tick.
- `stop(engine)` *(static)* — From the controller's setRemoved on the client (broken, chunk unloaded, level left).

</details>

## EngineSynthSound

*class* `extends AbstractTickableSoundInstance` · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/sound/EngineSynthSound.java)

One live engine voice: a streamed sound whose audio comes from an `InlineFourSynth` instead of a file. Every
client tick it passes the synced RPM, load and state to the synth and sets the distance gain (attenuation is done here,
see `EngineSounds#distanceGain`, so OpenAL only pans).

<details><summary>Public members (3)</summary>

- `getStream(soundBuffers, sound, looping)`
- `canStartSilent()`
- `tick()`

</details>

## EngineSynthStream

*class* `implements AudioStream` · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/sound/EngineSynthStream.java)

Endless 16-bit mono PCM stream rendered by an `InlineFourSynth`. Minecraft's streaming channel keeps 4 buffers
queued and refills them every tick on the sound thread; each read returns `CHUNK_SAMPLES` (≈ 75 ms) whatever
size is asked for, so the sound follows the engine with ≈ 0.2–0.3 s delay instead of the default 4 s of 1-second
buffers. If the game stalls longer than the queue, OpenAL stops the source; `EngineSounds` notices that no buffer was
read for a while (`lastReadNanos`) and restarts it.

<details><summary>Public members (3)</summary>

- `getFormat()`
- `read(size)`
- `close()`

</details>

