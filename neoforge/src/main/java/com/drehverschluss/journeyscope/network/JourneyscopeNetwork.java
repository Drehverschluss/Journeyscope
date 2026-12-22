package com.drehverschluss.journeyscope.network;

import com.drehverschluss.journeyscope.client.ClientStore;
import com.drehverschluss.journeyscope.server.JourneyscopeServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * The optional channel: joining works even if only one side has Journeyscope. The version stays the same forever, because
 * NeoForge refuses the connection if it differs; a new format gets new payload ids instead (see {@code Codecs.PROTOCOL}).
 */
public final class JourneyscopeNetwork {
    private static final String VERSION = "1";

    private JourneyscopeNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION).optional();
        // ClientStore only holds data and uses no client classes, so a dedicated server can register this too
        registrar.playToClient(ResetPayload.TYPE, ResetPayload.CODEC, (payload, context) -> ClientStore.accept(payload));
        registrar.playToClient(StructuresPayload.TYPE, StructuresPayload.CODEC, (payload, context) -> ClientStore.accept(payload));
        registrar.playToClient(AreaLevelsPayload.TYPE, AreaLevelsPayload.CODEC, (payload, context) -> ClientStore.accept(payload));
        registrar.playToClient(LayerLevelsPayload.TYPE, LayerLevelsPayload.CODEC, (payload, context) -> ClientStore.accept(payload));
        registrar.playToClient(ScannersPayload.TYPE, ScannersPayload.CODEC, (payload, context) -> ClientStore.accept(payload));
        registrar.playToServer(SetDonePayload.TYPE, SetDonePayload.CODEC, (payload, context) -> {
            JourneyscopeServer server = JourneyscopeServer.get();
            if (server != null && context.player() instanceof ServerPlayer player) server.handle(player, payload);
        });
    }
}
