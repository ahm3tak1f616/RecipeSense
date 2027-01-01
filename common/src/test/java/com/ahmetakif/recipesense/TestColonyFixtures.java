package com.ahmetakif.recipesense;

import com.ahmetakif.recipesense.api.ColonyBridge;
import com.ahmetakif.recipesense.api.CrafterHutView;
import com.ahmetakif.recipesense.api.RecipeCandidate;
import com.ahmetakif.recipesense.api.RecipeKind;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

final class TestColonyFixtures {
    private TestColonyFixtures() {
    }

    static RecipeCandidate craftingRecipe(String itemId) {
        return craftingRecipe(itemId, 1, 5, Set.of(), Set.of());
    }

    static RecipeCandidate craftingRecipeWithId(String recipeId, String outputItemId) {
        String out = outputItemId.contains(":") ? outputItemId : "minecraft:" + outputItemId;
        return new RecipeCandidate(
                recipeId,
                out,
                1,
                RecipeKind.CRAFTING,
                Set.of(),
                1,
                5,
                Set.of(),
                Set.of()
        );
    }

    static RecipeCandidate craftingRecipe(
            String itemId,
            int minLevel,
            int maxLevel,
            Set<String> requiredResearch,
            Set<String> excludedResearch
    ) {
        String id = itemId.contains(":") ? itemId : "minecraft:" + itemId;
        return new RecipeCandidate(
                id,
                id,
                1,
                RecipeKind.CRAFTING,
                Set.of(),
                minLevel,
                maxLevel,
                requiredResearch,
                excludedResearch
        );
    }

    static RecipeCandidate smeltingRecipe(String itemId) {
        String id = itemId.contains(":") ? itemId : "minecraft:" + itemId;
        return new RecipeCandidate(
                id + "_smelting",
                id,
                1,
                RecipeKind.SMELTING,
                Set.of(),
                1,
                5,
                Set.of(),
                Set.of()
        );
    }

    static final class FakeColonyBridge implements ColonyBridge {
        private final String dimensionId;
        private final int colonyId;
        private final String colonyName;
        private final List<FakeCrafterHutView> huts = new ArrayList<>();
        private final Set<String> openRequestedItems = new LinkedHashSet<>();
        private final List<Set<String>> openDemandGroups = new ArrayList<>();
        private final Set<String> completedResearch = new HashSet<>();
        private final Map<String, List<RecipeCandidate>> globalCandidatesByOutput = new HashMap<>();

        FakeColonyBridge(int colonyId, String colonyName) {
            this("minecraft:overworld", colonyId, colonyName);
        }

        FakeColonyBridge(String dimensionId, int colonyId, String colonyName) {
            this.dimensionId = dimensionId;
            this.colonyId = colonyId;
            this.colonyName = colonyName;
        }

        FakeCrafterHutView addHut(String buildingKey, String moduleKey, String buildingTypeId, int level, int maxRecipes) {
            FakeCrafterHutView hut = new FakeCrafterHutView(
                    dimensionId,
                    colonyId,
                    buildingKey,
                    moduleKey,
                    buildingTypeId,
                    buildingTypeId + " (" + moduleKey + ")",
                    level,
                    maxRecipes
            );
            huts.add(hut);
            return hut;
        }

        void removeHut(FakeCrafterHutView hut) {
            huts.remove(hut);
        }

        void addOpenRequest(String itemId) {
            openRequestedItems.add(itemId);
            openDemandGroups.add(Set.of(itemId));
        }

        void addOpenDemandGroup(Set<String> alternatives) {
            openRequestedItems.addAll(alternatives);
            openDemandGroups.add(Set.copyOf(alternatives));
        }

        void clearOpenRequests() {
            openRequestedItems.clear();
            openDemandGroups.clear();
        }

        void completeResearch(String researchId) {
            completedResearch.add(researchId);
        }

        void addCandidate(RecipeCandidate candidate) {
            globalCandidatesByOutput.computeIfAbsent(candidate.outputItemId(), ignored -> new ArrayList<>()).add(candidate);
        }

        @Override
        public String dimensionId() {
            return dimensionId;
        }

        @Override
        public int colonyId() {
            return colonyId;
        }

        @Override
        public String colonyName() {
            return colonyName;
        }

        @Override
        public List<CrafterHutView> getCrafterHuts() {
            return List.copyOf(huts);
        }

        @Override
        public Set<String> getOpenRequestedItemIds() {
            return Collections.unmodifiableSet(new LinkedHashSet<>(openRequestedItems));
        }

        @Override
        public List<Set<String>> getOpenDemandGroups() {
            return List.copyOf(openDemandGroups);
        }

        @Override
        public List<RecipeCandidate> findCandidatesForOutput(CrafterHutView hut, String outputItemId) {
            if (hut instanceof FakeCrafterHutView fake && !fake.localCandidates.isEmpty()) {
                List<RecipeCandidate> local = fake.localCandidates.get(outputItemId);
                if (local != null) {
                    return List.copyOf(local);
                }
            }
            List<RecipeCandidate> global = globalCandidatesByOutput.get(outputItemId);
            return global == null ? List.of() : List.copyOf(global);
        }

        @Override
        public boolean hasCompletedResearch(String researchId) {
            return completedResearch.contains(researchId);
        }
    }

