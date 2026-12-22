package com.drehverschluss.journeyscope.client.journeymap;

import journeymap.api.v2.client.display.Context;
import journeymap.api.v2.client.fullscreen.IFullscreen;
import journeymap.api.v2.client.util.UIState;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Which part of the world a map shows. {@link UIState#blockBounds} is only right after zooming: it stays the same while the fullscreen
 * map is dragged or the player moves.
 */
final class VisibleArea {
    /** Larger than the minimap, in window pixels. */
    private static final int MINIMAP_SIZE = 512;

    private VisibleArea() {}

    /** @param map the fullscreen map, null as long as it was not open */
    static AABB of(Context.UI ui, UIState state, @Nullable IFullscreen map) {
        Minecraft mc = Minecraft.getInstance();
        if (ui == Context.UI.Minimap && mc.player != null) {
            return around(mc.player.getX(), mc.player.getZ(), Math.max(MINIMAP_SIZE / state.blockSize, state.blockBounds.getXsize()), Math.max(MINIMAP_SIZE / state.blockSize, state.blockBounds.getZsize()));
        }
        if (ui == Context.UI.Fullscreen && map != null) {
            return around(map.getCenterBlockX(true), map.getCenterBlockZ(true), mc.getWindow().getScreenWidth() / state.blockSize, mc.getWindow().getScreenHeight() / state.blockSize);
        }
        return state.blockBounds;
    }

    private static AABB around(double x, double z, double width, double height) {
        return new AABB(x - width / 2, 0, z - height / 2, x + width / 2, 0, z + height / 2);
    }
}
