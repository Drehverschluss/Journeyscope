package com.drehverschluss.journeyscope.platform;

import com.drehverschluss.journeyscope.Constants;
import com.drehverschluss.journeyscope.compat.CuriosCompat;
import com.drehverschluss.journeyscope.platform.services.IWornItemsHelper;
import java.util.function.Consumer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class NeoForgeWornItemsHelper implements IWornItemsHelper {
    private boolean curios = Services.PLATFORM.isModLoaded("curios");

    @Override
    public void forEachWorn(Player player, Consumer<ItemStack> action) {
        if (!curios) return;
        try {
            CuriosCompat.forEachWorn(player, action);
        } catch (Throwable t) {
            curios = false;
            Constants.LOG.error("Asking Curios failed, scanners only work in the hands until the next start: {}", t.toString());
        }
    }
}
