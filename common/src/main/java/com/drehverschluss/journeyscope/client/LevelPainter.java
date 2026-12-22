package com.drehverschluss.journeyscope.client;

import com.drehverschluss.journeyscope.data.MobLevel;
import com.mojang.blaze3d.platform.NativeImage;

/** Paints the levels of an area into a picture. Unknown chunks become transparent, and they do not count for the chunks around them. */
public final class LevelPainter {
    /** How far a level blends into its surroundings (standard deviation of a Gaussian), and after how many chunks that ends. */
    private static final double BLUR = 0.75;
    private static final int BLUR_CHUNKS = 2;

    private LevelPainter() {}

    /**
     * How many chunks around a changed one look different too.
     *
     * @param detail pixels along the edge of a chunk
     */
    public static int reach(LevelStyle style, int detail) {
        return style.smooth ? BLUR_CHUNKS + (style.lines ? marginChunks(detail) : 0) : 1;
    }

    /**
     * @param left   where the area begins in the picture, in pixels
     * @param detail pixels along the edge of a chunk. A line is one pixel wide
     */
    public static void paint(NativeImage image, int left, int top, LevelField field, LevelColors colors, LevelStyle style, int detail, ChunkArea area) {
        if (style.smooth) paintSmooth(image, left, top, field, colors, style.lines, detail, area);
        else paintChunks(image, left, top, field, colors, detail, area);
    }

    // ---- one color for each chunk

    private static void paintChunks(NativeImage image, int left, int top, LevelField field, LevelColors colors, int detail, ChunkArea area) {
        // with the first row and column to the right and below, which decide about the lines there
        int width = area.width(), depth = area.depth(), row = width + 1;
        int[] levels = levels(field, area.minX(), area.minZ(), row, depth + 1);
        for (int z = 0; z < depth; z++) for (int x = 0; x < width; x++) {
            int i = z * row + x, level = levels[i], px = left + x * detail, py = top + z * detail;
            if (!MobLevel.isPresent(level)) {
                image.fillRect(px, py, detail, detail, 0);
                continue;
            }
            int last = detail - 1, line = abgr(colors.line(level));
            image.fillRect(px, py, detail, detail, abgr(colors.fill(level)));
            boolean right = isLine(level, levels[i + 1]), below = isLine(level, levels[i + row]);
            if (right) image.fillRect(px + last, py, 1, detail, line);
            if (below) image.fillRect(px, py + last, detail, 1, line);
            // the lines of the chunks next to this one meet here
            if (!right && !below && isLine(level, levels[i + row + 1])) image.setPixelRGBA(px + last, py + last, line);
        }
    }

    /** Not next to an unknown chunk. */
    private static boolean isLine(int level, int neighbor) {
        return level >= 0 && neighbor >= 0 && LevelColors.group(level) != LevelColors.group(neighbor);
    }

    // ---- blended

    private static void paintSmooth(NativeImage image, int left, int top, LevelField field, LevelColors colors, boolean lines, int detail, ChunkArea area) {
        int margin = lines ? marginChunks(detail) : 0;
        ChunkArea around = area.grow(margin);
        float[] smooth = smooth(field, detail, around);
        int row = around.width() * detail, near = near(detail), offset = margin * detail;
        for (int y = 0; y < area.depth() * detail; y++) for (int x = 0; x < area.width() * detail; x++) {
            int i = (y + offset) * row + x + offset;
            float level = smooth[i];
            if (level < 0) {
                image.setPixelRGBA(left + x, top + y, 0);
                continue;
            }
            image.setPixelRGBA(left + x, top + y, abgr(lines && isLine(smooth, i, row, near) ? colors.line(level) : colors.fill(level)));
        }
    }

    /** Does another group of five begin at the next pixel to the right or below? */
    private static boolean isLine(float[] smooth, int i, int row, int near) {
        int group = LevelColors.group(smooth[i]);
        int right = smooth[i + 1] < 0 ? group : LevelColors.group(smooth[i + 1]), below = smooth[i + row] < 0 ? group : LevelColors.group(smooth[i + row]);
        if (right == group && below == group) return false;
        int lower = Math.min(group, right == group ? below : below == group ? right : Math.min(right, below));
        // where the levels change fast, only the lowest of several lines side by side is left
        return !isLower(smooth[i - near], lower) && !isLower(smooth[i + near], lower) && !isLower(smooth[i - near * row], lower) && !isLower(smooth[i + near * row], lower);
    }

