package com.drehverschluss.journeyscope.event;

import com.drehverschluss.journeyscope.server.JourneyscopeCommands;
import com.drehverschluss.journeyscope.server.JourneyscopeServer;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Forwards the game events of the server to {@link JourneyscopeServer}. */
public final class ServerEvents {
    private ServerEvents() {}

    public static void register(IEventBus bus) {
        bus.addListener(ServerAboutToStartEvent.class, event -> JourneyscopeServer.start(event.getServer()));
        bus.addListener(ServerStoppedEvent.class, event -> JourneyscopeServer.stop());
        bus.addListener(ServerTickEvent.Post.class, event -> {
            JourneyscopeServer server = JourneyscopeServer.get();
            if (server != null) server.tick();
        });
        bus.addListener(PlayerEvent.PlayerLoggedInEvent.class, event -> forward(event.getEntity(), player -> JourneyscopeServer.get().playerJoined(player)));
        bus.addListener(PlayerEvent.PlayerLoggedOutEvent.class, event -> forward(event.getEntity(), player -> JourneyscopeServer.get().playerLeft(player)));
        bus.addListener(PlayerEvent.SaveToFile.class, event -> forward(event.getEntity(), player -> JourneyscopeServer.get().playerSaved(player)));
        bus.addListener(OnDatapackSyncEvent.class, event -> {
            JourneyscopeServer server = JourneyscopeServer.get();
            if (server == null) return;
            // with a player it is only that player joining
            if (event.getPlayer() == null) server.dataReloaded();
            event.getRelevantPlayers().forEach(server::sendScanners);
        });
        bus.addListener(RegisterCommandsEvent.class, event -> JourneyscopeCommands.register(event.getDispatcher()));
    }

    private static void forward(Player player, Consumer<ServerPlayer> action) {
        if (JourneyscopeServer.get() != null && player instanceof ServerPlayer serverPlayer) action.accept(serverPlayer);
    }
}
