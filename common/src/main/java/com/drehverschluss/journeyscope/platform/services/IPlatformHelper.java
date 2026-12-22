package com.drehverschluss.journeyscope.platform.services;

import org.jetbrains.annotations.Nullable;

/** Facts about the loader and the installed mods. */
public interface IPlatformHelper {
    /** Is a mod with this id installed (valid once mod loading has started). */
    boolean isModLoaded(String modId);

    /** Display name of an installed mod, null if there is no mod with this id. */
    @Nullable
    String getModName(String modId);
}
