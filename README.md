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

🗺️ **See what you have found, and how dangerous it is.** Journeyscope is a NeoForge addon for JourneyMap on Minecraft 1.21.1 (Java 21). Structures you come close to appear as markers on your map, with their name, how hard they are and how deep they lie. A color layer shows how strong the mobs are in the places you have been, at the surface and in caves. Structures you are done with can be checked off. If you like, you turn on the scanners: seven items that decide how far you can discover and how much you learn.

I built Journeyscope mainly for my modpack [ImmersiveRPG & MineColonies](https://www.curseforge.com/minecraft/modpacks/immersiverpg-minecolonies), but it works in any pack with JourneyMap.

> **Client and server.** The client does not know where structures are, so Journeyscope has to be on the server and on your client. In singleplayer, one installation is enough. If only one side has it, you can still join, but the map shows nothing extra (exception: servers with scanners, see [Servers](#servers)).
>
> **JourneyMap on the client only.** A dedicated server does not need JourneyMap.
>
> **Nothing is spoiled.** You only see places you have been near. The mod never searches the world ahead of you.

- Wiki: [github.com/Drehverschluss/Journeyscope/wiki](https://github.com/Drehverschluss/Journeyscope/wiki)
- Bug reports and suggestions: [issue tracker](https://github.com/Drehverschluss/Journeyscope/issues)

<!-- CurseForge link will be added after the upload. -->

## Screenshots

![Walking up to a pillager outpost with two scanners: the marker appears on the minimap, the map shows its tier and mob level, then the mob levels are switched on](docs/images/scanner.gif)

![The map with markers, legend, hover text and mob levels](docs/images/map-title.png)

| At the surface | Below ground |
|---|---|
| ![Hover text of a structure at the surface](docs/images/hover-surface.png) | ![Hover text of a structure below ground](docs/images/hover-underground.png) |

The same map without and with the mob levels:

![The same map without and with mob levels](docs/images/levels-off-on.png)

| All seven scanners | The scanner slot |
|---|---|
| ![The seven scanners](docs/images/scanners.png) | ![A scanner in the accessory slot](docs/images/scanner-slot.png) |

## How it works

**Discovering.** Whenever you have moved a few blocks, the server looks for structures in the chunks that are already loaded around you. It never loads or generates chunks for this. A structure counts as discovered once its nearest part is within 64 blocks, measured in a straight line in every direction, also up and down. So a walk on the surface does not reveal a city deep below your feet or a ship high above your head.

**Dungeon tier.** With [Dungeon Difficulty](https://www.curseforge.com/minecraft/mc-mods/dungeon-difficulty) installed, structures can have a difficulty: a type such as "Dungeon" and a number, the tier. A higher tier means a harder place. Journeyscope reads both and colors the marker by the tier.

**Mob level.** With [Dynamic Difficulty](https://www.curseforge.com/minecraft/mc-mods/dynamic-difficulty-mod) installed, mobs have levels that depend on the place: the distance from spawn, the depth, the biome, the dimension or the structure. Journeyscope measures one value per chunk around you, and the lowest and highest level inside each structure.

**Saving.** Discoveries, check marks and mob levels are saved for each player in the world (`<world>/journeyscope/<player id>.dat`). They are still there when you play on the same server from another PC, and every player has their own.

**Showing.** The server sends you only your own discoveries, and the client draws them through JourneyMap's public API. JourneyMap keeps drawing the map itself. Only the markers around the visible part of the map are handed over to it, so the map stays fast with thousands of discoveries.

## Installation

1. Install NeoForge `21.1.265` or newer for Minecraft `1.21.1`.
2. Install JourneyMap `1.21.1-6.0.11` or newer on every client.
3. Put `journeyscope-neoforge-0.1.0+1.21.1.jar` into the `mods` folder of the **server and of every client**. In singleplayer that is just your own `mods` folder.
4. Optional: any of the mods below. Journeyscope picks them up by itself.

| Mod | Lowest version | What it adds |
|---|---|---|
| Dungeon Difficulty | `3.9.2` | type and tier of a structure |
| Dynamic Difficulty | `1.3.8` | mob levels of structures and of the area |
| Curios | `9.5.1` | an accessory slot for a scanner |

These are the versions I tested. NeoForge does not start the game with an older version of one of these mods; update the mod in that case.

**Without the two difficulty mods** you still get the markers with names, kinds and depth, the legend, checking off, waypoints, the minimap and the structure scanners. Only the tiers, the mob levels, the color layer and its button are missing, and the danger scanners have nothing to measure.

## What it does

### Structure markers

- **Ten kinds of structures,** each with its own icon: Dungeons & Towers, Mineshafts, Trial Chambers, Monuments, Outposts, Mansions, Villages & Houses, Ruins, Ships and Other. This also works for structures of other mods.
- **The color is the tier:** green 1, yellow 2, orange 3, red 4, pink 5 and higher, light gray without a tier or if it is not known yet.
- **Hover over a marker** to see the name, type and tier, the mob level from lowest to highest, how deep below the surface or how high above the ground it is, and the mod it comes from. A "?" means that this is not known yet, for example because your scanner cannot recognize it.
- **Right-click a marker** to mark the structure as done or to create a JourneyMap waypoint there. Done markers turn pale and get a check mark. *Not Done* in the same menu takes it back.
- **On the minimap too.** Zoomed out, only the most important markers are left (not done before done, then the higher tier), and none at all when you zoom out very far. The option *Markers When Zoomed Out* keeps them on the fullscreen map longer.
- **Buried treasures** are never shown.

![Done structures and the right-click menu](docs/images/done-menu.png)

![Markers on the minimap](docs/images/minimap.png)

### Legend and buttons

- **The legend** at the bottom left of the fullscreen map lists the kinds you have discovered in this dimension. Click a line to hide that kind of structure, click it again to show it. Click the title to fold the legend.
- **Three buttons** on the fullscreen map: *Show Structures*, *Show Done Structures* and *Show Mob Levels*. They count for the minimap too, and your choice is kept.

![One kind of structure switched on and off in the legend](docs/images/legend-filter.png)

### Mob levels

- **Colors for the places** you have been near: light means low, dark red means high, and a thin line marks every five levels. The layer is off until you press *Show Mob Levels*.
- **The number at the mouse** is shown on the color scale in the legend, always the exact level of that chunk.
- **Three styles** to choose from in JourneyMap's addon options: *Smooth with Lines* (default), *Smooth* without the lines, and *Chunks with Lines* with one color for each chunk.
- **In caves** JourneyMap's cave map shows the levels of the layer you are looking at. A layer is 16 blocks high and is filled in once you have been there.
- **Nether and End** have their own color scale, because the levels are higher there. In the Nether the cave map shows the levels.

![The three styles of the mob levels: Smooth with Lines, Smooth, Chunks with Lines](docs/images/level-styles.png)

| Cave map | Nether |
|---|---|
| ![Mob levels on the cave map](docs/images/levels-cave.png) | ![Mob levels in the Nether](docs/images/levels-nether.png) |

### Scanners (optional, off by default)

With the scanners turned on, you discover structures only with a **structure scanner** and measure mob levels only with a **danger scanner**. What you already know stays on the map, also without a scanner. A better scanner reaches further and shows more; what a weaker one could not recognize is added when you come back with a better one.

![Tooltips of the first structure scanner and of the Grand Scanner](docs/images/scanner-tooltips.png)

**Turning them on:** set `scanners = true` in `config/journeyscope-startup.toml`, or open *Mods → Journeyscope → Config → Extra RPG Features*. In singleplayer, run `/reload` or reopen the world afterwards. On a server, change the file on the server and restart it.

| Tier | Structure scanner | Danger scanner |
|---|---|---|
| 1 Copper | 24 blocks: kind, name, height | 2 chunks, only at the surface |
| 2 Brass | 48 blocks: also type and tier | 4 chunks, only at the surface |
| 3 Amethyst | 80 blocks: also mob level and depth | 8 chunks, in caves 4 chunks |
| 4 Grand Scanner | 128 blocks: everything | 12 chunks, in caves 6 chunks, plus the layer above and below |

The Grand Scanner is both in one item. In the Nether there are only cave layers, so you need at least a danger scanner of tier 3 there. All numbers can be changed in the server config.

![The same place with a structure scanner of tier 1 and of tier 3](docs/images/scanner-tiers.png)

**Where to wear them:** in the main hand, in the offhand, or in an accessory slot with Curios (also with Accessories and its compatibility layer). Lying in the inventory is not enough. Journeyscope brings its own slot *Scanner* with room for one; right-click puts the scanner in.

**Recipes:**

| Scanner | Ingredients |
|---|---|
| Copper Structure Scanner | 6 copper ingots, glass, redstone, compass |
| Copper Danger Scanner | 6 copper ingots, glass, redstone, spider eye |
| Brass Structure Scanner | Copper Structure Scanner, 6 gold ingots, diamond, amethyst shard |
| Brass Danger Scanner | Copper Danger Scanner, 6 gold ingots, diamond, blaze rod |
| Amethyst Structure Scanner | Brass Structure Scanner, 4 iron ingots, 3 amethyst shards, echo shard |
| Amethyst Danger Scanner | Brass Danger Scanner, 4 iron ingots, 3 amethyst shards, echo shard |
| Grand Scanner | both Amethyst Scanners, nether star |

![The recipes in JEI](docs/images/scanner-recipes.png)

> **Before you turn the scanners off again,** take them out of the accessory slot, then reopen the world. The slot disappears with the switch, and with Accessories everything in a slot that no longer exists is lost.

### Servers

| Server | Who needs Journeyscope |
|---|---|
| Journeyscope without scanners (default) | Nobody has to have it. Players with it see their discoveries on the map, players without it can join too |
| Scanners turned on, or turned on once before | **Every player**, because NeoForge refuses clients that do not know the items of the server |
| No Journeyscope on the server | You can join with it, the map just shows nothing extra |
| A world opened to LAN | **Every guest**, also with the scanners off |

A dedicated server keeps the scanner items registered after you turn the scanners off, so that none get lost (`keepScannerItems`). At every start it writes into the log whether players need Journeyscope.

## Configuration

### On the map

In JourneyMap's settings under *Addon Options → Journeyscope*:

| Option | Default | Range |
|---|---|---|
| Marker Size | `1.0` | `0.5` to `3.0` in steps of 0.25 |
| Hover Text Size | `1.0` | `0.5` to `3.0` in steps of 0.25, it also grows with the GUI scale |
| Markers When Zoomed Out | `0` | `0` to `7` zoom steps longer, only on the fullscreen map. With `7` there are markers even as far out as the map goes. High values can cost FPS |
| Markers on the Minimap | on | on, off |
| Show Legend | on | on, off |
| Mob Level Style | Smooth with Lines | Smooth with Lines, Smooth, Chunks with Lines |
| Mob Level Opacity | `50` | `10` to `100` percent |
| Mob Levels on the Minimap | on | on, off (only while *Show Mob Levels* is on) |

![JourneyMap's addon options and the config screen](docs/images/options.png)

### Server

`config/journeyscope-server.toml`. In singleplayer you can also change it in the game under *Mods → Journeyscope → Config* while a world is open. Changes take effect at once.

| Option | Default | Range | Meaning |
|---|---|---|---|
| `discoveryRange` | `64` | `0` to `128` | Distance in blocks at which a structure is discovered. `0` = you have to enter it |
| `areaLevels` | `true` | | Measure the mob levels around the players (needs Dynamic Difficulty) |
| `areaRadius` | `8` | `0` to `32` | How far around a player they are measured at the surface, in chunks. `0` = only your own chunk |
| `caveRadius` | `4` | `0` to `16` | The same below ground and in the Nether |

The view distance limits both radii. With the scanners turned on, the following sections replace `discoveryRange`, `areaRadius` and `caveRadius`:

| `structureScanner` | `tier1` | `tier2` | `tier3` | `tier4` | Range |
|---|---|---|---|---|---|
| `range` (blocks) | `24` | `48` | `80` | `128` | `0` to `128` |
| `showsZone` (type and tier) | `false` | `true` | `true` | `true` | |
| `showsLevels` (mob level) | `false` | `false` | `true` | `true` | |
| `showsPlace` (depth) | `false` | `false` | `true` | `true` | |

| `dangerScanner` | `tier1` | `tier2` | `tier3` | `tier4` | Range |
|---|---|---|---|---|---|
| `surfaceRadius` (chunks) | `2` | `4` | `8` | `12` | `-1` to `32` |
| `undergroundRadius` (chunks) | `-1` | `-1` | `4` | `6` | `-1` to `16` |
| `extraLayers` | `0` | `0` | `0` | `1` | `0` to `4` |

`-1` = does not work there. `extraLayers` is how many cave layers above and below your own are measured too.

### Scanners on and off

`config/journeyscope-startup.toml`, section `extraRpgFeatures`:

| Option | Default | Meaning |
|---|---|---|
| `scanners` | `false` | Turns the scanners on: items in the creative menu, recipes, accessory slot |
| `keepScannerItems` | `false` | Only for dedicated servers: keeps the items registered while the scanners are off. The server sets it by itself |

### Commands

| Command | Permission | What it does |
|---|---|---|
| `/journeyscope list` | everyone | Lists the ten nearest of your discoveries |
| `/journeyscope done <number>` | everyone | Marks an entry of that list as done, or takes it back |
| `/journeyscope list <player>` | level 2 | The list of another player |
| `/journeyscope reveal [player]` | level 2 | Discovers all structures in the loaded chunks around the player, with every detail and without a scanner |
| `/journeyscope reset <player>` | level 2 | Deletes all discoveries, check marks and mob levels of a player |

## Data-driven customization

Everything here works with a normal datapack or resource pack. More examples are in the wiki: [For pack makers](https://github.com/Drehverschluss/Journeyscope/wiki/For-Pack-Makers).

**Check your own settings:** the map also shows you what your configs do in the world. The mob level colors show how Dynamic Difficulty's levels rise, and light gray markers help you find structures without a tier from Dungeon Difficulty, see [Checking your pack](https://github.com/Drehverschluss/Journeyscope/wiki/For-Pack-Makers#checking-your-pack).

**Hide structures** (datapack): everything in the structure tag `journeyscope:hidden` never shows up. `data/journeyscope/tags/worldgen/structure/hidden.json`:

```json
{
  "values": [
    "minecraft:trail_ruins",
    { "id": "betterdungeons:spider_dungeon", "required": false }
  ]
}
```

**Kinds and icons** (resource pack): `assets/journeyscope/structure_kinds.json`. The files of all packs are merged. A kind can get more `words` (searched in the structure id; `"replace": true` drops the ones from below) and another `icon`, and `structures` decides for single structures:

```json
{
  "kinds": {
    "ruins": { "words": ["circle"] },
    "villages": { "icon": "minecraft:textures/item/bell.png" }
  },
  "structures": {
    "minecraft:igloo": "ruins",
    "betterdungeons:small_dungeon": "other"
  }
}
```

The kinds are `dungeons`, `mineshafts`, `trial_chambers`, `monuments`, `outposts`, `mansions`, `villages`, `ruins`, `ships` and `other`.

**Color scale of the mob levels** (resource pack): `assets/journeyscope/level_scales.json`. The built-in scale goes from 1 to 40, in the Nether from 35 to 45 and in the End from 55 to 70, which fits my modpack. With other settings of Dynamic Difficulty you may want other numbers:

```json
{
  "default": { "min": 1, "max": 60 },
  "dimensions": {
    "minecraft:the_nether": { "min": 10, "max": 50 }
  }
}
```

**Names of structures** (resource pack): a language key `journeyscope.structure.<mod>.<path>`, with dots instead of slashes in the path. `assets/journeyscope/lang/en_us.json`:

```json
{
  "journeyscope.structure.minecraft.village_plains": "Farming Village",
  "journeyscope.structure.bettermineshafts.mineshaft_oak": "Old Oak Mine"
}
```

**Scanners in another accessory slot** (datapack): add the scanners to the item tag of that slot and take the slot *Scanner* away from the players. For the slot `charm`, `data/curios/tags/item/charm.json`:

```json
{ "values": ["#journeyscope:scanners"] }
```

and `data/journeyscope/curios/entities/scanner.json`:

```json
{ "entities": [], "slots": [] }
```

The other slot has to exist already. Put both files into your pack before you turn the scanners on for the first time.

**Recipes** (datapack): overwrite `data/journeyscope/recipe/<item>.json`. Keep the condition, so the recipe disappears when the scanners are off:

```json
{
  "neoforge:conditions": [{ "type": "journeyscope:scanners_enabled" }],
  "type": "minecraft:crafting_shaped",
  "category": "equipment",
  "key": {
    "I": { "tag": "c:ingots/iron" },
    "G": { "tag": "c:glass_blocks/colorless" },
    "E": { "tag": "c:ender_pearls" },
    "X": { "item": "minecraft:compass" }
  },
  "pattern": ["IGI", "IXI", "IEI"],
  "result": { "count": 1, "id": "journeyscope:structure_scanner_1" }
}
```

## Mod compatibility

| Mod | Needed | What Journeyscope does with it |
|---|---|---|
| [JourneyMap](https://www.curseforge.com/minecraft/mc-mods/journeymap) | required on the client | The map Journeyscope adds to |
| Dungeon Difficulty | optional | Type and tier of structures |
| Dynamic Difficulty | optional | Mob levels of structures and of the area |
| Curios | optional | The slot *Scanner* |
| Accessories with its Curios compatibility layer | optional | The same slot in the screen of Accessories |
| RarityCore | optional | The scanners have fitting rarities, from the first tier to the Grand Scanner |

- **Structure mods and datapacks** need no support of their own: every structure in the game is recognized. Tested with YUNG's Better series and with all structure mods of my modpack.
- **JourneyMap themes:** legend, hover text and buttons fit the theme you have chosen.

![Two other JourneyMap themes](docs/images/themes.png)

### Known limitations

- **Minimap that turns with you:** JourneyMap 6.0.11 tilts the icons of all addons on the round minimap when it rotates with the player. The markers are still in the right place. On a minimap with north at the top and on the fullscreen map everything is upright.
- **Places you were at before you installed Journeyscope** are not known. They appear when you come back.
- **Terrain of level-of-detail mods** such as Distant Horizons is not loaded on the server, so nothing is discovered there.
- **Discoveries are not shared** between players.

## Project layout

The project uses the MultiLoader layout: shared code in `common`, loader-specific code in one module per loader. There is only a NeoForge module.

| Module / package | Content |
|---|---|
| `common` | Shared code and all resources; compiles against vanilla Minecraft only, without loader classes and without JourneyMap |
| `common` → `server` | Discovering, reading the values, sending, commands (entry point `JourneyscopeServer`) |
| `common` → `data`, `network` | The data of a player and its file, the packets |
| `common` → `client` | Everything about the map that works without JourneyMap: kinds, names, texts, colors |
| `common` → `scanner`, `difficulty` | The seven scanners, the interfaces to the two difficulty mods |
| `neoforge` | Entry points, config, events, network channel and the NeoForge side of the platform services |
| `neoforge` → `client/journeymap` | Everything that touches JourneyMap: markers, mob levels, legend, hover text, options |
| `neoforge` → `compat` | Dungeon Difficulty, Dynamic Difficulty and Curios, only used when the mod is installed |
| `buildSrc` | Shared Gradle setup of the modules |

## Development

Requires Java 21.

- The JourneyMap API comes from the JourneyMap Maven (compile only) and JourneyMap itself from the Modrinth Maven (dev client only). The optional mods are compiled against from public Maven repositories. No local jars are needed to build.
- `runServer` starts without JourneyMap on purpose: this shows that the server part never needs it. Start client and server in separate Gradle calls.
- For the dev runs, every jar in `libs/test/` (git-ignored) is added via `localRuntime`. Put the mods you want to test with there.

```
./gradlew build                  # jar in neoforge/build/libs (journeyscope-neoforge-<version>+1.21.1.jar)
./gradlew :neoforge:runClient    # dev client with JourneyMap (game directory run/)
./gradlew :neoforge:runServer    # dev dedicated server without JourneyMap (accept the EULA in run/eula.txt on first start)
```

### Testing

1. `runServer` starts up to "Done" without JourneyMap in the mod list and without errors.
2. `runClient` without jars in `libs/test/`: markers with names and depth, but no tiers and no button for mob levels.
3. With Dungeon Difficulty and Dynamic Difficulty: `/journeyscope reveal`, then hover over markers and switch on the mob levels, at the surface, in a cave, in the Nether and in the End.
4. Right-click a marker, mark it as done, leave the world and come back: the check mark is still there.
5. Turn on the scanners, run `/reload` and try a scanner in each hand, in the slot (Curios) and in the inventory, where it must do nothing.
6. Join a server without Journeyscope, and join a server that has it (scanners off) with a client that does not.

## License and credits

MIT, see [LICENSE](LICENSE). Details on all mods Journeyscope works with are in [CREDITS.md](CREDITS.md).

- [JourneyMap](https://www.curseforge.com/minecraft/mc-mods/journeymap) is made by Techbrew and Mysticdrew, all rights reserved. Journeyscope is an unofficial addon, not made by, affiliated with or endorsed by the JourneyMap team. It uses only JourneyMap's public API. The structure icons are drawn at runtime from the JourneyMap you have installed; nothing of JourneyMap is part of Journeyscope.
- Journeyscope is not affiliated with any of the other mods it works with either.
- The project is based on the [MultiLoader Template](https://github.com/jaredlll08/MultiLoader-Template) by Jared (CC0-1.0).
- Bug reports and suggestions: [issue tracker](https://github.com/Drehverschluss/Journeyscope/issues). Please report problems with Journeyscope there, not to the JourneyMap team.
