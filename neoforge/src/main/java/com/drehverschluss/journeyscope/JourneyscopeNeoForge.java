package com.drehverschluss.journeyscope;

import com.drehverschluss.journeyscope.config.ServerConfig;
import com.drehverschluss.journeyscope.event.ServerEvents;
import com.drehverschluss.journeyscope.network.JourneyscopeNetwork;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;

/**
 * NeoForge entry point for both sides. It also runs on a dedicated server, where JourneyMap is not installed, so it must
 * never touch client or JourneyMap classes; everything client-side belongs in {@link JourneyscopeNeoForgeClient}.
 */
@Mod(Constants.MOD_ID)
public class JourneyscopeNeoForge {
    public JourneyscopeNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        modEventBus.addListener(JourneyscopeNetwork::register);
        ServerEvents.register(NeoForge.EVENT_BUS);
    }
}
