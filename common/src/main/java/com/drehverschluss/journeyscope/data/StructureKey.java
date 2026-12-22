package com.drehverschluss.journeyscope.data;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;

/** Identifies one structure within a dimension: its id and the chunk it starts in ({@link ChunkPos#toLong()}). */
public record StructureKey(ResourceLocation id, long startChunk) {}
