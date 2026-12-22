package com.drehverschluss.journeyscope.scanner;

import net.minecraft.world.item.ItemStack;

/** The tiers of a scanner, or of all scanners a player uses at the same time. 0 = no scanner of this kind. */
public record ScannerPower(int structureTier, int dangerTier) {
    public static final ScannerPower NONE = new ScannerPower(0, 0);

    /** Together with another item. The highest tier of each kind counts. */
    public ScannerPower with(ItemStack stack) {
        if (!(stack.getItem() instanceof ScannerItem scanner)) return this;
        ScannerPower other = scanner.power();
        return new ScannerPower(Math.max(structureTier, other.structureTier), Math.max(dangerTier, other.dangerTier));
    }
}
