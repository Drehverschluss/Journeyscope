package com.drehverschluss.journeyscope.config;

import com.drehverschluss.journeyscope.scanner.LevelReach;
import com.drehverschluss.journeyscope.scanner.StructureReach;
import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/** {@code journeyscope-server.toml}. */
public final class ServerConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue DISCOVERY_RANGE;
    public static final ModConfigSpec.BooleanValue AREA_LEVELS;
    public static final ModConfigSpec.IntValue AREA_RADIUS;
    public static final ModConfigSpec.IntValue CAVE_RADIUS;
    /** By tier, starting with tier 1. */
    private static final List<StructureScanner> STRUCTURE_SCANNERS;
    private static final List<DangerScanner> DANGER_SCANNERS;

    private record StructureScanner(ModConfigSpec.IntValue range, ModConfigSpec.BooleanValue zone, ModConfigSpec.BooleanValue levels, ModConfigSpec.BooleanValue place) {}

    private record DangerScanner(ModConfigSpec.IntValue surfaceRadius, ModConfigSpec.IntValue caveRadius, ModConfigSpec.IntValue extraLayers) {}

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        DISCOVERY_RANGE = builder
            .comment("Distance in blocks at which a structure is discovered, measured in a straight line to its nearest part,",
                "also upwards and downwards. Only chunks that are already loaded are searched. Larger values cost more time.",
                "0 = the player really has to enter the structure, that is, stand inside one of its parts.")
            .defineInRange("discoveryRange", 64, 0, 128);
        AREA_LEVELS = builder
            .comment("Collect the mob level of the area around the players and send it to them, at the surface and in caves.",
                "Only used with Dynamic Difficulty.")
            .define("areaLevels", true);
        AREA_RADIUS = builder
            .comment("How far around a player the mob level of the area is collected, in chunks in every direction.",
                "0 = only the chunk the player is in. The view distance limits it further.")
            .defineInRange("areaRadius", 8, 0, 32);
        CAVE_RADIUS = builder
            .comment("The same below ground and in the Nether, in chunks in every direction. Only the layer the player is in is collected,",
                "16 blocks high. 0 = only the chunk the player is in. The view distance limits it further.")
            .defineInRange("caveRadius", 4, 0, 16);
        builder.comment("What the structure scanners can do. Only used if the scanners are turned on in journeyscope-startup.toml; then these values",
            "replace discoveryRange. Kind, name and height of a structure are always shown.").push("structureScanner");
        STRUCTURE_SCANNERS = List.of(
            structureScanner(builder, 1, 24, false, false, false),
            structureScanner(builder, 2, 48, true, false, false),
            structureScanner(builder, 3, 80, true, true, true),
            structureScanner(builder, 4, 128, true, true, true));
        builder.pop();
        builder.comment("What the danger scanners can do. Only used if the scanners are turned on in journeyscope-startup.toml; then these values",
            "replace areaRadius and caveRadius.").push("dangerScanner");
        DANGER_SCANNERS = List.of(
            dangerScanner(builder, 1, 2, -1, 0),
            dangerScanner(builder, 2, 4, -1, 0),
            dangerScanner(builder, 3, 8, 4, 0),
            dangerScanner(builder, 4, 12, 6, 1));
        builder.pop();
        SPEC = builder.build();
    }

    private static StructureScanner structureScanner(ModConfigSpec.Builder builder, int tier, int range, boolean zone, boolean levels, boolean place) {
        builder.push("tier" + tier);
        StructureScanner scanner = new StructureScanner(
            builder.comment("Distance in blocks at which a structure is discovered. 0 = only from inside.").defineInRange("range", range, 0, 128),
            builder.comment("Recognizes the zone and the tier of the dungeon (Dungeon Difficulty).").define("showsZone", zone),
            builder.comment("Recognizes the mob levels (Dynamic Difficulty).").define("showsLevels", levels),
            builder.comment("Recognizes how deep below or how high above the ground it is.").define("showsPlace", place));
        builder.pop();
        return scanner;
    }

    private static DangerScanner dangerScanner(ModConfigSpec.Builder builder, int tier, int surfaceRadius, int caveRadius, int extraLayers) {
        builder.push("tier" + tier);
        DangerScanner scanner = new DangerScanner(
            builder.comment("Radius at the surface in chunks. 0 = only the chunk the player is in, -1 = does not work there.")
                .defineInRange("surfaceRadius", surfaceRadius, -1, 32),
            builder.comment("Radius below ground and in the Nether in chunks. 0 = only the chunk the player is in, -1 = does not work there.")
                .defineInRange("undergroundRadius", caveRadius, -1, 16),
            builder.comment("How many layers above and below the player's own one are measured too, each one 16 blocks high.")
                .defineInRange("extraLayers", extraLayers, 0, 4));
        builder.pop();
        return scanner;
    }

    /** @param tier 1 to 4 */
    public static StructureReach structureScanner(int tier) {
        StructureScanner scanner = STRUCTURE_SCANNERS.get(tier - 1);
        return new StructureReach(get(scanner.range), get(scanner.zone), get(scanner.levels), get(scanner.place));
    }

    /** @param tier 1 to 4 */
    public static LevelReach dangerScanner(int tier) {
        DangerScanner scanner = DANGER_SCANNERS.get(tier - 1);
        return new LevelReach(get(scanner.surfaceRadius), get(scanner.caveRadius), get(scanner.extraLayers));
    }

    /** Tooltips can be asked for while no world is open, then there is no server config. */
    private static <T> T get(ModConfigSpec.ConfigValue<T> value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    private ServerConfig() {}
}
