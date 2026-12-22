package com.drehverschluss.journeyscope.client;

/**
 * Colors of the mob levels, light to dark red. The higher the level, the less of the map shows through. A line marks where the levels
 * change from one group of five to another.
 */
public final class LevelColors {
    private static final int[] COLORS = {0xFEE0D2, 0xFCBBA1, 0xFC9272, 0xFB6A4A, 0xEF3B2C, 0xCB181D, 0xA50F15, 0x67000D};
    /** Levels between two lines. */
    private static final int BAND = 5;
    /** The setting these opacities belong to; other settings change all of them in the same proportion. */
    private static final float STANDARD = 0.5f;
    private static final float LOWEST = 0.18f, HIGHEST = 0.62f, LINE = 0.5f;
    /** How bright a line is: a thin one, and a whole chunk. */
    private static final float THIN = 0.45f, WIDE = 0.62f;

    private final LevelScale scale;
    /** ARGB, one for each level of the scale. */
    private final int[] fill, thinLine, wideLine;

    /** @param opacity the setting, 0 to 1 */
    public LevelColors(LevelScale scale, float opacity) {
        this.scale = scale;
        int count = scale.max() - scale.min() + 1;
        fill = new int[count];
        thinLine = new int[count];
        wideLine = new int[count];
        for (int i = 0; i < count; i++) {
            float at = scale.at(scale.min() + i), alpha = LOWEST + (HIGHEST - LOWEST) * (float) Math.sqrt(at), line = Math.max(LINE, alpha);
            fill[i] = argb(at, 1, alpha * opacity / STANDARD);
            thinLine[i] = argb(at, THIN, line * opacity / STANDARD);
            wideLine[i] = argb(at, WIDE, line * opacity / STANDARD);
        }
    }

    /** RGB of a place on the scale, 0 to 1. */
    public static int color(float at) {
        return argb(at, 1, 0);
    }

    private static int argb(float at, float brightness, float alpha) {
        float place = Math.clamp(at, 0f, 1f) * (COLORS.length - 1);
        int index = Math.min((int) place, COLORS.length - 2), out = Math.round(Math.min(alpha, 1) * 255) << 24;
        for (int shift = 0; shift < 24; shift += 8) {
            int from = COLORS[index] >> shift & 255, to = COLORS[index + 1] >> shift & 255;
            out |= Math.round((from + (to - from) * (place - index)) * brightness) << shift;
        }
        return out;
    }

    public int fill(int level) {
        return fill[index(level)];
    }

    /** @param wide the line is a whole chunk */
    public int line(int level, boolean wide) {
        return (wide ? wideLine : thinLine)[index(level)];
    }

    private int index(int level) {
        return Math.clamp(level, scale.min(), scale.max()) - scale.min();
    }

    /** Is there a line between these chunks? Not next to an unknown one. */
    public static boolean isLine(int level, int neighbor) {
        return level >= 0 && neighbor >= 0 && level / BAND != neighbor / BAND;
    }
}
