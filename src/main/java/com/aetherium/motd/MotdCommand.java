package com.aetherium.motd;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Locale;

public final class MotdCommand implements CommandExecutor {
    private final JavaPlugin plugin;
    private final MotdManager manager;

    public MotdCommand(JavaPlugin plugin, MotdManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("aetherium.motd.admin")) {
            sender.sendMessage(Component.text("No tienes permiso para administrar AETHERIUM-MOTD.", NamedTextColor.RED));
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage(Component.text("Uso: /aetheriummotd <profile|reload|preview|info>", NamedTextColor.YELLOW));
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "profile" -> {
                if (args.length < 2) {
                    sender.sendMessage(Component.text("Uso: /aetheriummotd profile <celestial|abismal|divino|imperial>", NamedTextColor.YELLOW));
                    return true;
                }
                if (!manager.selectProfile(args[1].toLowerCase(Locale.ROOT))) {
                    sender.sendMessage(Component.text("Ese perfil no existe en config.yml.", NamedTextColor.RED));
                    return true;
                }
                sender.sendMessage(Component.text("Perfil MOTD cambiado a: " + manager.getActiveProfile(), NamedTextColor.GREEN));
            }
            case "reload" -> {
                if (!sender.hasPermission("aetherium.motd.reload")) {
                    sender.sendMessage(Component.text("No tienes permiso para recargar el MOTD.", NamedTextColor.RED));
                    return true;
                }
                plugin.reloadConfig();
                manager.reload();
                sender.sendMessage(Component.text("AETHERIUM-MOTD recargado. Perfil activo: " + manager.getActiveProfile(), NamedTextColor.GREEN));
            }
            case "preview" -> {
                if (!sender.hasPermission("aetherium.motd.preview")) {
                    sender.sendMessage(Component.text("No tienes permiso para previsualizar el MOTD.", NamedTextColor.RED));
                    return true;
                }
                List<Component> lines = manager.getComponents();
                sender.sendMessage(Component.text("Vista previa · " + manager.getActiveProfile(), NamedTextColor.GOLD));
                lines.forEach(sender::sendMessage);
            }
            case "info" -> {
                sender.sendMessage(Component.text("AETHERIUM-MOTD 0.2.0", NamedTextColor.GOLD));
                sender.sendMessage(Component.text("Perfil: " + manager.getActiveProfile(), NamedTextColor.GRAY));
                sender.sendMessage(Component.text("Estado: " + (manager.isEnabled() ? "activado" : "desactivado"), manager.isEnabled() ? NamedTextColor.GREEN : NamedTextColor.RED));
                sender.sendMessage(Component.text("Líneas configuradas: " + manager.getLines().size(), NamedTextColor.GRAY));
            }
            default -> sender.sendMessage(Component.text("Uso: /aetheriummotd <profile|reload|preview|info>", NamedTextColor.YELLOW));
        }
        return true;
    }
}
