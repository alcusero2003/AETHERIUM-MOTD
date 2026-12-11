package com.aetherium.motd;

import java.util.Map;

public final class MotdTemplateEngine {
    private MotdTemplateEngine() {}

    public static String expand(String input, Map<String, String> templates) {
        if (input == null || input.isEmpty() || templates == null || templates.isEmpty()) {
            return input == null ? "" : input;
        }

        String expanded = input;
        for (Map.Entry<String, String> entry : templates.entrySet()) {
            String marker = "{{" + entry.getKey() + "}}";
            expanded = expanded.replace(marker, entry.getValue());
        }
        return expanded;
    }
}
