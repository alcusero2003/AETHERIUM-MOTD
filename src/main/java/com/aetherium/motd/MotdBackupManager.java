package com.aetherium.motd;

import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Optional;

public final class MotdBackupManager {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private final JavaPlugin plugin;

    public MotdBackupManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public Optional<File> createBackup() {
        File config = new File(plugin.getDataFolder(), "config.yml");
        if (!config.isFile()) return Optional.empty();
        File folder = new File(plugin.getDataFolder(), "backups");
        if (!folder.exists() && !folder.mkdirs()) return Optional.empty();
        File backup = new File(folder, "config-" + LocalDateTime.now().format(FORMAT) + ".yml");
        try {
            Files.copy(config.toPath(), backup.toPath(), StandardCopyOption.COPY_ATTRIBUTES);
            prune(folder);
            return Optional.of(backup);
        } catch (IOException exception) {
            plugin.getLogger().severe("No se pudo crear backup MOTD: " + exception.getMessage());
            return Optional.empty();
        }
    }

    public Optional<File> restoreLatest() {
        File folder = new File(plugin.getDataFolder(), "backups");
        File[] backups = folder.listFiles(file -> file.isFile() && file.getName().endsWith(".yml"));
        if (backups == null || backups.length == 0) return Optional.empty();
        Arrays.sort(backups, Comparator.comparingLong(File::lastModified).reversed());
        File config = new File(plugin.getDataFolder(), "config.yml");
        try {
            Files.copy(backups[0].toPath(), config.toPath(), StandardCopyOption.REPLACE_EXISTING);
            plugin.reloadConfig();
            return Optional.of(backups[0]);
        } catch (IOException exception) {
            plugin.getLogger().severe("No se pudo restaurar backup MOTD: " + exception.getMessage());
            return Optional.empty();
        }
    }

    private void prune(File folder) {
        int keep = Math.max(1, plugin.getConfig().getInt("backups.keep", 10));
        File[] backups = folder.listFiles(file -> file.isFile() && file.getName().endsWith(".yml"));
        if (backups == null || backups.length <= keep) return;
        Arrays.sort(backups, Comparator.comparingLong(File::lastModified).reversed());
        for (int i = keep; i < backups.length; i++) {
            if (!backups[i].delete()) plugin.getLogger().warning("No se pudo eliminar backup antiguo: " + backups[i].getName());
        }
    }
}
