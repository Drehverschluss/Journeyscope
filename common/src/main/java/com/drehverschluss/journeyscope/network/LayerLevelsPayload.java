package com.drehverschluss.journeyscope.network;

import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Server to client: new or changed mob levels of chunks in one layer below the surface, grouped by region.
 *
 * @param layer Y divided by 16
 */
public record LayerLevelsPayload(ResourceKey<Level> dimension, int layer, List<AreaLevelsPayload.Patch> patches) implements CustomPacketPayload {
    public static final Type<LayerLevelsPayload> TYPE = Codecs.type("layer_levels");
    public static final StreamCodec<ByteBuf, LayerLevelsPayload> CODEC = StreamCodec.composite(
        Codecs.DIMENSION, LayerLevelsPayload::dimension,
        // the build height of a world never exceeds a byte
        ByteBufCodecs.BYTE.map(Byte::intValue, Integer::byteValue), LayerLevelsPayload::layer,
        AreaLevelsPayload.Patch.CODEC.apply(ByteBufCodecs.list(AreaLevelsPayload.MAX_REGIONS)), LayerLevelsPayload::patches,
        LayerLevelsPayload::new);

    public LayerLevelsPayload {
        patches = List.copyOf(patches);
    }

    @Override
    public Type<LayerLevelsPayload> type() {
        return TYPE;
    }
}
