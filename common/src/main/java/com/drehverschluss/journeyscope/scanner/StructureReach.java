package com.drehverschluss.journeyscope.scanner;

/**
 * How well a player discovers structures.
 *
 * @param range  distance in blocks at which a structure is discovered; 0 = only from inside, less = not at all
 * @param zone   recognizes the difficulty zone and its tier
 * @param levels recognizes the mob levels
 * @param place  recognizes the height of the terrain, and with it how deep a structure lies
 */
public record StructureReach(int range, boolean zone, boolean levels, boolean place) {
    public static final StructureReach NONE = new StructureReach(-1, false, false, false);

    public boolean isActive() {
        return range >= 0;
    }

    /** What is recognized, one bit each. */
    public int details() {
        return (zone ? 1 : 0) | (levels ? 2 : 0) | (place ? 4 : 0);
    }
}
