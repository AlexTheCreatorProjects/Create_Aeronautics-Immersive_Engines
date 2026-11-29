# CLAUDE.md — Working instructions for this project

## 1. Project identity

- **Project name:** Create Aeronautics: Immersive Engines
- **Mod ID:** `create_aeronautics_immersive_engines`
- **Target Minecraft:** `1.21.1`
- **Target loader:** NeoForge `21.1.x` (use the exact compatible version resolved by the project)
- **Target Java:** Java 21
- **Starting template:** Kaupenjoe's NeoForge 1.21.X tutorial repository, branch `11-datagen`
- **Primary goal:** A technically convincing, immersive engine and high-speed drivetrain addon for the Create Aeronautics ecosystem.

The detailed design and long-term requirements are in `SPEC.md`. The current implementation state and next task are in `PROGRESS.md`. Read both before substantial work.

## 2. Source of truth and scope

1. `SPEC.md` describes the intended product. Follow it unless the user explicitly changes it.
2. `PROGRESS.md` describes what is actually implemented. Never assume a planned feature already exists.
3. The current source code and resolved Gradle dependencies are authoritative for what APIs are available.
4. The numbered prompt files in `prompts/` define the staged work. The user will provide them one at a time. Complete only the stage requested; do not silently start later stages.
5. Do not replace the project with a different template, loader, Minecraft version, or architecture without explicit user approval.

## 3. Required technical discipline

- Preserve **Minecraft 1.21.1, NeoForge 21.1.x, and Java 21**. Do not upgrade versions just because a newer tutorial or API is easier to use.
- Inspect the actual source code, dependency metadata, source JARs, mappings, and documentation for the exact resolved versions before using third-party APIs.
- In particular, verify the real Create, Create Aeronautics, and Sable APIs from the versions this project targets. Names found in examples, old versions, videos, or previous notes are leads only—not proof that a class or method exists.
- Never invent API classes, packages, methods, registries, events, or Gradle coordinates. If an API cannot be verified, report the blocker and isolate the integration behind a small adapter rather than fabricating it.
- Keep optional integrations optional. Create: Powergrid compatibility must not become a hard dependency unless the user explicitly decides otherwise.
- Keep the custom high-speed IE-RPM network separate from Create's rotational network. Connect them only through the specified converter/integration boundary.
- Keep common/server logic separate from client-only rendering, screens, and audio. Avoid loading client-only classes on a dedicated server.
- Use stable registry IDs and centralized registration patterns consistent with the existing NeoForge template.
- Follow the project's existing formatting and naming conventions where sensible. Prefer small, cohesive classes and clear interfaces over one giant block entity or manager.
- Do not add dependencies, abstractions, compatibility layers, or configuration options without a concrete reason. Explain material architecture trade-offs.
- Do not create fake or decorative placeholder implementations and mark them as complete. A visible placeholder may be used only when the stage explicitly calls for a temporary scaffold; label it clearly and record the missing behavior in `PROGRESS.md`.
- Do not change unrelated files or reformat the entire codebase merely for style.

## 4. Work loop for every stage

For each requested stage:

1. Read this file, `SPEC.md`, `PROGRESS.md`, and the relevant prompt.
2. Inspect the existing project before editing. Summarize the current state and identify assumptions or API/version risks.
3. Make a short implementation plan with concrete files/systems and acceptance checks.
4. Implement the smallest coherent slice that satisfies the stage. Keep the code compiling as you go where practical.
5. Run the most relevant available checks: Gradle build, unit/game tests, data generation, dedicated-server/client launch, or focused validation. Inspect failures and fix regressions caused by your changes.
6. Update `PROGRESS.md` with what changed, exact verification results, remaining issues, and the next recommended task.
7. Report what the user should test manually in IntelliJ/Minecraft. Be specific about actions and expected results.
8. Stop at the stage boundary. Do not begin the next stage until the user supplies it.

If a stage is blocked, do not pretend it succeeded. Complete any independent work that is safe, document the blocker, and state exactly what input or dependency is needed.

## 5. Testing and honest status reports

Always distinguish these levels. Do not use one as evidence for another:

- **Code inspection:** reviewed the implementation; no runtime claim.
- **Compiled:** the relevant Gradle compile/build task completed successfully.
- **Data generated:** the appropriate data-generation task ran and generated the expected files.
- **Tests passed:** name the exact tests/tasks and their result.
- **Client launched:** the Minecraft client actually reached the title screen or another explicitly stated checkpoint.
- **In-game behavior verified:** the feature was exercised in-game and the observed result is described.

A successful `build` does **not** prove the game launches or that a feature works in-game. If you cannot launch the game or cannot verify a behavior, say so plainly and give the user a short manual test checklist. Explicitly tell the user when they need to test something themselves.

At the end of each stage, include a small table or clear list with:
- implementation status;
- exact commands/tasks run and whether they passed;
- whether the client actually started;
- what remains unverified;
- what the user should test manually;
- the next stage's prerequisites.

Do not say that the client starts unless you actually started it and observed the stated checkpoint. Do not imply the user's local game was tested if only a Gradle build was run.

## 6. Git, commits, and recovery

The user authorizes you to create **local Git commits** when they protect progress or mark a completed milestone.

