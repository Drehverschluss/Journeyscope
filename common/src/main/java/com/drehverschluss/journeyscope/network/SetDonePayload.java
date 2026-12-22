package com.drehverschluss.journeyscope.network;

import com.drehverschluss.journeyscope.data.StructureKey;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Client to server: check a structure off or take the check mark back. The server answers with the valid entry. */
public record SetDonePayload(ResourceKey<Level> dimension, StructureKey key, boolean done) implements CustomPacketPayload {
    public static final Type<SetDonePayload> TYPE = Codecs.type("set_done");
    public static final StreamCodec<ByteBuf, SetDonePayload> CODEC = StreamCodec.composite(
        Codecs.DIMENSION, SetDonePayload::dimension,
        Codecs.KEY, SetDonePayload::key,
        ByteBufCodecs.BOOL, SetDonePayload::done,
        SetDonePayload::new);

    @Override
    public Type<SetDonePayload> type() {
        return TYPE;
    }
}
