# Build and compatibility status

## Target configuration

- Minecraft Java 26.1.2
- Java 25
- Fabric Loader 0.20.1+
- Fabric API 0.155.3+26.1.2
- Mod Menu 18.0.2+
- Fabric Loom 1.19.4
- Gradle 9.4.1

Minecraft 26.1+ is unobfuscated and requires Fabric Loom's `net.fabricmc.fabric-loom` plugin and ordinary Gradle dependency scopes. These settings are configured in `build.gradle` and `gradle.properties`.

## Source layout checked

- Client entrypoint and Mod Menu config-screen integration
- Playback controller and selected-sound playback
- Track discovery and player screen
- Fabric mod metadata and client mixin configuration

## Build status

This source has not been built in the current local environment because Java and Gradle are unavailable there. The GitHub Actions workflow in `.github/workflows/build.yml` performs the Java 25 Gradle build. A successful Actions run confirms compilation and packaging; the mod still needs an in-game launch test to confirm runtime behavior.
