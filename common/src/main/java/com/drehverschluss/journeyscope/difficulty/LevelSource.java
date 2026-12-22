package com.drehverschluss.journeyscope.difficulty;

import com.drehverschluss.journeyscope.data.MobLevel;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Where mob levels come from (Dynamic Difficulty). */
public interface LevelSource {
    /** The mob level at a position, or {@link MobLevel#UNKNOWN} if the query failed; it is then off for the rest of the session. */
    int levelAt(ServerLevel level, BlockPos pos);

    /** The part of the level that comes from a structure at this position, empty if there is no structure. */
    OptionalInt structureBonusAt(ServerLevel level, BlockPos pos);

    /** False once a query has failed. */
    boolean isWorking();
}
