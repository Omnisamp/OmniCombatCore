# OmniCombatCore - Architecture, Provenance, and Verification

## Development Provenance

Consolidates six tactical combat systems designed for our OmniSMP RPG server since July 2026 (`OmniAffinity`, `OmniStance`, `OmniMomentum`, `OmniHex`, `OmniCombatPower`, `OmniKillStreak`) into one cohesive combat pipeline.

## Module Architecture

Independent toggleable modules under `com.salyvn.omnicombatcore.*`: `affinity` (elemental matrix), `stance` (swappable combat stances), `momentum` (hit streak ActionBar HUD), `hex` (stacking PvP curses + cleanse draughts), `power` (equipment Combat Power score), and `streak` (killstreak rewards).

## Concurrency, Folia Safety, and Persistence

Folia-supported (`folia-supported: true`), priority-ordered Bukkit/Paper damage listener pipeline preventing cross-module scaling conflicts, and thread-safe per-player state maps.

## Project Icon Asset

The project icon (`assets/icon_3d.png`) is a deterministic 3D orthographic isometric render created in Blender 5.0.1 (`BLENDER_EEVEE`, `Closest` nearest-neighbor pixel filtering) using standard Minecraft 1.21.4 block and extruded 3D item geometry. Zero generative AI image models were used.

## Automated Testing and Live Verification

Verified with JUnit 5 domain suites (`OmniCombatCoreTest`, `CombatCoreDomainEdgeTest`), `./gradlew test shadowJar`, strict bytecode audit (0 Folia/I/O errors), and full 05:56 live Paper 1.21.4 walkthrough.

- Public Source Repository: https://github.com/Omnisamp/OmniCombatCore
- 3D Blender Icon Asset: https://github.com/Omnisamp/OmniCombatCore/blob/main/assets/icon_3d.png
- Live Paper 1.21.4 Gameplay Walkthrough: https://omnisamp.github.io/omni-media/videos/omnicombatcore_showcase.mp4?v=4
