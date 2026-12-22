package com.drehverschluss.journeyscope.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** {@code journeyscope-server.toml}. */
public final class ServerConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue DISCOVERY_RANGE;
    public static final ModConfigSpec.BooleanValue AREA_LEVELS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        DISCOVERY_RANGE = builder
            .comment("Distance in blocks at which a structure is discovered, measured in a straight line to its nearest part,",
                "also upwards and downwards. Only chunks that are already loaded are searched. Larger values cost more time.")
            .defineInRange("discoveryRange", 64, 16, 128);
        AREA_LEVELS = builder
            .comment("Collect the mob level of the area around the players and send it to them. Only used with Dynamic Difficulty.")
            .define("areaLevels", true);
        SPEC = builder.build();
    }

    private ServerConfig() {}
}
