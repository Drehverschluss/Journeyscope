package com.drehverschluss.journeyscope.difficulty;

import com.drehverschluss.journeyscope.data.Zone;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Where difficulty zones come from (Dungeon Difficulty). */
public interface ZoneSource {
    /**
     * The zone at a position, {@link Zone#NONE} if there is none. {@link Zone#UNKNOWN} if the query failed; it is then off for
     * the rest of the session. May load missing start chunks, so the caller checks them first.
     */
    Zone zoneAt(ServerLevel level, BlockPos pos);
}
