package com.drehverschluss.journeyscope.client;

/**
 * Colors of the mob levels, light to dark red. The higher the level, the less of the map shows through. A line marks where the levels
 * change from one group of five to another.
 */
public final class LevelColors {
    private static final int[] COLORS = {0xFEE0D2, 0xFCBBA1, 0xFC9272, 0xFB6A4A, 0xEF3B2C, 0xCB181D, 0xA50F15, 0x67000D};
    /** Color and opacity of a line on light and medium colors, and on the darkest ones. */
    private static final int LINE_COLOR = 0x6E0A12, DARK_LINE_COLOR = 0x1E0204;
    private static final float LINE = 0.5f, DARK_LINE = 0.7f;
    /** Brightness of the color below, 0 to 1: from here on a line gets darker, and here it is as dark as it gets. */
    private static final float DARKER_FROM = 0.6f, DARKER_TO = 0.35f;
    /** Levels between two lines. */
    private static final int GROUP = 5;
    /** The setting these opacities belong to; other settings change all of them in the same proportion. */
    private static final float STANDARD = 0.5f;
    private static final float LOWEST = 0.18f, HIGHEST = 0.62f;
    /** Colors between two levels, for blended ones. */
    private static final int STEPS = 8;

    private final LevelScale scale;
    /** ARGB, {@link #STEPS} for each level of the scale. A line is already mixed with the color below. */
    private final int[] fill, line;

    /** @param opacity the setting, 0 to 1 */
    public LevelColors(LevelScale scale, float opacity) {
        this.scale = scale;
        fill = new int[(scale.max() - scale.min()) * STEPS + 1];
        line = new int[fill.length];
        for (int i = 0; i < fill.length; i++) {
            float at = i / (float) (fill.length - 1);
            fill[i] = argb(at, (LOWEST + (HIGHEST - LOWEST) * (float) Math.sqrt(at)) * opacity / STANDARD);
            line[i] = withLine(fill[i], opacity / STANDARD);
        }
    }

    /** RGB of a place on the scale, 0 to 1. */
    public static int color(float at) {
        return argb(at, 0);
    }

    private static int argb(float at, float alpha) {
        float place = Math.clamp(at, 0f, 1f) * (COLORS.length - 1);
        int index = Math.min((int) place, COLORS.length - 2), out = Math.round(Math.min(alpha, 1) * 255) << 24;
        for (int shift = 0; shift < 24; shift += 8) {
            int from = COLORS[index] >> shift & 255, to = COLORS[index + 1] >> shift & 255;
            out |= Math.round(from + (to - from) * (place - index)) << shift;
        }
        return out;
    }

    /** On dark colors a line has to be darker still, or nobody sees it. */
    private static int withLine(int color, float opacity) {
        float brightness = ((color >> 16 & 255) * 0.299f + (color >> 8 & 255) * 0.587f + (color & 255) * 0.114f) / 255;
        float dark = Math.clamp((DARKER_FROM - brightness) / (DARKER_FROM - DARKER_TO), 0f, 1f);
        float lineAlpha = Math.min(1, mix(LINE, DARK_LINE, dark) * opacity), below = (color >>> 24) / 255f * (1 - lineAlpha), alpha = lineAlpha + below;
        int out = Math.round(alpha * 255) << 24;
        for (int shift = 0; shift < 24; shift += 8) {
            out |= Math.round((mix(LINE_COLOR >> shift & 255, DARK_LINE_COLOR >> shift & 255, dark) * lineAlpha + (color >> shift & 255) * below) / alpha) << shift;
        }
        return out;
    }

    private static float mix(float from, float to, float share) {
        return from + (to - from) * share;
    }

    /** ARGB of a level, which can lie between two. */
    public int fill(float level) {
        return fill[index(level)];
    }

    /** The same with a line on top. */
    public int line(float level) {
        return line[index(level)];
    }

    private int index(float level) {
        return Math.clamp(Math.round((level - scale.min()) * STEPS), 0, fill.length - 1);
    }

    /** The group of five a level belongs to. A blended level changes the group halfway between the two levels at the border. */
    public static int group(float level) {
        return (int) Math.floor((level + 0.5f) / GROUP);
    }
}
