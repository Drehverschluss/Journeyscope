package com.drehverschluss.journeyscope.data;

import it.unimi.dsi.fastutil.ints.Int2ObjectRBTreeMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectSortedMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** What a player has discovered in one dimension. */
public final class DimensionData {
    public final Map<StructureKey, StructureEntry> structures = new LinkedHashMap<>();
    /** By region, see {@link RegionLevels#regionOf}. */
    public final Long2ObjectMap<RegionLevels> regions = new Long2ObjectLinkedOpenHashMap<>();
    /** The same for each layer below the surface; a layer is Y divided by 16. */
    public final Int2ObjectSortedMap<Long2ObjectMap<RegionLevels>> layers = new Int2ObjectRBTreeMap<>();

    /** The regions of a layer, to be filled. */
    public Long2ObjectMap<RegionLevels> layer(int layer) {
        return layers.computeIfAbsent(layer, k -> new Long2ObjectLinkedOpenHashMap<>());
    }

    public boolean isEmpty() {
        return structures.isEmpty() && regions.isEmpty() && layers.isEmpty();
    }
}
