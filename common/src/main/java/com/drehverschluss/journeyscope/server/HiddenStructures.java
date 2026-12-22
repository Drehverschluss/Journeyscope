package com.drehverschluss.journeyscope.server;

import com.drehverschluss.journeyscope.Constants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.levelgen.structure.Structure;

/** The tag {@code journeyscope:hidden}. Hidden structures are discovered and saved like all others, but never shown to a player. */
final class HiddenStructures {
    static final TagKey<Structure> TAG = TagKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "hidden"));

    private HiddenStructures() {}

    /** False for hidden structures and for those that no longer exist, because their mod or datapack was removed. */
    static boolean isVisible(RegistryAccess registries, ResourceLocation id) {
        return registries.registryOrThrow(Registries.STRUCTURE).getHolder(ResourceKey.create(Registries.STRUCTURE, id))
            .map(structure -> !structure.is(TAG))
            .orElse(false);
    }
}
