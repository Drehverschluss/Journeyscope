package com.drehverschluss.journeyscope.platform;

import com.drehverschluss.journeyscope.Constants;
import com.drehverschluss.journeyscope.platform.services.IDifficultyHelper;
import com.drehverschluss.journeyscope.platform.services.INetworkHelper;
import com.drehverschluss.journeyscope.platform.services.IPlatformHelper;
import com.drehverschluss.journeyscope.platform.services.IServerSettings;
import com.drehverschluss.journeyscope.platform.services.IWornItemsHelper;
import java.util.ServiceLoader;

/**
 * The loader specific parts of Journeyscope, behind small interfaces (MultiLoader template pattern). Every loader module
 * ships one implementation per interface and lists it in {@code META-INF/services/<interface>}; Java's
 * {@link ServiceLoader} finds it. Common code only talks to these fields, never to NeoForge or Fabric classes.
 */
public final class Services {
    public static final IPlatformHelper PLATFORM = load(IPlatformHelper.class);
    public static final INetworkHelper NETWORK = load(INetworkHelper.class);
    public static final IServerSettings SETTINGS = load(IServerSettings.class);
    public static final IDifficultyHelper DIFFICULTY = load(IDifficultyHelper.class);
    public static final IWornItemsHelper WORN_ITEMS = load(IWornItemsHelper.class);

    private Services() {}

    /** Loads the one implementation of a service the current loader module provides. */
    public static <T> T load(Class<T> clazz) {
        T service = ServiceLoader.load(clazz)
                .findFirst()
                .orElseThrow(() -> new NullPointerException("Failed to load service for " + clazz.getName()));
        Constants.LOG.debug("Loaded {} for service {}", service, clazz);
        return service;
    }
}
