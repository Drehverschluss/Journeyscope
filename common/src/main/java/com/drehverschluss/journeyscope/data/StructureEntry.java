package com.drehverschluss.journeyscope.data;

import java.util.OptionalInt;
import net.minecraft.core.BlockPos;

/**
 * One discovered structure of a player. Immutable: in singleplayer the client gets the same object as the server.
 *
 * @param pos         marker position, the middle of the box around all pieces
 * @param minY        lowest block of the structure
 * @param maxY        highest block, never above the terrain at that piece
 * @param topLevel    mob level at the top, see {@link MobLevel}
 * @param bottomLevel mob level at the bottom, see {@link MobLevel}
 * @param terrainY    highest block of the terrain next to the structure, without trees and water; empty if not known (yet), and
 *                    always in dimensions with a ceiling
 * @param heightKnown minY and maxY are measured; false if a chunk was missing and they are only an estimate
 * @param done        checked off by the player
 */
public record StructureEntry(StructureKey key, BlockPos pos, int minY, int maxY, Zone zone, int topLevel, int bottomLevel,
                             OptionalInt terrainY, boolean heightKnown, boolean done) {
    public StructureEntry withDone(boolean value) {
        return new StructureEntry(key, pos, minY, maxY, zone, topLevel, bottomLevel, terrainY, heightKnown, value);
    }
}
