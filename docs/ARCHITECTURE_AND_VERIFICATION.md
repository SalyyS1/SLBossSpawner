# SLBossSpawner - Architecture, Provenance, and Verification

## Development Provenance

Developed since January 22, 2026 (initial commit 3bd5e96 -> v2.0.1 Feb 11 -> v3.0.0 Feb 27 -> Apr 8 -> Jun 18 -> Oct 9 -> v3.2.0) and originally published and approved on Modrinth on May 11, 2026 (versions tekCm2qF, ZDkjgGYI, 9JMRHeUt).

## Module Architecture

55 Java classes under `dev.salyvn.slBossSpawner.*` covering boss lifecycle (`boss`), timezone schedules (`config`), 3-role DPS/Tank/Support tracking (`listener`), loot ownership protection (`reward`), async YAML leaderboard snapshots (`statistics`), and in-game Admin GUI (`gui`).

## Concurrency, Folia Safety, and Persistence

Asynchronous YAML persistence snapshots (`FileStatisticsStore`), chunk ticket guards (`BossChunkTickets`), shell metacharacter filtering (`CommandValidator`), and MythicMobs entity init grace checks for multi-boss spawns.

## Project Icon Asset

The project icon (`assets/icon_3d.png`) is a deterministic 3D orthographic isometric render created in Blender 5.0.1 (`BLENDER_EEVEE`, `Closest` nearest-neighbor pixel filtering) using standard Minecraft 1.21.4 block and extruded 3D item geometry. Zero generative AI image models were used.

## Automated Testing and Live Verification

Verified with JUnit 5 domain tests (`TimeAndValidatorTest`, `StatisticsDomainTest`), `mvn test package` (0 failures), and full 07:18 live Paper 1.21.4 + MythicMobs + MMOItems multiplayer raid walkthrough.

- Public Source Repository: https://github.com/SalyyS1/SLBossSpawner
- 3D Blender Icon Asset: https://github.com/SalyyS1/SLBossSpawner/blob/main/assets/icon_3d.png
- Live Paper 1.21.4 Gameplay Walkthrough: https://omnisamp.github.io/omni-media/videos/slspawner_showcase.mp4?v=4
