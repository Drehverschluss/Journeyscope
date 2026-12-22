package com.drehverschluss.journeyscope.platform.services;

import com.drehverschluss.journeyscope.difficulty.LevelSource;
import com.drehverschluss.journeyscope.difficulty.ZoneSource;
import org.jetbrains.annotations.Nullable;

/** Creates the connections to the optional difficulty mods, once per server start. */
public interface IDifficultyHelper {
    /** Null if Dungeon Difficulty is not installed. */
    @Nullable
    ZoneSource createZoneSource();

    /** Null if Dynamic Difficulty is not installed. */
    @Nullable
    LevelSource createLevelSource();
}
