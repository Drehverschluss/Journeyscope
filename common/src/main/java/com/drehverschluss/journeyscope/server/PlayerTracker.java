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
import com.drehverschluss.journeyscope.scanner.LevelReach;
import com.drehverschluss.journeyscope.scanner.ScannerPower;
import com.drehverschluss.journeyscope.scanner.StructureReach;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.LongConsumer;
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
 * order search, values of the found structures, level of the area, levels below the surface.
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
    /** Ticks between two looks at the settings and at the scanners the player uses. */
    private static final int REACH_PAUSE = 5;

    /** Already asked since the player has joined; everything else is asked again when the player gets near. */
    private static final class Session {
        /** With what was asked, see {@link StructureReach#details}: a better scanner asks again. */
        final Map<StructureKey, Integer> structures = new HashMap<>();
        final LongSet chunks = new LongOpenHashSet();
        /** Below the surface, by layer. */
        final Int2ObjectMap<LongSet> layers = new Int2ObjectOpenHashMap<>();
        /** Structures with missing values, and the server tick from which on they may be asked again. */
        final Map<StructureKey, Integer> incomplete = new HashMap<>();
    }

    /** A chunk in one layer below the surface. */
    private record CaveChunk(long pos, int layer) {}

    private record Found(StructureKey key, StructureStart start) {}

    /** Gets the number of structures in the loaded chunks, and how many of them the player did not know yet. */
    @FunctionalInterface
    interface RevealResult {
        void accept(int structures, int added);
    }

    /** {@code /journeyscope reveal}: everything in the loaded chunks with all values, whatever the player can discover at the moment. */
    private static final class Reveal {
        static final StructureReach ALL = new StructureReach(Integer.MAX_VALUE, true, true, true);

        final StructureSearch search;
        final RevealResult result;
        final Deque<Found> queue = new ArrayDeque<>();
        boolean searching = true;
        int structures, added;

        Reveal(StructureSearch search, RevealResult result) {
            this.search = search;
            this.result = result;
        }
    }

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
    private final Set<CaveChunk> caveQueue = new LinkedHashSet<>();

    private ServerPlayer player;
    private ServerLevel level;
    private Session session;
    private BlockPos lastPos;
    private BlockPos lastSearch;
    private long lastChunk;
    /** Are levels sent at all? What was measured before stays visible without a scanner. */
    private boolean levelsActive;
    /** The layers that are measured at the place of the player, see {@link CaveLayers}. */
    private int[] layers = CaveLayers.NONE;
    @Nullable
    private StructureSearch search;
    @Nullable
    private Reveal reveal;
    private boolean areaScan;
    private boolean caveScan;
    private boolean searchMissing;
    private boolean valuesMissing;
    private boolean areaMissing;
    private boolean caveMissing;
    private int retries;
    private int retryIn;
    /** What the player can discover at the moment. */
    private StructureReach structureReach = StructureReach.NONE;
    private LevelReach levelReach = LevelReach.NONE;
    private int reachIn;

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
        if (--reachIn <= 0) updateReach();
        if (levelsActive != isLevelsActive()) {
            sendAll();
            areaScan = caveScan = true;
        }

        long chunk = ChunkPos.asLong(pos);
        if (chunk != lastChunk) {
            lastChunk = chunk;
            areaScan = caveScan = true;
        }
        int[] now = CaveLayers.around(level, pos, levelReach.extraLayers());
        if (!Arrays.equals(now, layers)) {
            layers = now;
            caveScan = true;
        }
        if (search == null) {
            if (retries > 0 && --retryIn <= 0) {
                if (searchMissing || valuesMissing || areaMissing || caveMissing) {
                    retries--;
                    retryIn = RETRY_PAUSE;
                    startSearch(pos);
                    areaScan = caveScan = true;
                } else {
                    retries = 0;
                }
            }
            int distance = Math.clamp(structureReach.range() / 8, 1, MAX_SEARCH_DISTANCE);
            if (search == null && pos.distSqr(lastSearch) >= distance * distance) startSearch(pos);
        }
        outbox.flush(player, level, dimension());
    }

    /** Settings and scanners. A change takes effect without moving; what is known already stays. */
    private void updateReach() {
        reachIn = REACH_PAUSE;
        StructureReach structures;
        LevelReach area;
        if (JourneyscopeServer.get().scannersActive()) {
            ScannerPower power = usedScanners();
            structures = power.structureTier() == 0 ? StructureReach.NONE : Services.SETTINGS.structureScanner(power.structureTier());
            area = power.dangerTier() == 0 ? LevelReach.NONE : Services.SETTINGS.dangerScanner(power.dangerTier());
        } else {
            structures = new StructureReach(Services.SETTINGS.discoveryRange(), true, true, true);
            area = new LevelReach(Services.SETTINGS.areaRadius(), Services.SETTINGS.caveRadius(), 0);
        }
        if (!structures.equals(structureReach)) {
            structureReach = structures;
            search = null;
            foundQueue.clear();
            searchAgain();
        }
        if (!area.equals(levelReach)) {
            levelReach = area;
            areaQueue.clear();
            caveQueue.clear();
            searchAgain();
        }
    }

    /** Only in a hand or in an accessory slot, not anywhere else in the inventory. */
    private ScannerPower usedScanners() {
        ScannerPower[] power = {ScannerPower.NONE.with(player.getMainHandItem()).with(player.getOffhandItem())};
        Services.WORN_ITEMS.forEachWorn(player, stack -> power[0] = power[0].with(stack));
        return power[0];
    }

    private void enter(ServerLevel newLevel) {
        // the rest belongs to the dimension the player has left
        if (reveal != null) finishReveal();
        level = newLevel;
        session = sessions.computeIfAbsent(newLevel.dimension(), k -> new Session());
        search = null;
        foundQueue.clear();
        areaQueue.clear();
        caveQueue.clear();
        layers = CaveLayers.NONE;
        relocated();
        sendAll();
    }

    private void relocated() {
        lastPos = player.blockPosition();
        lastSearch = lastPos;
        lastChunk = ChunkPos.asLong(lastPos);
        // after dying there may be no scanner any more
        reachIn = 0;
        // a search that is still running belongs to the old place, but what it finds there is right
        searchAgain();
    }

    /** Looks at everything around the player in the next tick, and again as long as chunks are missing. */
    private void searchAgain() {
        retries = MAX_RETRIES;
        retryIn = 0;
        searchMissing = areaMissing = caveMissing = true;
        valuesMissing = false;
    }

    private void startSearch(BlockPos pos) {
        lastSearch = pos;
        valuesMissing = false;
        searchMissing = false;
        if (structureReach.isActive()) search = new StructureSearch(level, pos, structureReach.range());
    }

    /** Sends the whole state of the current dimension again. */
    void sendAll() {
        levelsActive = isLevelsActive();
        outbox.sendAll(dimension(), levelsActive && hasSurface(), levelsActive);
    }

    private boolean isLevelsActive() {
        return levels != null && Services.SETTINGS.areaLevels();
    }

    /** A dimension with a ceiling has no surface to speak of: its "surface" is the roof of the Nether. */
    private boolean hasSurface() {
        return !level.dimensionType().hasCeiling();
    }

    private DimensionData dimension() {
        return data.dimension(level.dimension().location());
    }

    /** @return false if the last one is still running */
    boolean reveal(RevealResult result) {
        if (reveal != null) return false;
        reveal = new Reveal(StructureSearch.allLoaded(level, player.blockPosition()), result);
        return true;
    }

    /** Forgets everything the player has discovered. Structures nearby come back with the next search. */
    void reset() {
        if (reveal != null) finishReveal();
        data.dimensions.clear();
        data.dirty = true;
        sessions.clear();
        session = new Session();
        sessions.put(level.dimension(), session);
        search = null;
        foundQueue.clear();
        areaQueue.clear();
        caveQueue.clear();
        lastList = List.of();
        sendAll();
        outbox.flush(player, level, dimension());
    }

    // ---- jobs

    boolean hasWork() {
        return search != null || !foundQueue.isEmpty() || reveal != null || areaScan || !areaQueue.isEmpty() || caveScan || !caveQueue.isEmpty();
    }

    /** Runs at least one job, and more until the time is up. */
    void work(long budgetNanos) {
        long start = System.nanoTime();
        do {
            // only notes the chunks: a falling player leaves a layer again before the other jobs are done
            if (caveScan) scanCaves();
            else if (search != null) searchStep();
            else if (!foundQueue.isEmpty()) queryFound(foundQueue.poll());
            else if (reveal != null) revealStep();
            else if (areaScan) scanArea();
            else if (!areaQueue.isEmpty()) queryArea(areaQueue.removeFirstLong());
            else if (!caveQueue.isEmpty()) queryCave();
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
        Integer asked = session.structures.get(key);
        if (asked != null && (asked & structureReach.details()) == structureReach.details()) return true;
        boolean pause = session.incomplete.getOrDefault(key, 0) > level.getServer().getTickCount();
        if (pause) valuesMissing = true;
        return pause;
    }

    private void queryFound(Found found) {
        if (needsNoLook(found.key)) return; // a second search has found it before its turn came
        // the next search nearby asks again
        if (!queryValues(found, structureReach)) valuesMissing = true;
    }

    private void revealStep() {
        if (reveal.searching) {
            // hidden ones come with the usual search
            reveal.searching = !reveal.search.step(key -> !HiddenStructures.isVisible(level.registryAccess(), key.id()),
                (key, start) -> reveal.queue.add(new Found(key, start)));
        } else if (!reveal.queue.isEmpty()) {
            Found found = reveal.queue.poll();
            reveal.structures++;
            if (!dimension().structures.containsKey(found.key)) reveal.added++;
            if (session.structures.getOrDefault(found.key, 0) != Reveal.ALL.details()) queryValues(found, Reveal.ALL);
        } else {
            finishReveal();
        }
    }

    private void finishReveal() {
        Reveal finished = reveal;
        reveal = null;
        finished.result.accept(finished.structures, finished.added);
    }

    /** @return false if a value is missing because of a chunk */
    private boolean queryValues(Found found, StructureReach reach) {
        StructureValues values = StructureValues.query(level, found.start, reach, zones, levels);
        if (values.chunksMissing()) {
            session.incomplete.put(found.key, level.getServer().getTickCount() + VALUES_PAUSE);
        } else {
            session.structures.merge(found.key, reach.details(), (a, b) -> a | b);
            session.incomplete.remove(found.key);
        }
        DimensionData dimension = dimension();
        StructureEntry old = dimension.structures.get(found.key), entry = values.toEntry(found.key, old);
        if (!entry.equals(old)) {
            dimension.structures.put(found.key, entry);
            data.dirty = true;
            outbox.structureChanged(found.key);
        }
        return !values.chunksMissing();
    }

    private void scanArea() {
        areaScan = false;
        areaMissing = false;
        if (!levelsActive || !hasSurface() || !levels.isWorking() || levelReach.surfaceRadius() < 0) return;
        areaMissing = !scan(levelReach.surfaceRadius(), session.chunks, areaQueue::add);
    }

    private void scanCaves() {
        caveScan = false;
        caveMissing = false;
        if (!levelsActive || !levels.isWorking() || levelReach.caveRadius() < 0) return;
        for (int layer : layers) caveMissing |= !scan(levelReach.caveRadius(), asked(layer), chunk -> caveQueue.add(new CaveChunk(chunk, layer)));
    }

    /** The chunks of a layer that were already asked. */
    private LongSet asked(int layer) {
        return session.layers.computeIfAbsent(layer, k -> new LongOpenHashSet());
    }

    /** Finds the loaded chunks around the player that were not asked yet. @return false if some are not loaded */
    private boolean scan(int maxRadius, LongSet asked, LongConsumer found) {
        boolean complete = true;
        int radius = Math.min(maxRadius, Math.min(player.requestedViewDistance(), level.getServer().getPlayerList().getViewDistance()));
        int centerX = ChunkPos.getX(lastChunk), centerZ = ChunkPos.getZ(lastChunk);
        for (int x = centerX - radius; x <= centerX + radius; x++) {
            for (int z = centerZ - radius; z <= centerZ + radius; z++) {
                long chunk = ChunkPos.asLong(x, z);
                if (asked.contains(chunk)) continue;
                if (LoadedChunks.full(level, x, z) == null) complete = false;
                else found.accept(chunk);
            }
        }
        return complete;
    }

    private void queryArea(long pos) {
        int x = ChunkPos.getX(pos), z = ChunkPos.getZ(pos);
        LevelChunk chunk = LoadedChunks.full(level, x, z);
        if (chunk == null || !levelsActive) return;
        int value = AreaLevel.query(level, chunk, levels);
        session.chunks.add(pos);
        if (value != MobLevel.UNKNOWN && store(dimension().regions, x, z, value)) outbox.areaChanged(RegionLevels.regionOf(x, z), RegionLevels.indexOf(x, z));
    }

    private void queryCave() {
        Iterator<CaveChunk> it = caveQueue.iterator();
        CaveChunk next = it.next();
        it.remove();
        int x = ChunkPos.getX(next.pos), z = ChunkPos.getZ(next.pos);
        LevelChunk chunk = LoadedChunks.full(level, x, z);
        if (chunk == null || !levelsActive) return;
        int value = AreaLevel.query(level, chunk, levels, next.layer);
        asked(next.layer).add(next.pos);
        if (value != MobLevel.UNKNOWN && store(dimension().layer(next.layer), x, z, value)) outbox.layerChanged(next.layer, RegionLevels.regionOf(x, z), RegionLevels.indexOf(x, z));
    }

    /** @return true if this changed something */
    private boolean store(Long2ObjectMap<RegionLevels> regions, int x, int z, int value) {
        if (!regions.computeIfAbsent(RegionLevels.regionOf(x, z), k -> new RegionLevels()).set(RegionLevels.indexOf(x, z), value)) return false;
        data.dirty = true;
        return true;
    }
}
