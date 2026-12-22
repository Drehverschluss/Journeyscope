package com.drehverschluss.journeyscope.data;

import net.minecraft.world.level.ChunkPos;

/** Mob level at the surface for each chunk of a region (32 x 32 chunks). Two bytes per chunk, 0 means unknown. */
public final class RegionLevels {
    public static final int SIZE = 32 * 32;
    public static final int MAX_LEVEL = 0xFFFE;

    private final short[] values;

    public RegionLevels() {
        this.values = new short[SIZE];
    }

    private RegionLevels(short[] values) {
        this.values = values;
    }

    /** Key of the region a chunk is in. */
    public static long regionOf(int chunkX, int chunkZ) {
        return ChunkPos.asLong(chunkX >> 5, chunkZ >> 5);
    }

    /** Index of a chunk within its region, x runs fastest. */
    public static int indexOf(int chunkX, int chunkZ) {
        return (chunkZ & 31) << 5 | chunkX & 31;
    }

    /** The way back from {@link #regionOf} and {@link #indexOf}. */
    public static int chunkX(long region, int index) {
        return (ChunkPos.getX(region) << 5) + (index & 31);
    }

    public static int chunkZ(long region, int index) {
        return (ChunkPos.getZ(region) << 5) + (index >> 5);
    }

    /** The level, or {@link MobLevel#UNKNOWN}. */
    public int get(int index) {
        int value = values[index] & 0xFFFF;
        return value == 0 ? MobLevel.UNKNOWN : value - 1;
    }

    /** Sets a level (0 or higher). @return true if this changed something */
    public boolean set(int index, int level) {
        short value = (short) (Math.clamp(level, 0, MAX_LEVEL) + 1);
        if (values[index] == value) return false;
        values[index] = value;
        return true;
    }

    public byte[] toBytes() {
        byte[] bytes = new byte[SIZE * 2];
        for (int i = 0; i < SIZE; i++) {
            bytes[i * 2] = (byte) (values[i] >> 8);
            bytes[i * 2 + 1] = (byte) values[i];
        }
        return bytes;
    }

    public static RegionLevels fromBytes(byte[] bytes) {
        if (bytes.length != SIZE * 2) throw new IllegalArgumentException("Region with " + bytes.length + " bytes");
        short[] values = new short[SIZE];
        for (int i = 0; i < SIZE; i++) values[i] = (short) ((bytes[i * 2] & 0xFF) << 8 | bytes[i * 2 + 1] & 0xFF);
        return new RegionLevels(values);
    }
}
