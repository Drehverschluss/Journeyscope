package com.drehverschluss.journeyscope.client.journeymap;

import com.drehverschluss.journeyscope.Constants;
import com.drehverschluss.journeyscope.client.LevelStyle;
import java.util.Locale;
import journeymap.api.v2.client.option.BooleanOption;
import journeymap.api.v2.client.option.EnumOption;
import journeymap.api.v2.client.option.FloatOption;
import journeymap.api.v2.client.option.IntegerOption;
import journeymap.api.v2.client.option.KeyedEnum;
import journeymap.api.v2.client.option.OptionCategory;
import journeymap.api.v2.common.event.ClientEventRegistry;

/**
 * Our settings in JourneyMap's "Addon Options". The API package for them is marked for removal, but only its options show up in that menu
 * (JourneyMap 6.0.11). Nothing outside of {@link Handles} touches it; if it is gone one day, the defaults apply.
 */
@SuppressWarnings("removal")
final class MapOptions {
    record Values(float markerSize, float hoverSize, int farMarkers, boolean minimapMarkers, boolean legend, LevelStyle levelStyle, float levelOpacity, boolean minimapLevels) {}

    private static final Values DEFAULTS = new Values(1, 1, 0, true, true, LevelStyle.DEFAULT, 0.5f, true);
    private static final float MIN = 0.5f, MAX = 3, STEP = 0.25f;
    /** Zoom steps. With the most there are markers even as far out as JourneyMap goes (zoom 2). */
    private static final int MAX_FAR_MARKERS = 7;
    /** Percent. */
    private static final int MIN_OPACITY = 10, MAX_OPACITY = 100;
    private static boolean available;

    private MapOptions() {}

    static void register() {
        attempt(Handles::subscribe);
    }

    /** The current settings. JourneyMap saves them and changes them at any time. */
    static Values read() {
        if (!available) return DEFAULTS;
        try {
            return Handles.read();
        } catch (NullPointerException e) {
            return DEFAULTS; // JourneyMap connects the options to its file some time after they were created
        } catch (RuntimeException | LinkageError e) {
            failed(e);
            return DEFAULTS;
        }
    }

    private static void attempt(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException | LinkageError e) {
            failed(e);
        }
    }

    private static void failed(Throwable error) {
        available = false;
        Constants.LOG.warn("No settings in JourneyMap's addon options, using the defaults: {}", error.toString());
    }

    /** The slider does not snap to its steps. */
    private static float round(float value) {
        return Math.clamp(Math.round(value / STEP) * STEP, MIN, MAX);
    }

    private static final class Handles {
        /** {@link LevelStyle} for JourneyMap, in the order of the list in its menu. It saves the names. */
        private enum StyleOption implements KeyedEnum {
            SMOOTH_LINES(LevelStyle.SMOOTH_LINES), SMOOTH(LevelStyle.SMOOTH), CHUNK_LINES(LevelStyle.CHUNK_LINES);

            private final LevelStyle style;

            StyleOption(LevelStyle style) {
                this.style = style;
            }

            @Override
            public String getKey() {
                return "journeyscope.options.levelStyle." + name().toLowerCase(Locale.ROOT);
            }
        }

        private static FloatOption markerSize, hoverSize;
        private static EnumOption<StyleOption> levelStyle;
        private static IntegerOption farMarkers, levelOpacity;
        private static BooleanOption minimapMarkers, legend, minimapLevels;

        /** The event comes again with every world, but only the options created first are connected to the file. */
        static void subscribe() {
            ClientEventRegistry.OPTIONS_REGISTRY_EVENT.subscribe(Constants.MOD_ID, event -> attempt(() -> {
                if (markerSize != null) return;
                OptionCategory category = new OptionCategory(Constants.MOD_ID, "journeyscope.options", "journeyscope.options.tooltip");
                FloatOption size = new FloatOption(category, "markerSize", "journeyscope.options.markerSize", DEFAULTS.markerSize, MIN, MAX, STEP, 2);
                hoverSize = new FloatOption(category, "hoverSize", "journeyscope.options.hoverSize", DEFAULTS.hoverSize, MIN, MAX, STEP, 2);
                farMarkers = new IntegerOption(category, "farMarkers", "journeyscope.options.farMarkers", DEFAULTS.farMarkers, 0, MAX_FAR_MARKERS);
                minimapMarkers = new BooleanOption(category, "minimapMarkers", "journeyscope.options.minimapMarkers", DEFAULTS.minimapMarkers);
                legend = new BooleanOption(category, "legend", "journeyscope.options.legend", DEFAULTS.legend);
                levelStyle = new EnumOption<>(category, "levelStyle", "journeyscope.options.levelStyle", StyleOption.SMOOTH_LINES);
                levelOpacity = new IntegerOption(category, "levelOpacity", "journeyscope.options.levelOpacity", Math.round(DEFAULTS.levelOpacity * 100), MIN_OPACITY, MAX_OPACITY);
                minimapLevels = new BooleanOption(category, "minimapLevels", "journeyscope.options.minimapLevels", DEFAULTS.minimapLevels);
                size.setSortOrder(1);
                hoverSize.setSortOrder(2);
                farMarkers.setSortOrder(3);
                minimapMarkers.setSortOrder(4);
                legend.setSortOrder(5);
                levelStyle.setSortOrder(6);
                levelOpacity.setSortOrder(7);
                minimapLevels.setSortOrder(8);
                markerSize = size;
                available = true;
            }));
        }

        static Values read() {
            return new Values(round(markerSize.get()), round(hoverSize.get()), Math.clamp(farMarkers.get(), 0, MAX_FAR_MARKERS), minimapMarkers.get(), legend.get(), levelStyle.get().style,
                Math.clamp(levelOpacity.get(), MIN_OPACITY, MAX_OPACITY) / 100f, minimapLevels.get());
        }
    }
}
