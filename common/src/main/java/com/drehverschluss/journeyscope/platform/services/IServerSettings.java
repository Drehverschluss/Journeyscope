package com.drehverschluss.journeyscope.platform.services;

/** Current values of the server config. */
public interface IServerSettings {
    /** Distance in blocks at which a structure is discovered. */
    int discoveryRange();

    /** Whether the server collects and sends the mob level of the explored area. */
    boolean areaLevels();
}
