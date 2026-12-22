package com.drehverschluss.journeyscope.client;

import com.drehverschluss.journeyscope.data.MobLevel;
import com.drehverschluss.journeyscope.data.RegionLevels;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.function.Supplier;

/** Mob levels by chunk, wherever they come from. The map display only knows this. */
public interface LevelField {
    /** What the player has seen of the surface of the current dimension. */
    LevelField SURFACE = of(ClientStore::regions);

    /** What the player has seen of one layer below the surface, see {@link ClientStore#layer}. */
    static LevelField layer(int layer) {
        return of(() -> ClientStore.layer(layer));
    }

    private static LevelField of(Supplier<Long2ObjectMap<RegionLevels>> source) {
        return new LevelField() {
            @Override
            public LongSet regions() {
                return source.get().keySet();
            }

            @Override
            public int level(int chunkX, int chunkZ) {
                RegionLevels region = source.get().get(RegionLevels.regionOf(chunkX, chunkZ));
                return region == null ? MobLevel.UNKNOWN : region.get(RegionLevels.indexOf(chunkX, chunkZ));
            }
        };
    }

    /** Regions with at least one known chunk, see {@link RegionLevels#regionOf}. */
    LongSet regions();

    /** 0 or higher, or {@link MobLevel#UNKNOWN}. */
    int level(int chunkX, int chunkZ);
}
