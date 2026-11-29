# Mod Menu 18.0.2 config-screen safety update

- Build properties now target Mod Menu 18.0.2 and Fabric API 0.155.3+26.1.2.
- `MCJukeboxScreen` no longer discovers sound events in a field initializer. Discovery occurs inside the constructor with guarded error handling.
- If sound discovery fails, the Mod Menu factory can still return the screen; the error is logged and the playlist is empty rather than making Configure display its warning icon.
- This does not suppress class-verification/linkage errors that happen before the constructor body.

A real Java 25 + Gradle/Loom build and in-game launch are still required. This environment does not have JDK 25 or Gradle, so this is a source patch, not a compiled JAR.
