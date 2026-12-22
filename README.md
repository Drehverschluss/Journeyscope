<p align="center">
  <img src="common/src/main/resources/journeyscope.png" alt="Journeyscope" width="160">
</p>

<h1 align="center">Journeyscope</h1>

<p align="center">
  <img alt="Minecraft 1.21.1" src="https://img.shields.io/badge/Minecraft-1.21.1-5b8731">
  <img alt="NeoForge" src="https://img.shields.io/badge/NeoForge-21.1-e68c37">
  <img alt="License MIT" src="https://img.shields.io/badge/License-MIT-blue">
  <img alt="Client and server" src="https://img.shields.io/badge/Side-Client%20%26%20Server-8a5cc2">
  <img alt="Requires JourneyMap" src="https://img.shields.io/badge/Requires-JourneyMap-2f7fb5">
</p>

> **Unofficial addon.** Journeyscope is not made by, affiliated with or endorsed by the JourneyMap team.

🗺️ **See what you have found, and how dangerous it is.** Journeyscope is a NeoForge addon for JourneyMap on Minecraft 1.21.1 (Java 21). Structures you come close to appear as markers on your map, with their name, how hard they are and how deep they lie. A color layer shows how strong the mobs are in the places you have been, at the surface and in caves. Structures you are done with can be checked off, and optional scanners turn discovering into something you work for.

