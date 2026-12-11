package com.aetherium.motd;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EmojiRegistryTest {
    @Test
    void replacesKnownAliasesAndPreservesUnknownAliases() {
        assertEquals("✦ :unknown:", EmojiRegistry.replaceAliases(":star: :unknown:", Map.of(":star:", "✦")));
    }

    @Test
    void safelyHandlesEmptyAliasMap() {
        assertEquals("hello :star:", EmojiRegistry.replaceAliases("hello :star:", Map.of()));
    }
}
