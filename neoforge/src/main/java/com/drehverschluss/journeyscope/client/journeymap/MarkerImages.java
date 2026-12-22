package com.drehverschluss.journeyscope.client.journeymap;

import com.drehverschluss.journeyscope.Constants;
import com.drehverschluss.journeyscope.client.StructureKind;
import com.drehverschluss.journeyscope.client.StructureKinds;
import com.drehverschluss.journeyscope.client.StructureText;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import journeymap.api.v2.client.model.MapImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** Marker images: the icon of a kind, tinted, with a dark edge and maybe a check mark. Made when needed and shared by all markers. */
final class MarkerImages {
    /** Everything that makes two markers look different. The tier is 0 to {@link StructureText#TIERS}. */
    record Style(StructureKind kind, int tier, boolean done) {}

    private record Image(ResourceLocation id, int width, int height) {}

    /** On the map a pixel of the icon is a pixel of the window. The image is one pixel larger on each side, for the edge. */
    static final int SIZE = 16;
    private static final int EDGE = 0xFF101010, DONE = 0xFF8C8C8C, CHECK = 0xFF35E035; // ABGR, all gray or green
    /** Lower right corner of a 16 pixel icon. */
    private static final int[][] CHECK_PIXELS = {{14, 9}, {13, 10}, {12, 11}, {11, 12}, {10, 13}, {9, 12}, {8, 11}, {14, 10}, {13, 11}, {12, 12}, {11, 13}, {10, 14}, {9, 13}, {8, 12}};

    private final Map<Style, Image> images = new HashMap<>();
    private int count;

    MapImage get(Style style, float scale) {
        Image image = images.computeIfAbsent(style, this::create);
        double size = (SIZE + 2) * scale;
        return new MapImage(image.id, image.width, image.height).setDisplayWidth(size).setDisplayHeight(size).centerAnchors().setBlur(false);
    }

    /** Frees the images no marker uses any more. */
    void retain(Set<Style> used) {
        images.entrySet().removeIf(entry -> {
            if (used.contains(entry.getKey())) return false;
            Minecraft.getInstance().getTextureManager().release(entry.getValue().id);
            return true;
        });
    }

    int size() {
        return images.size();
    }

    private Image create(Style style) {
        try (NativeImage icon = load(StructureKinds.icon(style.kind))) {
            NativeImage image = draw(icon, style);
            // a new id each time, JourneyMap could remember the old picture
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "map_marker/" + style.kind.id + "_" + count++);
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
            return new Image(id, image.getWidth(), image.getHeight());
        }
    }

    private static NativeImage load(ResourceLocation id) {
        for (ResourceLocation file : new ResourceLocation[] {id, StructureKinds.FALLBACK_ICON}) {
            try (InputStream in = Minecraft.getInstance().getResourceManager().open(file)) {
                return NativeImage.read(in);
            } catch (IOException e) {
                Constants.LOG.warn("Cannot read map icon {}: {}", file, e.toString());
            }
        }
        NativeImage square = new NativeImage(SIZE, SIZE, true);
        square.fillRect(4, 4, 8, 8, -1);
        return square;
    }

    private static NativeImage draw(NativeImage icon, Style style) {
        int unit = Math.max(1, icon.getWidth() / SIZE), w = icon.getWidth() + 2 * unit, h = icon.getHeight() + 2 * unit;
        NativeImage out = new NativeImage(w, h, true);
        int color = StructureText.color(style.tier), tint = style.done ? DONE : 0xFF000000 | (color & 255) << 16 | color & 0xFF00 | color >> 16 & 255;
        for (int x = 0; x < w; x++) for (int y = 0; y < h; y++) {
            int pixel = pixel(icon, x - unit, y - unit);
            if (solid(pixel)) out.setPixelRGBA(x, y, multiply(pixel, tint));
            else if (touches(icon, x - unit, y - unit, unit)) out.setPixelRGBA(x, y, EDGE);
        }
        if (style.done) {
            for (int[] p : CHECK_PIXELS) block(out, p[0], p[1], 3, unit, EDGE);
            for (int[] p : CHECK_PIXELS) block(out, p[0] + 1, p[1] + 1, 1, unit, CHECK);
        }
        return out;
    }

    private static boolean solid(int pixel) {
        return pixel >>> 24 >= 128;
    }

    /** Transparent outside of the image. */
    private static int pixel(NativeImage icon, int x, int y) {
        return x < 0 || y < 0 || x >= icon.getWidth() || y >= icon.getHeight() ? 0 : icon.getPixelRGBA(x, y);
    }

    private static boolean touches(NativeImage icon, int x, int y, int distance) {
        for (int i = x - distance; i <= x + distance; i++) for (int j = y - distance; j <= y + distance; j++) if (solid(pixel(icon, i, j))) return true;
        return false;
    }

    private static int multiply(int a, int b) {
        int out = 0xFF000000;
        for (int shift = 0; shift < 24; shift += 8) out |= (a >> shift & 255) * (b >> shift & 255) / 255 << shift;
        return out;
    }

    /** A square in the grid of the finished image, cut off at its edge. */
    private static void block(NativeImage out, int x, int y, int size, int unit, int color) {
        for (int i = Math.max(0, x * unit); i < Math.min(out.getWidth(), (x + size) * unit); i++)
            for (int j = Math.max(0, y * unit); j < Math.min(out.getHeight(), (y + size) * unit); j++) out.setPixelRGBA(i, j, color);
    }
}
