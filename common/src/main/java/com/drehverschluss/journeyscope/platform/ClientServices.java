package com.drehverschluss.journeyscope.platform;

import com.drehverschluss.journeyscope.platform.services.IClientNetworkHelper;

/** Like {@link Services}, for what only exists on the client. Server code must not touch this class. */
public final class ClientServices {
    public static final IClientNetworkHelper NETWORK = Services.load(IClientNetworkHelper.class);

    private ClientServices() {}
}
