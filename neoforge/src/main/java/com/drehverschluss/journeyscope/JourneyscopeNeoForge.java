package com.drehverschluss.journeyscope;

import com.drehverschluss.journeyscope.compat.CuriosCompat;
import com.drehverschluss.journeyscope.config.ScannersEnabledCondition;
import com.drehverschluss.journeyscope.config.ServerConfig;
import com.drehverschluss.journeyscope.config.StartupConfig;
import com.drehverschluss.journeyscope.event.ServerEvents;
import com.drehverschluss.journeyscope.network.JourneyscopeNetwork;
import com.drehverschluss.journeyscope.scanner.Scanners;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * NeoForge entry point for both sides. It also runs on a dedicated server, where JourneyMap is not installed, so it must
 * never touch client or JourneyMap classes; everything client-side belongs in {@link JourneyscopeNeoForgeClient}.
 */
@Mod(Constants.MOD_ID)
public class JourneyscopeNeoForge {
    public JourneyscopeNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        boolean dedicated = FMLEnvironment.dist.isDedicatedServer();
        boolean damaged = dedicated && StartupConfig.isDamaged();
        // is loaded at once, before the registries
        modContainer.registerConfig(ModConfig.Type.STARTUP, StartupConfig.SPEC, StartupConfig.FILE);
        modEventBus.addListener(JourneyscopeNetwork::register);
        modEventBus.addListener(ScannersEnabledCondition::register);
        // a client needs the items to join a server with scanners, see StartupConfig.needsScannerItems for the other side
        boolean scannerItems = !dedicated || StartupConfig.needsScannerItems(damaged);
        if (scannerItems) {
            modEventBus.addListener(RegisterEvent.class, event -> event.register(Registries.ITEM, items -> {
                for (Scanners scanner : Scanners.values()) items.register(scanner.id(), scanner.createItem());
            }));
            if (ModList.get().isLoaded("curios")) modEventBus.addListener(FMLCommonSetupEvent.class, event -> event.enqueueWork(CuriosCompat::registerScanners));
        }
        if (dedicated) NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, event -> Constants.LOG.info(scannerItems
            ? "The scanner items are registered: every player needs Journeyscope to join this server."
            : "The scanner items are not registered: players can join this server without Journeyscope."));
        ServerEvents.register(NeoForge.EVENT_BUS);
    }
}
