package com.drehverschluss.journeyscope;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

/** NeoForge client entry point (map display). This class is never loaded on a dedicated server. */
@Mod(value = Constants.MOD_ID, dist = Dist.CLIENT)
public class JourneyscopeNeoForgeClient {
    public JourneyscopeNeoForgeClient(IEventBus modEventBus, ModContainer modContainer) {
    }
}
