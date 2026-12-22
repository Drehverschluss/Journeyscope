package com.drehverschluss.journeyscope.server;

import com.drehverschluss.journeyscope.data.MobLevel;
import com.drehverschluss.journeyscope.data.StructureEntry;
import com.drehverschluss.journeyscope.data.StructureKey;
import com.drehverschluss.journeyscope.data.Zone;
import com.drehverschluss.journeyscope.difficulty.LevelSource;
import com.drehverschluss.journeyscope.difficulty.ZoneSource;
import com.drehverschluss.journeyscope.scanner.StructureReach;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.jetbrains.annotations.Nullable;

/**
 * Height, zone and mob levels of one structure, as far as the loaded chunks allow.
 *
 * @param heightKnown   false if a chunk was missing, so the upper height is only an estimate
 * @param terrainY      see {@link StructureEntry#terrainY}
 * @param chunksMissing a value is missing because of a chunk, asking again later helps
 */
record StructureValues(BlockPos pos, int minY, int maxY, boolean heightKnown, Zone zone, int topLevel, int bottomLevel, OptionalInt terrainY,
                       boolean chunksMissing) {
    /** Distance of the spots for the terrain height from the box around all pieces. */
    private static final int TERRAIN_DISTANCE = 4;
    /** So many of the 8 spots have to be in loaded chunks. */
    private static final int MIN_TERRAIN_SPOTS = 5;

    /** Highest block found in the columns of a piece, and whether every column was there. */
    record Surface(int y, boolean allLoaded) {}

    /** Height of the terrain, and whether it is unknown because of missing chunks. */
    private record Terrain(OptionalInt y, boolean chunksMissing) {}

    /** @param reach what it does not recognize stays unknown and is not even asked */
    static StructureValues query(ServerLevel level, StructureStart start, StructureReach reach, @Nullable ZoneSource zones, @Nullable LevelSource levels) {
        List<BoundingBox> boxes = new ArrayList<>();
        for (StructurePiece piece : start.getPieces()) boxes.add(piece.getBoundingBox());

        BoundingBox bottom = boxes.getFirst();
        int minX = bottom.minX(), maxX = bottom.maxX(), minZ = bottom.minZ(), maxZ = bottom.maxZ();
        for (BoundingBox box : boxes) {
            if (box.minY() < bottom.minY()) bottom = box;
            minX = Math.min(minX, box.minX());
            maxX = Math.max(maxX, box.maxX());
            minZ = Math.min(minZ, box.minZ());
            maxZ = Math.max(maxZ, box.maxZ());
        }

        // The highest piece, each one only as far up as there are blocks. Some mineshafts have pieces up to the world height.
        // A piece without any block in its height (only air above the ground) does not count. Towers and structures in the
        // sky keep their height, because their own blocks are the surface there.
        boxes.sort(Comparator.comparingInt(BoundingBox::maxY).reversed());
        BoundingBox top = null;
        int maxY = 0;
        boolean heightKnown = true;
        for (BoundingBox box : boxes) {
            if (top != null && box.maxY() <= maxY) break;
            Surface surface = surface(level, box, box.maxY());
            if (surface.y < box.maxY() && !surface.allLoaded) heightKnown = false;
            int y = Math.min(box.maxY(), surface.y);
            if (y < box.minY() || top != null && y <= maxY) continue;
            top = box;
            maxY = y;
        }
        if (top == null) {
            top = boxes.getFirst();
            maxY = top.maxY();
        }

        BlockPos topPos = new BlockPos(middle(top.minX(), top.maxX()), maxY, middle(top.minZ(), top.maxZ()));
        BlockPos bottomPos = new BlockPos(middle(bottom.minX(), bottom.maxX()), bottom.minY(), middle(bottom.minZ(), bottom.maxZ()));
        boolean topReady = heightKnown && LoadedChunks.canQuery(level, topPos), bottomReady = LoadedChunks.canQuery(level, bottomPos);
        boolean askZone = zones != null && reach.zone(), askLevels = levels != null && reach.levels();
        Zone zone = zones == null ? Zone.NONE : askZone && bottomReady ? zones.zoneAt(level, bottomPos) : Zone.UNKNOWN;
        int topLevel = levels == null ? MobLevel.NONE : askLevels && topReady ? levels.levelAt(level, topPos) : MobLevel.UNKNOWN;
        int bottomLevel = levels == null ? MobLevel.NONE : askLevels && bottomReady ? levels.levelAt(level, bottomPos) : MobLevel.UNKNOWN;
        Terrain terrain = reach.place() ? terrain(level, minX, minZ, maxX, maxZ) : new Terrain(OptionalInt.empty(), false);
        boolean chunksMissing = !heightKnown || terrain.chunksMissing || !bottomReady && (askZone || askLevels) || !topReady && askLevels;
        BlockPos pos = new BlockPos(middle(minX, maxX), middle(bottom.minY(), maxY), middle(minZ, maxZ));
        return new StructureValues(pos, bottom.minY(), maxY, heightKnown, zone, topLevel, bottomLevel, terrain.y, chunksMissing);
    }

    /** The new entry. What is not known now keeps its old value, and so does the check mark. */
    StructureEntry toEntry(StructureKey key, @Nullable StructureEntry old) {
        if (old == null) return new StructureEntry(key, pos, minY, maxY, zone, topLevel, bottomLevel, terrainY, heightKnown, false);
        boolean keepHeight = !heightKnown && old.heightKnown();
        Zone newZone = zone.isKnown() ? zone : old.zone();
        int newTop = MobLevel.isKnown(topLevel) ? topLevel : old.topLevel(), newBottom = MobLevel.isKnown(bottomLevel) ? bottomLevel : old.bottomLevel();
        return new StructureEntry(key, keepHeight ? old.pos() : pos, keepHeight ? old.minY() : minY, keepHeight ? old.maxY() : maxY,
            newZone, newTop, newBottom, terrainY.isPresent() ? terrainY : old.terrainY(), heightKnown || keepHeight, old.done());
    }

    private static int middle(int min, int max) {
        return Math.floorDiv(min + max, 2);
    }

    /**
     * The median at 8 spots just outside of the box around all pieces. Inside it, a tower or a structure in the sky would be
     * measured itself. A dimension with a ceiling has no surface.
     */
    private static Terrain terrain(ServerLevel level, int minX, int minZ, int maxX, int maxZ) {
        if (level.dimensionType().hasCeiling()) return new Terrain(OptionalInt.empty(), false);
        int[] xs = {minX - TERRAIN_DISTANCE, middle(minX, maxX), maxX + TERRAIN_DISTANCE};
        int[] zs = {minZ - TERRAIN_DISTANCE, middle(minZ, maxZ), maxZ + TERRAIN_DISTANCE};
        int[] heights = new int[8];
        int loaded = 0, count = 0;
        for (int i = 0; i < 9; i++) {
            if (i == 4) continue; // the middle
            int x = xs[i / 3], z = zs[i % 3];
            LevelChunk chunk = LoadedChunks.full(level, x >> 4, z >> 4);
            if (chunk == null) continue;
            loaded++;
            int y = ground(chunk, x, z);
            // below the world: there is only void
            if (y >= level.getMinBuildHeight()) heights[count++] = y;
        }
        if (loaded < MIN_TERRAIN_SPOTS) return new Terrain(OptionalInt.empty(), true);
        if (count == 0) return new Terrain(OptionalInt.empty(), false);
        Arrays.sort(heights, 0, count);
        return new Terrain(OptionalInt.of(middle(heights[(count - 1) / 2], heights[count / 2])), false);
    }

    /** The highest block without water and leaves. */
    static int ground(LevelChunk chunk, int x, int z) {
        // the first one ignores water but not leaves, the second one the other way round
        return Math.min(chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z), chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z));
    }

    /** Looks at every column of the box (of very wide boxes at every second one or fewer), until one reaches the given height. */
    static Surface surface(ServerLevel level, BoundingBox box, int enough) {
        int step = 1 + Math.max(box.getXSpan(), box.getZSpan()) / 64;
        int highest = Integer.MIN_VALUE;
        boolean allLoaded = true;
        for (int chunkX = box.minX() >> 4; chunkX <= box.maxX() >> 4; chunkX++) {
            for (int chunkZ = box.minZ() >> 4; chunkZ <= box.maxZ() >> 4; chunkZ++) {
                LevelChunk chunk = LoadedChunks.full(level, chunkX, chunkZ);
                if (chunk == null) {
                    allLoaded = false;
                    continue;
                }
                int toX = Math.min(box.maxX(), chunkX * 16 + 15), toZ = Math.min(box.maxZ(), chunkZ * 16 + 15);
                for (int x = Math.max(box.minX(), chunkX * 16); x <= toX; x += step) {
                    for (int z = Math.max(box.minZ(), chunkZ * 16); z <= toZ; z += step) {
                        highest = Math.max(highest, chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z));
                        if (highest >= enough) return new Surface(highest, true);
                    }
                }
            }
        }
        return new Surface(highest, allLoaded);
    }
}
