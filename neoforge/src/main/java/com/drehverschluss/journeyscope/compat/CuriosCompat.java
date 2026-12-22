package com.drehverschluss.journeyscope.compat;

import com.drehverschluss.journeyscope.scanner.ScannerItem;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

/**
 * Accessory slots of Curios, also those of Accessories with its compat layer. Must only be used if {@code curios} is loaded. No slot
 * names in here: item tags decide where a scanner fits, so a datapack can move it.
 */
public final class CuriosCompat implements ICurioItem {
    private CuriosCompat() {}

    /** After the items are registered. */
    public static void registerScanners() {
        CuriosCompat curio = new CuriosCompat();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof ScannerItem) CuriosApi.registerCurio(item, curio);
        }
    }

    /** Right click puts it into a slot. The compat layer of Accessories passes null as the context. */
    @Override
    public boolean canEquipFromUse(SlotContext context, ItemStack stack) {
        return true;
    }

    public static void forEachWorn(Player player, Consumer<ItemStack> action) {
        ICuriosItemHandler inventory = CuriosApi.getCuriosInventory(player).orElse(null);
        if (inventory == null) return;
        for (ICurioStacksHandler slots : inventory.getCurios().values()) {
            // the other ones, getCosmeticStacks, are only for the looks
            IDynamicStackHandler stacks = slots.getStacks();
            List<Boolean> active = slots.getActiveStates();
            for (int i = 0; i < stacks.getSlots(); i++) {
                if (i >= active.size() || active.get(i)) action.accept(stacks.getStackInSlot(i));
            }
        }
    }
}
