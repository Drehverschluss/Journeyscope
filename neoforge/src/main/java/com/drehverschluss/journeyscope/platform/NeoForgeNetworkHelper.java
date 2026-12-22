package com.drehverschluss.journeyscope.platform;

import com.drehverschluss.journeyscope.network.ResetPayload;
import com.drehverschluss.journeyscope.platform.services.INetworkHelper;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.network.PacketDistributor;

public class NeoForgeNetworkHelper implements INetworkHelper {
    @Override
    public boolean hasJourneyscope(ServerPlayer player) {
        return !(player instanceof FakePlayer) && player.connection != null && player.connection.hasChannel(ResetPayload.TYPE);
    }

    @Override
    public void send(ServerPlayer player, CustomPacketPayload payload) {
        if (player.connection != null && player.connection.hasChannel(payload.type())) PacketDistributor.sendToPlayer(player, payload);
    }
}
