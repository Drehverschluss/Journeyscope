package com.drehverschluss.journeyscope;

import com.drehverschluss.journeyscope.client.ClientStore;
import com.drehverschluss.journeyscope.client.LevelScales;
import com.drehverschluss.journeyscope.client.StructureKinds;
import com.drehverschluss.journeyscope.scanner.Scanners;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

/** NeoForge client entry point (map display). This class is never loaded on a dedicated server. */
@Mod(value = Constants.MOD_ID, dist = Dist.CLIENT)
public class JourneyscopeNeoForgeClient {
    /** What the creative menu was filled with. */
    private static boolean scannersInMenu;

    public JourneyscopeNeoForgeClient(IEventBus modEventBus, ModContainer modContainer) {
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> ClientStore.clear());
        modEventBus.addListener(RegisterClientReloadListenersEvent.class, event -> {
            event.registerReloadListener(new StructureKinds());
            event.registerReloadListener(new LevelScales());
        });
        modEventBus.addListener(BuildCreativeModeTabContentsEvent.class, event -> {
            if (event.getTabKey() != CreativeModeTabs.TOOLS_AND_UTILITIES) return;
            scannersInMenu = ClientStore.scannersActive();
            if (!scannersInMenu) return;
            for (Scanners scanner : Scanners.values()) event.accept(BuiltInRegistries.ITEM.get(scanner.id()));
        });
        NeoForge.EVENT_BUS.addListener(RecipesUpdatedEvent.class, event -> updateCreativeMenu());
        modContainer.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    /** The game only fills the creative menu again after joining. If /reload turns the scanners on or off, it has to happen here. */
    private static void updateCreativeMenu() {
        Minecraft minecraft = Minecraft.getInstance();
        // without a dimension the player is still joining
        if (minecraft.player == null || ClientStore.dimension() == null || scannersInMenu == ClientStore.scannersActive()) return;
        boolean operatorItems = minecraft.player.canUseGameMasterBlocks() && minecraft.options.operatorItemsTab().get();
        // the same values again would change nothing; the menu fills itself with the right ones when it is opened
        CreativeModeTabs.tryRebuildTabContents(minecraft.player.connection.enabledFeatures(), !operatorItems, minecraft.player.registryAccess());
    }
}
