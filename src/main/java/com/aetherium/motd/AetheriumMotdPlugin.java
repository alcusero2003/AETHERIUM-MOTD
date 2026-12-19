package com.aetherium.motd;

import com.aetherium.integration.AetheriumCoreLink;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class AetheriumMotdPlugin extends JavaPlugin {
    private MotdManager motdManager;
    private AetheriumCoreLink coreLink;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        motdManager = new MotdManager(this);
        getServer().getPluginManager().registerEvents(new MotdListener(motdManager), this);

        PluginCommand command = getCommand("aetheriummotd");
        if (command == null) {
            getLogger().severe("No se encontró el comando 'aetheriummotd' en plugin.yml. Se desactivará el plugin.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        MotdCommand executor = new MotdCommand(this, motdManager);
        command.setExecutor(executor);
        command.setTabCompleter(executor);
        coreLink = AetheriumCoreLink.connect(this, "aetherium:motd");
        getLogger().info("AETHERIUM-MOTD 0.4.0 habilitado. Perfil: " + motdManager.getActiveProfile());
    }

    @Override
    public void onDisable() {
        if (coreLink != null) coreLink.close();
    }
}
