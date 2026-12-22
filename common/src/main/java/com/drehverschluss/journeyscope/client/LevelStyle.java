package com.drehverschluss.journeyscope.client;

/** How the mob levels are drawn. Only the look: what is saved, the legend and the hover text always use the exact level of each chunk. */
public enum LevelStyle {
    /** The colors blend into each other, with a curved line wherever the blended level reaches another group of five. */
    SMOOTH_LINES(true, true),
    /** The same without lines. */
    SMOOTH(true, false),
    /** One color for each chunk, and a line between chunks of different groups of five. */
    CHUNK_LINES(false, true);

    public static final LevelStyle DEFAULT = SMOOTH_LINES;

    public final boolean smooth, lines;

    LevelStyle(boolean smooth, boolean lines) {
        this.smooth = smooth;
        this.lines = lines;
    }
}
