package com.drehverschluss.journeyscope.server;

import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

/** Looks at chunks that are already there. Nothing in here loads or generates a chunk. */
final class LoadedChunks {
    private LoadedChunks() {}

    /** A complete chunk, or null. */
    @Nullable
    static LevelChunk full(ServerLevel level, int x, int z) {
        return level.getChunkSource().getChunkNow(x, z);
    }

    /** A chunk that at least knows its structure starts, or null. */
    @Nullable
    static ChunkAccess withStarts(ServerLevel level, int x, int z) {
        LevelChunk full = full(level, x, z);
        return full != null ? full : (ChunkAccess) level.getChunkSource().getChunkForLighting(x, z);
    }

    /**
     * True if the chunk of a position and every start chunk it refers to are there. Only then a structure query at this
     * position is right and has nothing to load.
     */
    static boolean canQuery(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = full(level, pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) return false;
        for (LongSet starts : chunk.getAllReferences().values()) {
            for (LongIterator it = starts.iterator(); it.hasNext(); ) {
                long start = it.nextLong();
                if (withStarts(level, ChunkPos.getX(start), ChunkPos.getZ(start)) == null) return false;
            }
        }
        return true;
    }
}
