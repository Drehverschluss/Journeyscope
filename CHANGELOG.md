# Changelog

## 0.1.0 – First release

Unofficial addon for JourneyMap (Minecraft 1.21.1, NeoForge), not made by or affiliated with the JourneyMap team.

**Structures on the map**

- Structures you come close to appear on JourneyMap's fullscreen map and minimap. By default that is within 64 blocks in every direction, also up and down, and only in chunks that are already loaded. Nothing you have not been near is shown.
- Ten kinds of structures with their own icons, also for structures of other mods: Dungeons & Towers, Mineshafts, Trial Chambers, Monuments, Outposts, Mansions, Villages & Houses, Ruins, Ships and Other.
- Hover over a marker to see the name, the dungeon tier, the mob level, how deep or how high it is and which mod it comes from. The color of the marker shows the tier.
- Right-click a marker to mark the structure as done or to create a JourneyMap waypoint.
- A legend on the fullscreen map: click a line to hide that kind of structure.
- Zoomed out, only the most important markers are left. A setting keeps them longer, up to the farthest zoom, for an overview of a whole area.
- Buttons for all structures, for done structures and for the mob levels.
- Discoveries and check marks are saved on the server for each player.
- Readable names made from the structure ids ("Plains Village" instead of "village_plains"), with hand-made names where that is not enough, in English and German.

**Mob levels** (with Dynamic Difficulty)

- A color layer shows how strong the mobs are in the places you have been: light is low, dark red is high, with a line every five levels. The legend shows the level at the mouse.
- Three styles for it: smooth colors with thin lines (default), smooth colors without lines, or one color for each chunk with lines.
- On the cave map the colors show the levels of the layer you are looking at. The Nether and the End have their own color scale.

**Scanners** (optional, off by default)

- Seven items: structure scanners and danger scanners in three tiers, and the Grand Scanner that does both. With them turned on, you only discover what your scanner can reach, and better scanners reach further and show more.
- They work in the main hand, in the offhand or in an accessory slot (Curios, also with Accessories). All of them are craftable.
- While the scanners are on, every player needs Journeyscope to join the server.

**Settings, commands and packs**

- Marker size, hover text size, markers when zoomed out, legend, style and opacity of the mob levels, and minimap in JourneyMap's addon options. Ranges and scanner tiers in the server config, also in the game in singleplayer.
- Commands: `/journeyscope list` and `done` for everyone, `reveal` and `reset` for operators.
- Packs can hide structures (`journeyscope:hidden`), change kinds, icons, names and color scales with a resource pack, and change the recipes and the accessory slot of the scanners with a datapack.
- Dungeon Difficulty, Dynamic Difficulty and Curios are optional. The scanners have matching rarities in RarityCore.
- Without scanners you can join even if only the client or only the server has Journeyscope.
