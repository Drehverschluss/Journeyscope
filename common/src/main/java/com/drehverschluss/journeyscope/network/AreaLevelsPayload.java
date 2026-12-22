package com.drehverschluss.journeyscope.network;

import com.drehverschluss.journeyscope.data.RegionLevels;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.List;
import net.minecraft.network.VarInt;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Server to client: new or changed mob levels of chunks, grouped by region. */
public record AreaLevelsPayload(ResourceKey<Level> dimension, List<Patch> patches) implements CustomPacketPayload {
    public static final int MAX_REGIONS = 8;

    /**
     * Levels of some chunks of one region. Both arrays have the same length and must not be changed.
     *
     * @param region  see {@link RegionLevels#regionOf}
     * @param indices see {@link RegionLevels#indexOf}
     */
    public record Patch(long region, short[] indices, int[] levels) {
        static final StreamCodec<ByteBuf, Patch> CODEC = StreamCodec.of((buffer, patch) -> {
            buffer.writeLong(patch.region);
            VarInt.write(buffer, patch.indices.length);
            for (int i = 0; i < patch.indices.length; i++) {
                buffer.writeShort(patch.indices[i]);
                VarInt.write(buffer, patch.levels[i]);
            }
        }, buffer -> {
            long region = buffer.readLong();
            int count = VarInt.read(buffer);
            if (count < 0 || count > RegionLevels.SIZE) throw new DecoderException("Region with " + count + " chunks");
            short[] indices = new short[count];
            int[] levels = new int[count];
            for (int i = 0; i < count; i++) {
                indices[i] = (short) Codecs.readIndex(buffer);
                levels[i] = VarInt.read(buffer);
            }
            return new Patch(region, indices, levels);
        });
    }

    public static final Type<AreaLevelsPayload> TYPE = Codecs.type("area_levels");
    public static final StreamCodec<ByteBuf, AreaLevelsPayload> CODEC = StreamCodec.composite(
        Codecs.DIMENSION, AreaLevelsPayload::dimension,
        Patch.CODEC.apply(ByteBufCodecs.list(MAX_REGIONS)), AreaLevelsPayload::patches,
        AreaLevelsPayload::new);

    public AreaLevelsPayload {
        patches = List.copyOf(patches);
    }

    @Override
    public Type<AreaLevelsPayload> type() {
        return TYPE;
    }
}
