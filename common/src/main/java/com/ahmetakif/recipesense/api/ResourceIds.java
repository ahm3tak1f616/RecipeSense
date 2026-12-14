package com.ahmetakif.recipesense.api;

import java.util.Locale;

public final class ResourceIds {
    private ResourceIds() {
    }

    public static String normalizeId(String raw, String defaultNamespace) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("#")) {
            trimmed = trimmed.substring(1).trim();
        }
        if (trimmed.isEmpty()) {
            return "";
        }
        String lower = trimmed.toLowerCase(Locale.ROOT);
        int colon = lower.indexOf(':');
        if (colon < 0) {
            return defaultNamespace.toLowerCase(Locale.ROOT) + ":" + lower;
        }
        if (colon == 0 || colon == lower.length() - 1) {
            return "";
        }
        return lower;
    }

    public static String normalizeItemId(String raw) {
        return normalizeId(raw, "minecraft");
    }

    public static String normalizeTagId(String raw) {
        return normalizeId(raw, "minecraft");
    }

    public static String normalizeHutTypeId(String raw) {
        return normalizeId(raw, "minecolonies");
    }

    public static String normalizeNamespace(String raw) {
        if (raw == null) {
            return "";
        }
        String lower = raw.trim().toLowerCase(Locale.ROOT);
        if (lower.isEmpty()) {
            return "";
        }
        int colon = lower.indexOf(':');
        return colon >= 0 ? lower.substring(0, colon) : lower;
    }

    public static String namespaceOf(String id, String defaultNamespace) {
        if (id == null || id.isBlank()) {
            return defaultNamespace.toLowerCase(Locale.ROOT);
        }
        String lower = id.trim().toLowerCase(Locale.ROOT);
        int colon = lower.indexOf(':');
        return colon > 0 ? lower.substring(0, colon) : defaultNamespace.toLowerCase(Locale.ROOT);
    }

    public static boolean isBuiltinNamespace(String namespace) {
        return "minecraft".equals(namespace) || "minecolonies".equals(namespace);
    }
}
