package com.drehverschluss.journeyscope.server;

import com.drehverschluss.journeyscope.data.DimensionData;
import com.drehverschluss.journeyscope.data.PlayerData;
import com.drehverschluss.journeyscope.data.PlayerDataStorage;
import com.drehverschluss.journeyscope.data.StructureEntry;
import com.drehverschluss.journeyscope.data.StructureKey;
import com.drehverschluss.journeyscope.difficulty.LevelSource;
import com.drehverschluss.journeyscope.difficulty.ZoneSource;
import com.drehverschluss.journeyscope.network.ScannersPayload;
import com.drehverschluss.journeyscope.network.SetDonePayload;
import com.drehverschluss.journeyscope.network.StructuresPayload;
import com.drehverschluss.journeyscope.platform.Services;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.Nullable;

/**
 * Everything Journeyscope does on the server, dedicated or built into the client. One instance per running server; the loader
 * modules forward their events to it. Server thread only.
 */
public final class JourneyscopeServer {
    /** Time for the jobs of one player per tick. */
    private static final long PLAYER_BUDGET = 100_000;
    /** Time for the jobs of all players together per tick. */
    private static final long TOTAL_BUDGET = 1_000_000;

    @Nullable
    private static JourneyscopeServer instance;

    private final MinecraftServer server;
    private final PlayerDataStorage storage;
    @Nullable
    private final ZoneSource zones = Services.DIFFICULTY.createZoneSource();
    @Nullable
    private final LevelSource levels = Services.DIFFICULTY.createLevelSource();
    /** Only players whose client has Journeyscope. */
    private final Map<UUID, PlayerTracker> trackers = new LinkedHashMap<>();
    /**
     * Are the scanners turned on? Only changes together with the datapacks: recipes and the accessory slot depend on the same setting
     * and are only loaded with them.
     */
    private boolean scannersActive = Services.SETTINGS.scanners();
    /** The player who is first in the next tick. */
    private int nextPlayer;

    private JourneyscopeServer(MinecraftServer server) {
        this.server = server;
        this.storage = new PlayerDataStorage(server.getWorldPath(LevelResource.ROOT).normalize());
    }

    public static void start(MinecraftServer server) {
        instance = new JourneyscopeServer(server);
    }

    public static void stop() {
        if (instance == null) return;
        instance.trackers.forEach((id, tracker) -> instance.storage.save(id, tracker.data));
        instance.storage.finish();
        instance = null;
    }

    /** Null while no server is running. */
    @Nullable
    public static JourneyscopeServer get() {
        return instance;
    }

    @Nullable
    PlayerTracker tracker(ServerPlayer player) {
        return trackers.get(player.getUUID());
    }

    // ---- events

    public void playerJoined(ServerPlayer player) {
        if (!Services.NETWORK.hasJourneyscope(player)) return;
        PlayerData data = storage.load(player.getUUID());
        trackers.put(player.getUUID(), new PlayerTracker(player, data, zones, levels));
    }

    public void playerLeft(ServerPlayer player) {
        PlayerTracker tracker = trackers.remove(player.getUUID());
        if (tracker != null) storage.save(player.getUUID(), tracker.data);
    }

    /** The game saves this player, with the world or on leaving. */
    public void playerSaved(ServerPlayer player) {
        PlayerTracker tracker = tracker(player);
        if (tracker != null) storage.save(player.getUUID(), tracker.data);
    }

    /** Tags have changed, so other structures may be hidden now, and the scanners may have been turned on or off. */
    public void dataReloaded() {
        scannersActive = Services.SETTINGS.scanners();
        trackers.values().forEach(PlayerTracker::sendAll);
    }

    boolean scannersActive() {
        return scannersActive;
    }

    /** Before the client gets the recipes, so that recipe viewers already know which items to show. */
    public void sendScanners(ServerPlayer player) {
        Services.NETWORK.send(player, new ScannersPayload(scannersActive));
    }

    public void tick() {
        if (trackers.isEmpty()) return;
        List<PlayerTracker> working = new ArrayList<>(trackers.size());
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PlayerTracker tracker = tracker(player);
            if (tracker == null) continue;
            tracker.update(player);
            working.add(tracker);
        }
        if (working.isEmpty()) return;

        // In turn, and the next tick goes on where the time was up, so nobody comes away empty-handed
        long start = System.nanoTime();
        int first = nextPlayer % working.size();
        for (int i = 0; i < working.size(); i++) {
            nextPlayer = (first + i + 1) % working.size();
            PlayerTracker tracker = working.get((first + i) % working.size());
            if (tracker.hasWork()) tracker.work(PLAYER_BUDGET);
            if (System.nanoTime() - start >= TOTAL_BUDGET) break;
        }
    }

    // ---- check marks

    /** A client wants to set or remove a check mark. Anything that does not fit is ignored. */
    public void handle(ServerPlayer player, SetDonePayload payload) {
        setDone(player, payload.dimension(), payload.key(), payload.done());
    }

    /**
     * Only for structures this player has discovered and that are not hidden. The client gets the valid entry as an answer.
     *
     * @return the valid entry, null if there is no such structure for this player
     */
    @Nullable
    StructureEntry setDone(ServerPlayer player, ResourceKey<Level> dimension, StructureKey key, boolean done) {
        PlayerTracker tracker = tracker(player);
        DimensionData data = tracker == null ? null : tracker.data.dimensions.get(dimension.location());
        StructureEntry entry = data == null ? null : data.structures.get(key);
        if (entry == null || !HiddenStructures.isVisible(server.registryAccess(), key.id())) return null;
        if (entry.done() != done) {
            entry = entry.withDone(done);
            data.structures.put(key, entry);
            tracker.data.dirty = true;
        }
        Services.NETWORK.send(player, new StructuresPayload(dimension, List.of(entry)));
        return entry;
    }

    /** Deletes everything a player has discovered. @return false if the player's client does not have Journeyscope */
    boolean reset(ServerPlayer player) {
        PlayerTracker tracker = tracker(player);
        if (tracker == null) return false;
        tracker.reset();
        storage.save(player.getUUID(), tracker.data);
        return true;
    }
}
