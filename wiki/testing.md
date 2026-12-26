# Testing

## Commands

| Command | What it runs | What it proves |
|---|---|---|
| `./gradlew build` | compile + JUnit tests (`src/test/java`) | the code compiles; the pure simulation and maths behave |
| `./gradlew runData` | all datagen providers → `src/generated/resources` | datagen works; commit the changed files |
| `./gradlew gameTestAll` | `runGameTestServer` four times: with all optional mods, without Power Grid, without Cold Sweat, without both | the mod loads and works in a real server with and without the optional mods |
| `./gradlew gameTestWithAllMods` (and the other three) | one of those setups | |
| `./gradlew runClient` | dev client | only this shows models, screens, sounds, Ponder |

Add `--offline` to avoid network use when every dependency is cached. A GameTest run ends with
`All N required tests passed`. The Power Grid log line "Native backend failed to load" is harmless.

None of these checks shows how things look or sound in game. Models, textures, GUIs, Ponder scenes and audio must be
checked in the client.

## Unit tests (`src/test/java`)

Plain JUnit on the pure classes. They cover:

- engine runtime and diesel rules, external cooling, upgrades, maintenance, redstone;
- drivetrain solver and topology, gearbox maths, the clutch, propeller maths;
- converter maths, starter circuit and alternator, audio synth;
- multiblock orientation and validation, split cells, formed shape files;
- moving part transforms.

The list per package is at the end of each [reference page](reference/README.md).

## GameTests (`gametest/`)

Server-side tests in a real world, one class per area: engines, diesel, marine diesel, electric engine and turbofan,
multiblocks, network, drivetrain control (gearboxes, clutches, CVT), propellers, the gigantic propeller, the
radiator, maintenance, upgrades, fluid resistance, the Create converter, Power Grid and the alternator, climate.

- Structures are built from their structure files and formed like a player would form them.
- `*TestSupport` classes in `compat/*` hold helpers that need an optional mod. Tests that need such a mod log
  "skipped" and pass when it is absent.
- `TestFuels` picks a real fuel from the fuel tags. The mod has no fuels of its own, so fuel-burning tests need a fuel mod in the dev runtime (Create: Diesel Generators, included in all four setups).
- `TestLoad` puts a High-Speed Large Propeller (off a ship: load torque, no thrust) on a drivetrain as the test load.
  Its load grows with the square of the speed, so torque checks compare against `TestLoad.torqueNm()`.

## Regenerating the class reference

```
java tools/wiki/WikiGen.java .
```

It rewrites `wiki/reference/` from the class comments and public members. Hand-written pages in `wiki/` are not
touched.
