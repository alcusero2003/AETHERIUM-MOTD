package com.aetherium.motd;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MotdTemplateEngineTest {
    @Test
    void replacesKnownTemplatesAndKeepsUnknownMarkers() {
        assertEquals("Hello AETHERIUM {{missing}}",
                MotdTemplateEngine.expand("Hello {{title}} {{missing}}", Map.of("title", "AETHERIUM")));
    }

    @Test
    void doesNotRecursivelyExpandInsertedTemplateValues() {
        assertEquals("{{second}}",
                MotdTemplateEngine.expand("{{first}}", Map.of("first", "{{second}}", "second", "expanded")));
    }

    @Test
    void resolvesLiveServerPlaceholdersWithoutTouchingUnknownMarkers() {
        assertEquals("Online 12/80 | Worlds 3 | {{custom}}",
                MotdTemplateEngine.expand("Online {{online}}/{{max_players}} | Worlds {{world_count}} | {{custom}}",
                        Map.of("online", "12", "max_players", "80", "world_count", "3")));
    }

    @Test
    void handlesNullAndEmptyInputSafely() {
        assertEquals("", MotdTemplateEngine.expand(null, Map.of("title", "AETHERIUM")));
        assertEquals("", MotdTemplateEngine.expand("", Map.of("title", "AETHERIUM")));
    }
}
