# `net.alexthecreator.immersive_engines.simulation.electric`

## AlternatorModel

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/electric/AlternatorModel.java)

Pure model of the engine-driven alternator: a regulated, rectified DC source driven by the high-speed drivetrain.
Network-independent and unit-tested; the Create: Power Grid glue lives in `compat/powergrid`.

**Electrical side** (what the network sees between the + and − terminals): an EMF `E` behind an internal
resistance `INTERNAL_OHM`, with a rectifier that only lets current flow out.

  
- `E = min(k·ω, NOMINAL_VOLTAGE)`: proportional to shaft speed until the regulator holds it at
      `NOMINAL_VOLTAGE` V (the charging voltage of a 12 V system, so it charges Power Grid's acid battery and
      powers the engine's own 12 V starter circuit) from `REGULATION_RPM` RPM on. Below that it produces less;
      a battery only charges once `E` exceeds its voltage (≈ `12.6 / 14 × 1500` ≈ 1350 RPM).
  
- The internal resistance is chosen so that no load can ever take more than `MAX_OUTPUT_W` W
      (maximum power transfer: E²/4R). Heavier loads pull the terminal voltage down; a short circuit burns the
      power in the alternator itself (heat).
  
- Rectifier: the circuit conducts only while it delivers current; a higher external voltage (a battery when the
      engine is slow or stopped) opens it — no reverse current, the alternator never turns into a motor.

**Mechanical side:** generated power is `P = E·I` (load power plus the I²R copper loss). The shaft needs
`P / EFFICIENCY` (the rest: iron, friction and rectifier losses, also heat). As torque that is
`(E/ω)·I / η`: finite at any speed (E/ω ≤ k), proportional to the current, and exactly energy-conserving —
mechanical input = electrical output + all losses. An electrical demand above what the engine can deliver slows it
down and can stall it.

<details><summary>Public members (16)</summary>

- `NOMINAL_VOLTAGE` *(static)* — double
- `REGULATION_RPM` *(static)* — double: Shaft speed (IE-RPM) from which the regulator holds the nominal voltage.
- `K_V_PER_RAD_S` *(static)* — double: EMF constant below regulation, V per rad/s.
- `MAX_OUTPUT_W` *(static)* — double
- `INTERNAL_OHM` *(static)* — double: E²/4R = MAX_OUTPUT_W at nominal voltage: ≈ 0.033 Ω.
- `BLOCKING_OHM` *(static)* — double: Resistance of the blocking rectifier (Power Grid's Device Connector uses the same 1000 Ω as "off").
- `EFFICIENCY` *(static)* — double: Mechanical-to-electrical efficiency (iron, friction, rectifier).
- `CONDUCT_MARGIN_V` *(static)* — double: The rectifier starts conducting once the EMF exceeds the terminal voltage by this much.
- `FRICTION_NM` *(static)* — double
- `INERTIA_KG_M2` *(static)* — double
- `CONTINUOUS_HEAT_W` *(static)* — double: Heat the alternator sheds continuously before overheating (Power Grid thermal "max power").
- `THERMAL_MASS_J_PER_C` *(static)* — double
- `emf(rpm)` *(static)* — Regulated EMF at a shaft speed, volts (≥ 0; direction of rotation does not matter).
- `conducting(conducting, emf, terminalVoltage, outputCurrent)` *(static)* — Rectifier state for the next tick.
- `powers(emf, outputCurrent)` *(static)* — Powers of one solved tick.
- `torqueNm(emf, outputCurrent, emfRpm)` *(static)* — Shaft torque for a solved tick: `(E/ω)·I/η`, using the speed the EMF was computed from (`emfRpm`), so torque × ω = mechanical power exactly and it stays finite at low speed.

</details>

## StarterCircuit

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/electric/StarterCircuit.java)

Pure model of the engine's 12 V starter charging circuit as seen by an electrical network (Create: Power Grid wired
directly to an Engine Port in energy mode). Network-independent and unit-tested; the Power Grid glue lives in
`compat/powergrid`.

Two branches between the terminals:

  
- **Relay coil**, `COIL_OHM`, always connected (2 W at 12 V). Its V²/R is heat; it is what overheats
      an idle port on far too high voltage (≈ 100 V and up), even with a full buffer.
  
- **Charger**, `CHARGER_OHM` behind the relay contacts (100 W at 12 V). The relay pulls in at
      `PULL_IN_VOLTAGE` V, drops out below `DROP_OUT_VOLTAGE` V (hysteresis) and opens while the engine
      cannot take energy (buffer full, port unusable). Of the drawn power, at most `RATED_POWER_W` counts,
      `EFFICIENCY` of that reaches the starter buffer, **everything else is heat** — over-voltage while
      charging heats quadratically (24 V ≈ 300 W of heat). Energy is conserved: drawn = delivered + heat.

**Energy scale:** `JOULES_PER_FE` = 0.6 J, from the I4's electric starter
(100 FE per tick ≈ 1.2 kW of a real starter motor). So the buffer is a physical starter battery: 20 000 FE ≈ 12 kJ,
a typical start (≈ 2 000–3 000 FE) ≈ 1.5 kJ, and 12 V / 90 W of charging gives 7.5 FE/tick — one start in about
15–20 s, a full buffer in about 2 minutes. (Power Grid's own FE conversion, 10 FE per watt-tick, would refill the
whole buffer in a second; it is not used here.)

<details><summary>Public members (14)</summary>

- `RATED_VOLTAGE` *(static)* — double
- `RATED_POWER_W` *(static)* — double
- `CHARGER_OHM` *(static)* — double
- `COIL_OHM` *(static)* — double
- `PULL_IN_VOLTAGE` *(static)* — double
- `DROP_OUT_VOLTAGE` *(static)* — double
- `EFFICIENCY` *(static)* — double: Share of the counted charging power that reaches the starter buffer.
- `JOULES_PER_FE` *(static)* — double
- `SECONDS_PER_TICK` *(static)* — double
- `CONTINUOUS_HEAT_W` *(static)* — double: Heat the port sheds continuously before reaching its overheat temperature (Power Grid "max power").
- `THERMAL_MASS_J_PER_C` *(static)* — double: Joules per °C: how long short overloads are tolerated.
- `relayClosed(currentlyClosed, terminalVoltage, canAcceptEnergy)` *(static)* — Relay state for the next tick from the measured terminal voltage (magnitude; polarity does not matter).
- `fePerTickAt(volts)` *(static)* — FE per tick the charger delivers at a given terminal voltage with an empty buffer (for docs and tests).
- `split(drawnWatts, acceptableFe, carriedFe)` *(static)* — Splits one tick of charger power.

</details>

## Unit tests

- `AlternatorModelTest`
- `StarterCircuitTest`

