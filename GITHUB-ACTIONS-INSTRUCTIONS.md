# GitHub Actions quick instructions

**Upload the contents of this folder to the root of your GitHub repository.** Do not upload this outer folder as a nested directory.

After the first push to `main` or `master`, GitHub automatically starts the workflow:

1. Open the repository's **Actions** tab.
2. Select **Build Minecraft X Spotify**.
3. Open the latest run and wait for the green check mark.
4. Under **Artifacts**, download **Minecraft-X-Spotify-Java25**.
5. Extract that artifact ZIP and place the `.jar` file from it into your Minecraft `mods` folder.

To build manually, use **Actions → Build Minecraft X Spotify → Run workflow**.

If the run fails, download or copy the full log and share the first Gradle `error:` / `What went wrong` section. Do not rename a failed build into a working JAR.
