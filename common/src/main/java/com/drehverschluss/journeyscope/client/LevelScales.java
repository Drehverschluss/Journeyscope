package com.drehverschluss.journeyscope.client;

import com.drehverschluss.journeyscope.Constants;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;

/**
 * The color scale of the mob levels for each dimension, from {@code assets/journeyscope/level_scales.json}. The files of all resource
 * packs are merged, a higher pack overwrites single dimensions.
 */
public final class LevelScales implements ResourceManagerReloadListener {
    private static final ResourceLocation FILE = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "level_scales.json");
    private static final LevelScale FALLBACK = new LevelScale(1, 40);

    private static final Map<ResourceLocation, LevelScale> DIMENSIONS = new HashMap<>();
    private static LevelScale standard = FALLBACK;
    private static int generation;

    /** Changes whenever the resources were loaded again. */
    public static int generation() {
        return generation;
    }

    public static LevelScale of(@Nullable ResourceLocation dimension) {
        return DIMENSIONS.getOrDefault(dimension, standard);
    }

    @Override
    public void onResourceManagerReload(ResourceManager manager) {
        DIMENSIONS.clear();
        standard = FALLBACK;
        for (Resource resource : manager.getResourceStack(FILE)) {
            try (Reader reader = resource.openAsReader()) {
                read(JsonParser.parseReader(reader).getAsJsonObject());
            } catch (Exception e) {
                Constants.LOG.error("Cannot read {} from {}, ignoring this file: {}", FILE, resource.sourcePackId(), e.toString());
            }
        }
        generation++;
    }

    private static void read(JsonObject file) {
        if (file.has("default")) standard = scale("default", file.get("default"), standard);
        for (Map.Entry<String, JsonElement> entry : GsonHelper.getAsJsonObject(file, "dimensions", new JsonObject()).entrySet()) {
            ResourceLocation id = ResourceLocation.tryParse(entry.getKey());
            LevelScale scale = scale(entry.getKey(), entry.getValue(), null);
            if (id == null) Constants.LOG.warn("{}: ignoring \"{}\", it is not a dimension", FILE, entry.getKey());
            else if (scale != null) DIMENSIONS.put(id, scale);
        }
    }

    /** One wrong entry must not take the others down. */
    @Nullable
    private static LevelScale scale(String name, JsonElement json, @Nullable LevelScale otherwise) {
        try {
            JsonObject object = GsonHelper.convertToJsonObject(json, name);
            return new LevelScale(GsonHelper.getAsInt(object, "min"), GsonHelper.getAsInt(object, "max"));
        } catch (RuntimeException e) {
            Constants.LOG.warn("{}: ignoring \"{}\": {}", FILE, name, e.getMessage());
            return otherwise;
        }
    }
}
