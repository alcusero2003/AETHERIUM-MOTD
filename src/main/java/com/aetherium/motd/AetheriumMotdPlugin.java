package com.aetherium.motd;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class AetheriumMotdPlugin extends JavaPlugin {
    private MotdManager motdManager;
    private MotdFeatureManager featureManager;
    private MotdAdminMenu adminMenu;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        motdManager = new MotdManager(this);
        featureManager = new MotdFeatureManager(this, motdManager);
        getServer().getPluginManager().registerEvents(new MotdListener(motdManager, featureManager), this);

        PluginCommand command = getCommand("aetheriummotd");
        if (command == null) {
            getLogger().severe("No se encontró el comando 'aetheriummotd' en plugin.yml. Se desactivará el plugin.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        MotdBackupManager backupManager = new MotdBackupManager(this);
        adminMenu = new MotdAdminMenu(this, motdManager, backupManager);
        getServer().getPluginManager().registerEvents(adminMenu, this);
        MotdCommand executor = new MotdCommand(this, motdManager, featureManager, backupManager, adminMenu);
        command.setExecutor(executor);
        command.setTabCompleter(executor);
        getLogger().info("AETHERIUM-MOTD 0.6.0 habilitado. Perfil: " + motdManager.getActiveProfile());
    }
}
