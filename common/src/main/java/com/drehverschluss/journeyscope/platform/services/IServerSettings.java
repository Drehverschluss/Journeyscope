package com.drehverschluss.journeyscope.platform.services;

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
}
