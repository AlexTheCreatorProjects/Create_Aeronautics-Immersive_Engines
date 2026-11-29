# Claude Code project kit

This kit is intended to be copied into the root of your local Create Aeronautics: Immersive Engines repository.

## Files

- `CLAUDE.md` — persistent rules for how Claude should inspect, implement, test, commit, protect mobile data, and report.
- `STARTUP.md` — first message to orient Claude in the IntelliJ project without changing files or downloading anything.
- `SPEC.md` — broad product vision, architecture, exact initial block names/IDs, and subsystem requirements.
- `PROGRESS.md` — current handover/status file. Claude should keep it updated.
- `prompts/00` through `prompts/08` (this folder) — staged prompts to give Claude one at a time, in order.

## Suggested use

1. Start with the clean local copy of Kaupenjoe's `11-datagen` branch.
2. Copy the contents of this kit into that project's root. If files with the same names already exist, merge rather than overwrite valuable existing content.
3. Open the project in IntelliJ and make sure the Gradle project imports.
4. Start Claude in the project root and send the contents of `STARTUP.md` as its first message. Review its local orientation report.
5. Then give Claude `prompts/00-repository-foundation.md`. Review its summary and run the requested manual checks.
6. When ready, give it `prompts/01-registrations-and-datagen.md`, then continue in order.
7. Keep `PROGRESS.md` and Git history as the recovery record between sessions/usage resets.

Do not paste all stage prompts into one request. The stages are intentionally separated to keep context focused and make each milestone reviewable.

## Important

The prompts are instructions, not evidence that an API exists. Claude must inspect the exact dependency versions in the project before using Create, Create Aeronautics, or Sable APIs. In particular, real propeller thrust depends on the actual Sable/Aeronautics physics API and must not be faked if that API cannot be verified.

## Metered/mobile-data protection

The `CLAUDE.md` and `STARTUP.md` rules require Claude to ask before potentially large or unknown downloads, including Gradle distributions/dependencies, source archives, Minecraft assets, repository clones, and tool installations. Claude should prefer cached files and offline Gradle checks, and must not retry online without permission.
