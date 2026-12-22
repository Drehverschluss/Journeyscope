package com.drehverschluss.journeyscope.client.journeymap;

import com.drehverschluss.journeyscope.client.MapState;
import com.drehverschluss.journeyscope.client.StructureKind;
import com.drehverschluss.journeyscope.client.StructureKinds;
import com.drehverschluss.journeyscope.client.StructureText;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * The legend at the lower left of the fullscreen map. A click on a line hides that kind of structure, a click on the title folds the
 * legend. It stays between JourneyMap's left toolbar and the theme button: in one column, or in two. If that is still too high, it
 * starts folded and opens next to the toolbar.
 */
final class Legend {
    private static final int LEFT = 8, PADDING = 5, HEAD = 16, LINE = 10, TEXT = 19, TIERS = 14, FOLDED = 17;
    private static final int HIDDEN = 0x808080;

    private final MarkerLayer markers;
    /** As drawn last, null while there is no legend. */
    @Nullable
    private ScreenRectangle area;
    private List<StructureKind> kinds = List.of();
    private int columns, rows, columnWidth;
    private boolean open, roomy;

    Legend(MarkerLayer markers) {
        this.markers = markers;
    }

    @Nullable
    ScreenRectangle area() {
        return area;
    }

    boolean contains(double x, double y) {
        return area != null && x >= area.left() && x < area.right() && y >= area.top() && y < area.bottom();
    }

    private void layout(Font font, FullscreenAreas areas) {
        kinds = List.copyOf(markers.kinds());
        MapState state = MapState.get();
        if (kinds.isEmpty() || !markers.options().legend() || !state.showStructures) {
            area = null;
            return;
        }
        columnWidth = TEXT + PADDING + kinds.stream().mapToInt(kind -> font.width(kind.title())).max().orElse(0);
        int room = areas.leftBottom - areas.leftTop;
        columns = room >= height(1) || kinds.size() < 2 ? 1 : 2;
        roomy = room >= height(columns);
        if (!roomy) columns = areas.innerBottom - areas.innerTop >= height(1) ? 1 : 2;
        rows = rows(columns);
        open = roomy ? !state.legendCollapsed : state.legendOpenWithoutRoom;
        int width = columns * columnWidth, height = open ? height(columns) : FOLDED;
        if (markers.hasTiers()) width = Math.max(width, 2 * PADDING + 21 * StructureText.TIERS);
        int left = open && !roomy ? areas.leftToolbarEnd + 2 : LEFT;
        area = new ScreenRectangle(left, (open && !roomy ? areas.innerBottom : areas.leftBottom) - height, width, height);
    }

    private int rows(int columns) {
        return (kinds.size() + columns - 1) / columns;
    }

    private int height(int columns) {
        return HEAD + rows(columns) * LINE + (markers.hasTiers() ? TIERS : 4);
    }

    /** Index of the line at a place inside the legend, -1 if there is none. */
    private int line(double x, double y) {
        double row = (y - area.top() - HEAD) / LINE;
        if (!open || row < 0 || row >= rows) return -1;
        int column = Math.min(columns - 1, (int) ((x - area.left()) / columnWidth));
        int index = column * rows + (int) row;
        return index < kinds.size() ? index : -1;
    }

    void click(double x, double y) {
        MapState state = MapState.get();
        if (y < area.top() + HEAD || !open) {
            if (roomy) state.legendCollapsed = open;
            else state.legendOpenWithoutRoom = !open;
            state.save();
            return;
        }
        int line = line(x, y);
        if (line < 0) return;
        state.toggle(kinds.get(line));
        markers.refresh();
    }

    void render(GuiGraphics g, FullscreenAreas areas, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        layout(font, areas);
        if (area == null) return;
        boolean over = contains(mouseX, mouseY);
        g.pose().pushPose();
        g.pose().translate(area.left(), area.top(), 0);
        g.fill(0, 0, area.width(), area.height(), HoverText.BOX);
        if (over && (!open || mouseY < area.top() + HEAD)) g.fill(2, 3, area.width() - 2, 15, 0x30FFFFFF);
        g.drawString(font, Component.translatable("journeyscope.map.legend"), PADDING, 5, 0xFFFFFF, true);
        if (open) {
            int hot = over ? line(mouseX, mouseY) : -1;
            for (int i = 0; i < kinds.size(); i++) row(g, font, kinds.get(i), i / rows * columnWidth, HEAD + i % rows * LINE, i == hot);
            if (markers.hasTiers()) tiers(g, font, HEAD + rows * LINE + 2);
        }
        g.pose().popPose();
    }

    private void row(GuiGraphics g, Font font, StructureKind kind, int x, int y, boolean hot) {
        boolean hidden = MapState.get().isHidden(kind);
        if (hot) g.fill(x + 2, y - 1, x + (columns == 1 ? area.width() : columnWidth) - 2, y + 9, 0x30FFFFFF);
        float shade = hidden ? (HIDDEN & 255) / 255f : 1;
        g.setColor(shade, shade, shade, 1);
        g.blit(StructureKinds.icon(kind), x + PADDING, y, 8, 8, 0, 0, 16, 16, 16, 16);
        g.setColor(1, 1, 1, 1);
        g.drawString(font, kind.title(), x + TEXT, y, hidden ? HIDDEN : 0xFFFFFF, true);
        if (hidden) g.fill(x + TEXT - 1, y + 3, x + TEXT + 1 + font.width(kind.title()), y + 4, 0xFF000000 | HIDDEN);
    }

    private static void tiers(GuiGraphics g, Font font, int y) {
        for (int tier = 1; tier <= StructureText.TIERS; tier++) {
            int x = PADDING + (tier - 1) * 21;
            g.fill(x, y, x + 8, y + 7, 0xFF000000 | StructureText.color(tier));
            g.drawString(font, tier == StructureText.TIERS ? tier + "+" : String.valueOf(tier), x + 11, y, 0xFFFFFF, true);
        }
    }
}
