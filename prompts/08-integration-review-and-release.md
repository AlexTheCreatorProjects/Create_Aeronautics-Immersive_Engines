# Stage 8 — Full integration review, compatibility, and release readiness

Read `CLAUDE.md`, `SPEC.md`, and `PROGRESS.md`. Work only on this final review stage.

## Goal

Audit the complete implementation against the design, find and fix integration defects, and prepare a truthful release-readiness report. Do not add speculative features.

## Tasks

1. Compare the actual implementation against every requirement in `SPEC.md`. Create a checklist marking each as implemented, partially implemented, not implemented, or not applicable—with file/class references.
2. Review the complete dependency matrix: Minecraft, NeoForge, Java, Create, Aeronautics, Sable, and any optional integrations. Verify mod metadata dependency ranges and required/optional status.
3. Run a clean Gradle build and all available automated tests. Run datagen and verify generated resources are current and tracked appropriately.
4. Launch a client with the actual required mod set if the environment supports it. Separately launch a dedicated server if possible. Record exactly what started and what was tested.
5. Check dedicated-server safety and client/server separation, world save/reload, chunk unload/reload, multiblock invalidation, network topology invalidation, and multiplayer synchronization where test infrastructure permits.
6. Check logs for relevant errors, missing resources, mixin failures, registry warnings, packet issues, and ticking exceptions.
7. Check performance risks: network scans, multiblock validation, entity/block-entity ticking, sound lifecycle, and propeller force application. Do not claim performance is optimized without measurements.
8. Review Git diff/status and ensure no local secrets, run directories, caches, or irrelevant files are committed. Create a release-readiness commit only if the verified state merits it. Never push.
9. Update `README.md` with installation/dependency requirements, basic setup/use, known limitations, credits/licenses, and test status.
10. Update `PROGRESS.md` with final feature status and remaining work. Do not mark unverified gameplay as verified.

## Acceptance criteria

- Every SPEC requirement has a truthful status and implementation reference.
- Clean build/test/datagen outcomes are documented.
- Client/server launch results are distinguished from in-game feature testing.
- Dependency and license notices are accurate.
- README and progress handover are current.
- No known critical error is concealed as complete.

## Final report

Provide:
- a concise feature matrix;
- exact dependency versions;
- exact commands and results;
- whether the client actually reached the title screen and whether a dedicated server started;
- what was tested in-game versus what remains for the user;
- known bugs/limitations and recommended next steps;
- the latest local Git commit (if made).

Do not claim the mod is release-ready if key systems are only scaffolds or if the Create/Aeronautics integration has not been exercised. Stop after the audit.
