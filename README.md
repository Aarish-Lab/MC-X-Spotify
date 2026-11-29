# Minecraft X Spotify — Fabric 26.1.2

Client-side Fabric mod project. In Mod Menu the displayed mod name is **MC Jukebox**; its Configure button opens the music player. No in-game keybinds or HUD/overlay are registered.

## GitHub Actions build (Java 25)

1. Create a new GitHub repository.
2. Extract this ZIP and upload **the contents of the `MC-Jukebox-Fabric-26.1.2` folder** to the repository root. The `.github/workflows/build.yml` file must end up at `.github/workflows/build.yml` in the repository (not inside an extra nested folder).
3. Commit and push to `main` or `master`, or open **Actions → Build Minecraft X Spotify → Run workflow**.
4. Wait for the workflow to finish. Open the successful run and scroll to **Artifacts**.
5. Download `Minecraft-X-Spotify-Java25`. The JAR is inside that downloaded artifact ZIP.
6. Put the JAR in the Minecraft instance's `mods` folder. Do not put the artifact ZIP itself in `mods`.

The workflow installs Temurin Java 25 and Gradle 9.4.1, runs `gradle clean build`, and uploads every JAR produced in `build/libs` as a downloadable Actions artifact. A failed build will be shown as a failed Actions run; do not install a JAR from a failed run.

## Target environment

- Minecraft 26.1.2
- Fabric Loader 0.20.1+
- Fabric API 0.155.3+26.1.2
- Mod Menu 18.0.2+
- Cloth Config 26.1.154+
- Java 25
- Fabric Loom 1.19.4
- Gradle 9.4.1

## Intended features

- Mod Menu Configure-screen entry only; no keybinds and no HUD.
- Browse individual vanilla music-disc and ambient music sound-file entries.
- Play, pause/resume, stop, next, previous, and shuffle.
- Shuffle chooses a different track when the current track ends, when alternatives exist.
- Playback status and current-track title.

## Important validation note

This ZIP includes the Java source and a GitHub Actions workflow that performs a real Java 25 Gradle/Loom build against the declared dependencies. The source has not been runtime-tested in a launched Minecraft 26.1.2 client in this environment. Treat a successful GitHub Actions build as compile/package validation, not proof of in-game behavior. If Actions fails, share the complete failing build log before installing anything.

## Project layout

```text
.github/workflows/build.yml  # Java 25 GitHub Actions build
build.gradle
settings.gradle
gradle.properties
src/main/java/                # Fabric mod source
src/main/resources/           # fabric.mod.json and mixin config
```
