package com.drehverschluss.journeyscope.client;

import com.drehverschluss.journeyscope.platform.Services;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;

/** Names for structures and mods. Few structures have a translation, the others get a name made of their id. */
public final class StructureNames {
    /** Words for a building or place. In an id they often come first ("village_plains"), in a name they belong to the end. */
    private static final Set<String> PLACES = Set.of("village", "villages", "outpost", "mineshaft", "mines", "mansion", "manor", "temple", "temples", "pyramid", "monument",
        "monolith", "fortress", "stronghold", "citadel", "castle", "shipwreck", "wreck", "wreckage", "ship", "tower", "towers", "turret", "shrine", "sanctuary", "ruin", "ruins",
        "remnant", "rubble", "igloo", "hut", "huts", "house", "cabin", "lodge", "tavern", "inn", "camp", "campsite", "colony", "dungeon", "catacombs", "crypt", "tomb", "arena",
        "city", "graveyard", "yard", "garden", "farm", "market", "church", "cathedral", "library", "bridge", "archway", "beacon", "lighthouse", "well", "lake", "megalake",
        "pond", "pool", "cart", "statue", "fungus", "mill", "windmill");
    /** A structure pack puts this in front of all its ruins, whatever comes after it. */
    private static final String REMNANT = "remnant";
    /** Say nothing without the number behind them. */
    private static final Set<String> COUNTERS = Set.of("tier", "type", "var", "variant");
    private static final Set<String> SMALL_WORDS = Set.of("and", "in", "of", "on", "the", "with");

    private StructureNames() {}

    /** Our own translation, the one of another mod, or a name made of the id. */
    public static String name(ResourceLocation id) {
        String key = "structure." + id.getNamespace() + "." + id.getPath(), dotted = key.replace('/', '.');
        if (I18n.exists("journeyscope." + dotted)) return I18n.get("journeyscope." + dotted);
        String made = fromPath(id.getPath());
        // both ways of writing a key are common
        for (String other : new String[] {key, dotted}) {
            if (!I18n.exists(other)) continue;
            String name = tidy(I18n.get(other));
            // some are only the words of the id, in the order of the id
            return name.equalsIgnoreCase(words(lastPart(id.getPath()))) ? made : name;
        }
        return made;
    }

    /** The mod (or datapack) a structure comes from. */
    public static String source(ResourceLocation id) {
        String name = Services.PLATFORM.getModName(id.getNamespace());
        return name != null ? name : words(id.getNamespace());
    }

    /** "small_dungeon" becomes "Small Dungeon". */
    static String words(String id) {
        List<String> words = split(id);
        return words.isEmpty() ? id : join(words);
    }

    /** "exclusives/village_wooded_badlands_2" becomes "Wooded Badlands Village". */
    static String fromPath(String path) {
        List<String> words = split(lastPart(path));
        if (words.isEmpty()) return path;
        boolean numbered = false;
        while (words.size() > 1 && words.getLast().chars().allMatch(Character::isDigit)) {
            words.removeLast();
            numbered = true;
        }
        if (numbered && words.size() > 1 && COUNTERS.contains(words.getLast())) words.removeLast();
        if (words.size() > 2 && words.getFirst().equals(words.getLast())) words.removeFirst();
        return join(placeLast(words));
    }

    /** Moves everything after the last word for a place to the front. */
    private static List<String> placeLast(List<String> words) {
        if (words.stream().anyMatch(SMALL_WORDS::contains)) return words;
        int end = 0;
        if (words.getFirst().equals(REMNANT)) end = 1;
        else for (int i = 0; i < words.size(); i++) if (PLACES.contains(words.get(i))) end = i + 1;
        List<String> sorted = new ArrayList<>(words.subList(end, words.size()));
        sorted.addAll(words.subList(0, end));
        return sorted;
    }

    /** "jungle Tree Village(Large)" becomes "Jungle Tree Village (Large)". */
    private static String tidy(String name) {
        String text = name.trim().replaceAll("(?<=\\S)\\((?=\\S)", " (").replaceAll("\\s+", " ");
        return text.isEmpty() ? name : capital(text);
    }

    private static String lastPart(String path) {
        return path.substring(path.lastIndexOf('/') + 1);
    }

    private static List<String> split(String id) {
        List<String> words = new ArrayList<>();
        for (String word : id.split("[_/.\\-]+")) if (!word.isEmpty()) words.add(word);
        return words;
    }

    private static String join(List<String> words) {
        StringBuilder text = new StringBuilder();
        for (String word : words) {
            if (!text.isEmpty()) text.append(' ');
            text.append(!text.isEmpty() && SMALL_WORDS.contains(word) ? word : capital(word));
        }
        return text.toString();
    }

    private static String capital(String word) {
        return word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1);
    }
}
