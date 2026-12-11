package com.aetherium.motd;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MotdTemplateEngine {
    private static final Pattern MARKER = Pattern.compile("\\{\\{([a-zA-Z0-9_-]+)}}");

    private MotdTemplateEngine() {}

    public static String expand(String input, Map<String, String> templates) {
        if (input == null || input.isEmpty() || templates == null || templates.isEmpty()) {
            return input == null ? "" : input;
        }

        Matcher matcher = MARKER.matcher(input);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            String replacement = templates.get(matcher.group(1));
            matcher.appendReplacement(result,
                    Matcher.quoteReplacement(replacement == null ? matcher.group() : replacement));
        }
        matcher.appendTail(result);
        return result.toString();
    }
}
