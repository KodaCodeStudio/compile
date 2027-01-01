# Koda Velocity · Fabric 1.21.1

Experimental Minecraft Java mod. Use a separate instance and a copy of a world for testing.
Java 21 and Fabric Loader 0.16.14 or newer are required. The standalone mod needs no Fabric API.

## Install one option

* **Standalone** — place the remapped `koda-velocity-0.1.0+1.21.1.jar` in the instance's mods folder.
* **Scaled** — import `Velocity-Scaled.mrpack` in a Modrinth-compatible launcher. Includes the mod plus pinned downloads for Fabric API, Lithium, FerriteCore, Dynamic FPS, ModernFix, Krypton and Noisium.
* **Horizon** — import `Velocity-Horizon.mrpack` in a separate instance. Adds Sodium, Distant Horizons and an **alpha** build of C2ME. More distant terrain can increase disk, memory and worker usage. This profile uses the external renderer at native resolution.

Both packs include the same local JAR. The launcher downloads third-party files from Modrinth with hashes in the index. Packs target the client including singleplayer. Use only the standalone JAR for dedicated server testing. Pack interoperability and performance need in-game validation.

## Gameplay changes

The server checks regular natural spawn columns and final mob candidates against all living non-spectator players in the dimension. A candidate in any eligible player's approximate view can pass. Ordinary mob spawners pause while their block is out of view. These defaults can lower farm yields, change difficulty and change how the mob cap fills. Set `visibleSpawns=false` to disable both rules or `visibleSpawners=false` for only the spawner change.

The server estimates a first-person view from player yaw and pitch, vertical FOV and aspect ratio. Third-person view, zoom, spectator cameras and client-only FOV effects can differ. Solid cross-section tests are conservative and bounded. Some hidden mobs may still spawn. This does not intercept trial spawners, commands, breeding, structures, raids, world generation, item drops or projectiles. Existing entities keep ticking. A remote server needs the mod installed there to change spawning.

## Controls

Edit `config/koda-velocity.properties` after first use and restart the game or server.

| Key | Default | Effect |
| --- | --- | --- |
| visibleSpawns / visibleSpawners | true / true | Server gameplay rules above |
| verticalFov / aspectPercent | 75 / 178 | Spawn view estimate, 178 approximates 16 by 9 |
| scale | 75 | World framebuffer size per axis, 50 to 100. HUD stays native |
| adaptive / targetFps | false / 60 | Optional frame-time feedback in five-point steps, from 50 up to scale |
| prioritizeChunks | true | Weight vanilla chunk mesh jobs by current and predicted direction beyond 32 blocks |
| entityWalls / blockEntityWalls | true / true | Test eligible mobs, dropped items, chests and signs against opaque cover |
| wallChecksPerFrame / blockProbesPerFrame | 120 / 1200 | Cap CPU work and draw when uncertain |
| particles / particlesPerFrame | true / 600 | Suppress distant off-view particle creation and cap others, except forced types |
| metrics | false | Log average FPS, p99 frame time and skipped submissions every 300 world frames |

Use scale 100 with adaptive false for native output. The scaling pass bypasses Fabulous graphics, Sodium, Iris, VulkanMod and ImmediatelyFast. Alternate renderers may bypass vanilla mesh and culling hooks. If outlines, post-processing or unusual entity models display incorrectly, try native resolution and turn off both wall checks. No save-format changes, forced chunk unloads or automatic deletion of existing entities. The standalone JAR uses Minecraft's terrain renderer and lighting. It has no custom terrain compressor or replacement world generator.

## Build and verification

Run Gradle 8.12.1 with JDK 21 in this directory using `gradle clean build`, then `python3 pack.py`. The build runs deterministic camera, wall, priority and scaling checks. The packaging step validates the remapped JAR and produces both profiles in build/libs. See the Koda Velocity workflow in GitHub Actions for artifacts and SHA256SUMS.

For performance tests use the same seed, route, resolution, render distance, FPS cap and driver settings. Warm up first and repeat each route three times. Compare vanilla, Sodium alone, standalone at native resolution with spawning unchanged, then each scaled or extended profile separately. Record average FPS, p99 frame time, heap, first playable frame and time to populate visible terrain. Test a 180-degree turn, flight, narrow gaps, glass, doors, glowing mobs, GUI, resizing and dimension changes. On a server test observers looking opposite ways and a spawner farm with both policies. No measured speedup is claimed.