    private static boolean isLower(float level, int group) {
        return level >= 0 && LevelColors.group(level) < group;
    }

    /** Pixels around a line in which there is no other one. */
    private static int near(int detail) {
        return Math.max(1, detail * 3 / 4);
    }

    /** Chunks around an area that {@link #isLine(float[], int, int, int)} looks at. */
    private static int marginChunks(int detail) {
        return (near(detail) + detail - 1) / detail;
    }

    /** The blended level of each pixel, negative in unknown chunks. */
    private static float[] smooth(LevelField field, int detail, ChunkArea area) {
        int width = area.width(), depth = area.depth(), taps = 2 * BLUR_CHUNKS + 1;
        int columns = width + 2 * BLUR_CHUNKS, rows = depth + 2 * BLUR_CHUNKS, row = width * detail;
        int[] levels = levels(field, area.minX() - BLUR_CHUNKS, area.minZ() - BLUR_CHUNKS, columns, rows);
        float[] weights = weights(detail);

        // first along x: the sum of the levels and of their weights, for each row of chunks
        float[] sums = new float[rows * row], shares = new float[rows * row];
        for (int z = 0; z < rows; z++) for (int x = 0; x < row; x++) {
            int first = z * columns + x / detail, weight = x % detail * taps;
            float sum = 0, share = 0;
            for (int k = 0; k < taps; k++) {
                int level = levels[first + k];
                if (level < 0) continue;
                sum += weights[weight + k] * level;
                share += weights[weight + k];
            }
            sums[z * row + x] = sum;
            shares[z * row + x] = share;
        }

        float[] out = new float[row * depth * detail];
        for (int z = 0; z < depth; z++) for (int x = 0; x < width; x++) {
            int level = levels[(z + BLUR_CHUNKS) * columns + x + BLUR_CHUNKS];
            boolean even = !MobLevel.isPresent(level) || isEven(levels, z * columns + x, columns, taps, level);
            for (int py = 0; py < detail; py++) for (int px = 0; px < detail; px++) {
                int at = x * detail + px, i = (z * detail + py) * row + at;
                if (even) {
                    out[i] = MobLevel.isPresent(level) ? level : -1;
                    continue;
                }
                float sum = 0, share = 0;
                for (int k = 0; k < taps; k++) {
                    sum += weights[py * taps + k] * sums[(z + k) * row + at];
                    share += weights[py * taps + k] * shares[(z + k) * row + at];
                }
                out[i] = sum / share;
            }
        }
        return out;
    }

    /** Nothing to blend: the chunks around have the same level or are unknown. Saves most of the work, levels are often even. */
    private static boolean isEven(int[] levels, int first, int columns, int taps, int level) {
        for (int z = 0; z < taps; z++) for (int x = 0; x < taps; x++) {
            int other = levels[first + z * columns + x];
            if (other >= 0 && other != level) return false;
        }
        return true;
    }

    /** For each pixel of a chunk, the share of the chunks from {@link #BLUR_CHUNKS} before to as many behind it. */
    private static float[] weights(int detail) {
        int taps = 2 * BLUR_CHUNKS + 1;
        float[] weights = new float[detail * taps];
        for (int p = 0; p < detail; p++) for (int k = 0; k < taps; k++) {
            double from = k - BLUR_CHUNKS - (p + 0.5) / detail;
            weights[p * taps + k] = (float) (belowNormal((from + 1) / BLUR) - belowNormal(from / BLUR));
        }
        return weights;
    }

    /** Normal distribution function, a common approximation (error below 1e-4). */
    private static double belowNormal(double x) {
        double t = 1 / (1 + 0.33267 * Math.abs(x));
        double tail = Math.exp(-x * x / 2) / Math.sqrt(2 * Math.PI) * t * (0.4361836 + t * (-0.1201676 + t * 0.937298));
        return x < 0 ? tail : 1 - tail;
    }

    // ----

    /** Row by row, {@link MobLevel#UNKNOWN} or another negative number for unknown chunks. */
    private static int[] levels(LevelField field, int chunkX, int chunkZ, int width, int depth) {
        int[] levels = new int[width * depth];
        for (int z = 0; z < depth; z++) for (int x = 0; x < width; x++) levels[z * width + x] = field.level(chunkX + x, chunkZ + z);
        return levels;
    }

    private static int abgr(int argb) {
        return argb & 0xFF00FF00 | (argb & 255) << 16 | argb >> 16 & 255;
    }
}
