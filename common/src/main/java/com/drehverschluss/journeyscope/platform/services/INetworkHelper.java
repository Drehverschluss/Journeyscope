package com.drehverschluss.journeyscope.platform.services;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Server side of the network channel. */
public interface INetworkHelper {
    /** A real player whose client has Journeyscope (no fake player, client knows the channel). */
    boolean hasJourneyscope(ServerPlayer player);

    /** Sends the payload if the player's client knows it, otherwise does nothing. */
    void send(ServerPlayer player, CustomPacketPayload payload);
}
