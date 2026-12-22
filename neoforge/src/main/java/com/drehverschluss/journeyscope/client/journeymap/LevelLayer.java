package com.drehverschluss.journeyscope.client.journeymap;

import com.drehverschluss.journeyscope.Constants;
import com.drehverschluss.journeyscope.client.ClientStore;
import com.drehverschluss.journeyscope.client.LevelColors;
import com.drehverschluss.journeyscope.client.LevelField;
import com.drehverschluss.journeyscope.client.LevelPainter;
import com.drehverschluss.journeyscope.client.LevelScale;
import com.drehverschluss.journeyscope.client.LevelScales;
import com.drehverschluss.journeyscope.client.MapState;
import com.drehverschluss.journeyscope.data.MobLevel;
import com.drehverschluss.journeyscope.data.StructureEntry;
import com.mojang.blaze3d.platform.NativeImage;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import journeymap.api.v2.client.IClientAPI;
import journeymap.api.v2.client.display.Context;
import journeymap.api.v2.client.display.DisplayType;
import journeymap.api.v2.client.display.PolygonOverlay;
import journeymap.api.v2.client.fullscreen.IFullscreen;
import journeymap.api.v2.client.model.ShapeProperties;
import journeymap.api.v2.client.util.PolygonHelper;
import journeymap.api.v2.client.util.UIState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * The mob levels of the area as colored squares below the markers, at the surface or in the layer a map of the caves shows. JourneyMap
 * draws them as polygons with a picture. It needs time for every polygon, whatever its size, so one picture holds many regions; and it
 * only gets the ones in and around the visible part.
 */
final class LevelLayer implements ClientStore.Listener {
    /** Regions along the edge of a picture. */
    private static final int REGIONS = 8;
    private static final int REGION_BLOCKS = 512, TILE_BLOCKS = REGIONS * REGION_BLOCKS;
    /** Pixels along the edge of a chunk: enough for thin lines, or one if the chunk is smaller than {@link #SMALL_CHUNK} window pixels. */
    private static final int FINE = 4, COARSE = 1;
    private static final double SMALL_CHUNK = 12;
    /** Below the markers. */
    private static final int ORDER = 1;
    /** Ticks between two updates of the pictures. */
    private static final int PAUSE = 20;

    /** Stands for the surface where otherwise the number of a layer is. */
    private static final int SURFACE = Integer.MIN_VALUE;
    /** A map of the caves without a known layer. */
    private static final int NO_LAYER = Integer.MAX_VALUE;

    /** A square of the world with {@link #REGIONS} regions along its edge, at one level of detail. */
    private record Tile(int layer, int x, int z, int detail) {}

    /** The levels of the surface or of one layer, and what the pictures have to know about them. */
    private static final class Source {
        private final LevelField field;
        /** Squares with known chunks, as chunk positions of tile coordinates. */
        private final LongSet known = new LongOpenHashSet();
        /** Regions to paint again. */
        private final LongSet outdated = new LongOpenHashSet();

        private Source(LevelField field) {
            this.field = field;
            for (long region : field.regions()) known.add(tileOf(ChunkPos.getX(region), ChunkPos.getZ(region)));
        }

        /** @return true if there are new squares */
        private boolean changed(LongSet regions) {
            boolean grown = false;
            for (long region : regions) {
                int x = ChunkPos.getX(region), z = ChunkPos.getZ(region);
                grown |= known.add(tileOf(x, z));
                // the lines at the right and lower edge of a region depend on the next one
                for (int i = 0; i < 4; i++) outdated.add(ChunkPos.asLong(x - (i & 1), z - (i >> 1)));
            }
            return grown;
        }

        private static long tileOf(int regionX, int regionZ) {
            return ChunkPos.asLong(Math.floorDiv(regionX, REGIONS), Math.floorDiv(regionZ, REGIONS));
        }
    }

    private final IClientAPI api;
    private final View fullscreen = new View(Context.UI.Fullscreen), minimap = new View(Context.UI.Minimap);
    /** Shared by both maps. */
    private final Map<Tile, Picture> pictures = new HashMap<>();
    /** By layer, or {@link #SURFACE}. Only what the server has sent levels for. */
    private final Int2ObjectMap<Source> sources = new Int2ObjectOpenHashMap<>();
    /** The mouse was used on the fullscreen map, so JourneyMap's slider for the layers may have moved. */
    private boolean mouseUsed;
    private MapOptions.Values options = MapOptions.read();
    private int generation = -1, pause, count;
    private LevelScale scale = LevelScales.of(null);
    private LevelColors colors = new LevelColors(scale, 1);
    @Nullable
    private IFullscreen map;

    LevelLayer(IClientAPI api) {
        this.api = api;
    }

    // ---- for the button and the legend

    /** Does the server send any levels for this dimension? */
    boolean hasLevels() {
        return !sources.isEmpty();
    }

    /** Does the fullscreen map show levels? On a map of the caves also in a layer without any, so the legend stays the same. */
    boolean isShown() {
        UIState state = api.getUIState(Context.UI.Fullscreen);
        return hasLevels() && MapState.get().showLevels && state != null && (isCaves(state) || sources.containsKey(SURFACE));
    }

