package com.drehverschluss.journeyscope.client.journeymap;

import com.drehverschluss.journeyscope.client.StructureText;
import java.util.ArrayList;
import java.util.List;
import journeymap.api.v2.client.event.FullscreenRenderEvent;
import journeymap.api.v2.client.fullscreen.IFullscreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** The text over a marker on the fullscreen map, in the look of JourneyMap's waypoint labels. */
final class HoverText {
    /** Box of a waypoint label: black, 70 %. */
    static final int BOX = 0xB3000000;
    private static final int LINE = 11, PADDING = 5, GAP = 4, SCREEN_EDGE = 2;

    private HoverText() {}

    static void render(FullscreenRenderEvent event, MarkerLayer markers, FullscreenAreas areas, @Nullable ScreenRectangle legend) {
        MarkerLayer.Marker marker = markers.hovered();
        // a marker can lie below a button
        if (marker == null || event.getFullscreen().getScreen().getChildAt(event.getMouseX(), event.getMouseY()).isPresent()) return;
        double gui = Minecraft.getInstance().getWindow().getGuiScale();
        double x = centerX(event.getFullscreen(), marker.overlay.getPoint()) / gui, y = centerY(event.getFullscreen(), marker.overlay.getPoint()) / gui;
        double half = marker.overlay.getIcon().getDisplayHeight() / 2 / gui;
        if (Math.abs(event.getMouseX() - x) > half + 3 || Math.abs(event.getMouseY() - y) > half + 3) return;

        Font font = Minecraft.getInstance().font;
        List<Component> lines = StructureText.lines(marker.entry);
        float scale = markers.options().hoverSize();
        int width = lines.stream().mapToInt(font::width).max().orElse(0) + 2 * PADDING, height = lines.size() * LINE + PADDING;
        ScreenRectangle box = place(x, y, half + GAP, (int) Math.ceil(width * scale), (int) Math.ceil(height * scale), areas, legend);

        GuiGraphics g = event.getGraphics();
        g.pose().pushPose();
        g.pose().translate(box.left(), box.top(), 200);
        g.pose().scale(scale, scale, 1);
        g.fill(0, 0, width, height, BOX);
        for (int i = 0; i < lines.size(); i++) g.drawString(font, lines.get(i), (width - font.width(lines.get(i))) / 2, 4 + i * LINE, 0xFFFFFF, true);
        g.pose().popPose();
    }

    /** Window pixels of the middle of a block. */
    private static double centerX(IFullscreen map, BlockPos pos) {
        return Minecraft.getInstance().getWindow().getScreenWidth() / 2.0 + (pos.getX() + 0.5 - map.getCenterBlockX(true)) * map.getUiState().blockSize;
    }

    private static double centerY(IFullscreen map, BlockPos pos) {
        return Minecraft.getInstance().getWindow().getScreenHeight() / 2.0 + (pos.getZ() + 0.5 - map.getCenterBlockZ(true)) * map.getUiState().blockSize;
    }

    /**
     * Above the marker if possible, else the first side where nothing gets covered. If there is none, the text also moves sideways, as
     * long as it stays above or below the marker. The last choice is the place where the least gets covered.
     */
    private static ScreenRectangle place(double x, double y, double gap, int w, int h, FullscreenAreas areas, @Nullable ScreenRectangle legend) {
        int above = (int) Math.floor(y - gap - h), below = (int) Math.ceil(y + gap), middle = (int) Math.round(y - h / 2.0);
        int center = (int) Math.round(x - w / 2.0), toLeft = (int) Math.round(x + gap - w), toRight = (int) Math.round(x - gap);
        List<int[]> places = new ArrayList<>(List.of(new int[] {center, above}, new int[] {toLeft, above}, new int[] {toRight, above}, new int[] {center, below},
            new int[] {toLeft, below}, new int[] {toRight, below}, new int[] {(int) Math.ceil(x + gap), middle}, new int[] {(int) Math.floor(x - gap - w), middle}));
        List<ScreenRectangle> taken = new ArrayList<>(areas.taken);
        if (legend != null) taken.add(legend);
        // the marker itself: a place pushed back onto the screen could cover it
        int size = (int) Math.ceil(gap * 2) - 2;
        taken.add(new ScreenRectangle((int) Math.round(x - size / 2.0), (int) Math.round(y - size / 2.0), size, size));
        for (int top : new int[] {above, below}) for (ScreenRectangle other : taken) {
            for (int left : new int[] {other.right() + SCREEN_EDGE, other.left() - SCREEN_EDGE - w}) if (left >= toLeft && left <= toRight) places.add(new int[] {left, top});
        }
        ScreenRectangle best = null;
        long least = Long.MAX_VALUE;
        for (int[] place : places) {
            ScreenRectangle box = new ScreenRectangle(clamp(place[0], areas.width - w), clamp(place[1], areas.height - h), w, h);
            long covered = 0;
            for (ScreenRectangle other : taken) {
                ScreenRectangle both = box.intersection(other);
                if (both != null) covered += (long) both.width() * both.height();
            }
            if (covered == 0) return box;
            if (covered < least) {
                least = covered;
                best = box;
            }
        }
        return best;
    }

    private static int clamp(int value, int max) {
        return Math.max(SCREEN_EDGE, Math.min(value, max - SCREEN_EDGE));
    }
}
