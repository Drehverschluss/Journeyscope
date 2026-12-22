package com.drehverschluss.journeyscope.platform.services;

import com.drehverschluss.journeyscope.scanner.LevelReach;
import com.drehverschluss.journeyscope.scanner.StructureReach;

/** Current values of the server config. */
public interface IServerSettings {
    /** Distance in blocks at which a structure is discovered; 0 = only when the player is inside one of its pieces. */
    int discoveryRange();

    /** Whether the server collects and sends the mob level of the explored area, at the surface and below. */
    boolean areaLevels();

    /** Chunks around the player whose level is collected; 0 = only the chunk of the player. */
    int areaRadius();

    /** The same below the surface, for the layer the player is in. */
    int caveRadius();

    /**
     * Are the scanners turned on? Then a player only discovers with a scanner, and the scanner decides about distances instead of
     * {@link #discoveryRange}, {@link #areaRadius} and {@link #caveRadius}.
     */
    boolean scanners();

    /** What a structure scanner of this tier (1 to 4) can do. */
    StructureReach structureScanner(int tier);

    /** What a danger scanner of this tier (1 to 4) can do. */
    LevelReach dangerScanner(int tier);
}