    LevelScale scale() {
        return scale;
    }

    /** The level at a place of the fullscreen map, or {@link MobLevel#UNKNOWN}. */
    int level(double x, double z) {
        UIState state = api.getUIState(Context.UI.Fullscreen);
        Source source = state == null ? null : sources.get(layer(state));
        return source == null ? MobLevel.UNKNOWN : source.field.level((int) Math.floor(x / 16), (int) Math.floor(z / 16));
    }

    private static boolean isCaves(UIState state) {
        return state.mapType == Context.MapType.Underground;
    }

    /**
     * The layer a map shows, or {@link #SURFACE}. The minimap always shows the one the player is in, and its {@link UIState#chunkY} is
     * wrong as soon as the player moves to another one.
     */
    private static int layer(UIState state) {
        Player player = Minecraft.getInstance().player;
        if (!isCaves(state)) return SURFACE;
        if (state.ui == Context.UI.Minimap && player != null) return SectionPos.blockToSectionCoord(player.getBlockY());
        return state.chunkY == null ? NO_LAYER : state.chunkY;
    }

    // ---- the layer on the fullscreen map

    /** A mouse button was used on the fullscreen map. */
    void mouseUsed() {
        mouseUsed = true;
    }

    /**
     * JourneyMap does not tell when its slider for the layers was moved, {@link UIState#chunkY} is only set anew after zooming. So this
     * zooms by one step and back at once. Nothing of it is visible.
     */
    private void updateLayer() {
        if (!mouseUsed) return;
        mouseUsed = false;
        if (map == null || Minecraft.getInstance().screen != map.getScreen()) return;
        UIState state = map.getUiState();
        if (state == null || !isCaves(state)) return;
        if (state.zoom < UIState.ZOOM_IN_MAX) {
            map.zoomIn();
            map.zoomOut();
        } else {
            map.zoomOut();
            map.zoomIn();
        }
    }

    // ---- from the store, client thread

    @Override
    public void onReset(@Nullable ResourceKey<Level> dimension) {
        showAll();
    }

    @Override
    public void onStructures(Collection<StructureEntry> structures) {}

    @Override
    public void onAreaLevels(LongSet regions) {
        if (source(SURFACE).changed(regions)) fullscreen.changed = minimap.changed = true;
    }

    @Override
    public void onLayerLevels(int layer, LongSet regions) {
        if (source(layer).changed(regions)) fullscreen.changed = minimap.changed = true;
    }

    private Source source(int layer) {
        return sources.computeIfAbsent(layer, k -> new Source(layer == SURFACE ? LevelField.SURFACE : LevelField.layer(layer)));
    }

    // ---- showing

    /** The fullscreen map is being drawn. */
    void setMap(IFullscreen map) {
        this.map = map;
    }

    /** Everything from scratch. */
    void showAll() {
        api.removeAll(Constants.MOD_ID, DisplayType.Polygon);
        fullscreen.clear();
        minimap.clear();
        freePictures();
        sources.clear();
        if (!ClientStore.regions().isEmpty()) source(SURFACE);
        ClientStore.layers().forEach(this::source);
        ResourceKey<Level> dimension = ClientStore.dimension();
        scale = LevelScales.of(dimension == null ? null : dimension.location());
        colors = new LevelColors(scale, options.levelOpacity());
    }

    /** The maps move and zoom, and settings and resource packs can change at any time. */
    void tick() {
        MapOptions.Values now = MapOptions.read();
        boolean repaint = now.levelOpacity() != options.levelOpacity() || generation != LevelScales.generation();
        options = now;
        if (repaint) {
            generation = LevelScales.generation();
            showAll();
        }
        updateLayer();
        if (pause > 0) pause--;
        else if (sources.values().stream().anyMatch(source -> !source.outdated.isEmpty())) {
            pictures.forEach((tile, picture) -> picture.update(tile));
            sources.values().forEach(source -> source.outdated.clear());
            pause = PAUSE;
        }
        boolean updated = fullscreen.update(MapState.get().showLevels);
        updated |= minimap.update(MapState.get().showLevels && options.minimapLevels());
        if (updated) freePictures();
    }

    /** Frees the pictures no map uses any more. */
    private void freePictures() {
        pictures.entrySet().removeIf(entry -> {
            if (fullscreen.shown.containsKey(entry.getKey()) || minimap.shown.containsKey(entry.getKey())) return false;
            Minecraft.getInstance().getTextureManager().release(entry.getValue().id);
            return true;
        });
    }

    /** The squares on one map. */
    private final class View {
        private final Context.UI ui;
        private final Map<Tile, PolygonOverlay> shown = new HashMap<>();
        /** What the shown squares were chosen for. */
        @Nullable
        private AABB area;
        private double blockSize;
        private int layer;
        private boolean changed;

        private View(Context.UI ui) {
            this.ui = ui;
        }

        /** Forgets everything, after the overlays have been removed from JourneyMap. */
        private void clear() {
            shown.clear();
            area = null;
        }

