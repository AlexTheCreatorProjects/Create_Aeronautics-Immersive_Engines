# Stage 0 — Repository cleanup and foundation

Read `CLAUDE.md`, `SPEC.md`, and `PROGRESS.md` first. Work only on this stage.

## Goal

Turn the locally opened Kaupenjoe NeoForge 1.21.X **`11-datagen` branch** template into a clean foundation for Create Aeronautics: Immersive Engines without copying or retaining unnecessary tutorial example content.

## Tasks

1. Inspect the entire project structure, Gradle files, wrapper, Java/NeoForge/Minecraft versions, mod metadata, package names, datagen setup, `.gitignore`, license files, and existing Git status/history.
2. Verify that this really is the intended `11-datagen` branch/template and that the setup targets Minecraft 1.21.1. Do not assume the branch name proves the resolved versions.
3. Preserve the useful template infrastructure: Gradle wrapper and wrapper configuration, settings/build files, properties, NeoForge run configurations, datagen entry points/providers, source layout, and useful ignore rules.
4. Identify and remove tutorial-specific example blocks/items/entities/recipes/resources and unused demo code. Do not remove infrastructure simply because its purpose is not immediately obvious; inspect it first.
5. Inspect `LICENSE`, `TEMPLATE_LICENSE.txt`, README notices, and any attribution requirements. Preserve required MIT/template notices and add appropriate attribution for the starting template. Do not claim the new mod is endorsed by Kaupenjoe.
6. Rename project metadata to **Create Aeronautics: Immersive Engines** and set mod ID to `create_aeronautics_immersive_engines` consistently wherever the template requires it. Choose a clean, consistent Java package based on the existing structure; do not invent a personal author namespace.
7. Keep Minecraft 1.21.1, NeoForge 21.1.x, and Java 21. Do not update dependencies or add Create/Aeronautics/Sable dependencies yet unless needed to correctly identify the base template. Record exact resolved versions.
8. Add or preserve `CLAUDE.md`, `SPEC.md`, and `PROGRESS.md` at the project root (merge these supplied files rather than overwriting useful local content).
9. Verify the Gradle wrapper works. Run the appropriate baseline `build` task and inspect whether the datagen task exists and can run. If there are known template issues, distinguish them from issues introduced by cleanup.
10. Ensure `.gitignore` excludes build/run outputs, IDE-local files, logs, and secrets without hiding source assets. Inspect whether the local repository is already under Git. If not, initialize Git only after the clean baseline is ready.

## Constraints

- Do not implement actual engine blocks or gameplay in this stage.
- Do not add speculative integrations or arbitrary dependency versions.
- Do not delete user work or overwrite unknown files.
- Do not push to a remote.
- Do not use destructive Git operations.

## Acceptance criteria

- Clean, renamed project with no tutorial demo content that is not part of the required infrastructure.
- Template build succeeds, or exact baseline failure and cause are documented.
- Datagen infrastructure is retained and its task/result is documented.
- License/attribution handling is understood and preserved.
- Project target versions and package/mod ID are consistent.
- `PROGRESS.md` updated, and a local Git commit created if safe and useful.

## Report to user

State what was kept/removed, exact version numbers, build/datagen outcomes, whether you actually launched the Minecraft client (likely not required in this stage), any licensing uncertainty, and anything the user should open/check manually in IntelliJ. Stop after Stage 0.
