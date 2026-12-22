package com.drehverschluss.journeyscope.platform.services;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client side of the network channel. Only reached through {@code ClientServices}, never on a dedicated server. */
public interface IClientNetworkHelper {
    /** Sends the payload if the server knows it. @return false if there is no server or it does not have Journeyscope */
    boolean send(CustomPacketPayload payload);
}