        /** @return true if something was done */
        private boolean update(boolean on) {
            UIState state = on && hasLevels() ? api.getUIState(ui) : null;
            if (state == null || !state.active || state.blockBounds == null || state.blockSize <= 0) {
                if (area == null) return false;
                shown.values().forEach(api::remove);
                clear();
                return true;
            }
            AABB visible = VisibleArea.of(ui, state, map);
            int nowLayer = layer(state);
            if (!changed && area != null && nowLayer == layer && state.blockSize == blockSize && visible.minX >= area.minX && visible.maxX <= area.maxX && visible.minZ >= area.minZ && visible.maxZ <= area.maxZ) return false;
            changed = false;
            blockSize = state.blockSize;
            layer = nowLayer;
            area = visible.inflate(visible.getXsize() / 4, 0, visible.getZsize() / 4);
            Set<Tile> wanted = choose(blockSize * 16 < SMALL_CHUNK ? COARSE : FINE);
            shown.entrySet().removeIf(entry -> {
                if (wanted.contains(entry.getKey())) return false;
                api.remove(entry.getValue());
                return true;
            });
            for (Tile tile : wanted) if (!shown.containsKey(tile)) show(tile);
            return true;
        }

        private Set<Tile> choose(int detail) {
            Set<Tile> tiles = new HashSet<>();
            Source source = sources.get(layer);
            if (source == null) return tiles;
            for (long tile : source.known) {
                double x = (double) ChunkPos.getX(tile) * TILE_BLOCKS, z = (double) ChunkPos.getZ(tile) * TILE_BLOCKS;
                if (x < area.maxX && x + TILE_BLOCKS > area.minX && z < area.maxZ && z + TILE_BLOCKS > area.minZ) tiles.add(new Tile(layer, ChunkPos.getX(tile), ChunkPos.getZ(tile), detail));
            }
            return tiles;
        }

        private void show(Tile tile) {
            Picture picture = pictures.computeIfAbsent(tile, Picture::new);
            double blocksPerPixel = 16.0 / tile.detail;
            // the picture brings its own opacity; it lies on the grid of the world, so it needs no offset
            ShapeProperties look = new ShapeProperties().setStrokeWidth(0).setStrokeOpacity(0).setFillColor(0xFFFFFF).setFillOpacity(1)
                .setImageLocation(picture.id).setTextureScaleX(blocksPerPixel).setTextureScaleY(blocksPerPixel);
            BlockPos corner = new BlockPos(tile.x * TILE_BLOCKS, 0, tile.z * TILE_BLOCKS);
            PolygonOverlay overlay = new PolygonOverlay(Constants.MOD_ID, ClientStore.dimension(), look, PolygonHelper.createBlockRect(corner, corner.offset(TILE_BLOCKS, 0, TILE_BLOCKS)));
            overlay.setActiveUIs(ui);
            overlay.setDisplayOrder(ORDER);
            shown.put(tile, overlay);
            try {
                api.show(overlay);
            } catch (Exception e) {
                JourneyscopePlugin.warnOnce("levels at", "JourneyMap did not accept the mob levels at {}, {}, they are missing on the map: {}", corner.getX(), corner.getZ(), e.toString());
            }
        }
    }

    private final class Picture {
        private final ResourceLocation id;
        private final DynamicTexture texture;

        private Picture(Tile tile) {
            int size = REGIONS * LevelPainter.CHUNKS * tile.detail;
            NativeImage image = new NativeImage(size, size, true);
            Source source = source(tile.layer);
            LongSet regions = source.field.regions();
            for (int i = 0; i < REGIONS * REGIONS; i++) {
                int x = i % REGIONS, z = i / REGIONS;
                if (regions.contains(ChunkPos.asLong(tile.x * REGIONS + x, tile.z * REGIONS + z))) paint(image, source, tile, x, z);
            }
            texture = new DynamicTexture(image);
            // a new id each time, JourneyMap could remember the old picture
            id = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "map_levels/" + count++);
            Minecraft.getInstance().getTextureManager().register(id, texture);
        }

        private void paint(NativeImage image, Source source, Tile tile, int x, int z) {
            int size = LevelPainter.CHUNKS * tile.detail;
            LevelPainter.paint(image, x * size, z * size, source.field, colors, tile.detail, tile.x * REGIONS + x, tile.z * REGIONS + z);
        }

        /** Paints and uploads only the regions that have changed. */
        private void update(Tile tile) {
            NativeImage image = texture.getPixels();
            if (image == null) return;
            int size = LevelPainter.CHUNKS * tile.detail;
            Source source = source(tile.layer);
            for (long region : source.outdated) {
                int x = ChunkPos.getX(region) - tile.x * REGIONS, z = ChunkPos.getZ(region) - tile.z * REGIONS;
                if (x < 0 || z < 0 || x >= REGIONS || z >= REGIONS || !source.field.regions().contains(region)) continue;
                paint(image, source, tile, x, z);
                texture.bind();
                image.upload(0, x * size, z * size, x * size, z * size, size, size, false, false);
            }
        }
    }
}
