package com.aetherium.motd;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.regex.Pattern;

/** Safe import/export of individual MOTD profiles. */
public final class MotdProfileIO {
    private static final Pattern NAME = Pattern.compile("[a-zA-Z0-9_-]{1,32}");
    private final JavaPlugin plugin;

    public MotdProfileIO(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public File exportProfile(String name) throws IOException {
        if (!valid(name)) throw new IllegalArgumentException("Nombre de perfil inválido.");
        ConfigurationSection profile = plugin.getConfig().getConfigurationSection("profiles." + name);
        if (profile == null) throw new IllegalArgumentException("El perfil no existe.");
        File folder = new File(plugin.getDataFolder(), "profiles-export");
        if (!folder.exists() && !folder.mkdirs()) throw new IOException("No se pudo crear profiles-export.");
        File output = new File(folder, name.toLowerCase() + ".yml");
        YamlConfiguration yaml = new YamlConfiguration();
        copySection(profile, yaml.createSection("profile"));
        yaml.save(output);
        return output;
    }

    public boolean importProfile(String name) throws IOException {
        if (!valid(name)) throw new IllegalArgumentException("Nombre de perfil inválido.");
        File folder = new File(plugin.getDataFolder(), "profiles-export").getCanonicalFile();
        File input = new File(folder, name.toLowerCase() + ".yml").getCanonicalFile();
        if (!input.toPath().startsWith(folder.toPath()) || !input.isFile()) return false;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(input);
        ConfigurationSection section = yaml.getConfigurationSection("profile");
        if (section == null || section.getKeys(false).isEmpty()) return false;
        Object rawLines = section.get("lines");
        if (!(rawLines instanceof java.util.List<?> lines) || lines.isEmpty()
                || lines.stream().anyMatch(value -> !(value instanceof String))) return false;
        plugin.getConfig().set("profiles." + name.toLowerCase(), null);
        copySection(section, plugin.getConfig().createSection("profiles." + name.toLowerCase()));
        plugin.saveConfig();
        return true;
    }

    private void copySection(ConfigurationSection source, ConfigurationSection target) {
        for (String key : source.getKeys(false)) {
            ConfigurationSection child = source.getConfigurationSection(key);
            if (child != null) copySection(child, target.createSection(key));
            else target.set(key, source.get(key));
        }
    }

    private boolean valid(String name) {
        return name != null && NAME.matcher(name).matches();
    }
}
