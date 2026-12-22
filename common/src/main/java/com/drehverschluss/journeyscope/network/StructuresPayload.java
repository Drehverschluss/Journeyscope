package com.drehverschluss.journeyscope.network;

import com.drehverschluss.journeyscope.data.StructureEntry;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Server to client: new or changed structures. */
public record StructuresPayload(ResourceKey<Level> dimension, List<StructureEntry> entries) implements CustomPacketPayload {
    public static final int MAX_ENTRIES = 64;
    public static final Type<StructuresPayload> TYPE = Codecs.type("structures");
    public static final StreamCodec<ByteBuf, StructuresPayload> CODEC = StreamCodec.composite(
        Codecs.DIMENSION, StructuresPayload::dimension,
        Codecs.ENTRY.apply(ByteBufCodecs.list(MAX_ENTRIES)), StructuresPayload::entries,
        StructuresPayload::new);

    public StructuresPayload {
        entries = List.copyOf(entries);
    }

    @Override
    public Type<StructuresPayload> type() {
        return TYPE;
    }
}
