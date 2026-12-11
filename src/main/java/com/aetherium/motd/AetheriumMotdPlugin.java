package com.aetherium.motd;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class AetheriumMotdPlugin extends JavaPlugin {
    private MotdManager motdManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.motdManager = new MotdManager(this);

        getServer().getPluginManager().registerEvents(new MotdListener(motdManager), this);

        PluginCommand command = getCommand("aetheriummotd");
        if (command == null) {
            getLogger().severe("No se encontró el comando 'aetheriummotd' en plugin.yml. Se desactivará el plugin.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        command.setExecutor(new MotdCommand(this, motdManager));

        getLogger().info("AETHERIUM-MOTD 0.2.0 habilitado. Perfil: " + motdManager.getActiveProfile());
    }

    public void reloadMotd() {
        reloadConfig();
        motdManager.reload();
    }
}
