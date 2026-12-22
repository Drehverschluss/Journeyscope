package com.drehverschluss.journeyscope.config;

import com.drehverschluss.journeyscope.Constants;
import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.toml.TomlParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * {@code journeyscope-startup.toml}. The switch decides about items, recipes and the accessory slot. A server config would be too
 * late for all of them, a common config still for the items.
 */
public final class StartupConfig {
    public static final String FILE = Constants.MOD_ID + "-startup.toml";
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue SCANNERS;
    public static final ModConfigSpec.BooleanValue KEEP_SCANNER_ITEMS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("Extras that are not needed for the map. All of them are off by default.").push("extraRpgFeatures");
        SCANNERS = builder
            .comment("Scanners: players only discover structures with a structure scanner and only measure mob levels with a danger scanner,",
                "in a hand or in an accessory slot (Curios). What they already know stays on the map. Adds recipes, a slot and creative menu entries.",
                "In multiplayer the file on the server counts. While this is on, every player needs Journeyscope to join.",
                "Restart the server or the game after changing this file. If you turn it on in the game settings, /reload is enough in singleplayer.",
                "Before you turn it off, take the scanners out of the accessory slots, and then reopen the world or restart: with Accessories,",
                "items in a slot that no longer exists are lost.",
                "What each scanner can do is in the scanner sections of journeyscope-server.toml.")
            .define("scanners", false);
        KEEP_SCANNER_ITEMS = builder
            .comment("Only for dedicated servers: keep the scanner items registered while the scanners are off, so none of them get lost.",
                "The server turns this on by itself as soon as the scanners are on, and also if it finds this file damaged.",
                "As long as it is on, every player needs Journeyscope to join.",
                "If you turn it off together with the scanners, players can join without Journeyscope again, but all scanners in the world are lost.")
            .define("keepScannerItems", false);
        builder.pop();
        SPEC = builder.build();
    }

    private StartupConfig() {}

    /**
     * Is the file there, but one of the two values cannot be read? NeoForge then replaces them with the defaults, also in an empty or
     * cut off file. So this has to be asked before the config is registered.
     */
    public static boolean isDamaged() {
        Path file = FMLPaths.CONFIGDIR.get().resolve(FILE);
        if (!Files.exists(file)) return false;
        try (Reader reader = Files.newBufferedReader(file)) {
            Config config = new TomlParser().parse(reader);
            return !(config.get(SCANNERS.getPath()) instanceof Boolean && config.get(KEEP_SCANNER_ITEMS.getPath()) instanceof Boolean);
        } catch (IOException | RuntimeException e) {
            return true;
        }
    }

    /**
     * For a dedicated server: are the items registered? An item the client does not know ends the connection, so they are only there
     * once a server has used them.
     *
     * @param damaged see {@link #isDamaged}. Nobody knows then whether there are scanners in the world, and without the items they
     *                would be lost
     */
    public static boolean needsScannerItems(boolean damaged) {
        if (damaged) Constants.LOG.warn("{} was damaged and is back to its defaults. The scanner items stay registered, so that none get lost.", FILE);
        if ((damaged || SCANNERS.get()) && !KEEP_SCANNER_ITEMS.get()) {
            KEEP_SCANNER_ITEMS.set(true);
            KEEP_SCANNER_ITEMS.save();
        }
        return KEEP_SCANNER_ITEMS.get();
    }
}