- First inspect `git status`, current branch, and recent history. Do not overwrite existing user work.
- If the repository has no Git history yet, initialize it only if appropriate for the current setup stage and explain what you did.
- Commit after a coherent milestone has passed its relevant checks. Use descriptive messages, e.g. `Add engine multiblock validation`.
- If a long stage is at risk of interruption (for example, usage is nearly exhausted) and the working state is useful, save all intended files and create a clearly labelled checkpoint/WIP commit. Record that it is incomplete in `PROGRESS.md` and in the commit message.
- Before committing, inspect the diff and ensure no secrets, local credentials, run directories, caches, generated clutter, or unrelated user files are included.
- Check that the build/test result is accurately recorded. A commit is a recovery point, not proof that the code works.
- **Never push to a remote** unless the user explicitly asks.
- Never run destructive Git commands such as `reset --hard`, `clean -fd`, force-push, history rewriting, or deleting branches without explicit permission.
- Do not amend or rewrite an existing commit. Do not discard uncommitted user changes.
- If Git identity is not configured or a commit cannot be made safely, explain the issue and leave the changes on disk.

## 7. Progress and session continuity

Maintain `PROGRESS.md` as a concise, current handover document. Update it after every substantial task and before ending a session.

It must include:
- current project/template and dependency versions;
- completed stages and features (with status: planned / in progress / implemented / verified);
- important files and architecture decisions;
- exact last successful build/test/client-launch results;
- known bugs, blockers, and unverified assumptions;
- current Git branch and latest relevant commit, when available;
- the exact next task and a suggested first action.

Do not fill it with a transcript. Keep detailed design in `SPEC.md` and this operating policy in `CLAUDE.md`.

When resuming after a new conversation or usage reset, inspect `PROGRESS.md`, Git status/history, and the actual source code. Trust the files, not memory of an earlier chat. Do not recreate code that already exists.

## 8. Efficiency and communication

- Work in narrow, testable increments. Avoid asking Claude to implement the whole mod in one pass.
- Read only relevant files and relevant parts of dependency sources. Do not repeatedly dump huge source trees or generated files into the conversation.
- Before a broad refactor, explain its reason and affected systems.
- Ask the user only for information that is genuinely unavailable from the repository or dependencies. Do not ask them to repeat information already in these files.
- At stage completion, give the user a concise but useful handover and a concrete manual test checklist.
- Prefer explaining uncertainty over guessing.

## 9. Network use and metered/mobile-data protection

Assume the user's connection may be metered or a mobile hotspot. You cannot reliably determine whether the computer is currently using Wi-Fi or mobile data, so **never assume a connection is unmetered**.

- Ordinary conversation, reading/editing local project files, local Git operations, and other local work may proceed normally.
- Before any operation likely to download a substantial, repeated, or unknown amount of data, stop and ask the user for explicit permission. Explain what will be downloaded, why it is needed, the likely size if known (or clearly say it is unknown), and whether there is a lower-data alternative.
- This permission rule specifically covers: Gradle wrapper distributions; missing Gradle/Maven dependencies; dependency refreshes; downloading dependency sources or Javadocs; Minecraft/NeoForge assets or runtime files; mod/JAR archives; cloning/fetching repositories or submodules; SDK/tool installations; large documentation/source downloads; and bulk web/API requests.
- Never run `--refresh-dependencies`, force a dependency refresh, clone a repository, download a large archive, or install a tool without permission.
- Prefer already-cached dependencies and local source files. For a build/test check, you may try the relevant Gradle task with `--offline` only after confirming the wrapper itself is available locally. If offline mode reports missing dependencies, stop; do not retry online until the user approves.
- A Gradle wrapper invocation can itself download a Gradle distribution. Check whether the requested wrapper distribution is already cached before running it. If it is missing, ask first.
- Do not launch a Minecraft run configuration if it is likely to download assets or mod dependencies unless the user has approved that transfer. Explain the expected first-launch downloads where possible.
- Small, targeted requests for essential documentation may be used when they are reasonably low-volume. Avoid repeatedly fetching the same pages or retrieving entire repositories when a focused file/API reference is enough. If transfer size is uncertain and could be material, ask first.
- Do not treat a previous approval as blanket permission for future downloads, dependency refreshes, or installations. Permission applies only to the operation and scope the user approved.
- Never claim that an operation is offline or data-free unless you have verified that it is.

Suggested permission request:

> This next step may use internet data: [operation]. It needs to retrieve [items]. Estimated transfer: [amount / unknown]. I can instead [offline/lower-data alternative], with [limitation]. May I proceed with the download?

## 10. External reference starting points

Use these as discovery starting points, not as substitutes for checking the exact target versions:

- Kaupenjoe NeoForge 1.21.X tutorial repository, branch `11-datagen`: https://github.com/Tutorials-By-Kaupenjoe/NeoForge-Tutorial-1.21.X/tree/11-datagen
- Create Aeronautics: https://modrinth.com/mod/create-aeronautics
- Aeronautics simulated project: https://github.com/Creators-of-Aeronautics/Simulated-Project
- Sable: https://github.com/ryanhcode/sable
- Create Simple Thrusters reference implementation: https://github.com/Deathtanium/create-simple-thrusters
- NeoForge 1.21.1 model/data-generation documentation: https://docs.neoforged.net/docs/1.21.1/resources/client/models/datagen/

When these references conflict with the resolved target dependency sources, prefer the exact dependency sources and report the discrepancy.
