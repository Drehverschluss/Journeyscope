package com.drehverschluss.journeyscope.platform.services;

import java.util.function.Consumer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Items in accessory slots. Without a mod that adds such slots there are none. */
public interface IWornItemsHelper {
    /** Every item in any accessory slot of the player, but not in cosmetic slots. */
    void forEachWorn(Player player, Consumer<ItemStack> action);
}
