package com.drehverschluss.journeyscope.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Server to client: forget everything, what follows belongs to this dimension. */
public record ResetPayload(ResourceKey<Level> dimension) implements CustomPacketPayload {
    public static final Type<ResetPayload> TYPE = Codecs.type("reset");
    public static final StreamCodec<ByteBuf, ResetPayload> CODEC = Codecs.DIMENSION.map(ResetPayload::new, ResetPayload::dimension);

    @Override
    public Type<ResetPayload> type() {
        return TYPE;
    }
}