I built Journeyscope mainly for my modpack [ImmersiveRPG & MineColonies](https://www.curseforge.com/minecraft/modpacks/immersiverpg-minecolonies), but it works in any pack with JourneyMap.

> **Client and server.** The client does not know where structures are, so Journeyscope has to be on the server and on your client. In singleplayer, one installation is enough. If only one side has it, you can still join, but the map shows nothing extra (exception: servers with [scanners](#scanners-optional)).
>
> **JourneyMap on the client only.** A dedicated server does not need JourneyMap.
>
> **Nothing is spoiled.** You only see places you have been near. The mod never searches the world ahead of you.

- Wiki, with everything in detail: [github.com/Drehverschluss/Journeyscope/wiki](https://github.com/Drehverschluss/Journeyscope/wiki)
- CurseForge: [curseforge.com/minecraft/mc-mods/journeyscope](https://www.curseforge.com/minecraft/mc-mods/journeyscope)
- Bug reports and suggestions: [issue tracker](https://github.com/Drehverschluss/Journeyscope/issues)

## Screenshots

![Walking up to a pillager outpost with two scanners: the marker appears on the minimap, the map shows its tier and mob level, then the mob levels are switched on](docs/images/scanner.gif)

![The map with markers, legend, hover text and mob levels](docs/images/map-title.png)

The same map without and with the mob levels:

![The same map without and with mob levels](docs/images/levels-off-on.png)

## How it works

**Discovering.** The server looks for structures in the chunks that are already loaded around you and never loads or generates any for this. A structure is discovered once its nearest part is within 64 blocks, in every direction, also up and down. How hard it is comes from Dungeon Difficulty, a number called tier. How strong the mobs are comes from Dynamic Difficulty, their level.

**Saving and showing.** Discoveries, check marks and mob levels are saved in the world for each player, and the server sends you only your own. The client draws them through JourneyMap's public API, and only what is around the visible part of the map, so it stays fast with thousands of discoveries.

## Installation

1. Install NeoForge `21.1.265` or newer for Minecraft `1.21.1`.
2. Install JourneyMap `1.21.1-6.0.11` or newer on every client.
3. Put `journeyscope-neoforge-0.1.0+1.21.1.jar` into the `mods` folder of the **server and of every client**.
4. Optional: Dungeon Difficulty (`3.9.2`+) for tiers, Dynamic Difficulty (`1.3.8`+) for mob levels, Curios (`9.5.1`+) for the scanner slot. Without them only these parts are missing.

More: [Getting started](https://github.com/Drehverschluss/Journeyscope/wiki/Getting-Started)

## What it does

### Markers

- Ten kinds of structures with their own icons, also for structures of other mods. The color shows the tier.
- Hover over a marker to see name, tier, mob level, depth and the mod it comes from.
- Right-click it to mark the structure as done or to create a JourneyMap waypoint.
- The minimap shows the markers too.

More: [The map](https://github.com/Drehverschluss/Journeyscope/wiki/The-Map)

### Legend and buttons

- The legend lists the kinds you have discovered. Click a line to hide that kind.
- Three buttons switch all structures, the done ones and the mob levels on and off.

More: [The map](https://github.com/Drehverschluss/Journeyscope/wiki/The-Map#legend-and-buttons)

### Mob levels

- Light is low, dark red is high, with a thin line every five levels. The legend shows the exact level at the mouse.
- In caves you see the levels of the layer you are looking at. The Nether and the End have their own color scale.
- Three styles: smooth with lines, smooth, or one color for each chunk.

More: [Mob levels](https://github.com/Drehverschluss/Journeyscope/wiki/Mob-Levels)

### Scanners (optional)

- Seven craftable items: structure scanners and danger scanners in three tiers, and the Grand Scanner that does both.
- With them turned on, you only discover structures and measure mob levels with a scanner in a hand or in an accessory slot. Better ones reach further and show more.
- They are **off by default**. Once they are on, **every player needs Journeyscope** to join the server. In a world opened to LAN every guest needs it anyway.

More, with ranges, recipes and how to turn them on and off: [Scanners](https://github.com/Drehverschluss/Journeyscope/wiki/Scanners)

## Configuration

Everything about the look (sizes, styles, opacity, minimap) is in JourneyMap's settings under *Addon Options → Journeyscope*. How far players discover, and what each scanner can do, is in `config/journeyscope-server.toml`, in singleplayer also in the mod list under *Config*. The scanners are turned on in `config/journeyscope-startup.toml`.

There are also commands: `/journeyscope list` and `done` for everyone, `reveal` and `reset` for operators.

All options with defaults and ranges: [Configuration](https://github.com/Drehverschluss/Journeyscope/wiki/Configuration)

## Data-driven customization

A normal datapack or resource pack can change:

- which structures never show up (structure tag `journeyscope:hidden`)
- the kind and the icon of a structure
- the names of structures
- the color scale of the mob levels for each dimension
- the recipes of the scanners, and the accessory slot they go into

The map also helps you check your own settings: the colors show how Dynamic Difficulty's levels really rise in the world, and light gray markers help you find structures without a tier from Dungeon Difficulty.

Examples for all of this: [For pack makers](https://github.com/Drehverschluss/Journeyscope/wiki/For-Pack-Makers)

## Mod compatibility

| Mod | Needed | What it is for |
|---|---|---|
| [JourneyMap](https://www.curseforge.com/minecraft/mc-mods/journeymap) | required on the client | The map Journeyscope adds to |
| [Dungeon Difficulty](https://www.curseforge.com/minecraft/mc-mods/dungeon-difficulty) | optional | Tiers |
| [Dynamic Difficulty](https://www.curseforge.com/minecraft/mc-mods/dynamic-difficulty-mod) | optional | Mob levels |
| Curios, also with Accessories | optional | Slot for a scanner |
| RarityCore | optional | Rarities of the scanners |

Structure mods and datapacks need no support of their own.

**Minimap that turns with you:** JourneyMap 6.0.11 tilts the icons of all addons on the round minimap when it rotates with the player. With north at the top and on the fullscreen map everything is upright.

More: [Compatibility](https://github.com/Drehverschluss/Journeyscope/wiki/Compatibility) and [Known limitations](https://github.com/Drehverschluss/Journeyscope/wiki/Known-Limitations)

## Project layout

| Module / package | Content |
|---|---|
| `common` | Shared code and all resources, without loader classes and without JourneyMap |
| `common` → `server`, `data`, `network` | Discovering, commands, saved data, packets |
| `common` → `client` | Everything about the map that works without JourneyMap: kinds, names, texts, colors |
| `common` → `scanner`, `difficulty` | The scanners, the interfaces to the two difficulty mods |
| `neoforge` | Entry points, config, events, network channel |
| `neoforge` → `client/journeymap`, `compat` | Everything that touches JourneyMap, the optional mods |
| `buildSrc` | Shared Gradle setup of the modules |

## Development

Requires Java 21. No local jars are needed to build: JourneyMap's API and the optional mods come from public Maven repositories. Jars in `libs/test/` (git-ignored) are added to the dev runs.

```
./gradlew build                  # jar in neoforge/build/libs
./gradlew :neoforge:runClient    # dev client with JourneyMap
./gradlew :neoforge:runServer    # dev server, on purpose without JourneyMap (accept the EULA in run/eula.txt)
```

Start client and server in separate Gradle calls.

### Testing

1. `runServer` starts up to "Done" without JourneyMap in the mod list and without errors.
2. `runClient` without jars in `libs/test/`: markers, but no tiers and no button for mob levels.
3. With both difficulty mods: `/journeyscope reveal`, hover over markers, mob levels at the surface, in a cave, in the Nether and in the End.
4. Mark a structure as done, leave the world and come back: the check mark is still there.
5. Scanners on, `/reload`: a scanner works in each hand and in the slot, but not in the inventory.
6. Join a server without Journeyscope, and one that has it (scanners off) with a client that does not.

## License and credits

MIT, see [LICENSE](LICENSE). All mods Journeyscope works with are in [CREDITS.md](CREDITS.md).

- [JourneyMap](https://www.curseforge.com/minecraft/mc-mods/journeymap) is made by Techbrew and Mysticdrew, all rights reserved. Journeyscope uses only its public API. The structure icons are drawn at runtime from the JourneyMap you have installed; nothing of JourneyMap is part of Journeyscope.
- Journeyscope is not affiliated with any of the other mods it works with either.
- The project is based on the [MultiLoader Template](https://github.com/jaredlll08/MultiLoader-Template) by Jared (CC0-1.0).
- Please report problems with Journeyscope to its [issue tracker](https://github.com/Drehverschluss/Journeyscope/issues), not to the JourneyMap team.
