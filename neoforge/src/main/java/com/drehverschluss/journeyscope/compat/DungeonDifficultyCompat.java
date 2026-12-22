package com.drehverschluss.journeyscope.compat;

import com.drehverschluss.journeyscope.Constants;
import com.drehverschluss.journeyscope.data.Zone;
import com.drehverschluss.journeyscope.difficulty.ZoneSource;
import net.dungeon_difficulty.logic.Difficulty;
import net.dungeon_difficulty.logic.PatternMatching;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Zones from Dungeon Difficulty. The mod has no public API for this, so an update can break it; then only the zones are missing.
 * Must only be created if {@code dungeon_difficulty} is loaded.
 */
public final class DungeonDifficultyCompat implements ZoneSource {
    private boolean working = true;

    @Override
    public Zone zoneAt(ServerLevel level, BlockPos pos) {
        if (!working) return Zone.UNKNOWN;
        try {
            Difficulty difficulty = PatternMatching.getDifficulty(PatternMatching.LocationData.create(level, pos), level);
            return difficulty == null || !difficulty.isValid() ? Zone.NONE : Zone.of(difficulty.typeTranslationKey(), difficulty.level());
        } catch (Throwable t) {
            working = false;
            Constants.LOG.error("Asking Dungeon Difficulty failed, there are no new zones in this session: {}", t.toString());
            return Zone.UNKNOWN;
        }
    }
}
