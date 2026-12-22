package com.drehverschluss.journeyscope.server;

import com.drehverschluss.journeyscope.data.MobLevel;
import com.drehverschluss.journeyscope.data.StructureEntry;
import com.drehverschluss.journeyscope.data.StructureKey;
import com.drehverschluss.journeyscope.data.Zone;
import com.drehverschluss.journeyscope.difficulty.LevelSource;
import com.drehverschluss.journeyscope.difficulty.ZoneSource;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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
 * @param chunksMissing a value is missing because of a chunk, asking again later helps
 */
record StructureValues(BlockPos pos, int minY, int maxY, boolean heightKnown, Zone zone, int topLevel, int bottomLevel, boolean chunksMissing) {
    /** Highest block found in the columns of a piece, and whether every column was there. */
    private record Surface(int y, boolean allLoaded) {}

    static StructureValues query(ServerLevel level, StructureStart start, @Nullable ZoneSource zones, @Nullable LevelSource levels) {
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
            Surface surface = surface(level, box);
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
        Zone zone = zones == null ? Zone.NONE : bottomReady ? zones.zoneAt(level, bottomPos) : Zone.UNKNOWN;
        int topLevel = levels == null ? MobLevel.NONE : topReady ? levels.levelAt(level, topPos) : MobLevel.UNKNOWN;
        int bottomLevel = levels == null ? MobLevel.NONE : bottomReady ? levels.levelAt(level, bottomPos) : MobLevel.UNKNOWN;
        boolean chunksMissing = !heightKnown || !bottomReady && (zones != null || levels != null) || !topReady && levels != null;
        BlockPos pos = new BlockPos(middle(minX, maxX), middle(bottom.minY(), maxY), middle(minZ, maxZ));
        return new StructureValues(pos, bottom.minY(), maxY, heightKnown, zone, topLevel, bottomLevel, chunksMissing);
    }

    /** The new entry. What is not known now keeps its old value, and so does the check mark. */
    StructureEntry toEntry(StructureKey key, @Nullable StructureEntry old) {
        if (old == null) {
            boolean complete = heightKnown && zone.isKnown() && MobLevel.isKnown(topLevel) && MobLevel.isKnown(bottomLevel);
            return new StructureEntry(key, pos, minY, maxY, zone, topLevel, bottomLevel, complete, false);
        }
        boolean keepHeight = !heightKnown && old.complete();
        Zone newZone = zone.isKnown() ? zone : old.zone();
        int newTop = MobLevel.isKnown(topLevel) ? topLevel : old.topLevel(), newBottom = MobLevel.isKnown(bottomLevel) ? bottomLevel : old.bottomLevel();
        boolean complete = (heightKnown || keepHeight) && newZone.isKnown() && MobLevel.isKnown(newTop) && MobLevel.isKnown(newBottom);
        return new StructureEntry(key, keepHeight ? old.pos() : pos, keepHeight ? old.minY() : minY, keepHeight ? old.maxY() : maxY,
            newZone, newTop, newBottom, complete, old.done());
    }

    private static int middle(int min, int max) {
        return Math.floorDiv(min + max, 2);
    }

    /** Looks at every column of the box (of very wide boxes at every second one or fewer), until one reaches its upper edge. */
    private static Surface surface(ServerLevel level, BoundingBox box) {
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
                        if (highest >= box.maxY()) return new Surface(highest, true);
                    }
                }
            }
        }
        return new Surface(highest, allLoaded);
    }
}
