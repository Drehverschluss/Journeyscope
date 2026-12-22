package com.drehverschluss.journeyscope.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** {@code journeyscope-server.toml}. */
public final class ServerConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue DISCOVERY_RANGE;
    public static final ModConfigSpec.BooleanValue AREA_LEVELS;
    public static final ModConfigSpec.IntValue AREA_RADIUS;
    public static final ModConfigSpec.IntValue CAVE_RADIUS;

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
        SPEC = builder.build();
    }

    private ServerConfig() {}
}
