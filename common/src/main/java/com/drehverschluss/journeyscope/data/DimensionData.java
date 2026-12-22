package com.drehverschluss.journeyscope.data;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** What a player has discovered in one dimension. */
public final class DimensionData {
    public final Map<StructureKey, StructureEntry> structures = new LinkedHashMap<>();
    /** By region, see {@link RegionLevels#regionOf}. */
    public final Long2ObjectMap<RegionLevels> regions = new Long2ObjectLinkedOpenHashMap<>();

    public boolean isEmpty() {
        return structures.isEmpty() && regions.isEmpty();
    }
}
