# Minecraft X Spotify

**Minecraft X Spotify** is a client-side Fabric music player for Minecraft Java 26.1.2. Open its **Configure** screen from Mod Menu to browse individual vanilla music-disc and background-music audio files.

This mod plays the sound resources included with Minecraft. It does not connect to Spotify or stream Spotify music.

## Features

- Search the vanilla playlist by track name, resource path, or category.
- Play, pause/resume, stop, previous, and next controls.
- Shuffle to a different track after the current one finishes.
- A player bar showing elapsed time, remaining time, and track progress when the Ogg duration can be read.
- Playback continues after closing the Configure screen.
- No keybinds or HUD elements.

## Requirements

- Minecraft Java 26.1.2
- Java 25
- Fabric Loader 0.20.1 or newer
- Fabric API 0.155.3+26.1.2 or newer for Minecraft 26.1.2
- Mod Menu 18.0.2 or newer

## Build locally

Install Java 25 and Gradle 9.8.0, then run from the repository root:

```sh
gradle clean build
```

The mod JAR is created in `build/libs/`. This repository does not include the Gradle Wrapper scripts, so the installed Gradle version must be 9.8.0.

## Build with GitHub Actions

Push to `main`, open a pull request targeting `main`, or start **Build Minecraft X Spotify** from the Actions tab. The workflow installs Temurin Java 25 and Gradle 9.8.0, then runs `gradle clean build`.

After a successful run, download the **Minecraft-X-Spotify-Java25** artifact from that run and place the JAR inside the artifact ZIP into the Fabric instance's `mods` folder. Install Fabric API and Mod Menu in that instance too.

A successful Actions run confirms compilation and packaging. It does not substitute for testing audio playback inside Minecraft.
