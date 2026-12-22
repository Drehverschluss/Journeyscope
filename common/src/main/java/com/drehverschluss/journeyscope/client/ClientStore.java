package com.drehverschluss.journeyscope.client;

import com.drehverschluss.journeyscope.data.RegionLevels;
import com.drehverschluss.journeyscope.data.StructureEntry;
import com.drehverschluss.journeyscope.data.StructureKey;
import com.drehverschluss.journeyscope.network.AreaLevelsPayload;
import com.drehverschluss.journeyscope.network.ResetPayload;
import com.drehverschluss.journeyscope.network.SetDonePayload;
import com.drehverschluss.journeyscope.network.StructuresPayload;
import com.drehverschluss.journeyscope.platform.ClientServices;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMaps;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * What the server has told this client, for the dimension the player is in. Only holds data and tells listeners about changes;
 * it knows neither JourneyMap nor any other display. Client thread only.
 */
public final class ClientStore {
    /** Called right after the store has changed. */
    public interface Listener {
        /** Everything is gone. New data for this dimension follows; null after leaving the world. */
        void onReset(@Nullable ResourceKey<Level> dimension);

        /** These structures are new or have changed. */
        void onStructures(Collection<StructureEntry> changed);

        /** The levels of these regions have changed, see {@link RegionLevels#regionOf}. */
        void onAreaLevels(LongSet regions);
    }

    private static final Map<StructureKey, StructureEntry> STRUCTURES = new LinkedHashMap<>();
    private static final Long2ObjectMap<RegionLevels> REGIONS = new Long2ObjectOpenHashMap<>();
    private static final List<Listener> LISTENERS = new ArrayList<>();
    @Nullable
    private static ResourceKey<Level> dimension;

    private ClientStore() {}

    public static void addListener(Listener listener) {
        LISTENERS.add(listener);
    }

    /** The dimension of the data, null while the server has not sent anything (also if it does not have Journeyscope). */
    @Nullable
    public static ResourceKey<Level> dimension() {
        return dimension;
    }

    public static Collection<StructureEntry> structures() {
        return Collections.unmodifiableCollection(STRUCTURES.values());
    }

    @Nullable
    public static StructureEntry structure(StructureKey key) {
        return STRUCTURES.get(key);
    }

    /** By region, see {@link RegionLevels#regionOf}. Chunks without a level are unknown. */
    public static Long2ObjectMap<RegionLevels> regions() {
        return Long2ObjectMaps.unmodifiable(REGIONS);
    }

    /**
     * Asks the server to check a structure off or to take the check mark back. The store changes when the answer arrives.
     *
     * @return false if this is not possible (nothing known about the structure, or not connected)
     */
    public static boolean requestDone(StructureKey key, boolean done) {
        return dimension != null && STRUCTURES.containsKey(key) && ClientServices.NETWORK.send(new SetDonePayload(dimension, key, done));
    }

    // ---- filled by the network

    public static void accept(ResetPayload payload) {
        reset(payload.dimension());
    }

    public static void accept(StructuresPayload payload) {
        if (!payload.dimension().equals(dimension)) return;
        payload.entries().forEach(entry -> STRUCTURES.put(entry.key(), entry));
        LISTENERS.forEach(listener -> listener.onStructures(payload.entries()));
    }

    public static void accept(AreaLevelsPayload payload) {
        if (!payload.dimension().equals(dimension)) return;
        LongSet changed = new LongOpenHashSet();
        for (AreaLevelsPayload.Patch patch : payload.patches()) {
            RegionLevels region = REGIONS.computeIfAbsent(patch.region(), k -> new RegionLevels());
            for (int i = 0; i < patch.indices().length; i++) {
                if (region.set(patch.indices()[i], patch.levels()[i])) changed.add(patch.region());
            }
        }
        if (!changed.isEmpty()) LISTENERS.forEach(listener -> listener.onAreaLevels(changed));
    }

    /** The player has left the world. */
    public static void clear() {
        if (dimension != null) reset(null);
    }

    private static void reset(@Nullable ResourceKey<Level> newDimension) {
        STRUCTURES.clear();
        REGIONS.clear();
        dimension = newDimension;
        LISTENERS.forEach(listener -> listener.onReset(newDimension));
    }
}
