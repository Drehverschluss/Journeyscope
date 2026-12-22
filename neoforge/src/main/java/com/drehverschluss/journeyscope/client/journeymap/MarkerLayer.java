package com.drehverschluss.journeyscope.client.journeymap;

import com.drehverschluss.journeyscope.Constants;
import com.drehverschluss.journeyscope.client.ChunkArea;
import com.drehverschluss.journeyscope.client.ClientStore;
import com.drehverschluss.journeyscope.client.MapState;
import com.drehverschluss.journeyscope.client.StructureKind;
import com.drehverschluss.journeyscope.client.StructureKinds;
import com.drehverschluss.journeyscope.client.StructureNames;
import com.drehverschluss.journeyscope.client.StructureText;
import com.drehverschluss.journeyscope.data.StructureEntry;
import com.drehverschluss.journeyscope.data.StructureKey;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import journeymap.api.v2.client.IClientAPI;
import journeymap.api.v2.client.display.Context;
import journeymap.api.v2.client.display.DisplayType;
import journeymap.api.v2.client.display.IOverlayListener;
import journeymap.api.v2.client.display.MarkerOverlay;
import journeymap.api.v2.client.fullscreen.IFullscreen;
import journeymap.api.v2.client.fullscreen.ModPopupMenu;
import journeymap.api.v2.client.util.UIState;
import journeymap.api.v2.common.waypoint.Waypoint;
import journeymap.api.v2.common.waypoint.WaypointFactory;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** The structure markers of the current dimension, on the fullscreen map and the minimap. JourneyMap draws them. */
final class MarkerLayer implements ClientStore.Listener {
    /** Above the mob levels, see {@link LevelLayer}. */
    private static final int ORDER = 1000;
    /** Of JourneyMap itself: it forgets the waypoints of other mods when the player leaves the world. */
    private static final String WAYPOINT_OWNER = "journeymap";

    private final IClientAPI api;
    private final MarkerImages images = new MarkerImages();
    private final MarkerView fullscreen, minimap;
    /** Everything that is not switched off; the views choose from it. */
    private final List<StructureEntry> visible = new ArrayList<>();
    /** Kinds with at least one discovery in this dimension, hidden or not. */
    private final Set<StructureKind> kinds = EnumSet.noneOf(StructureKind.class);
    private boolean hasTiers;
    /** Structures or switches have changed since the last tick. */
    private boolean changed;
    private MapOptions.Values options = MapOptions.read();
    private int generation = -1;
    @Nullable
    private StructureKey hovered;
    @Nullable
    private IFullscreen map;

    MarkerLayer(IClientAPI api) {
        this.api = api;
        fullscreen = new MarkerView(api, Context.UI.Fullscreen);
        minimap = new MarkerView(api, Context.UI.Minimap);
    }

    MapOptions.Values options() {
        return options;
    }

    Set<StructureKind> kinds() {
        return kinds;
    }

    /** Does any structure here have a tier? */
    boolean hasTiers() {
        return hasTiers;
    }

    /** The marker below the mouse. JourneyMap does not always tell when the mouse has left, so the user has to check the distance. */
    @Nullable
    Marker hovered() {
        return hovered == null ? null : fullscreen.get(hovered);
    }

    // ---- from the store, client thread

    @Override
    public void onReset(@Nullable ResourceKey<Level> dimension) {
        showAll();
    }

    @Override
    public void onStructures(Collection<StructureEntry> structures) {
        changed = true;
    }

    @Override
    public void onAreaLevels(Collection<ChunkArea> areas) {}

    @Override
    public void onLayerLevels(int layer, Collection<ChunkArea> areas) {}

    // ---- showing

    /** The fullscreen map is being drawn. */
    void setMap(IFullscreen map) {
        this.map = map;
    }

    /** A switch on the map was used. */
    void refresh() {
        changed = true;
    }

    /** Everything from scratch. */
    void showAll() {
        api.removeAll(Constants.MOD_ID, DisplayType.Marker);
        fullscreen.clear();
        minimap.clear();
        images.retain(Set.of());
        changed = true;
    }

