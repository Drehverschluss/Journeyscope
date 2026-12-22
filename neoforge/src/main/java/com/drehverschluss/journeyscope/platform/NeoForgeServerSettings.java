package com.drehverschluss.journeyscope.platform;

import com.drehverschluss.journeyscope.config.ServerConfig;
import com.drehverschluss.journeyscope.platform.services.IServerSettings;

public class NeoForgeServerSettings implements IServerSettings {
    @Override
    public int discoveryRange() {
        return ServerConfig.DISCOVERY_RANGE.get();
    }

    @Override
    public boolean areaLevels() {
        return ServerConfig.AREA_LEVELS.get();
    }

    @Override
    public int areaRadius() {
        return ServerConfig.AREA_RADIUS.get();
    }

    @Override
    public int caveRadius() {
        return ServerConfig.CAVE_RADIUS.get();
    }
}
