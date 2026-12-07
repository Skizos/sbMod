# sbMod

A Fabric mod for Hypixel SkyBlock on **Minecraft 26.2**.

- **Config GUI:** [MoulConfig](https://github.com/NotEnoughUpdates/MoulConfig) 4.8.0, the same library SkyHanni and NotEnoughUpdates use
- **Auto updates** from this repo's GitHub releases, via [libautoupdate](https://github.com/nea89o/libautoupdate) (also used by NEU and SkyHanni)
- **Movable HUD overlays:** drag to move, scroll to scale, right click to reset

## Features

- **Pet XP overlay:** your active pet, its level progress, XP/hour, time to next/max level and held item.
  It tracks the pet from chat (summon, despawn, Autopet, level up) and reads exact XP from the Pets menu (`/pets`).
  Pick and reorder the lines in the config.
- **Skill XP tracker:** reads skill gains from the action bar (`+3.2 Farming (1,234/5,000)`) and shows
  XP/hour (paused while you are idle), session XP and time to the next level.

## Requirements

- Minecraft 26.2, Fabric Loader 0.20.1+
- [Fabric API](https://modrinth.com/mod/fabric-api)
- [Fabric Language Kotlin](https://modrinth.com/mod/fabric-language-kotlin) (MoulConfig is written in Kotlin)
- Java 25

## Commands

| Command | What it does |
|---|---|
| `/sbmod` (`/sbm`) | Open the config |
| `/sbmod search <text>` | Open the config filtered by a search |
| `/sbmod gui` | Edit overlay positions |
| `/sbmod update` | Check for an update now |
| `/sbmod resetskills` | Reset skill XP session stats |

## Building

```bash
./gradlew build
```

The jar is written to `build/libs/`. `./gradlew runClient` starts a dev client and `./gradlew test` runs the unit tests.
Minecraft 26.x ships unobfuscated, so the build uses Mojang's names directly with no mappings.

## Releasing an update

1. Bump `mod_version` in `gradle.properties` (e.g. `1.0.1`) and commit.
2. Tag and push:
   ```bash
   git tag v1.0.1
   git push origin v1.0.1
   ```
3. The **Release** workflow builds the jar and attaches it to a GitHub release.
   Tags with a `-` (e.g. `v1.1.0-beta1`) become pre-releases.

Installed copies check for a newer release once per session after joining a server, if **About → Check for Updates** is on.
Players click the chat message (or **About → Install**) to download it. The jar is swapped when Minecraft closes.
Update checks are skipped in a dev environment.

> The updater treats any release tag that differs from the running `v<mod_version>` as an update,
> so always publish releases in increasing order.

## Adding a feature

1. Add a config category in `config/categories/` and a `@Category` field in `SbModConfig`.
2. Put the logic in `features/<name>/` and hook it to events in `SbMod.onInitializeClient`.
3. For on-screen text, extend `HudOverlay` and register it with `OverlayManager.INSTANCE.add(...)`.
