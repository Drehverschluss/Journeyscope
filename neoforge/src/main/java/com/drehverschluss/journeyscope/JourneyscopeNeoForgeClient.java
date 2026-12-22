package com.drehverschluss.journeyscope;

import com.drehverschluss.journeyscope.client.ClientStore;
import com.drehverschluss.journeyscope.client.LevelScales;
import com.drehverschluss.journeyscope.client.StructureKinds;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/** NeoForge client entry point (map display). This class is never loaded on a dedicated server. */
@Mod(value = Constants.MOD_ID, dist = Dist.CLIENT)
public class JourneyscopeNeoForgeClient {
    public JourneyscopeNeoForgeClient(IEventBus modEventBus, ModContainer modContainer) {
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> ClientStore.clear());
        modEventBus.addListener(RegisterClientReloadListenersEvent.class, event -> {
            event.registerReloadListener(new StructureKinds());
            event.registerReloadListener(new LevelScales());
        });
        modContainer.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
