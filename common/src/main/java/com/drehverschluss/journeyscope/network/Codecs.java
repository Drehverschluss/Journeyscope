package com.drehverschluss.journeyscope.network;

import com.drehverschluss.journeyscope.Constants;
import com.drehverschluss.journeyscope.data.MobLevel;
import com.drehverschluss.journeyscope.data.RegionLevels;
import com.drehverschluss.journeyscope.data.StructureEntry;
import com.drehverschluss.journeyscope.data.StructureKey;
import com.drehverschluss.journeyscope.data.Zone;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.VarInt;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/**
 * Shared parts of the payloads. The protocol number is part of the payload ids: if two optional channels have the same id but
 * another version, NeoForge refuses the connection, while an unknown id is simply not used. So a changed payload format needs
 * a new {@link #PROTOCOL}.
 */
final class Codecs {
    static final String PROTOCOL = "v1";

    static final StreamCodec<ByteBuf, ResourceKey<Level>> DIMENSION = ResourceKey.streamCodec(Registries.DIMENSION);

    static final StreamCodec<ByteBuf, StructureKey> KEY = StreamCodec.composite(
        ResourceLocation.STREAM_CODEC, StructureKey::id,
        StreamCodec.of(ByteBuf::writeLong, ByteBuf::readLong), StructureKey::startChunk,
        StructureKey::new);

    private static final StreamCodec<ByteBuf, String> ZONE_KEY = ByteBufCodecs.stringUtf8(Zone.MAX_KEY_LENGTH);

    private static final StreamCodec<ByteBuf, Zone> ZONE = StreamCodec.of((buffer, zone) -> {
        buffer.writeByte(zone.state().ordinal());
        if (!zone.isPresent()) return;
        ZONE_KEY.encode(buffer, zone.key());
        VarInt.write(buffer, zone.level());
    }, buffer -> switch (buffer.readByte()) {
        case 0 -> Zone.UNKNOWN;
        case 1 -> Zone.NONE;
        case 2 -> Zone.of(ZONE_KEY.decode(buffer), VarInt.read(buffer));
        default -> throw new DecoderException("Unknown zone state");
    });

    static final StreamCodec<ByteBuf, StructureEntry> ENTRY = StreamCodec.of((buffer, entry) -> {
        KEY.encode(buffer, entry.key());
        buffer.writeLong(entry.pos().asLong());
        buffer.writeShort(entry.minY());
        buffer.writeShort(entry.maxY());
        ZONE.encode(buffer, entry.zone());
        VarInt.write(buffer, entry.topLevel() - MobLevel.UNKNOWN);
        VarInt.write(buffer, entry.bottomLevel() - MobLevel.UNKNOWN);
        buffer.writeByte((entry.heightKnown() ? 1 : 0) | (entry.done() ? 2 : 0) | (entry.terrainY().isPresent() ? 4 : 0));
        entry.terrainY().ifPresent(buffer::writeShort);
    }, buffer -> {
        StructureKey key = KEY.decode(buffer);
        BlockPos pos = BlockPos.of(buffer.readLong());
        int minY = buffer.readShort(), maxY = buffer.readShort();
        Zone zone = ZONE.decode(buffer);
        int top = readLevel(buffer), bottom = readLevel(buffer);
        byte flags = buffer.readByte();
        OptionalInt terrain = (flags & 4) != 0 ? OptionalInt.of(buffer.readShort()) : OptionalInt.empty();
        return new StructureEntry(key, pos, minY, maxY, zone, top, bottom, terrain, (flags & 1) != 0, (flags & 2) != 0);
    });

    private Codecs() {}

    private static int readLevel(ByteBuf buffer) {
        return Math.max(0, VarInt.read(buffer)) + MobLevel.UNKNOWN;
    }

    /** Index of a chunk within its region. */
    static int readIndex(ByteBuf buffer) {
        int index = buffer.readUnsignedShort();
        if (index >= RegionLevels.SIZE) throw new DecoderException("Chunk index " + index);
        return index;
    }

    static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String name) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, PROTOCOL + "/" + name));
    }
}
