package com.drehverschluss.journeyscope.scanner;

/**
 * How far around a player the mob level of the area is measured, in chunks in every direction; 0 = only the player's own chunk,
 * less = not at all.
 *
 * @param surfaceRadius at the surface
 * @param caveRadius    below ground
 * @param extraLayers   so many layers above and below the one the player is in
 */
public record LevelReach(int surfaceRadius, int caveRadius, int extraLayers) {
    public static final LevelReach NONE = new LevelReach(-1, -1, 0);
}
