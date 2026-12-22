package com.drehverschluss.journeyscope.platform;

import com.drehverschluss.journeyscope.compat.DungeonDifficultyCompat;
import com.drehverschluss.journeyscope.compat.DynamicDifficultyCompat;
import com.drehverschluss.journeyscope.difficulty.LevelSource;
import com.drehverschluss.journeyscope.difficulty.ZoneSource;
import com.drehverschluss.journeyscope.platform.services.IDifficultyHelper;
import org.jetbrains.annotations.Nullable;

public class NeoForgeDifficultyHelper implements IDifficultyHelper {
    @Override
    @Nullable
    public ZoneSource createZoneSource() {
        return Services.PLATFORM.isModLoaded("dungeon_difficulty") ? new DungeonDifficultyCompat() : null;
    }

    @Override
    @Nullable
    public LevelSource createLevelSource() {
        return Services.PLATFORM.isModLoaded("dynamic_difficulty") ? new DynamicDifficultyCompat() : null;
    }
}
