package com.drehverschluss.journeyscope.data;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/** Everything one player has discovered. Structures and dimensions of removed mods stay in here. */
public final class PlayerData {
    public final Map<ResourceLocation, DimensionData> dimensions = new LinkedHashMap<>();
    /** Changed since the last save. Volatile, because a failed write in the background sets it again. */
    public volatile boolean dirty;
    /** False if a broken file could not be moved away: it must not be overwritten. */
    public boolean savable = true;

    public DimensionData dimension(ResourceLocation id) {
        return dimensions.computeIfAbsent(id, k -> new DimensionData());
    }
}
