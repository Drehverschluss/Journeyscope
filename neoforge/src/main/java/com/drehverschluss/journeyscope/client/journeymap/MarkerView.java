package com.drehverschluss.journeyscope.client.journeymap;

import com.drehverschluss.journeyscope.client.StructureText;
import com.drehverschluss.journeyscope.data.StructureEntry;
import com.drehverschluss.journeyscope.data.StructureKey;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import journeymap.api.v2.client.IClientAPI;
import journeymap.api.v2.client.display.Context;
import journeymap.api.v2.client.fullscreen.IFullscreen;
import journeymap.api.v2.client.util.UIState;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * The markers of one map, fullscreen or minimap. JourneyMap needs time for every marker it knows, visible or not, so it only gets
 * the ones in and around the visible part. Zoomed out, only the most important marker of each square of the map is left.
 */
final class MarkerView {
    /**
     * What is left at this many window pixels per block and further out: the best marker of each square with an edge of this many
     * marker sizes; 0 = no markers.
     */
    private record Step(double pixelsPerBlock, double square) {}

    // one pixel per block is zoom 512, each step further out halves it; the minimap ends at 256
    private static final Step[] FULLSCREEN = {new Step(1, 1.5), new Step(0.5, 6), new Step(0.25, 0)};
    private static final Step[] MINIMAP = {new Step(1, 2), new Step(0.5, 0)};
    /** No more than this, visible part and surroundings together. */
    private static final int MAX_FULLSCREEN = 800, MAX_MINIMAP = 100;
    /** The same with {@link #farther}. Every marker costs time, so it cannot grow as fast as the visible part of the world. */
    private static final int MAX_FARTHER = 3000;

    /** Not done first, then the higher tier. The rest only makes the choice always the same. */
    private static final Comparator<StructureEntry> IMPORTANCE = Comparator.comparing(StructureEntry::done).thenComparing(entry -> -StructureText.tier(entry))
        .thenComparing(entry -> entry.key().id()).thenComparing(entry -> entry.key().startChunk());

    private final IClientAPI api;
    private final Context.UI ui;
    private final Map<StructureKey, MarkerLayer.Marker> shown = new HashMap<>();
    /** What the shown markers were chosen for. */
    @Nullable
    private AABB area;
    private double blockSize;
    /** So many zoom steps further out than usual everything stays the way it is, see {@link Step}. */
    private int farther;

    MarkerView(IClientAPI api, Context.UI ui) {
        this.api = api;
        this.ui = ui;
    }

    @Nullable
    MarkerLayer.Marker get(StructureKey key) {
        return shown.get(key);
    }

    void forEach(Consumer<MarkerLayer.Marker> action) {
        shown.values().forEach(action);
    }

    /** Forgets everything, after the overlays have been removed from JourneyMap. */
    void clear() {
        shown.clear();
        area = null;
    }

    /**
     * Shows what belongs on this map now.
     *
     * @param map     the fullscreen map, null as long as it was not open
     * @param farther so many zoom steps later than usual markers are left out, a setting
     * @param changed also if the visible part is still the same
     * @return true if something was done
     */
    boolean update(Collection<StructureEntry> entries, float markerSize, int farther, @Nullable IFullscreen map, boolean changed, Function<StructureEntry, MarkerLayer.Marker> factory) {
        UIState state = api.getUIState(ui);
        if (state == null || !state.active || state.blockBounds == null || state.blockSize <= 0) {
            if (changed) removeAll(); // chosen again when the map is back
            return changed;
        }
        AABB visible = VisibleArea.of(ui, state, map);
        if (!changed && area != null && state.blockSize == blockSize && visible.minX >= area.minX && visible.maxX <= area.maxX && visible.minZ >= area.minZ && visible.maxZ <= area.maxZ) return false;
        this.farther = farther;
        blockSize = state.blockSize;
        area = visible.inflate(visible.getXsize() / 2, 0, visible.getZsize() / 2);

        Map<StructureKey, StructureEntry> wanted = choose(entries, MarkerImages.SIZE * markerSize / blockSize);
        shown.values().removeIf(marker -> {
            if (wanted.containsKey(marker.entry.key())) return false;
            api.remove(marker.overlay);
            return true;
        });
        for (StructureEntry entry : wanted.values()) {
            MarkerLayer.Marker marker = shown.get(entry.key());
            if (marker != null && marker.entry == entry) continue;
            try {
                if (marker == null) {
                    marker = factory.apply(entry);
                    marker.overlay.setActiveUIs(ui);
                    shown.put(entry.key(), marker);
                } else marker.set(entry);
                api.show(marker.overlay);
            } catch (Exception e) {
                JourneyscopePlugin.warnOnce("marker", "JourneyMap did not accept the marker for {}, it is missing on the map: {}", entry.key().id(), e.toString());
            }
        }
        return true;
    }

    private void removeAll() {
        shown.values().forEach(marker -> api.remove(marker.overlay));
        clear();
    }

    /** -1 = every marker, 0 = none. */
    private double square() {
        double square = -1, blockSize = this.blockSize * (1 << farther);
        for (Step step : ui == Context.UI.Minimap ? MINIMAP : FULLSCREEN) if (blockSize <= step.pixelsPerBlock) square = step.square;
        return square;
    }

    /** @param size a marker in blocks */
    private Map<StructureKey, StructureEntry> choose(Collection<StructureEntry> entries, double size) {
        double square = square() * size;
        if (square == 0) return Map.of();
        List<StructureEntry> near = new ArrayList<>();
        for (StructureEntry entry : entries) {
            int x = entry.pos().getX(), z = entry.pos().getZ();
            if (x >= area.minX && x <= area.maxX && z >= area.minZ && z <= area.maxZ) near.add(entry);
        }
        int max = ui == Context.UI.Minimap ? MAX_MINIMAP : Math.min(MAX_FULLSCREEN << farther, MAX_FARTHER);
        Collection<StructureEntry> best = square < 0 ? near : best(near, square);
        for (square = Math.max(square, size); best.size() > max; square *= 2) best = best(best, square);
        Map<StructureKey, StructureEntry> chosen = new HashMap<>();
        best.forEach(entry -> chosen.put(entry.key(), entry));
        return chosen;
    }

    /** @param square edge length in blocks. The squares lie fixed on the world, so the choice does not change while the map moves. */
    private static Collection<StructureEntry> best(Collection<StructureEntry> entries, double square) {
        Long2ObjectOpenHashMap<StructureEntry> best = new Long2ObjectOpenHashMap<>();
        for (StructureEntry entry : entries) {
            long key = ChunkPos.asLong((int) Math.floor(entry.pos().getX() / square), (int) Math.floor(entry.pos().getZ() / square));
            best.merge(key, entry, (a, b) -> IMPORTANCE.compare(a, b) <= 0 ? a : b);
        }
        return best.values();
    }
}
