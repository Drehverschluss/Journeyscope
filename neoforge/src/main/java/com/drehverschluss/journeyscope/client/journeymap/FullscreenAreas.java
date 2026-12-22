package com.drehverschluss.journeyscope.client.journeymap;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import journeymap.api.v2.client.fullscreen.IFullscreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;

/**
 * Where JourneyMap has its buttons and texts on the fullscreen map, in GUI pixels. The buttons are ordinary widgets of the screen.
 * The texts are drawn directly, so their places are measured ones (JourneyMap 6.0.11, font scale 1).
 */
final class FullscreenAreas {
    /** The frame of a toolbar around its buttons. */
    private static final int FRAME = 7;
    // window pixels: JourneyMap's texts ignore the GUI scale
    private static final int KEYS_MARGINS = 56, KEYS_HEIGHT = 278, LINE_WIDTH = 520, LINE_HEIGHT = 16;
    /** Largest gap between a toolbar button and the text line next to it, depends on the theme. */
    private static final int LINE_GAP = 11;

    final int width, height;
    /** What a text of ours should not cover. */
    final List<ScreenRectangle> taken = new ArrayList<>();
    /** Free part of the left edge between the toolbar and the theme button. */
    final int leftTop, leftBottom;
    /** Free height next to the left toolbar. */
    final int innerTop, innerBottom;
    final int leftToolbarEnd;

    FullscreenAreas(IFullscreen fullscreen, GuiGraphics graphics) {
        width = graphics.guiWidth();
        height = graphics.guiHeight();
        double gui = Minecraft.getInstance().getWindow().getGuiScale();
        int top = 0, bottom = height, toolbarTop = 0, toolbarEnd = 0, theme = height - 26;
        for (GuiEventListener child : fullscreen.getScreen().children()) {
            if (!(child instanceof AbstractWidget w) || !w.visible || w.getWidth() <= 0) continue;
            taken.add(new ScreenRectangle(w.getX() - FRAME, w.getY() - FRAME, w.getWidth() + 2 * FRAME, w.getHeight() + 2 * FRAME));
            boolean left = w.getX() < 30;
            if (left && w.getWidth() > 2 * w.getHeight()) theme = Math.min(theme, w.getY());
            else if (left) {
                toolbarTop = Math.max(toolbarTop, w.getBottom() + FRAME);
                toolbarEnd = Math.max(toolbarEnd, w.getRight() + FRAME);
            } else if (w.getRight() < width - 40) {
                if (w.getBottom() < height / 4) top = Math.max(top, w.getBottom());
                else if (w.getY() > height * 3 / 4) bottom = Math.min(bottom, w.getY());
            }
        }
        int line = (int) Math.ceil(LINE_WIDTH / gui), lineHeight = LINE_GAP + (int) Math.ceil(LINE_HEIGHT / gui);
        taken.add(new ScreenRectangle((width - line) / 2, top, line, lineHeight));
        taken.add(new ScreenRectangle((width - line) / 2, bottom - lineHeight, line, lineHeight));
        int keysWidth = (int) Math.ceil((KEYS_MARGINS + keyTexts()) / gui), keysHeight = (int) Math.ceil(KEYS_HEIGHT / gui);
        taken.add(new ScreenRectangle(width - keysWidth, height - keysHeight, keysWidth, keysHeight));
        leftTop = toolbarTop;
        leftBottom = theme - 15;
        leftToolbarEnd = toolbarEnd;
        innerTop = top + FRAME;
        innerBottom = Math.min(leftBottom, bottom - FRAME);
    }

    /** Both columns of the key list: it has a line for each of JourneyMap's keys, and its width depends on the language. */
    private static int keyTexts() {
        Minecraft mc = Minecraft.getInstance();
        int key = 0, text = 0;
        for (KeyMapping mapping : mc.options.keyMappings) {
            if (!mapping.getName().startsWith("key.journeymap.")) continue;
            key = Math.max(key, mc.font.width(mapping.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT)));
            text = Math.max(text, mc.font.width(Component.translatable(mapping.getName())));
        }
        return key + text;
    }
}
