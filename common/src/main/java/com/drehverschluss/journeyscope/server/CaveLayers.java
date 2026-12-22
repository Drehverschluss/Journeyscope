package com.drehverschluss.journeyscope.server;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Below the surface the mob level depends on the height, so there is one value for each chunk and layer. A layer is 16 blocks high,
 * its number is Y divided by 16, the same as in JourneyMap's cave map.
 */
final class CaveLayers {
    static final int[] NONE = {};

    private CaveLayers() {}

    /**
     * The layers to measure around a player, the only place that decides this. It is the one the player is in, and only below ground,
     * so the map never tells anything about layers the player has not been to. A good scanner adds layers above and below.
     *
     * @param extra so many layers above and below, as far as the world goes
     * @return the player's own layer first
     */
    static int[] around(ServerLevel level, BlockPos pos, int extra) {
        int layer = SectionPos.blockToSectionCoord(pos.getY());
        if (layer < level.getMinSection() || layer >= level.getMaxSection() || !isUnderground(level, pos)) return NONE;
        IntList layers = new IntArrayList(1 + 2 * extra);
        layers.add(layer);
        for (int i = 1; i <= extra; i++) {
            if (layer - i >= level.getMinSection()) layers.add(layer - i);
            if (layer + i < level.getMaxSection()) layers.add(layer + i);
        }
        return layers.toIntArray();
    }

    /** Is there solid ground or a roof above? Leaves and water do not count. */
    private static boolean isUnderground(ServerLevel level, BlockPos pos) {
        if (level.dimensionType().hasCeiling()) return true;
        LevelChunk chunk = LoadedChunks.full(level, pos.getX() >> 4, pos.getZ() >> 4);
        return chunk != null && StructureValues.ground(chunk, pos.getX(), pos.getZ()) > pos.getY();
    }

    /** Half the height of a layer, where its level is measured. */
    static int middle(int layer) {
        return SectionPos.sectionToBlockCoord(layer, 8);
    }
}
