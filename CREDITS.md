# Credits

## Journeyscope

Journeyscope by Drehverschluss, licensed under the [MIT License](LICENSE).

It is an **unofficial addon for JourneyMap**. It is not made by, affiliated with or endorsed by the JourneyMap team.

## JourneyMap

[JourneyMap](https://www.curseforge.com/minecraft/mc-mods/journeymap) by Techbrew and Mysticdrew, all rights reserved.

- Journeyscope uses only JourneyMap's public API and is compiled against it (`compileOnly`). Neither JourneyMap nor its API is part of the Journeyscope jar.
- The structure icons on the map and in the legend are read at runtime from the JourneyMap you have installed and colored there. None of them is copied into Journeyscope. If an icon is missing, a simple picture of my own is shown.
- Legend and hover text are drawn by Journeyscope itself, in a look that fits the map.

Please report problems with Journeyscope to [its own issue tracker](https://github.com/Drehverschluss/Journeyscope/issues), not to the JourneyMap team.

## Assets

- The icons of the seven scanners were made for Journeyscope with PixelLab.
- The mod logo, the three button icons and the replacement icon were made for Journeyscope. The magnifying glass of the logo is the same as in the logos of my other "scope" mods, so they belong together.
- Journeyscope ships no textures, code or other files of other mods, resource packs or of Minecraft.

## Mods Journeyscope works with (not bundled)

All of them are optional and only touched when they are installed. No code of these mods is copied or bundled, and Journeyscope is not made by or affiliated with their authors.

| Mod | Author | License (from the jar) | What Journeyscope uses |
|---|---|---|---|
| Dynamic Difficulty | MuonR | "ARR" in its mod info; its jar also contains the text of the GPL-3.0 | reads the mob level of a place (`compileOnly`) |
| Dungeon Difficulty | Daedelus | GPL-3.0 | reads type and tier of a structure (`compileOnly`) |
| Curios API | C4 | LGPL-3.0-or-later | the accessory slot for the scanners (`compileOnly` and data files) |
| Accessories | Blodhgarm, chyzman, Dr.Zeal | MIT | a data file for the slot; the rest works through its Curios compatibility layer |
| Accessories Compatibility Layer | Blodhgarm | MIT | nothing directly; it makes the Curios slot work with Accessories |
| RarityCore | Yanbwe | GPL-3.0 | a data file with the rarities of the scanners |

## Project template

The project is based on the [MultiLoader Template](https://github.com/jaredlll08/MultiLoader-Template) by Jared (CC0-1.0).

## How it's made

I'm a solo dev. I come up with the ideas, design how everything looks and works, and test and balance it myself. For the code I work with Claude and for the scanner icons with PixelLab, both are AI tools.

## License

Journeyscope is licensed under the [MIT License](LICENSE).
