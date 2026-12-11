package com.aetherium.motd;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerListPingEvent;

public final class MotdListener implements Listener {
    private final MotdManager manager;

    public MotdListener(MotdManager manager) {
        this.manager = manager;
    }

    @EventHandler
    public void onServerListPing(ServerListPingEvent event) {
        if (!manager.isEnabled()) return;
        event.motd(manager.getMotdComponent());
    }
}
