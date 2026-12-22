package com.drehverschluss.journeyscope.client;

import org.jetbrains.annotations.Nullable;

/** A rectangle of chunks, both corners included. */
public record ChunkArea(int minX, int minZ, int maxX, int maxZ) {
    /** The smallest area with another chunk in it. */
    static ChunkArea with(@Nullable ChunkArea area, int x, int z) {
        if (area == null) return new ChunkArea(x, z, x, z);
        return new ChunkArea(Math.min(area.minX, x), Math.min(area.minZ, z), Math.max(area.maxX, x), Math.max(area.maxZ, z));
    }

    public ChunkArea grow(int chunks) {
        return new ChunkArea(minX - chunks, minZ - chunks, maxX + chunks, maxZ + chunks);
    }

    /** What both have in common, null if that is nothing. */
    @Nullable
    public ChunkArea intersection(ChunkArea other) {
        ChunkArea both = new ChunkArea(Math.max(minX, other.minX), Math.max(minZ, other.minZ), Math.min(maxX, other.maxX), Math.min(maxZ, other.maxZ));
        return both.minX > both.maxX || both.minZ > both.maxZ ? null : both;
    }

    public int width() {
        return maxX - minX + 1;
    }

    public int depth() {
        return maxZ - minZ + 1;
    }
}
