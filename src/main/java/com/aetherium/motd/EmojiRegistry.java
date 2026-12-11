package com.aetherium.motd;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class EmojiRegistry {
    private static final Pattern ALIAS = Pattern.compile(":([a-zA-Z0-9_+-]+):");

    private EmojiRegistry() {}

    public static String replaceAliases(String input, Map<String, String> aliases) {
        if (input == null || aliases == null || aliases.isEmpty()) return input == null ? "" : input;

        Matcher matcher = ALIAS.matcher(input);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            String token = matcher.group();
            String replacement = aliases.get(token);
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement == null ? token : replacement));
        }
        matcher.appendTail(result);
        return result.toString();
    }
}
