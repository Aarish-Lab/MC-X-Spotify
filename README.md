# MC Jukebox

**MC Jukebox** is a client-side Fabric mod for Minecraft Java 26.1.2. Open its **Configure** screen from Mod Menu to browse and play individual vanilla music-disc and background-music sound files.

The repository is named **MC-X-Spotify**, but this project does not connect to Spotify or stream Spotify music. It plays the selected sound resources provided by Minecraft.

## Features

- Browse vanilla music-disc and background-music sound files.
- Play, pause or resume, stop, and skip tracks.
- Shuffle to another track after the current one finishes.
- Keep playback running after closing the Configure screen.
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

A successful build verifies compilation and packaging. It does not replace an in-game launch test.