    static final class FakeCrafterHutView implements CrafterHutView {
        private final String dimensionId;
        private final int colonyId;
        private final String buildingKey;
        private final String moduleKey;
        private final String buildingTypeId;
        private final String displayName;
        private final int buildingLevel;
        private final int maxRecipes;
        private final Map<UUID, RecipeCandidate> storedRecipes = new LinkedHashMap<>();
        private final Map<UUID, RecipeCandidate> registeredTokens = new HashMap<>();
        private final Map<String, List<RecipeCandidate>> localCandidates = new HashMap<>();
        private final List<String> registeredRecipeIds = new ArrayList<>();
        private final List<UUID> addedTokens = new ArrayList<>();
        private final List<UUID> removedTokens = new ArrayList<>();
        private Predicate<RecipeCandidate> compatibilityPredicate = candidate -> true;
        private Predicate<UUID> canBeAddedPredicate = token -> true;

        FakeCrafterHutView(
                String dimensionId,
                int colonyId,
                String buildingKey,
                String moduleKey,
                String buildingTypeId,
                String displayName,
                int buildingLevel,
                int maxRecipes
        ) {
            this.dimensionId = dimensionId;
            this.colonyId = colonyId;
            this.buildingKey = buildingKey;
            this.moduleKey = moduleKey;
            this.buildingTypeId = buildingTypeId;
            this.displayName = displayName;
            this.buildingLevel = buildingLevel;
            this.maxRecipes = maxRecipes;
        }

        UUID seedManualRecipe(RecipeCandidate candidate) {
            UUID token = tokenFor(candidate.recipeId());
            registeredTokens.put(token, candidate);
            storedRecipes.put(token, candidate);
            return token;
        }

        void addLocalCandidate(RecipeCandidate candidate) {
            localCandidates.computeIfAbsent(candidate.outputItemId(), ignored -> new ArrayList<>()).add(candidate);
        }

        void setCompatibilityPredicate(Predicate<RecipeCandidate> compatibilityPredicate) {
            this.compatibilityPredicate = compatibilityPredicate;
        }

        void setCanBeAddedPredicate(Predicate<UUID> canBeAddedPredicate) {
            this.canBeAddedPredicate = canBeAddedPredicate;
        }

        void deleteRecipeFromUi(UUID token) {
            storedRecipes.remove(token);
        }

        List<String> registeredRecipeIds() {
            return List.copyOf(registeredRecipeIds);
        }

        List<UUID> addedTokens() {
            return List.copyOf(addedTokens);
        }

        List<UUID> removedTokens() {
            return List.copyOf(removedTokens);
        }

        private static UUID tokenFor(String recipeId) {
            return UUID.nameUUIDFromBytes(recipeId.getBytes(StandardCharsets.UTF_8));
        }

        @Override
        public String dimensionId() {
            return dimensionId;
        }

        @Override
        public int colonyId() {
            return colonyId;
        }

        @Override
        public String buildingKey() {
            return buildingKey;
        }

        @Override
        public String moduleKey() {
            return moduleKey;
        }

        @Override
        public String buildingTypeId() {
            return buildingTypeId;
        }

        @Override
        public String displayName() {
            return displayName;
        }

        @Override
        public int buildingLevel() {
            return buildingLevel;
        }

        @Override
        public int maxRecipes() {
            return maxRecipes;
        }

        @Override
        public List<UUID> currentRecipes() {
            return List.copyOf(storedRecipes.keySet());
        }

        @Override
        public Map<UUID, String> currentRecipeOutputs() {
            Map<UUID, String> outputs = new LinkedHashMap<>();
            for (Map.Entry<UUID, RecipeCandidate> entry : storedRecipes.entrySet()) {
                outputs.put(entry.getKey(), entry.getValue().outputItemId());
            }
            return Collections.unmodifiableMap(outputs);
        }

        @Override
        public Set<String> currentRecipeIds() {
            Set<String> ids = new HashSet<>();
            for (RecipeCandidate candidate : storedRecipes.values()) {
                ids.add(candidate.recipeId());
            }
            return Set.copyOf(ids);
        }

        @Override
        public boolean holdsRecipe(UUID recipeToken) {
            return storedRecipes.containsKey(recipeToken);
        }

        @Override
        public boolean isRecipeCompatible(RecipeCandidate candidate) {
            return compatibilityPredicate.test(candidate);
        }

        @Override
        public UUID registerRecipeToken(RecipeCandidate candidate) {
            registeredRecipeIds.add(candidate.recipeId());
            UUID token = tokenFor(candidate.recipeId());
            registeredTokens.put(token, candidate);
            return token;
        }

        @Override
        public boolean canRecipeBeAdded(UUID recipeToken) {
            RecipeCandidate candidate = registeredTokens.get(recipeToken);
            return candidate != null
                    && storedRecipes.size() < maxRecipes
                    && canBeAddedPredicate.test(recipeToken);
        }

        @Override
        public boolean addRecipe(UUID recipeToken) {
            RecipeCandidate candidate = registeredTokens.get(recipeToken);
            if (candidate == null || !canRecipeBeAdded(recipeToken)) {
                return false;
            }
            storedRecipes.put(recipeToken, candidate);
            addedTokens.add(recipeToken);
            return true;
        }

        @Override
        public boolean removeRecipe(UUID recipeToken) {
            if (storedRecipes.remove(recipeToken) != null) {
                removedTokens.add(recipeToken);
                return true;
            }
            return false;
        }
    }
}
