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
    void handlesNullAndEmptyInputSafely() {
        assertEquals("", MotdTemplateEngine.expand(null, Map.of("title", "AETHERIUM")));
        assertEquals("", MotdTemplateEngine.expand("", Map.of("title", "AETHERIUM")));
    }
}
