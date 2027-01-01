package com.ahmetakif.recipesense.engine;

import com.ahmetakif.recipesense.api.RecipeCandidate;
import com.ahmetakif.recipesense.api.RecipeKind;
import com.ahmetakif.recipesense.api.ResourceIds;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

public final class RecipeRanking {
    private static final Pattern UNPACK_PATH_PATTERN = Pattern.compile(
            ".*(?:_from_nuggets|_from_ingots|_from_block|_from_.*_block|_from_raw_|_block_to_).*"
    );

    private RecipeRanking() {
    }

    public static List<String> rankDemandAlternatives(Collection<String> rawItems) {
        if (rawItems == null || rawItems.isEmpty()) {
            return List.of();
        }
        Set<String> deduplicated = new LinkedHashSet<>();
        for (String raw : rawItems) {
            String normalized = ResourceIds.normalizeItemId(raw);
            if (!normalized.isEmpty()) {
                deduplicated.add(normalized);
            }
        }
        if (deduplicated.size() <= 1) {
            return List.copyOf(deduplicated);
        }
        List<String> ranked = new ArrayList<>(deduplicated);
        ranked.sort(Comparator.comparingInt(id -> namespaceTier(ResourceIds.namespaceOf(id, "minecraft"))));
        return List.copyOf(ranked);
    }

    public static int compareCandidates(RecipeCandidate a, RecipeCandidate b) {
        Objects.requireNonNull(a, "a must not be null");
        Objects.requireNonNull(b, "b must not be null");

        int unpackCompare = Boolean.compare(isUnpackingOrCompactConversion(a), isUnpackingOrCompactConversion(b));
        if (unpackCompare != 0) {
            return unpackCompare;
        }

        int tierA = namespaceTier(ResourceIds.namespaceOf(a.recipeId(), "minecraft"));
        int tierB = namespaceTier(ResourceIds.namespaceOf(b.recipeId(), "minecraft"));
        int tierCompare = Integer.compare(tierA, tierB);
        if (tierCompare != 0) {
            return tierCompare;
        }

        int canonicalCompare = Boolean.compare(!hasCanonicalOutputPath(a), !hasCanonicalOutputPath(b));
        if (canonicalCompare != 0) {
            return canonicalCompare;
        }

        return a.recipeId().toLowerCase(Locale.ROOT).compareTo(b.recipeId().toLowerCase(Locale.ROOT));
    }

    public static List<RecipeCandidate> rankCandidates(List<RecipeCandidate> candidates) {
        return rankCandidates(candidates, Function.identity());
    }

    public static <T> List<T> rankCandidates(List<T> items, Function<T, RecipeCandidate> extractor) {
        if (items == null || items.size() <= 1) {
            return items == null ? List.of() : List.copyOf(items);
        }
        List<T> sorted = new ArrayList<>(items);
        sorted.sort((a, b) -> compareCandidates(extractor.apply(a), extractor.apply(b)));
        return List.copyOf(sorted);
    }

    public static boolean isUnpackingOrCompactConversion(RecipeCandidate candidate) {
        if (candidate.kind() != RecipeKind.CRAFTING) {
            return false;
        }
        if (candidate.outputCount() == 9) {
            return true;
        }
        String path = pathOf(candidate.recipeId());
        return UNPACK_PATH_PATTERN.matcher(path).matches();
    }

    private static boolean hasCanonicalOutputPath(RecipeCandidate candidate) {
        String recipePath = pathOf(candidate.recipeId());
        String outputPath = pathOf(candidate.outputItemId());
        return !recipePath.isEmpty() && recipePath.equals(outputPath);
    }

    private static int namespaceTier(String namespace) {
        if ("minecraft".equals(namespace)) {
            return 0;
        }
        if ("minecolonies".equals(namespace)) {
            return 1;
        }
        return 2;
    }

    private static String pathOf(String id) {
        if (id == null) {
            return "";
        }
        String lower = id.trim().toLowerCase(Locale.ROOT);
        int colon = lower.indexOf(':');
        return colon >= 0 ? lower.substring(colon + 1) : lower;
    }
}
