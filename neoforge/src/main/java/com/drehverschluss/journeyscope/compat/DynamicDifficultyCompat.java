package com.drehverschluss.journeyscope.compat;

import com.drehverschluss.journeyscope.Constants;
import com.drehverschluss.journeyscope.data.MobLevel;
import com.drehverschluss.journeyscope.difficulty.LevelSource;
import dev.muon.dynamic_difficulty.api.LevelingAPI;
import dev.muon.dynamic_difficulty.api.StructureBonus;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Mob levels from Dynamic Difficulty through its public {@link LevelingAPI}. Must only be created if {@code dynamic_difficulty}
 * is loaded.
 */
public final class DynamicDifficultyCompat implements LevelSource {
    private boolean working = true;

    @Override
    public int levelAt(ServerLevel level, BlockPos pos) {
        if (!working) return MobLevel.UNKNOWN;
        try {
            return Math.max(0, LevelingAPI.getLevelAt(level, pos));
        } catch (Throwable t) {
            fail(t);
            return MobLevel.UNKNOWN;
        }
    }

    @Override
    public OptionalInt structureBonusAt(ServerLevel level, BlockPos pos) {
        if (!working) return OptionalInt.empty();
        try {
            StructureBonus bonus = LevelingAPI.getStructureBonus(level, pos);
            return bonus != null && bonus.hasStructure() ? OptionalInt.of(bonus.totalBonus()) : OptionalInt.empty();
        } catch (Throwable t) {
            fail(t);
            return OptionalInt.empty();
        }
    }

    @Override
    public boolean isWorking() {
        return working;
    }

    private void fail(Throwable t) {
        working = false;
        Constants.LOG.error("Asking Dynamic Difficulty failed, there are no new mob levels in this session: {}", t.toString());
    }
}
