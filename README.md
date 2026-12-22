<!-- Logo will be added later:
<p align="center">
  <img src="common/src/main/resources/journeyscope_logo.png" alt="Journeyscope" width="160">
</p>
-->

<h1 align="center">Journeyscope</h1>

<p align="center">
  <img alt="Minecraft 1.21.1" src="https://img.shields.io/badge/Minecraft-1.21.1-5b8731">
  <img alt="NeoForge" src="https://img.shields.io/badge/NeoForge-21.1-e68c37">
  <img alt="License MIT" src="https://img.shields.io/badge/License-MIT-blue">
  <img alt="Requires JourneyMap" src="https://img.shields.io/badge/Requires-JourneyMap-2f7fb5">
</p>

> **Work in progress.** Journeyscope is in early development. The current version is only the project base: it loads, but it does not show anything on the map yet. Everything marked as *planned* below describes where I am taking it, not what it does today.

> **Unofficial addon.** Journeyscope is an unofficial addon, not made by, affiliated with or endorsed by the JourneyMap team.

Journeyscope is a NeoForge addon for JourneyMap on Minecraft 1.21.1 (Java 21). The goal: structures you have discovered appear on your map with their dungeon tier and mob level, together with a level view of the area you have explored. You see which dungeon fits you and where the land gets too dangerous, and you can check off the places you are done with.

> **Client & Server.** The client does not know where structures are, so Journeyscope belongs on the server and on every client. In singleplayer, one installation is enough.
>
> **JourneyMap on the client only.** Every client with Journeyscope needs JourneyMap. A dedicated server does not.
>
> **Joining should always work** (*planned*, there is no networking yet). If only the server or only the client has Journeyscope, you should still be able to join; the map then simply shows nothing extra.

## Screenshots

<!-- Screenshots will be added later. -->

## How it works

All planned, none of this is in the current version yet:

- **Discovering** (*planned*): the server looks for structures around each player, only in chunks that are already loaded. It never loads or generates chunks for this. A structure counts as discovered once you are close to it, measured in every direction, so a walk on the surface does not reveal what is hidden deep below.
- **Saving** (*planned*): discoveries and check marks are saved per player in the world, so they are still there when you play from another PC.
- **Showing** (*planned*): the server sends each player their own discoveries, and the client draws them through JourneyMap's public API. JourneyMap keeps drawing the map itself.

<!-- Technical details (network, saved data, performance) will be added later. -->

## Installation

1. Install NeoForge `21.1` (`21.1.265` or newer) for Minecraft `1.21.1`.
2. Install JourneyMap (`1.21.1-6.0.11` or newer) on every client.
3. Put `journeyscope-neoforge-<version>+1.21.1.jar` into the `mods` folder of the **server and of every client**.
4. Optional (*planned*): install Dungeon Difficulty and Dynamic Difficulty for dungeon tiers and mob levels.

<!-- Table with tested versions will be added later. -->

## What it does

Planned building blocks (none of this is in the current version yet):

- **Structure markers** (*planned*): every structure you have discovered gets a marker with its name, dungeon tier and mob level.
- **Level view** (*planned*): a translucent layer that shows the mob level of the area you have explored.
- **Check off places** (*planned*): mark a structure as done, and undo it the same way. Places you are done with are drawn paler or hidden.
- **Map buttons** (*planned*): turn markers and level view on and off right in the fullscreen map.

## Configuration

<!-- Will be added later. -->

There is no config yet. Planned are, among others, the discovery distance on the server, and the opacity and marker size on the client.

## Data-driven customization

<!-- Will be added later (planned: a structure tag for hidden structures, structure names). -->

Nothing yet. The plan is that packs can hide structures from the map with a tag, so small ones such as wells and ruins do not fill it up.

## Mod compatibility

| Mod | Needed | What it is for |
|---|---|---|
| JourneyMap | required on the client | The map Journeyscope adds to |
| Dungeon Difficulty | optional (*planned*) | Dungeon tier of a structure |
| Dynamic Difficulty | optional (*planned*) | Mob level of structures and of the area |

Without the two difficulty mods, the markers will still show the names of the structures. Journeyscope only compiles against JourneyMap's public API and ships neither the API nor JourneyMap.

<!-- Tested versions and more integrations will be added later. -->

## Project layout

The project uses the MultiLoader layout: shared code in `common`, loader-specific code in one module per loader. For now there is only a NeoForge module; a Fabric module can be added later.

| Module | Content |
|---|---|
| `common` | Shared code and all resources (language files). Compiles against vanilla Minecraft only, no loader classes and no JourneyMap. `platform/` holds the service interfaces for everything that differs between loaders |
| `neoforge` | The `@Mod` entry points (`JourneyscopeNeoForge`, `JourneyscopeNeoForgeClient`), the NeoForge implementations of the services, the JourneyMap integration (*planned*) and `neoforge.mods.toml` |
| `buildSrc` | Shared Gradle setup of the modules (`multiloader-common`, `multiloader-loader`) |

## Development

Requires Java 21. Gradle 9.2.1 (wrapper), ModDevGradle, NeoForge 21.1.

- The JourneyMap API comes from the JourneyMap Maven (`info.journeymap:journeymap-api-neoforge`, compile only) and JourneyMap itself from the Modrinth Maven (dev client only), so no local jars are needed to build or run.
- `runServer` starts without JourneyMap on purpose: this shows that the server part never needs it. Start client and server in separate Gradle calls.
- For the dev runs, every jar in `libs/test/` (git-ignored) is added via `localRuntime`. Put the mod jars you want to test with there.

```
./gradlew build                  # jar in neoforge/build/libs (journeyscope-neoforge-<version>+1.21.1.jar)
./gradlew :neoforge:runClient    # dev client with JourneyMap (game directory run/)
./gradlew :neoforge:runServer    # dev dedicated server without JourneyMap (game directory run/, accept the EULA in run/eula.txt)
```

### Testing

<!-- Testing steps will be added later. -->

1. `runServer` starts up to "Done" without JourneyMap in the mod list.
2. `runClient` starts with Journeyscope and JourneyMap in the mod list; JourneyMap works as usual.

## License and credits

MIT, see [LICENSE](LICENSE).

- The project is based on the [MultiLoader Template](https://github.com/jaredlll08/MultiLoader-Template) by Jared (CC0-1.0).
- [JourneyMap](https://www.curseforge.com/minecraft/mc-mods/journeymap) is made by Techbrew and Mysticdrew, all rights reserved. Journeyscope is not made by, affiliated with or endorsed by the JourneyMap team and contains none of its code or assets.
- Journeyscope is not affiliated with any of the other mods it integrates with either.
- Bug reports and suggestions: [issue tracker](https://github.com/Drehverschluss/Journeyscope/issues). Please report problems with Journeyscope there, not to the JourneyMap team.
