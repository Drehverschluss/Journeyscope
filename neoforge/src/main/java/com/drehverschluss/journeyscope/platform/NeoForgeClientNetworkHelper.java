package com.drehverschluss.journeyscope.platform;

import com.drehverschluss.journeyscope.platform.services.IClientNetworkHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public class NeoForgeClientNetworkHelper implements IClientNetworkHelper {
    @Override
    public boolean send(CustomPacketPayload payload) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null || !connection.hasChannel(payload.type())) return false;
        connection.send(payload);
        return true;
    }
}
