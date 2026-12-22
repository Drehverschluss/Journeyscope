package com.drehverschluss.journeyscope.client;

import com.drehverschluss.journeyscope.data.MobLevel;
import com.mojang.blaze3d.platform.NativeImage;

/** Paints the levels of one region into a picture. Unknown chunks become transparent. */
public final class LevelPainter {
    /** Chunks along the edge of a region. */
    public static final int CHUNKS = 32;

    private LevelPainter() {}

    /**
     * @param detail pixels along the edge of a chunk. With 1 there is no room for thin lines, so the chunk itself becomes darker
     * @param left   where the region begins in the picture, in pixels
     */
    public static void paint(NativeImage image, int left, int top, LevelField field, LevelColors colors, int detail, int regionX, int regionZ) {
        // with the first row and column of the neighbors to the right and below, which decide about the lines there
        int size = CHUNKS + 1;
        int[] levels = new int[size * size];
        for (int z = 0; z < size; z++) for (int x = 0; x < size; x++) levels[z * size + x] = field.level((regionX << 5) + x, (regionZ << 5) + z);

        for (int z = 0; z < CHUNKS; z++) for (int x = 0; x < CHUNKS; x++) {
            int i = z * size + x, level = levels[i], px = left + x * detail, py = top + z * detail;
            if (!MobLevel.isPresent(level)) {
                image.fillRect(px, py, detail, detail, 0);
                continue;
            }
            boolean right = LevelColors.isLine(level, levels[i + 1]), below = LevelColors.isLine(level, levels[i + size]);
            if (detail == 1) {
                image.setPixelRGBA(px, py, abgr(right || below ? colors.line(level, true) : colors.fill(level)));
                continue;
            }
            int last = detail - 1, line = abgr(colors.line(level, false));
            image.fillRect(px, py, detail, detail, abgr(colors.fill(level)));
            if (right) image.fillRect(px + last, py, 1, detail, line);
            if (below) image.fillRect(px, py + last, detail, 1, line);
            // the lines of the chunks next to this one meet here
            if (!right && !below && LevelColors.isLine(level, levels[i + size + 1])) image.setPixelRGBA(px + last, py + last, line);
        }
    }

    private static int abgr(int argb) {
        return argb & 0xFF00FF00 | (argb & 255) << 16 | argb >> 16 & 255;
    }
}
