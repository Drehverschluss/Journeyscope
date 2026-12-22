package com.drehverschluss.journeyscope.scanner;

import com.drehverschluss.journeyscope.Constants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

/** All scanners with their tiers, the only place that knows them. Tier 0 = the item is no scanner of this kind. */
public enum Scanners {
    STRUCTURE_1("structure_scanner_1", Rarity.COMMON, 1, 0),
    STRUCTURE_2("structure_scanner_2", Rarity.UNCOMMON, 2, 0),
    STRUCTURE_3("structure_scanner_3", Rarity.RARE, 3, 0),
    DANGER_1("danger_scanner_1", Rarity.COMMON, 0, 1),
    DANGER_2("danger_scanner_2", Rarity.UNCOMMON, 0, 2),
    DANGER_3("danger_scanner_3", Rarity.RARE, 0, 3),
    GRAND("grand_scanner", Rarity.EPIC, 4, 4);

    /** The highest tier. */
    public static final int TIERS = 4;

    private final ResourceLocation id;
    private final Rarity rarity;
    private final ScannerPower power;

    Scanners(String name, Rarity rarity, int structureTier, int dangerTier) {
        this.id = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, name);
        this.rarity = rarity;
        this.power = new ScannerPower(structureTier, dangerTier);
    }

    public ResourceLocation id() {
        return id;
    }

    /** The item itself, only to be called while items are registered. */
    public Item createItem() {
        return new ScannerItem(new Item.Properties().stacksTo(1).rarity(rarity), power);
    }
}
