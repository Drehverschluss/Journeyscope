package com.drehverschluss.journeyscope;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

/**
 * NeoForge entry point for both sides. It also runs on a dedicated server, where JourneyMap is not installed, so it must
 * never touch client or JourneyMap classes; everything client-side belongs in {@link JourneyscopeNeoForgeClient}.
 */
@Mod(Constants.MOD_ID)
public class JourneyscopeNeoForge {
    public JourneyscopeNeoForge(IEventBus modEventBus, ModContainer modContainer) {
    }
}
