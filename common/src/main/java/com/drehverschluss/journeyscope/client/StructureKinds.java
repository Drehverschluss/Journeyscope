package com.drehverschluss.journeyscope.client;

import com.drehverschluss.journeyscope.Constants;
import com.drehverschluss.journeyscope.data.StructureEntry;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.GsonHelper;

/**
 * Which kind a structure is and which icon a kind has, from {@code assets/journeyscope/structure_kinds.json}. The files of all
 * resource packs are merged: words are added ({@code "replace": true} in a kind drops the ones from below), icons and single
 * structures are overwritten.
 */
public final class StructureKinds implements ResourceManagerReloadListener {
    private static final ResourceLocation FILE = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "structure_kinds.json");
    /** Drawn if an icon does not exist, for example after an update of JourneyMap. */
    public static final ResourceLocation FALLBACK_ICON = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/map/fallback.png");

    private static final Map<StructureKind, Set<String>> WORDS = new EnumMap<>(StructureKind.class);
    private static final Map<StructureKind, ResourceLocation> ICONS = new EnumMap<>(StructureKind.class);
    private static final Map<ResourceLocation, StructureKind> SINGLE = new HashMap<>();
    /** Results of the word search, OTHER included. */
    private static final Map<ResourceLocation, StructureKind> CACHE = new HashMap<>();
    private static int generation;

    /** Changes whenever the resources were loaded again. */
    public static int generation() {
        return generation;
    }

    /** Structures without a matching word count as dungeons if Dungeon Difficulty gives them a level. */
    public static StructureKind of(StructureEntry entry) {
        StructureKind kind = of(entry.key().id());
        return kind == StructureKind.OTHER && !SINGLE.containsKey(entry.key().id()) && StructureText.tier(entry) > 0 ? StructureKind.DUNGEONS : kind;
    }

    /** By the id alone. */
    public static StructureKind of(ResourceLocation id) {
        StructureKind single = SINGLE.get(id);
        return single != null ? single : CACHE.computeIfAbsent(id, StructureKinds::byWords);
    }

    public static ResourceLocation icon(StructureKind kind) {
        return ICONS.getOrDefault(kind, FALLBACK_ICON);
    }

    private static StructureKind byWords(ResourceLocation id) {
        String[] words = id.getPath().split("[_/.\\-]+");
        for (StructureKind kind : StructureKind.MATCH_ORDER) {
            Set<String> known = WORDS.getOrDefault(kind, Set.of());
            for (String word : words) if (known.contains(word)) return kind;
        }
        return StructureKind.OTHER;
    }

    @Override
    public void onResourceManagerReload(ResourceManager manager) {
        WORDS.clear();
        ICONS.clear();
        SINGLE.clear();
        CACHE.clear();
        for (Resource resource : manager.getResourceStack(FILE)) {
            try (Reader reader = resource.openAsReader()) {
                read(JsonParser.parseReader(reader).getAsJsonObject());
            } catch (Exception e) {
                Constants.LOG.error("Cannot read {} from {}: {}", FILE, resource.sourcePackId(), e.toString());
            }
        }
        ICONS.values().removeIf(icon -> {
            if (manager.getResource(icon).isPresent()) return false;
            Constants.LOG.warn("Map icon {} does not exist, using a simple one", icon);
            return true;
        });
        generation++;
    }

    private static void read(JsonObject file) {
        JsonObject kinds = GsonHelper.getAsJsonObject(file, "kinds", new JsonObject());
        for (StructureKind kind : StructureKind.values()) {
            if (!kinds.has(kind.id)) continue;
            JsonObject rule = GsonHelper.getAsJsonObject(kinds, kind.id);
            if (rule.has("icon")) ICONS.put(kind, ResourceLocation.parse(GsonHelper.getAsString(rule, "icon")));
            Set<String> words = WORDS.computeIfAbsent(kind, k -> new HashSet<>());
            if (GsonHelper.getAsBoolean(rule, "replace", false)) words.clear();
            if (rule.has("words")) for (JsonElement word : GsonHelper.getAsJsonArray(rule, "words")) words.add(word.getAsString());
        }
        for (Map.Entry<String, JsonElement> single : GsonHelper.getAsJsonObject(file, "structures", new JsonObject()).entrySet()) {
            StructureKind kind = byId(single.getValue().getAsString());
            ResourceLocation id = ResourceLocation.tryParse(single.getKey());
            if (kind == null || id == null) Constants.LOG.warn("{}: ignoring \"{}\": {}", FILE, single.getKey(), single.getValue());
            else SINGLE.put(id, kind);
        }
    }

    private static StructureKind byId(String id) {
        for (StructureKind kind : StructureKind.values()) if (kind.id.equals(id)) return kind;
        return null;
    }
}
