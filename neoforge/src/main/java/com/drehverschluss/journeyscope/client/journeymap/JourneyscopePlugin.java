package com.drehverschluss.journeyscope.client.journeymap;

import com.drehverschluss.journeyscope.Constants;
import com.drehverschluss.journeyscope.client.ClientStore;
import com.drehverschluss.journeyscope.client.MapState;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;
import journeymap.api.v2.client.IClientAPI;
import journeymap.api.v2.client.IClientPlugin;
import journeymap.api.v2.client.event.FullscreenDisplayEvent;
import journeymap.api.v2.client.event.FullscreenMapEvent;
import journeymap.api.v2.client.event.FullscreenRenderEvent;
import journeymap.api.v2.client.event.MappingEvent;
import journeymap.api.v2.client.fullscreen.ThemeButtonDisplay;
import journeymap.api.v2.common.JourneyMapPlugin;
import journeymap.api.v2.common.event.ClientEventRegistry;
import journeymap.api.v2.common.event.FullscreenEventRegistry;
import journeymap.api.v2.common.event.impl.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Entry point for JourneyMap, which finds this class by its annotation. Connects its events with markers, mob levels, hover text and legend. */
@JourneyMapPlugin(apiVersion = "2.0.0")
public class JourneyscopePlugin implements IClientPlugin {
    /** Parts with an error that is in the log already. */
    private static final Set<String> REPORTED = new HashSet<>();

    private MarkerLayer markers;
    private LevelLayer levels;
    private Legend legend;
    /** The left button went down on the legend; dragging belongs to it until the next click. */
    private boolean pressedLegend;

    @Override
    public String getModId() {
        return Constants.MOD_ID;
    }

    @Override
    public void initialize(IClientAPI api) {
        markers = new MarkerLayer(api);
        levels = new LevelLayer(api);
        legend = new Legend(markers, levels);
        MapOptions.register();
        ClientStore.addListener(markers);
        ClientStore.addListener(levels);
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> {
            safely("tick", event, e -> markers.tick());
            safely("levels", event, e -> levels.tick());
        });

        NeoForge.EVENT_BUS.addListener(ScreenEvent.MouseButtonPressed.Post.class, event -> levels.mouseUsed());
        NeoForge.EVENT_BUS.addListener(ScreenEvent.MouseButtonReleased.Post.class, event -> levels.mouseUsed());
        NeoForge.EVENT_BUS.addListener(ScreenEvent.MouseDragged.Post.class, event -> levels.mouseUsed());

        // JourneyMap may lose overlays between two worlds, so everything is shown again whenever it starts mapping
        subscribe(ClientEventRegistry.MAPPING_EVENT, "mapping", event -> {
            if (event.getStage() == MappingEvent.Stage.MAPPING_STARTED) {
                Minecraft.getInstance().execute(markers::showAll);
                Minecraft.getInstance().execute(levels::showAll);
            }
        });
        subscribe(FullscreenEventRegistry.ADDON_BUTTON_DISPLAY_EVENT, "buttons", this::addButtons);
        subscribe(FullscreenEventRegistry.FULLSCREEN_RENDER_EVENT, "drawing", this::render);
        subscribe(FullscreenEventRegistry.FULLSCREEN_MAP_CLICK_EVENT, "click", this::click);
        subscribe(FullscreenEventRegistry.FULLSCREEN_MAP_DRAG_EVENT, "drag", event -> {
            if (pressedLegend && event.getStage() == FullscreenMapEvent.Stage.PRE) event.cancel();
        });
    }

    private static <E> void subscribe(Event<E> event, String what, Consumer<E> action) {
        event.subscribe(Constants.MOD_ID, e -> safely(what, e, action));
    }

    /** An error on our side must not take the map down. Reported once. */
    static <E> void safely(String what, E event, Consumer<E> action) {
        try {
            action.accept(event);
        } catch (RuntimeException | LinkageError e) {
            if (REPORTED.add(what)) Constants.LOG.error("A part of the map display failed ({}) and may be missing. The game goes on, further errors of this part are not reported", what, e);
        }
    }

    /** For problems that would come again with every marker or picture. */
    static void warnOnce(String what, String message, Object... values) {
        if (REPORTED.add(what)) Constants.LOG.warn(message, values);
    }

    private void addButtons(FullscreenDisplayEvent.AddonButtonDisplayEvent event) {
        ThemeButtonDisplay buttons = event.getThemeButtonDisplay();
        MapState state = MapState.get();
        buttons.addThemeToggleButton(I18n.get("journeyscope.map.button.structures"), icon("button_structures"), state.showStructures, button -> {
            button.toggle();
            state.showStructures = button.getToggled();
            state.save();
            markers.refresh();
        });
        buttons.addThemeToggleButton(I18n.get("journeyscope.map.button.done"), icon("button_done"), state.showDone, button -> {
            button.toggle();
            state.showDone = button.getToggled();
            state.save();
            markers.refresh();
        });
        if (!levels.hasLevels()) return; // none in this dimension
        buttons.addThemeToggleButton(I18n.get("journeyscope.map.button.levels"), icon("button_levels"), state.showLevels, button -> {
            button.toggle();
            state.showLevels = button.getToggled();
            state.save();
        });
    }

    private static ResourceLocation icon(String name) {
        return ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/gui/" + name + ".png");
    }

    private void render(FullscreenRenderEvent event) {
        markers.setMap(event.getFullscreen());
        levels.setMap(event.getFullscreen());
        FullscreenAreas areas = new FullscreenAreas(event.getFullscreen(), event.getGraphics());
        legend.render(event.getGraphics(), event.getFullscreen(), areas, event.getMouseX(), event.getMouseY());
        if (!legend.contains(event.getMouseX(), event.getMouseY())) HoverText.render(event, markers, areas, legend.area());
    }

    /** Unlike the render event, the click events count in window pixels. */
    private void click(FullscreenMapEvent.ClickEvent event) {
        if (event.getStage() != FullscreenMapEvent.Stage.PRE) return;
        double gui = Minecraft.getInstance().getWindow().getGuiScale();
        double x = event.getMouseX() / gui, y = event.getMouseY() / gui;
        pressedLegend = legend.contains(x, y);
        if (!pressedLegend) return;
        event.cancel();
        if (event.getButton() == 0) legend.click(x, y);
    }
}