    /** The maps move and zoom, and settings and resource packs can change at any time. */
    void tick() {
        MapOptions.Values now = MapOptions.read();
        if (!now.equals(options) || generation != StructureKinds.generation()) {
            options = now;
            generation = StructureKinds.generation();
            showAll();
        }
        boolean all = changed;
        changed = false;
        if (all) collect();
        boolean updated = fullscreen.update(visible, options.markerSize(), options.farMarkers(), map, all, Marker::new);
        updated |= minimap.update(options.minimapMarkers() ? visible : List.of(), options.markerSize(), 0, map, all, Marker::new);
        if (updated) freeImages();
    }

    private void collect() {
        visible.clear();
        kinds.clear();
        hasTiers = false;
        MapState state = MapState.get();
        for (StructureEntry entry : ClientStore.structures()) {
            StructureKind kind = StructureKinds.of(entry);
            kinds.add(kind);
            hasTiers |= StructureText.tier(entry) > 0;
            if (state.showStructures && (state.showDone || !entry.done()) && !state.isHidden(kind)) visible.add(entry);
        }
    }

    private void freeImages() {
        Set<MarkerImages.Style> used = new HashSet<>();
        fullscreen.forEach(marker -> used.add(marker.style));
        minimap.forEach(marker -> used.add(marker.style));
        images.retain(used);
    }

    final class Marker implements IOverlayListener {
        final MarkerOverlay overlay;
        StructureEntry entry;
        private MarkerImages.Style style;

        private Marker(StructureEntry entry) {
            this.entry = entry;
            style = style(entry);
            overlay = new MarkerOverlay(Constants.MOD_ID, entry.pos(), images.get(style, options.markerSize()));
            overlay.setDimension(ClientStore.dimension());
            overlay.setDisplayOrder(order(style));
            overlay.setOverlayListener(this);
            // no title: JourneyMap's own hover text is too small for five lines, see HoverText
        }

        void set(StructureEntry entry) {
            this.entry = entry;
            style = style(entry);
            overlay.setDisplayOrder(order(style));
            overlay.setPoint(entry.pos());
            overlay.setIcon(images.get(style, options.markerSize()));
        }

        /** All done markers of a kind look the same. */
        private static MarkerImages.Style style(StructureEntry entry) {
            return new MarkerImages.Style(StructureKinds.of(entry), entry.done() ? 0 : Math.min(StructureText.tier(entry), StructureText.TIERS), entry.done());
        }

        /** Done markers below the others. The same images one after the other: drawing them mixed costs much more time. */
        private static int order(MarkerImages.Style style) {
            return ORDER + (style.done() ? style.kind().ordinal() : 100 + 8 * style.kind().ordinal() + style.tier());
        }

        @Override
        public void onMouseMove(UIState ui, Point2D.Double mouse, BlockPos pos) {
            hovered = entry.key();
        }

        @Override
        public void onMouseOut(UIState ui, Point2D.Double mouse, BlockPos pos) {
            if (entry.key().equals(hovered)) hovered = null;
        }

        /** With false JourneyMap hides its texts until the button is released. */
        @Override
        public boolean onMouseClick(UIState ui, Point2D.Double mouse, BlockPos pos, int button, boolean doubleClick) {
            return true;
        }

        @Override
        public void onOverlayMenuPopup(UIState ui, Point2D.Double mouse, BlockPos pos, ModPopupMenu menu) {
            boolean done = entry.done();
            menu.addMenuItem(I18n.get(done ? "journeyscope.map.menu.not_done" : "journeyscope.map.menu.done"), p -> ClientStore.requestDone(entry.key(), !done));
            menu.addMenuItem(I18n.get("journeyscope.map.menu.waypoint"), p -> JourneyscopePlugin.safely("waypoint", entry, this::createWaypoint));
        }

        private void createWaypoint(StructureEntry entry) {
            Waypoint waypoint = WaypointFactory.createClientWaypoint(WAYPOINT_OWNER, entry.pos(), StructureNames.name(entry.key().id()), overlay.getDimension(), true);
            waypoint.setColor(StructureText.color(StructureText.tier(entry)));
            api.addWaypoint(WAYPOINT_OWNER, waypoint);
        }
    }
}
