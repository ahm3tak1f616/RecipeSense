package com.ahmetakif.recipesense;

import com.ahmetakif.recipesense.api.ResourceIds;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ResourceIdsTest {
    @Test
    void normalizesIdsAndTags() {
        assertEquals("minecraft:oak_planks", ResourceIds.normalizeItemId("oak_planks"));
        assertEquals("minecraft:oak_planks", ResourceIds.normalizeItemId("  MINECRAFT:OAK_PLANKS  "));
        assertEquals("c:ingots/brass", ResourceIds.normalizeTagId(" #C:Ingots/Brass "));
        assertEquals("minecolonies:sawmill", ResourceIds.normalizeHutTypeId("sawmill"));
        assertEquals("", ResourceIds.normalizeItemId(null));
        assertEquals("", ResourceIds.normalizeItemId("   "));
        assertEquals("", ResourceIds.normalizeItemId(":bad"));
        assertEquals("", ResourceIds.normalizeItemId("bad:"));
        assertEquals("", ResourceIds.normalizeTagId("#"));
    }

    @Test
    void extractsNamespacesAndIdentifiesBuiltins() {
        assertEquals("create", ResourceIds.normalizeNamespace("Create:Brass_Ingot"));
        assertEquals("minecraft", ResourceIds.namespaceOf("oak_planks", "minecraft"));
        assertEquals("minecolonies", ResourceIds.namespaceOf("", "minecolonies"));
        assertTrue(ResourceIds.isBuiltinNamespace("minecraft"));
        assertTrue(ResourceIds.isBuiltinNamespace("minecolonies"));
        assertFalse(ResourceIds.isBuiltinNamespace("create"));
    }
}
