package com.drehverschluss.journeyscope.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: are the scanners turned on? The client only needs it for the creative menu and the tooltips. */
public record ScannersPayload(boolean active) implements CustomPacketPayload {
    public static final Type<ScannersPayload> TYPE = Codecs.type("scanners");
    public static final StreamCodec<ByteBuf, ScannersPayload> CODEC = ByteBufCodecs.BOOL.map(ScannersPayload::new, ScannersPayload::active);

    @Override
    public Type<ScannersPayload> type() {
        return TYPE;
    }
}
