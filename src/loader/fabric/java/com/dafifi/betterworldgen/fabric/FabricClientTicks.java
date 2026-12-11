package com.dafifi.betterworldgen.fabric;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** Kept apart from {@link FabricEntry} so dedicated servers never load the client event classes. */
final class FabricClientTicks {
    private FabricClientTicks() {}

    static void register(Runnable action) {
        ClientTickEvents.END_CLIENT_TICK.register(client -> action.run());
    }
}
