package com.aetherium.motd;

import com.aetherium.integration.AetheriumCoreLink;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class AetheriumMotdPlugin extends JavaPlugin {
    private MotdManager motdManager;
    private MotdFeatureManager featureManager;
    private MotdAdminMenu adminMenu;
    private AetheriumCoreLink coreLink;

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
        if (getConfig().getBoolean("backups.auto-on-start", true)) backupManager.createBackup();
        if (getConfig().getBoolean("backups.automatic", true)) {
            long hours = Math.max(1L, getConfig().getLong("backups.interval-hours", 24L));
            long intervalTicks = hours * 60L * 60L * 20L;
            getServer().getScheduler().runTaskTimer(this, backupManager::createBackup, intervalTicks, intervalTicks);
        }
        adminMenu = new MotdAdminMenu(this, motdManager, backupManager);
        getServer().getPluginManager().registerEvents(adminMenu, this);
        MotdCommand executor = new MotdCommand(this, motdManager, featureManager, backupManager, adminMenu);
        command.setExecutor(executor);
        command.setTabCompleter(executor);

        // Restore the CORE module registration retained by main without removing 0.6.0 features.
        coreLink = AetheriumCoreLink.connect(this, "aetherium:motd");
        getLogger().info("AETHERIUM-MOTD 0.6.0 habilitado. Perfil: " + motdManager.getActiveProfile());
    }

    @Override
    public void onDisable() {
        if (coreLink != null) coreLink.close();
    }
}
