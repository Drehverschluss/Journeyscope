package com.drehverschluss.journeyscope.client;

/** The lowest and the highest level with a color of its own. Levels outside look like the nearest end. */
public record LevelScale(int min, int max) {
    public LevelScale {
        if (min < 0 || max <= min) throw new IllegalArgumentException("Level scale from " + min + " to " + max);
    }

    /** Where a level lies on the scale, 0 to 1. */
    public float at(int level) {
        return Math.clamp((level - min) / (float) (max - min), 0f, 1f);
    }
}
