package com.drehverschluss.journeyscope.server;

import com.drehverschluss.journeyscope.data.DimensionData;
import com.drehverschluss.journeyscope.data.MobLevel;
import com.drehverschluss.journeyscope.data.PlayerData;
import com.drehverschluss.journeyscope.data.RegionLevels;
import com.drehverschluss.journeyscope.data.StructureEntry;
import com.drehverschluss.journeyscope.data.StructureKey;
import com.drehverschluss.journeyscope.difficulty.LevelSource;
import com.drehverschluss.journeyscope.difficulty.ZoneSource;
import com.drehverschluss.journeyscope.platform.Services;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.jetbrains.annotations.Nullable;

/**
 * Discovers for one player who is online: decides when to search, holds the open jobs and applies their results. Jobs run in the
 * order search, values of the found structures, level of the area.
 */
final class PlayerTracker {
    /** Blocks of movement in any direction, also up and down, after which a new search starts. Less for a small discovery range. */
    private static final int MAX_SEARCH_DISTANCE = 8;
    /** A movement of more blocks than this in one tick is a teleport. */
    private static final int TELEPORT_DISTANCE = 16;
    /** After joining, respawning and teleporting, the search is repeated until the chunks around are loaded. */
    private static final int RETRY_PAUSE = 20;
    private static final int MAX_RETRIES = 60;
    /** Ticks before a structure with missing values is asked again. Shorter than the pause between two retries. */
    private static final int VALUES_PAUSE = 10;

    /** Already asked since the player has joined; everything else is asked again when the player gets near. */
    private static final class Session {
        final Set<StructureKey> structures = new HashSet<>();
        final LongSet chunks = new LongOpenHashSet();
        /** Structures with missing values, and the server tick from which on they may be asked again. */
        final Map<StructureKey, Integer> incomplete = new HashMap<>();
    }

    private record Found(StructureKey key, StructureStart start) {}

    /** An entry of the last {@code /journeyscope list}. */
    record Listed(ResourceLocation dimension, StructureKey key) {}

    final PlayerData data;
    List<Listed> lastList = List.of();

    @Nullable
    private final ZoneSource zones;
    @Nullable
    private final LevelSource levels;
    private final Outbox outbox = new Outbox();
    private final Map<ResourceKey<Level>, Session> sessions = new HashMap<>();
    private final Deque<Found> foundQueue = new ArrayDeque<>();
    private final LongLinkedOpenHashSet areaQueue = new LongLinkedOpenHashSet();

    private ServerPlayer player;
    private ServerLevel level;
    private Session session;
    private BlockPos lastPos;
    private BlockPos lastSearch;
    private long lastChunk;
    private boolean areaActive;
    @Nullable
    private StructureSearch search;
    private boolean areaScan;
    private boolean searchMissing;
    private boolean valuesMissing;
    private boolean areaMissing;
    private int retries;
    private int retryIn;
    /** Settings of the last search and the last look at the area: a change in the config takes effect without moving. */
    private int searchedRange;
    private int scannedRadius;

    PlayerTracker(ServerPlayer player, PlayerData data, @Nullable ZoneSource zones, @Nullable LevelSource levels) {
        this.data = data;
        this.zones = zones;
        this.levels = levels;
        this.player = player;
        enter(player.serverLevel());
    }

    /** Once per tick, before the jobs: notices movement and sends what is waiting. */
    void update(ServerPlayer current) {
        boolean respawned = current != player;
        player = current;
        BlockPos pos = current.blockPosition();
        if (current.serverLevel() != level) enter(current.serverLevel());
        else if (respawned || pos.distSqr(lastPos) > TELEPORT_DISTANCE * TELEPORT_DISTANCE) relocated();
        lastPos = pos;
        if (areaActive != isAreaActive()) {
            sendAll();
            areaScan = true;
        }
        if (scannedRadius != Services.SETTINGS.areaRadius()) areaScan = true;

        long chunk = ChunkPos.asLong(pos);
        if (chunk != lastChunk) {
            lastChunk = chunk;
            areaScan = true;
        }
        if (search == null) {
            if (retries > 0 && --retryIn <= 0) {
                if (searchMissing || valuesMissing || areaMissing) {
                    retries--;
                    retryIn = RETRY_PAUSE;
                    startSearch(pos);
                    areaScan = true;
                } else {
                    retries = 0;
                }
            }
            int range = Services.SETTINGS.discoveryRange();
            int distance = Math.clamp(range / 8, 1, MAX_SEARCH_DISTANCE);
            if (search == null && (range != searchedRange || pos.distSqr(lastSearch) >= distance * distance)) startSearch(pos);
        }
        outbox.flush(player, level, dimension());
    }

    private void enter(ServerLevel newLevel) {
        level = newLevel;
        session = sessions.computeIfAbsent(newLevel.dimension(), k -> new Session());
        search = null;
        foundQueue.clear();
        areaQueue.clear();
        relocated();
        sendAll();
    }

