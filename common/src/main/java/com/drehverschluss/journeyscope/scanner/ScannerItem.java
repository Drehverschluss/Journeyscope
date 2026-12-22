package com.drehverschluss.journeyscope.scanner;

import com.drehverschluss.journeyscope.client.ClientStore;
import com.drehverschluss.journeyscope.platform.Services;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A scanner. It does nothing by itself: the server looks which scanners a player uses. */
public final class ScannerItem extends Item {
    private final ScannerPower power;

    ScannerItem(Properties properties, ScannerPower power) {
        super(properties);
        this.power = power;
    }

    public ScannerPower power() {
        return power;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(text("tier", Math.max(power.structureTier(), power.dangerTier())).withStyle(ChatFormatting.GRAY));
        if (power.structureTier() > 0) addStructures(lines, Services.SETTINGS.structureScanner(power.structureTier()));
        if (power.dangerTier() > 0) addLevels(lines, Services.SETTINGS.dangerScanner(power.dangerTier()));
        lines.add(text("use").withStyle(ChatFormatting.GRAY));
        if (!ClientStore.scannersActive()) lines.add(text("off").withStyle(ChatFormatting.RED));
    }

    private static void addStructures(List<Component> lines, StructureReach reach) {
        lines.add((reach.range() == 0 ? text("structures.inside") : text("structures", reach.range())).withStyle(ChatFormatting.DARK_AQUA));
        MutableComponent shows = text("shows");
        if (reach.zone()) shows.append(", ").append(text("shows.zone"));
        if (reach.levels()) shows.append(", ").append(text("shows.levels"));
        if (reach.place()) shows.append(", ").append(text("shows.place"));
        lines.add(shows.withStyle(ChatFormatting.GRAY));
    }

    private static void addLevels(List<Component> lines, LevelReach reach) {
        if (reach.surfaceRadius() < 0 && reach.caveRadius() < 0) {
            lines.add(text("levels.none").withStyle(ChatFormatting.GRAY));
            return;
        }
        lines.add((switch (reach.surfaceRadius()) {
            case -1 -> text("levels.caves");
            case 0 -> text("levels.own");
            default -> text("levels", reach.surfaceRadius());
        }).withStyle(ChatFormatting.RED));
        lines.add(caves(reach).withStyle(ChatFormatting.GRAY));
    }

    private static MutableComponent caves(LevelReach reach) {
        if (reach.caveRadius() < 0) return text("caves.none");
        MutableComponent caves = reach.caveRadius() == 0 ? text("caves.own") : text("caves", reach.caveRadius());
        return switch (reach.extraLayers()) {
            case 0 -> caves;
            case 1 -> caves.append(text("caves.layer"));
            default -> caves.append(text("caves.layers", reach.extraLayers()));
        };
    }

    private static MutableComponent text(String key, Object... args) {
        return Component.translatable("item.journeyscope.scanner." + key, args);
    }
}
