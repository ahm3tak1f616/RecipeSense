package com.ahmetakif.recipesense;

import com.ahmetakif.recipesense.api.SkipReason;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class LangAndResourceIntegrityTest {
    private static final Pattern ENTRY_PATTERN = Pattern.compile("\"([^\"]+)\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"");
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("%(?:\\d+\\$)?[sd]");

    @Test
    void langFilesHaveParityValidPlaceholdersAndAllSkipReasons() throws IOException {
        Map<String, String> en = loadLang("src/main/resources/assets/recipesense/lang/en_us.json");
        Map<String, String> tr = loadLang("src/main/resources/assets/recipesense/lang/tr_tr.json");

        assertEquals(en.keySet(), tr.keySet(), "en_us.json and tr_tr.json must have identical keys");
        for (Map.Entry<String, String> entry : en.entrySet()) {
            assertFalse(entry.getValue().isBlank(), "Blank en_us value for " + entry.getKey());
            String trValue = tr.get(entry.getKey());
            assertFalse(trValue.isBlank(), "Blank tr_tr value for " + entry.getKey());
            assertEquals(
                    placeholders(entry.getValue()),
                    placeholders(trValue),
                    "Placeholder mismatch for key " + entry.getKey()
            );
        }

        for (SkipReason reason : SkipReason.values()) {
            String key = "recipesense.skip." + reason.name().toLowerCase(Locale.ROOT);
            assertTrue(en.containsKey(key), "Missing translation key: " + key);
        }
    }

    @Test
    void modMetadataContainsNoCraftsenseLeftovers() throws IOException {
        Path root = Path.of("..").toAbsolutePath().normalize();
        for (String relative : new String[]{
                "neoforge-1.21.1/src/main/resources/META-INF/neoforge.mods.toml",
                "forge-1.20.1/src/main/resources/META-INF/mods.toml"
        }) {
            Path file = root.resolve(relative);
            String content = Files.readString(file, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
            assertFalse(content.contains("craftsense"), "Stale 'craftsense' reference in " + relative);
        }
    }

    private static Map<String, String> loadLang(String path) throws IOException {
        String content = Files.readString(Path.of(path), StandardCharsets.UTF_8);
        Map<String, String> entries = new LinkedHashMap<>();
        Matcher matcher = ENTRY_PATTERN.matcher(content);
        while (matcher.find()) {
            entries.put(matcher.group(1), matcher.group(2));
        }
        assertFalse(entries.isEmpty(), "Failed to parse entries from " + path);
        return entries;
    }

    private static Set<String> placeholders(String text) {
        Set<String> found = new TreeSet<>();
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(text);
        while (matcher.find()) {
            found.add(matcher.group());
        }
        return found;
    }
}
