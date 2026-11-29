# STARTUP.md — First message for Claude Code

Use this as the **first message** when opening Claude Code in the IntelliJ project. It is an orientation and safety check, not an implementation stage.

---

You are working on **Create Aeronautics: Immersive Engines**, a Minecraft mod targeting **Minecraft 1.21.1, NeoForge 21.1.x, and Java 21**.

I am using the IntelliJ project folder as the workspace. The source project is intended to be based on Kaupenjoe's NeoForge tutorial repository, branch `11-datagen`:
https://github.com/Tutorials-By-Kaupenjoe/NeoForge-Tutorial-1.21.X/tree/11-datagen

The Claude project-kit files should be in the **Gradle project root**, alongside `settings.gradle`, `build.gradle`, `gradle.properties`, `gradlew`/`gradlew.bat`, and `src/`:

- `CLAUDE.md` — persistent instructions for how you must operate.
- `SPEC.md` — broad end goal, system architecture, initial content list, and technical requirements.
- `PROGRESS.md` — implementation status and session handover; keep it current.
- `STARTUP.md` — this orientation prompt; it is not a development stage.
- `prompts/00-repository-foundation.md` through `prompts/08-integration-review-and-release.md` — staged implementation tasks. I will provide these one at a time.

## First, orient yourself — do not implement features yet

1. Read `CLAUDE.md`, `SPEC.md`, and `PROGRESS.md` completely. Read this startup file and inspect the names of the available stage prompts.
2. Identify the actual Gradle project root by locating `settings.gradle`, `build.gradle`, the Gradle wrapper files, and `src/`. Confirm whether the kit files are in that same root. If the files are elsewhere or the layout differs, report the exact paths you found; do not move or overwrite anything without asking.
3. Inspect the existing project structure, `settings.gradle`, `build.gradle`, `gradle.properties`, `gradle/wrapper/gradle-wrapper.properties`, `.gitignore`, and relevant license/readme files. Identify the exact Minecraft, NeoForge, Java, Create, Create Aeronautics, and Sable versions that are already declared. Do not guess missing versions.
4. Check `java -version`, the Git working-tree status, current branch, and recent local commits if Git is initialized. These are local checks. Do not fetch, pull, clone, or contact a remote repository.
5. Check whether the Gradle wrapper distribution and project dependencies appear to be cached locally. You may inspect local Gradle configuration/cache locations, but do not download anything to find out.
6. Read the stage prompts sufficiently to understand the planned sequence, but do not execute Stage 0 or any later stage yet.
7. Do not edit source code, change project configuration, initialize/rewrite Git history, install tools, run data generation, or launch Minecraft during this startup check. Do not create a commit just for this orientation step. You may recommend corrections, but wait for my Stage 0 prompt before making project changes.

## Important mobile-data / download rule

Assume I may be connected through a **metered mobile hotspot**, even if you cannot tell what connection is active. You cannot reliably detect whether my internet connection is mobile data or unmetered Wi-Fi.

**Do not start a data-intensive or potentially large network operation without asking me first and receiving explicit permission.** This includes downloading a Gradle distribution, resolving missing dependencies, refreshing Gradle dependencies, downloading sources/Javadocs, Minecraft or NeoForge assets, mod JARs, cloning/fetching repositories, installing SDKs/tools, or downloading large documentation/source archives.

Before asking permission, explain what the operation retrieves, why it is needed, the likely transfer size if known (otherwise say it is unknown), and any offline/lower-data alternative. Do not run it while waiting for approval. A previous approval is not blanket permission for later downloads.

You may perform ordinary local file inspection and local Git operations. If a requested build can be attempted safely with already-cached dependencies, use Gradle offline mode. If it fails because something is not cached, stop and ask before retrying online. First check that the Gradle wrapper distribution is already present; invoking the wrapper may download it otherwise. Do not launch Minecraft if first launch may download assets or dependencies unless I approve.

## Project workflow expectations

- `SPEC.md` describes the destination; `PROGRESS.md` describes what is actually done. Never confuse planned work with implemented work.
- Work only on the stage I explicitly provide. Do not jump ahead.
- Verify actual target-version APIs from the resolved dependencies and local sources. Never invent Create, Aeronautics, Sable, or NeoForge API names.
- Save changes to the project files as you work. Update `PROGRESS.md` after substantial work and before ending a stage.
- I authorize safe **local Git commits** for completed milestones or useful WIP recovery checkpoints. Inspect the diff first, exclude secrets/caches/generated clutter, and never push to a remote without my explicit request. Do not discard or overwrite my work.
- Tell me clearly which checks you actually ran, whether Gradle compiled, whether the Minecraft client truly started, what remains unverified, and exactly what I should test manually in IntelliJ/Minecraft.

## Your response to this startup message

Do not begin implementation. Give me a concise orientation report with:

1. The exact project root and whether all kit files are in the correct location.
2. The template and relevant versions you could verify locally; list anything not yet established.
3. Java and Git status, including current branch and uncommitted changes.
4. Whether the Gradle wrapper distribution and dependencies appear to be available offline.
5. Any problems or inconsistencies you found in the repository or kit layout.
6. Confirmation that you have not downloaded anything, run a network-intensive operation, or changed project files.
7. Confirmation that you are ready for me to provide `prompts/00-repository-foundation.md`.

If a check would require internet access or a potentially significant download, do not perform it. Report it as unverified and ask for permission only if it blocks the next stage.
