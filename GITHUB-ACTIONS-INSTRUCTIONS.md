# GitHub Actions build

The workflow is already stored at `.github/workflows/build.yml` in this repository. No upload or new repository is needed.

It runs on pushes to `main`, pull requests targeting `main`, and manual runs started from the Actions tab. It installs Java 25 and Gradle 9.8.0, then builds the project.

For a successful run, download **Minecraft-X-Spotify-Java25** from the run's Artifacts section. Extract the JAR and put it in the Fabric instance's `mods` folder. Fabric API and Mod Menu must also be installed in the instance.

If the build fails, open the run and inspect the Gradle build step for the first error.