    private void relocated() {
        lastPos = player.blockPosition();
        lastSearch = lastPos;
        lastChunk = ChunkPos.asLong(lastPos);
        // a search that is still running belongs to the old place, but what it finds there is right
        retries = MAX_RETRIES;
        retryIn = 0;
        searchMissing = areaMissing = true;
        valuesMissing = false;
    }

    private void startSearch(BlockPos pos) {
        lastSearch = pos;
        valuesMissing = false;
        searchedRange = Services.SETTINGS.discoveryRange();
        search = new StructureSearch(level, pos, searchedRange);
    }

    /** Sends the whole state of the current dimension again. */
    void sendAll() {
        areaActive = isAreaActive();
        outbox.sendAll(dimension(), areaActive);
    }

    /** A dimension with a ceiling has no surface to speak of: its "surface" is the roof of the Nether. */
    private boolean isAreaActive() {
        return levels != null && Services.SETTINGS.areaLevels() && !level.dimensionType().hasCeiling();
    }

    private DimensionData dimension() {
        return data.dimension(level.dimension().location());
    }

    /** Forgets everything the player has discovered. Structures nearby come back with the next search. */
    void reset() {
        data.dimensions.clear();
        data.dirty = true;
        sessions.clear();
        session = new Session();
        sessions.put(level.dimension(), session);
        search = null;
        foundQueue.clear();
        areaQueue.clear();
        lastList = List.of();
        sendAll();
        outbox.flush(player, level, dimension());
    }

    // ---- jobs

    boolean hasWork() {
        return search != null || !foundQueue.isEmpty() || areaScan || !areaQueue.isEmpty();
    }

    /** Runs at least one job, and more until the time is up. */
    void work(long budgetNanos) {
        long start = System.nanoTime();
        do {
            if (search != null) searchStep();
            else if (!foundQueue.isEmpty()) queryValues(foundQueue.poll());
            else if (areaScan) scanArea();
            else if (!areaQueue.isEmpty()) queryArea(areaQueue.removeFirstLong());
            else return;
        } while (System.nanoTime() - start < budgetNanos);
    }

    private void searchStep() {
        boolean finished = search.step(this::needsNoLook, (key, start) -> foundQueue.add(new Found(key, start)));
        if (!finished) return;
        searchMissing = search.missingChunks();
        search = null;
    }

    private boolean needsNoLook(StructureKey key) {
        if (session.structures.contains(key)) return true;
        boolean pause = session.incomplete.getOrDefault(key, 0) > level.getServer().getTickCount();
        if (pause) valuesMissing = true;
        return pause;
    }

    private void queryValues(Found found) {
        if (needsNoLook(found.key)) return; // a second search has found it before its turn came
        StructureValues values = StructureValues.query(level, found.start, zones, levels);
        if (values.chunksMissing()) {
            // the next search nearby asks again
            valuesMissing = true;
            session.incomplete.put(found.key, level.getServer().getTickCount() + VALUES_PAUSE);
        } else {
            session.structures.add(found.key);
            session.incomplete.remove(found.key);
        }
        DimensionData dimension = dimension();
        StructureEntry old = dimension.structures.get(found.key), entry = values.toEntry(found.key, old);
        if (entry.equals(old)) return;
        dimension.structures.put(found.key, entry);
        data.dirty = true;
        outbox.structureChanged(found.key);
    }

    private void scanArea() {
        areaScan = false;
        areaMissing = false;
        scannedRadius = Services.SETTINGS.areaRadius();
        if (!areaActive || !levels.isWorking()) return;
        int radius = Math.min(scannedRadius, Math.min(player.requestedViewDistance(), level.getServer().getPlayerList().getViewDistance()));
        int centerX = ChunkPos.getX(lastChunk), centerZ = ChunkPos.getZ(lastChunk);
        for (int x = centerX - radius; x <= centerX + radius; x++) {
            for (int z = centerZ - radius; z <= centerZ + radius; z++) {
                long chunk = ChunkPos.asLong(x, z);
                if (session.chunks.contains(chunk)) continue;
                if (LoadedChunks.full(level, x, z) == null) areaMissing = true;
                else areaQueue.add(chunk);
            }
        }
    }

    private void queryArea(long pos) {
        int x = ChunkPos.getX(pos), z = ChunkPos.getZ(pos);
        LevelChunk chunk = LoadedChunks.full(level, x, z);
        if (chunk == null || !areaActive) return;
        int value = AreaLevel.query(level, chunk, levels);
        session.chunks.add(pos);
        if (value == MobLevel.UNKNOWN) return;
        long region = RegionLevels.regionOf(x, z);
        int index = RegionLevels.indexOf(x, z);
        if (!dimension().regions.computeIfAbsent(region, k -> new RegionLevels()).set(index, value)) return;
        data.dirty = true;
        outbox.areaChanged(region, index);
    }
}
