package com.drehverschluss.journeyscope.client;

import com.drehverschluss.journeyscope.data.RegionLevels;
import com.drehverschluss.journeyscope.data.StructureEntry;
import com.drehverschluss.journeyscope.data.StructureKey;
import com.drehverschluss.journeyscope.network.AreaLevelsPayload;
import com.drehverschluss.journeyscope.network.LayerLevelsPayload;
import com.drehverschluss.journeyscope.network.ResetPayload;
import com.drehverschluss.journeyscope.network.ScannersPayload;
import com.drehverschluss.journeyscope.network.SetDonePayload;
import com.drehverschluss.journeyscope.network.StructuresPayload;
import com.drehverschluss.journeyscope.platform.ClientServices;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.ints.IntSets;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMaps;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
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

        /** Levels have changed somewhere in these areas. Each one lies within one region, see {@link RegionLevels#regionOf}. */
        void onAreaLevels(Collection<ChunkArea> areas);

        /** The same in one layer below the surface. */
        void onLayerLevels(int layer, Collection<ChunkArea> areas);
    }

    private static final Map<StructureKey, StructureEntry> STRUCTURES = new LinkedHashMap<>();
    private static final Long2ObjectMap<RegionLevels> REGIONS = new Long2ObjectOpenHashMap<>();
    private static final Int2ObjectMap<Long2ObjectMap<RegionLevels>> LAYERS = new Int2ObjectOpenHashMap<>();
    private static final List<Listener> LISTENERS = new ArrayList<>();
    @Nullable
    private static ResourceKey<Level> dimension;
    private static boolean scannersActive;

    private ClientStore() {}

    public static void addListener(Listener listener) {
        LISTENERS.add(listener);
    }

    /** The dimension of the data, null while the server has not sent anything (also if it does not have Journeyscope). */
    @Nullable
    public static ResourceKey<Level> dimension() {
        return dimension;
    }

    /** Are the scanners turned on on this server? */
    public static boolean scannersActive() {
        return scannersActive;
    }

    public static Collection<StructureEntry> structures() {
        return Collections.unmodifiableCollection(STRUCTURES.values());
    }

    /** By region, see {@link RegionLevels#regionOf}. Chunks without a level are unknown. */
    public static Long2ObjectMap<RegionLevels> regions() {
        return Long2ObjectMaps.unmodifiable(REGIONS);
    }

    /** The layers below the surface with known levels. A layer is Y divided by 16. */
    public static IntSet layers() {
        return IntSets.unmodifiable(LAYERS.keySet());
    }

    /** The regions of one layer, empty if nothing is known. */
    public static Long2ObjectMap<RegionLevels> layer(int layer) {
        Long2ObjectMap<RegionLevels> regions = LAYERS.get(layer);
        return regions == null ? Long2ObjectMaps.emptyMap() : Long2ObjectMaps.unmodifiable(regions);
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

    public static void accept(ScannersPayload payload) {
        scannersActive = payload.active();
    }

    public static void accept(StructuresPayload payload) {
        if (!payload.dimension().equals(dimension)) return;
        payload.entries().forEach(entry -> STRUCTURES.put(entry.key(), entry));
        LISTENERS.forEach(listener -> listener.onStructures(payload.entries()));
    }

    public static void accept(AreaLevelsPayload payload) {
        if (!payload.dimension().equals(dimension)) return;
        Collection<ChunkArea> changed = apply(payload.patches(), REGIONS);
        if (!changed.isEmpty()) LISTENERS.forEach(listener -> listener.onAreaLevels(changed));
    }

    public static void accept(LayerLevelsPayload payload) {
        if (!payload.dimension().equals(dimension)) return;
        Collection<ChunkArea> changed = apply(payload.patches(), LAYERS.computeIfAbsent(payload.layer(), k -> new Long2ObjectOpenHashMap<>()));
        if (!changed.isEmpty()) LISTENERS.forEach(listener -> listener.onLayerLevels(payload.layer(), changed));
    }

    /** @return for each patch the area around the chunks that have changed */
    private static Collection<ChunkArea> apply(List<AreaLevelsPayload.Patch> patches, Long2ObjectMap<RegionLevels> regions) {
        List<ChunkArea> changed = new ArrayList<>();
        for (AreaLevelsPayload.Patch patch : patches) {
            RegionLevels region = regions.computeIfAbsent(patch.region(), k -> new RegionLevels());
            ChunkArea area = null;
            for (int i = 0; i < patch.indices().length; i++) {
                int index = patch.indices()[i];
                if (region.set(index, patch.levels()[i])) area = ChunkArea.with(area, RegionLevels.chunkX(patch.region(), index), RegionLevels.chunkZ(patch.region(), index));
            }
            if (area != null) changed.add(area);
        }
        return changed;
    }

    /** The player has left the world. */
    public static void clear() {
        scannersActive = false;
        if (dimension != null) reset(null);
    }

    private static void reset(@Nullable ResourceKey<Level> newDimension) {
        STRUCTURES.clear();
        REGIONS.clear();
        LAYERS.clear();
        dimension = newDimension;
        LISTENERS.forEach(listener -> listener.onReset(newDimension));
    }
}
