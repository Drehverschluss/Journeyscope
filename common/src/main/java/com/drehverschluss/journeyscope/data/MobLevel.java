package com.drehverschluss.journeyscope.data;

/** Special values of a mob level; real levels are 0 or higher. */
public final class MobLevel {
    /** Not known yet, a needed chunk was missing. */
    public static final int UNKNOWN = -2;
    /** There are no mob levels (Dynamic Difficulty is not installed). */
    public static final int NONE = -1;

    private MobLevel() {}

    public static boolean isKnown(int level) {
        return level != UNKNOWN;
    }

    public static boolean isPresent(int level) {
        return level >= 0;
    }
}
