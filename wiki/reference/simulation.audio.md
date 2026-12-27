# `net.alexthecreator.immersive_engines.simulation.audio`

## InlineFourSynth

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/audio/InlineFourSynth.java)

Real-time engine sound for a 4-stroke inline-four (petrol or diesel: `EngineVoice`), synthesized sample by sample from the crank motion. Pure Java (no
Minecraft classes): the client feeds it the synced engine state (`setTarget`) and an audio stream pulls samples
(`render`). Nothing is a recording.

### Model

  
- **Crank:** the crank angle advances with the (smoothed) speed. While the starter cranks, the speed dips at
      every compression stroke (the "rur-rur-rur" of a cranking engine); running it is nearly even.
  
- **Events:** one cylinder reaches top dead centre every 180° of crank, firing order 1-3-4-2. A firing cylinder
      blows down a pressure pulse whose strength follows the load (cylinder pressure); without combustion (cranking,
      coasting, limiter cut) only a weak compression puff is left. Cylinders differ slightly and every cycle varies a
      little, which gives the engine its uneven, mechanical character.
  
- **Pulse:** the exhaust valve is open ≈ 120° of crank, so the pulse gets shorter as the engine speeds up,
      with a burst of turbulence noise on top.
  
- **Exhaust:** header and tail pipe are feedback delay lines (comb filters: the pipe's acoustic resonances),
      followed by a muffler (low-pass), a chamber resonance and DC removal.
  
- **Extras:** intake hiss on the intake strokes, quiet valve-train ticks, and the starter motor (armature hum,
      pinion mesh whine and brush noise) whose speed follows the crank through the ring gear.
  
- Diesel clatter: a short band-limited knock after each firing (`EngineVoice#knock`).
  
- Soft saturation and an overall gain.

Thread use: `setTarget` from the game thread, `render` from the sound thread (the targets are
volatile; all other state belongs to the rendering thread).

<details><summary>Public members (4)</summary>

- `SAMPLE_RATE` *(static)* — int
- `setTarget(rpm, load, firing, cranking)` — Game thread: the engine state to follow.
- `isSilent()` — Whether the synth currently makes (practically) no sound.
- `render(out)` — Sound thread: renders `out.length` samples in [-1, 1].

</details>

## Unit tests

- `InlineFourSynthTest`

