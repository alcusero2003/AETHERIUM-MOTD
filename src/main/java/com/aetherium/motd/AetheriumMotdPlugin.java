package com.aetherium.motd;

import org.bukkit.plugin.java.JavaPlugin;

public final class AetheriumMotdPlugin extends JavaPlugin {
    private MotdManager motdManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.motdManager = new MotdManager(this);

        getServer().getPluginManager().registerEvents(new MotdListener(motdManager), this);
        getCommand("aetheriummotd").setExecutor(new MotdCommand(this, motdManager));

        getLogger().info("AETHERIUM-MOTD 0.2.0 habilitado. Perfil: " + motdManager.getActiveProfile());
    }

    public void reloadMotd() {
        reloadConfig();
        motdManager.reload();
    }
}
