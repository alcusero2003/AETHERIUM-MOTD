package com.aetherium.motd;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

/** Compact in-game control panel for common MOTD administration tasks. */
public final class MotdAdminMenu implements Listener {
    private final JavaPlugin plugin;
    private final MotdManager manager;
    private final MotdBackupManager backups;

    public MotdAdminMenu(JavaPlugin plugin, MotdManager manager, MotdBackupManager backups) {
        this.plugin = plugin;
        this.manager = manager;
        this.backups = backups;
    }

    public void open(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("El panel visual solo puede abrirse dentro del juego.", NamedTextColor.RED));
            return;
        }
        if (!player.hasPermission("aetherium.motd.admin")) {
            player.sendMessage(Component.text("No tienes permiso para abrir el panel MOTD.", NamedTextColor.RED));
            return;
        }
        MenuHolder holder = new MenuHolder();
        Inventory inventory = Bukkit.createInventory(holder, 27, Component.text("AETHERIUM · MOTD", NamedTextColor.GOLD));
        holder.inventory = inventory;
        inventory.setItem(10, item(Material.NETHER_STAR, "Perfil activo", manager.getActiveProfile() + " · clic para cambiar"));
        inventory.setItem(12, item(Material.WRITABLE_BOOK, "Vista previa", "Muestra el MOTD del perfil activo en el chat"));
        inventory.setItem(14, item(Material.REDSTONE_TORCH, "Mantenimiento",
                plugin.getConfig().getBoolean("maintenance.enabled") ? "Actualmente activado · clic para desactivar" : "Actualmente desactivado · clic para activar"));
        inventory.setItem(16, item(Material.CHEST, "Crear backup", "Guardar una copia de config.yml"));
        inventory.setItem(22, item(Material.PAPER, "Estadísticas", "Ver TPS, memoria, jugadores y mundos"));
        inventory.setItem(26, item(Material.BARRIER, "Cerrar", "Cerrar este panel"));
        player.openInventory(inventory);
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof MenuHolder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player) || event.getRawSlot() >= 27 || event.getRawSlot() < 0) return;
        if (!player.hasPermission("aetherium.motd.admin")) {
            player.closeInventory();
            return;
        }
        switch (event.getRawSlot()) {
            case 10 -> {
                List<String> profiles = new ArrayList<>(manager.getAvailableProfiles());
                if (!profiles.isEmpty()) {
                    int index = profiles.indexOf(manager.getActiveProfile());
                    manager.selectProfile(profiles.get((index + 1) % profiles.size()));
                    player.sendMessage(Component.text("Perfil activo: " + manager.getActiveProfile(), NamedTextColor.GREEN));
                }
                open(player);
            }
            case 12 -> {
                player.closeInventory();
                player.sendMessage(Component.text("Vista previa · " + manager.getActiveProfile(), NamedTextColor.GOLD));
                manager.getComponents().forEach(player::sendMessage);
            }
            case 14 -> {
                boolean enabled = !plugin.getConfig().getBoolean("maintenance.enabled");
                plugin.getConfig().set("maintenance.enabled", enabled);
                plugin.saveConfig();
                player.sendMessage(Component.text("Mantenimiento " + (enabled ? "activado" : "desactivado") + ".", NamedTextColor.GREEN));
                open(player);
            }
            case 16 -> {
                var result = backups.createBackup();
                player.sendMessage(result.map(file -> Component.text("Backup creado: " + file.getName(), NamedTextColor.GREEN))
                        .orElseGet(() -> Component.text("No se pudo crear el backup.", NamedTextColor.RED)));
                open(player);
            }
            case 22 -> {
                MotdRuntimeStatus status = new MotdRuntimeStatus();
                player.closeInventory();
                player.sendMessage(Component.text("AETHERIUM · Estadísticas", NamedTextColor.GOLD));
                for (String key : List.of("online", "max_players", "world_count", "tps", "uptime", "ram_used", "ram_max", "worlds_players")) {
                    player.sendMessage(Component.text(key + ": " + status.placeholder(key), NamedTextColor.GRAY));
                }
            }
            case 26 -> player.closeInventory();
            default -> { }
        }
    }

    private ItemStack item(Material material, String title, String lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Component.text(title, NamedTextColor.GOLD));
        meta.lore(List.of(Component.text(lore, NamedTextColor.GRAY)));
        stack.setItemMeta(meta);
        return stack;
    }

    private static final class MenuHolder implements InventoryHolder {
        private Inventory inventory;
        @Override public Inventory getInventory() { return inventory; }
    }
}
