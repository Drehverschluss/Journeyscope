package com.drehverschluss.journeyscope.client;

import com.drehverschluss.journeyscope.Constants;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.client.Minecraft;

/** What the player has switched on and off directly on the map. Kept in {@code config/journeyscope-map.json}, for all worlds. */
public final class MapState {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static MapState instance;

    public boolean showStructures = true;
    public boolean showDone = true;
    /** The mob levels of the area, on both maps. A setting can keep them off the minimap. */
    public boolean showLevels;
    public boolean legendCollapsed;
    /** Where the legend has no room of its own it starts collapsed; opened anyway. */
    public boolean legendOpenWithoutRoom;
    private Set<String> hiddenKinds = new TreeSet<>();

    private MapState() {}

    public static MapState get() {
        if (instance == null) instance = load();
        return instance;
    }

    public boolean isHidden(StructureKind kind) {
        return hiddenKinds.contains(kind.id);
    }

    public void toggle(StructureKind kind) {
        if (!hiddenKinds.remove(kind.id)) hiddenKinds.add(kind.id);
        save();
    }

    private static Path file() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("journeyscope-map.json");
    }

    private static MapState load() {
        if (Files.exists(file())) {
            try (Reader reader = Files.newBufferedReader(file())) {
                MapState state = GSON.fromJson(reader, MapState.class);
                if (state != null) {
                    if (state.hiddenKinds == null) state.hiddenKinds = new TreeSet<>();
                    return state;
                }
            } catch (Exception e) {
                Constants.LOG.warn("Cannot read {}, using the defaults: {}", file(), e.toString());
            }
        }
        return new MapState();
    }

    public void save() {
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(this));
        } catch (Exception e) {
            Constants.LOG.warn("Cannot write {}, the switches of the map are only kept until the game closes: {}", file(), e.toString());
        }
    }
}
