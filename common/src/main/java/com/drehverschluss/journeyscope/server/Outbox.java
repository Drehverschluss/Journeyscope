package com.drehverschluss.journeyscope.server;

import com.drehverschluss.journeyscope.data.DimensionData;
import com.drehverschluss.journeyscope.data.MobLevel;
import com.drehverschluss.journeyscope.data.RegionLevels;
import com.drehverschluss.journeyscope.data.StructureEntry;
import com.drehverschluss.journeyscope.data.StructureKey;
import com.drehverschluss.journeyscope.network.AreaLevelsPayload;
import com.drehverschluss.journeyscope.network.ResetPayload;
import com.drehverschluss.journeyscope.network.StructuresPayload;
import com.drehverschluss.journeyscope.platform.Services;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * What one client still has to be told about its current dimension. Only remembers what has changed and reads the values when
 * sending, at most one payload per tick. The full state is simply "everything has changed".
 */
final class Outbox {
    /** Ticks between two payloads with area levels, unless there is more than fits into one. */
    private static final int AREA_INTERVAL = 10;

    private final Set<StructureKey> structures = new LinkedHashSet<>();
    private final Long2ObjectLinkedOpenHashMap<BitSet> area = new Long2ObjectLinkedOpenHashMap<>();
    private boolean reset;
    private int areaDelay;

    /** Tells the client to forget everything and queues the whole dimension. */
    void sendAll(DimensionData data, boolean withArea) {
        structures.clear();
        area.clear();
        areaDelay = 0;
        reset = true;
        structures.addAll(data.structures.keySet());
        if (!withArea) return;
        data.regions.keySet().forEach(region -> {
            BitSet all = new BitSet(RegionLevels.SIZE);
            all.set(0, RegionLevels.SIZE);
            area.put(region, all);
        });
    }

    void structureChanged(StructureKey key) {
        structures.add(key);
    }

    void areaChanged(long region, int index) {
        area.computeIfAbsent(region, k -> new BitSet(RegionLevels.SIZE)).set(index);
    }

    /** Once per tick. */
    void flush(ServerPlayer player, ServerLevel level, DimensionData data) {
        if (areaDelay > 0) areaDelay--;
        if (reset) {
            reset = false;
            Services.NETWORK.send(player, new ResetPayload(level.dimension()));
        }
        if (!structures.isEmpty()) sendStructures(player, level, data);
        else if (!area.isEmpty() && areaDelay == 0) sendArea(player, level, data);
    }

    private void sendStructures(ServerPlayer player, ServerLevel level, DimensionData data) {
        List<StructureEntry> entries = new ArrayList<>();
        Iterator<StructureKey> it = structures.iterator();
        while (it.hasNext() && entries.size() < StructuresPayload.MAX_ENTRIES) {
            StructureEntry entry = data.structures.get(it.next());
            it.remove();
            if (entry != null && HiddenStructures.isVisible(level.registryAccess(), entry.key().id())) entries.add(entry);
        }
        if (!entries.isEmpty()) Services.NETWORK.send(player, new StructuresPayload(level.dimension(), entries));
    }

    private void sendArea(ServerPlayer player, ServerLevel level, DimensionData data) {
        List<AreaLevelsPayload.Patch> patches = new ArrayList<>();
        while (!area.isEmpty() && patches.size() < AreaLevelsPayload.MAX_REGIONS) {
            long key = area.firstLongKey();
            BitSet changed = area.removeFirst();
            RegionLevels region = data.regions.get(key);
            if (region == null) continue;
            short[] indices = new short[changed.cardinality()];
            int[] levels = new int[indices.length];
            int count = 0;
            for (int i = changed.nextSetBit(0); i >= 0; i = changed.nextSetBit(i + 1)) {
                int value = region.get(i);
                if (value == MobLevel.UNKNOWN) continue;
                indices[count] = (short) i;
                levels[count++] = value;
            }
            if (count > 0) patches.add(new AreaLevelsPayload.Patch(key, Arrays.copyOf(indices, count), Arrays.copyOf(levels, count)));
        }
        areaDelay = area.isEmpty() ? AREA_INTERVAL : 0;
        if (!patches.isEmpty()) Services.NETWORK.send(player, new AreaLevelsPayload(level.dimension(), patches));
    }
}
