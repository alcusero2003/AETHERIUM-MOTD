package com.aetherium.motd;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerListPingEvent;

public final class MotdListener implements Listener {
    private final MotdManager manager;
    private final MotdFeatureManager features;

    public MotdListener(MotdManager manager, MotdFeatureManager features) {
        this.manager = manager;
        this.features = features;
    }

    @EventHandler
    public void onServerListPing(ServerListPingEvent event) {
        if (!manager.isEnabled()) return;
        boolean replaced = features.apply(event);
        if (!replaced) event.motd(manager.getMotdComponent());
    }
}
