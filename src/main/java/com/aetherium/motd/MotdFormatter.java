package com.aetherium.motd;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

public final class MotdFormatter {
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private MotdFormatter() {}

    public static Component parse(String input) {
        return MINI_MESSAGE.deserialize(input == null ? "" : input);
    }
}
