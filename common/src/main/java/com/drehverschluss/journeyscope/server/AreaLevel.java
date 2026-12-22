package com.drehverschluss.journeyscope.server;

import com.drehverschluss.journeyscope.data.MobLevel;
import com.drehverschluss.journeyscope.difficulty.LevelSource;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.Map;
import java.util.OptionalInt;
import java.util.function.IntBinaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** Mob level of a chunk, at the surface or in a layer below, without the bonus of structures. */
final class AreaLevel {
    /** Columns to try, the middle first. */
    private static final int[][] SPOTS = {{8, 8}, {0, 0}, {15, 15}, {0, 15}, {15, 0}};

    private AreaLevel() {}

    /** At the surface. */
    static int query(ServerLevel level, LevelChunk chunk, LevelSource levels) {
        return query(level, chunk, levels, (x, z) -> chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) + 1);
    }

    /** At half the height of a layer. */
    static int query(ServerLevel level, LevelChunk chunk, LevelSource levels, int layer) {
        int y = CaveLayers.middle(layer);
        return query(level, chunk, levels, (x, z) -> y);
    }

    /**
     * The level in the middle of the chunk. If a structure changes it there, the level at the first spot outside of all
     * structures; if there is none, the level minus the bonus (that is too low where the level cap is reached).
     *
     * @param height Y at a spot of the chunk
     */
    private static int query(ServerLevel level, LevelChunk chunk, LevelSource levels, IntBinaryOperator height) {
        BlockPos middle = at(chunk, SPOTS[0], height);
        int value = levels.levelAt(level, middle);
        if (value == MobLevel.UNKNOWN || chunk.getAllReferences().isEmpty()) return value;
        OptionalInt bonus = levels.structureBonusAt(level, middle);
        if (bonus.isEmpty()) return value;
        for (int i = 1; i < SPOTS.length; i++) {
            BlockPos spot = at(chunk, SPOTS[i], height);
            if (!isInStructure(level, chunk, spot)) return levels.levelAt(level, spot);
        }
        return Math.max(0, value - bonus.getAsInt());
    }

    private static BlockPos at(LevelChunk chunk, int[] spot, IntBinaryOperator height) {
        ChunkPos pos = chunk.getPos();
        return new BlockPos(pos.getMinBlockX() + spot[0], height.applyAsInt(spot[0], spot[1]), pos.getMinBlockZ() + spot[1]);
    }

    private static boolean isInStructure(ServerLevel level, LevelChunk chunk, BlockPos pos) {
        for (Map.Entry<Structure, LongSet> reference : chunk.getAllReferences().entrySet()) {
            for (LongIterator it = reference.getValue().iterator(); it.hasNext(); ) {
                long startChunk = it.nextLong();
                ChunkAccess chunkWithStart = LoadedChunks.withStarts(level, ChunkPos.getX(startChunk), ChunkPos.getZ(startChunk));
                StructureStart start = chunkWithStart == null ? null : chunkWithStart.getStartForStructure(reference.getKey());
                if (start == null || !start.isValid() || !start.getBoundingBox().isInside(pos)) continue;
                for (StructurePiece piece : start.getPieces()) {
                    if (piece.getBoundingBox().isInside(pos)) return true;
                }
            }
        }
        return false;
    }
}
