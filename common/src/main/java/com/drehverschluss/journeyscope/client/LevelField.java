package com.drehverschluss.journeyscope.client;

import com.drehverschluss.journeyscope.data.MobLevel;
import com.drehverschluss.journeyscope.data.RegionLevels;
import it.unimi.dsi.fastutil.longs.LongSet;

/** Mob levels by chunk, wherever they come from. The map display only knows this. */
public interface LevelField {
    /** What the player has seen of the surface of the current dimension. */
    LevelField SURFACE = new LevelField() {
        @Override
        public LongSet regions() {
            return ClientStore.regions().keySet();
        }

        @Override
        public int level(int chunkX, int chunkZ) {
            RegionLevels region = ClientStore.regions().get(RegionLevels.regionOf(chunkX, chunkZ));
            return region == null ? MobLevel.UNKNOWN : region.get(RegionLevels.indexOf(chunkX, chunkZ));
        }
    };

    /** Regions with at least one known chunk, see {@link RegionLevels#regionOf}. */
    LongSet regions();

    /** 0 or higher, or {@link MobLevel#UNKNOWN}. */
    int level(int chunkX, int chunkZ);
}
