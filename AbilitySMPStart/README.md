# Ability SMP Start — Paper 1.21.11

A configurable launch sequence plugin with a separate gathering lobby and randomized survival-world spawns.

## Requirements
- Paper 1.21.11
- Java 21

## Build
1. Install Java 21 and Gradle.
2. Open this project folder in a terminal.
3. Run `gradle build`.
4. The plugin jar will be at `build/libs/AbilitySMPStart-1.0.0.jar`.
5. Put the jar in the server's `plugins` folder and restart.

## First-time setup
Stand at the place where everyone should gather, then run:
`/ability setlobby`

Stand near the middle of the area where random player spawns should be generated, then run:
`/ability setcenter`

Choose the survival world:
`/ability setworld world`

Then start the launch:
`/ability start`
or
`/ability start 15`

## Commands
- `/ability setlobby` — save the gathering-area location.
- `/ability setcenter` — save the center for randomized spawn positions.
- `/ability setworld <world>` — choose the loaded survival world.
- `/ability start [seconds]` — start the countdown and launch.
- `/ability cancel` — cancel the countdown.
- `/ability reset` — reset the one-time launch lock.
- `/ability status` — view setup status.

All commands require `ability.admin` (default: operators).

## Configuration
Edit `plugins/AbilitySMPStart/config.yml`:
- `countdown-seconds`: default countdown length.
- `random-radius`: maximum horizontal distance from the configured center, in blocks.
- `minimum-player-distance`: desired minimum distance between player spawns.
- `random-attempts-per-player`: safe-location search attempts per player.
- `launch-only-once`: prevents accidentally launching a second time.
- Messages, titles, and sounds can also be customized.

Restart the server after editing the config.

## Notes
- Random spawns are selected on the surface using the world's highest block, with basic checks for solid ground, two clear blocks, and common hazards.
- The launch world must be loaded.
- Set the center in or near the survival world's intended launch region. The center's world is used only to store the coordinates; `/ability setworld` chooses the actual destination world.
- If the configured radius is extremely crowded or safe locations cannot be found after the configured attempts, the plugin falls back to the destination world's world spawn. Test the launch with a few players before using it for the full server.

## Build automatically with GitHub (no local Gradle needed)

1. Create or sign in to a GitHub account at https://github.com.
2. Create a new repository named `AbilitySMPStart`.
3. Extract this ZIP on your computer.
4. Open the extracted `AbilitySMPStart` folder. You should see `build.gradle`, `settings.gradle`, `src`, and `.github`.
5. In the GitHub repository, choose **Add file → Upload files**.
6. Upload the contents of that folder, including the `.github` folder. Do not upload only the ZIP file.
7. Commit the uploaded files.
8. Open the repository's **Actions** tab. The **Build AbilitySMPStart** workflow should run automatically.
9. When it finishes successfully, open the workflow run and scroll to **Artifacts**.
10. Download `AbilitySMPStart-plugin` and extract it. Inside is `AbilitySMPStart-1.0.0.jar`.
11. Put that JAR in your Paper server's `plugins` folder and restart.

If GitHub asks to enable Actions, allow GitHub Actions for the repository. You can keep the repository private.
