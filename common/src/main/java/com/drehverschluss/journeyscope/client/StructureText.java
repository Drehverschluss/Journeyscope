package com.drehverschluss.journeyscope.client;

import com.drehverschluss.journeyscope.data.MobLevel;
import com.drehverschluss.journeyscope.data.StructureEntry;
import com.drehverschluss.journeyscope.data.Zone;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jetbrains.annotations.Nullable;

/** What the map says about a structure, and the colors of the tiers. */
public final class StructureText {
    /** Tier 1 to 5, everything above looks like 5. */
    private static final int[] TIER_COLORS = {0x5DFF5D, 0xFFFF5D, 0xFFAA22, 0xFF5A5A, 0xFF66FF};
    public static final int TIERS = TIER_COLORS.length;
    private static final int NO_TIER = 0xDDDDDD, GRAY = 0xAAAAAA, SOURCE = 0x5C7CFF, DONE = 0x5DFF5D;
    // blocks between structure and terrain, with some play because the terrain is only measured next to the structure
    private static final int BELOW = 5, ABOVE = 16, DEEP = 20;

    private StructureText() {}

    /** Level of the difficulty zone, 0 if there is none or if it is not known. */
    public static int tier(StructureEntry entry) {
        return entry.zone().isPresent() ? entry.zone().level() : 0;
    }

    public static int color(int tier) {
        return tier < 1 ? NO_TIER : TIER_COLORS[Math.min(tier, TIERS) - 1];
    }

    /** The lines of the hover text. Lines without any information are left out. */
    public static List<Component> lines(StructureEntry entry) {
        List<Component> lines = new ArrayList<>();
        MutableComponent name = Component.literal(StructureNames.name(entry.key().id())).withColor(color(tier(entry)));
        if (entry.done()) name.append(Component.literal(" - ").append(Component.translatable("journeyscope.map.done")).withColor(DONE));
        lines.add(name);

        Place place = place(entry);
        String zone = zone(entry.zone());
        if (zone != null) lines.add(place.brief == null ? Component.literal(zone) : Component.literal(zone + " - ").append(place.brief));
        Component level = level(entry);
        if (level != null) lines.add(level);
        // "at the surface" is all there is to say, not twice
        if (place.detail != null) lines.add(place.detail.withColor(GRAY));
        else if (zone == null && place.brief != null) lines.add(place.brief.withColor(GRAY));
        lines.add(Component.literal(StructureNames.source(entry.key().id())).withColor(SOURCE));
        return lines;
    }

    private record Place(@Nullable MutableComponent brief, @Nullable MutableComponent detail) {}

    private static Place place(StructureEntry entry) {
        if (entry.terrainY().isEmpty()) return new Place(null, text("height", entry.minY(), entry.maxY()));
        int terrain = entry.terrainY().getAsInt();
        if (terrain - entry.maxY() >= BELOW) return new Place(text("underground"), text("below", terrain - entry.maxY()));
        if (entry.minY() - terrain >= ABOVE) return new Place(text("sky"), text("above", entry.minY() - terrain));
        return new Place(text("surface"), terrain - entry.minY() >= DEEP ? text("deep", terrain - entry.minY()) : null);
    }

    private static MutableComponent text(String key, Object... args) {
        return Component.translatable("journeyscope.map.place." + key, args);
    }

    /** Null if there is no zone. */
    @Nullable
    private static String zone(Zone zone) {
        return switch (zone.state()) {
            case NONE -> null;
            case UNKNOWN -> I18n.get("journeyscope.map.zone.unknown");
            case PRESENT -> I18n.exists(zone.key()) ? clean(I18n.get(zone.key(), zone.level()))
                : StructureNames.words(zone.key().substring(zone.key().lastIndexOf('.') + 1)) + (zone.level() > 0 ? " " + zone.level() : "");
        };
    }

    /** Dungeon Difficulty puts symbols of its own font and spare spaces into the names. */
    static String clean(String text) {
        StringBuilder out = new StringBuilder();
        text.replaceAll("§.", "").codePoints().filter(c -> switch (Character.getType(c)) {
            case Character.UNASSIGNED, Character.PRIVATE_USE, Character.SURROGATE, Character.CONTROL, Character.FORMAT, Character.OTHER_SYMBOL -> false;
            default -> true;
        }).forEach(out::appendCodePoint);
        return out.toString().replaceAll("\\s+", " ").trim();
    }

    /** Null if there are no mob levels. */
    @Nullable
    private static Component level(StructureEntry entry) {
        int a = entry.topLevel(), b = entry.bottomLevel();
        boolean unknown = !MobLevel.isKnown(a) || !MobLevel.isKnown(b);
        if (!unknown && !MobLevel.isPresent(a) && !MobLevel.isPresent(b)) return null;
        String value;
        if (!MobLevel.isPresent(a) && !MobLevel.isPresent(b)) value = "?";
        else if (!MobLevel.isPresent(a) || !MobLevel.isPresent(b)) value = Math.max(a, b) + (unknown ? " - ?" : "");
        else value = a == b ? String.valueOf(a) : Math.min(a, b) + " - " + Math.max(a, b);
        return Component.translatable("journeyscope.map.level", value);
    }
}
