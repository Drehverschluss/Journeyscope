package com.drehverschluss.journeyscope.config;

import com.drehverschluss.journeyscope.Constants;
import com.mojang.serialization.MapCodec;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

/** {@code {"type": "journeyscope:scanners_enabled"}} for {@code neoforge:conditions} in datapacks: true if the scanners are turned on. */
public record ScannersEnabledCondition() implements ICondition {
    private static final MapCodec<ScannersEnabledCondition> CODEC = MapCodec.unit(new ScannersEnabledCondition());

    public static void register(RegisterEvent event) {
        event.register(NeoForgeRegistries.Keys.CONDITION_CODECS, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "scanners_enabled"), () -> CODEC);
    }

    @Override
    public boolean test(IContext context) {
        return StartupConfig.SCANNERS.get();
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}
