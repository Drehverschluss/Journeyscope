package com.drehverschluss.journeyscope.client;

import com.drehverschluss.journeyscope.platform.Services;
import java.util.Locale;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;

/** Names for structures and mods. Few structures have a translation, the others get a name made of their id. */
public final class StructureNames {
    private StructureNames() {}

    public static String name(ResourceLocation id) {
        String key = "structure." + id.getNamespace() + "." + id.getPath().replace('/', '.');
        if (I18n.exists("journeyscope." + key)) return I18n.get("journeyscope." + key);
        if (I18n.exists(key)) return I18n.get(key);
        String last = id.getPath().substring(id.getPath().lastIndexOf('/') + 1);
        String plain = last.replaceFirst("[_.\\-]+\\d+$", "");
        return words(plain.isEmpty() ? last : plain);
    }

    /** The mod (or datapack) a structure comes from. */
    public static String source(ResourceLocation id) {
        String name = Services.PLATFORM.getModName(id.getNamespace());
        return name != null ? name : words(id.getNamespace());
    }

    /** "small_dungeon" becomes "Small Dungeon". */
    static String words(String id) {
        StringBuilder text = new StringBuilder();
        for (String word : id.split("[_/.\\-]+")) {
            if (word.isEmpty()) continue;
            if (!text.isEmpty()) text.append(' ');
            text.append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
        }
        return text.isEmpty() ? id : text.toString();
    }
}
