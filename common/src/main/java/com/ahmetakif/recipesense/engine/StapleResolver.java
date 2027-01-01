package com.ahmetakif.recipesense.engine;

import com.ahmetakif.recipesense.api.CrafterHutView;
import com.ahmetakif.recipesense.api.ResourceIds;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class StapleResolver {
    private static final Map<String, List<String>> DEFAULT_STAPLES = buildDefaultStaples();

    private final Map<String, List<String>> staplesByHutType;

    public StapleResolver() {
        this.staplesByHutType = DEFAULT_STAPLES;
    }

    public StapleResolver(Map<String, List<String>> staplesByHutType) {
        Objects.requireNonNull(staplesByHutType, "staplesByHutType must not be null");
        Map<String, List<String>> normalized = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> entry : staplesByHutType.entrySet()) {
            String hutType = ResourceIds.normalizeHutTypeId(entry.getKey());
            if (!hutType.isEmpty() && entry.getValue() != null) {
                normalized.put(hutType, normalizeItems(entry.getValue()));
            }
        }
        this.staplesByHutType = Map.copyOf(normalized);
    }

    public List<String> resolveUntaughtStaples(CrafterHutView hut, Set<String> alreadyKnownOutputs) {
        return resolveUntaughtStaples(hut, alreadyKnownOutputs, Map.of());
    }

    public List<String> resolveUntaughtStaples(
            CrafterHutView hut,
            Set<String> alreadyKnownOutputs,
            Map<String, List<String>> customStaples
    ) {
        Objects.requireNonNull(hut, "hut must not be null");
        Objects.requireNonNull(alreadyKnownOutputs, "alreadyKnownOutputs must not be null");

        String hutType = ResourceIds.normalizeHutTypeId(hut.buildingTypeId());
        List<String> combined = new ArrayList<>();
        if (customStaples != null && !customStaples.isEmpty()) {
            List<String> custom = customStaples.get(hutType);
            if (custom != null && !custom.isEmpty()) {
                for (String item : normalizeItems(custom)) {
                    if (!combined.contains(item)) {
                        combined.add(item);
                    }
                }
            }
        }
        List<String> defaults = staplesByHutType.get(hutType);
        if (defaults != null && !defaults.isEmpty()) {
            for (String item : defaults) {
                if (!combined.contains(item)) {
                    combined.add(item);
                }
            }
        }
        if (combined.isEmpty()) {
            return List.of();
        }

        Set<String> knownOnHut = new HashSet<>(alreadyKnownOutputs);
        for (String existing : hut.currentOutputItemIds()) {
            String normalized = ResourceIds.normalizeItemId(existing);
            if (!normalized.isEmpty()) {
                knownOnHut.add(normalized);
            }
        }

        List<String> untaught = new ArrayList<>();
        for (String staple : combined) {
            if (!knownOnHut.contains(staple)) {
                untaught.add(staple);
            }
        }
        return List.copyOf(untaught);
    }

    private static List<String> normalizeItems(List<String> rawItems) {
        List<String> normalized = new ArrayList<>(rawItems.size());
        for (String item : rawItems) {
            String id = ResourceIds.normalizeItemId(item);
            if (!id.isEmpty()) {
                normalized.add(id);
            }
        }
        return List.copyOf(normalized);
    }

    private static Map<String, List<String>> buildDefaultStaples() {
        Map<String, List<String>> map = new LinkedHashMap<>();
        map.put("minecolonies:sawmill", normalizeItems(List.of(
                "oak_planks", "spruce_planks", "stick", "crafting_table", "chest",
                "oak_slab", "oak_stairs", "oak_door", "bowl"
        )));
        map.put("minecolonies:blacksmith", normalizeItems(List.of(
                "wooden_axe", "wooden_pickaxe", "wooden_shovel", "wooden_hoe",
                "stone_axe", "stone_pickaxe", "stone_shovel", "stone_hoe",
                "iron_axe", "iron_pickaxe", "iron_shovel", "iron_hoe",
                "shears", "bucket", "shield"
        )));
        map.put("minecolonies:stonemason", normalizeItems(List.of(
                "cobblestone_slab", "cobblestone_stairs", "cobblestone_wall",
                "stone_bricks", "stone_brick_slab", "stone_brick_stairs", "furnace"
        )));
        map.put("minecolonies:smeltery", normalizeItems(List.of(
                "iron_ingot", "copper_ingot", "gold_ingot"
        )));
        map.put("minecolonies:stonesmeltery", normalizeItems(List.of(
                "stone", "smooth_stone", "brick", "charcoal", "glass"
        )));
        map.put("minecolonies:baker", normalizeItems(List.of("bread")));
        map.put("minecolonies:mechanic", normalizeItems(List.of(
                "torch", "lantern", "lever", "iron_bars", "rail", "minecart"
        )));
        map.put("minecolonies:fletcher", normalizeItems(List.of(
                "arrow", "bow", "fishing_rod", "lead"
        )));
        map.put("minecolonies:glassblower", normalizeItems(List.of(
                "glass_pane", "glass_bottle"
        )));
        map.put("minecolonies:dyer", normalizeItems(List.of(
                "white_dye", "red_dye", "yellow_dye", "blue_dye"
        )));
        return Map.copyOf(map);
    }
}
