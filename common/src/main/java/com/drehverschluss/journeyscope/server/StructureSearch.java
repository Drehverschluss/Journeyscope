package com.drehverschluss.journeyscope.server;

import com.drehverschluss.journeyscope.data.StructureKey;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** One search for structures around a position, in loaded chunks only. Runs in several steps to spread the work over ticks. */
final class StructureSearch {
    private static final int CHUNKS_PER_STEP = 27;
    /** The largest height of a structure template. Higher pieces are mostly empty, like the shafts of some mineshafts up to the world height. */
    private static final int MAX_TEMPLATE_HEIGHT = 48;
    /** A little more than the largest view distance, in chunks. */
    private static final int LOADED_RADIUS = 34;

    private final ServerLevel level;
    private final Registry<Structure> registry;
    private final BlockPos center;
    private final int range;
    private final int radius;
    private final int side;
    private final Set<StructureKey> seen = new HashSet<>();
    private int next;
    private boolean missingChunks;

    StructureSearch(ServerLevel level, BlockPos center, int range) {
        this(level, center, range, (range + 15) >> 4);
    }

    /** Finds every structure in the loaded chunks around a position, however far away it is. */
    static StructureSearch allLoaded(ServerLevel level, BlockPos center) {
        return new StructureSearch(level, center, Integer.MAX_VALUE, LOADED_RADIUS);
    }

    private StructureSearch(ServerLevel level, BlockPos center, int range, int radius) {
        this.level = level;
        this.registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        this.center = center;
        this.range = range;
        this.radius = radius;
        this.side = radius * 2 + 1;
    }

    /**
     * Searches the next few chunks.
     *
     * @param skip  structures that need no further look
     * @param found gets every other structure in range
     * @return true if the search is finished
     */
    boolean step(Predicate<StructureKey> skip, BiConsumer<StructureKey, StructureStart> found) {
        int end = Math.min(next + CHUNKS_PER_STEP, side * side);
        for (; next < end; next++) {
            LevelChunk chunk = LoadedChunks.full(level, (center.getX() >> 4) - radius + next / side, (center.getZ() >> 4) - radius + next % side);
            if (chunk == null) missingChunks = true;
            else search(chunk, skip, found);
        }
        return next >= side * side;
    }

    /** A chunk around the position or the start chunk of a structure was not there, so something may have been overlooked. */
    boolean missingChunks() {
        return missingChunks;
    }

    private void search(LevelChunk chunk, Predicate<StructureKey> skip, BiConsumer<StructureKey, StructureStart> found) {
        for (Map.Entry<Structure, LongSet> reference : chunk.getAllReferences().entrySet()) {
            if (reference.getValue().isEmpty()) continue;
            ResourceLocation id = registry.getKey(reference.getKey());
            if (id == null) continue;
            for (LongIterator it = reference.getValue().iterator(); it.hasNext(); ) {
                long startChunk = it.nextLong();
                StructureKey key = new StructureKey(id, startChunk);
                if (!seen.add(key) || skip.test(key)) continue;
                ChunkAccess chunkWithStart = LoadedChunks.withStarts(level, ChunkPos.getX(startChunk), ChunkPos.getZ(startChunk));
                if (chunkWithStart == null) {
                    missingChunks = true;
                    continue;
                }
                StructureStart start = chunkWithStart.getStartForStructure(reference.getKey());
                if (start != null && start.isValid() && isInRange(start)) found.accept(key, start);
            }
        }
    }

    /**
     * Measured to the pieces: the box of the whole structure can be larger (an ancient city has 12 blocks of air around it).
     * With range 0 the position has to be inside a piece, and not in the air above its blocks.
     */
    private boolean isInRange(StructureStart start) {
        for (StructurePiece piece : start.getPieces()) {
            BoundingBox box = piece.getBoundingBox();
            long dx = Math.max(0, Math.max(box.minX() - center.getX(), center.getX() - box.maxX()));
            long dy = Math.max(0, Math.max(box.minY() - center.getY(), center.getY() - box.maxY()));
            long dz = Math.max(0, Math.max(box.minZ() - center.getZ(), center.getZ() - box.maxZ()));
            if (dx * dx + dy * dy + dz * dz <= (long) range * range && (range > 0 || !isAboveBlocks(box))) return true;
        }
        return false;
    }

    private boolean isAboveBlocks(BoundingBox box) {
        if (box.getYSpan() > MAX_TEMPLATE_HEIGHT) {
            // such a piece can be wide, and somewhere in it the terrain is always higher: only the player's own column counts
            LevelChunk chunk = LoadedChunks.full(level, center.getX() >> 4, center.getZ() >> 4);
            if (chunk == null) missingChunks = true;
            return chunk == null || StructureValues.ground(chunk, center.getX(), center.getZ()) < center.getY();
        }
        StructureValues.Surface surface = StructureValues.surface(level, box, center.getY());
        if (surface.y() >= center.getY()) return false;
        // perhaps there is something higher in the missing chunk
        if (!surface.allLoaded()) missingChunks = true;
        return true;
    }
}
