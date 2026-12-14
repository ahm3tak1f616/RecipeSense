package com.ahmetakif.recipesense.engine;

import com.ahmetakif.recipesense.api.ColonyBridge;
import com.ahmetakif.recipesense.api.ConfigBridge;
import com.ahmetakif.recipesense.api.CrafterHutView;
import com.ahmetakif.recipesense.api.HutModuleKey;
import com.ahmetakif.recipesense.api.RecipeCandidate;
import com.ahmetakif.recipesense.api.ResourceIds;
import com.ahmetakif.recipesense.api.SkipReason;
import com.ahmetakif.recipesense.api.TeachingMode;
import com.ahmetakif.recipesense.api.TeachingResult;
import com.ahmetakif.recipesense.command.ClearReport;
import com.ahmetakif.recipesense.command.PreviewReport;
import com.ahmetakif.recipesense.command.StatusSnapshot;
import com.ahmetakif.recipesense.command.SyncReport;
import com.ahmetakif.recipesense.state.TaughtRecipeTracker;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

public final class RecipeSenseEngine {
    private static final UUID DRY_RUN_TOKEN = new UUID(0L, 0L);

    private final Supplier<? extends ConfigBridge> configSupplier;
    private final TaughtRecipeTracker tracker;
    private final EligibilityFilter eligibilityFilter;
    private final SlotBudgetCalculator slotBudgetCalculator;
    private final DemandResolver demandResolver;
    private final StapleResolver stapleResolver;

    public RecipeSenseEngine(Supplier<? extends ConfigBridge> configSupplier, TaughtRecipeTracker tracker) {
        this(configSupplier, tracker, new DemandResolver(), new StapleResolver());
    }

    public RecipeSenseEngine(
            Supplier<? extends ConfigBridge> configSupplier,
            TaughtRecipeTracker tracker,
            DemandResolver demandResolver,
            StapleResolver stapleResolver
    ) {
        this.configSupplier = Objects.requireNonNull(configSupplier, "configSupplier must not be null");
        this.tracker = Objects.requireNonNull(tracker, "tracker must not be null");
        this.eligibilityFilter = new EligibilityFilter();
        this.slotBudgetCalculator = new SlotBudgetCalculator();
        this.demandResolver = Objects.requireNonNull(demandResolver, "demandResolver must not be null");
        this.stapleResolver = Objects.requireNonNull(stapleResolver, "stapleResolver must not be null");
    }

    public SyncReport scanColony(ColonyBridge colony, boolean dryRun) {
        Objects.requireNonNull(colony, "colony must not be null");
        return runPass(colony, null, false, dryRun);
    }

    public SyncReport syncColony(ColonyBridge colony, String hutFilter) {
        Objects.requireNonNull(colony, "colony must not be null");
        return runPass(colony, hutFilter, true, false);
    }

    public PreviewReport previewColony(ColonyBridge colony) {
        return previewColony(colony, null);
    }

    public PreviewReport previewColony(ColonyBridge colony, String hutFilter) {
        Objects.requireNonNull(colony, "colony must not be null");
        SyncReport report = runPass(colony, hutFilter, true, true);
        List<PreviewReport.PlannedEntry> planned = new ArrayList<>(report.taught().size());
        for (SyncReport.TaughtEntry entry : report.taught()) {
            planned.add(new PreviewReport.PlannedEntry(
                    entry.moduleKey(),
                    entry.hutDisplayName(),
                    entry.recipeId(),
                    entry.outputItemId(),
                    entry.outputCount()
            ));
        }
        return new PreviewReport(
                report.dimensionId(),
                report.colonyId(),
                report.colonyName(),
                report.enabled(),
                report.teachingMode(),
                planned,
                report.skippedCounts()
        );
    }

    public ClearReport clearAutoRecipes(ColonyBridge colony, String hutFilter) {
        Objects.requireNonNull(colony, "colony must not be null");
        List<CrafterHutView> huts = colony.getCrafterHuts();
        pruneStaleColonyState(colony, huts);
        int removedRecipes = 0;
        int modulesCleared = 0;
        int preservedManualRecipes = 0;

        for (CrafterHutView hut : huts) {
            if (!matchesHutFilter(hut, hutFilter)) {
                continue;
            }
            HutModuleKey key = hut.key();
            List<UUID> currentRecipes = hut.currentRecipes();

            Set<UUID> autoTokens = Set.copyOf(tracker.getTrackedTokens(key));
            int manualOnModule = 0;
            for (UUID token : currentRecipes) {
                if (!autoTokens.contains(token)) {
                    manualOnModule++;
                }
            }
            preservedManualRecipes += manualOnModule;

            int removedInModule = 0;
            for (UUID autoToken : autoTokens) {
                if (hut.removeRecipe(autoToken)) {
                    tracker.removeTaught(key, autoToken);
                    removedInModule++;
                }
            }
            if (removedInModule > 0) {
                removedRecipes += removedInModule;
                modulesCleared++;
            }
        }

        return new ClearReport(
                colony.dimensionId(),
                colony.colonyId(),
                colony.colonyName(),
                removedRecipes,
                modulesCleared,
                preservedManualRecipes
        );
    }

    public StatusSnapshot getStatus(ColonyBridge colony) {
        Objects.requireNonNull(colony, "colony must not be null");
        ConfigBridge config = configSupplier.get();
        List<CrafterHutView> huts = colony.getCrafterHuts();

        int totalRecipesOnHuts = 0;
        int autoTrackedRecipes = 0;
        int totalAvailableSlots = 0;

        for (CrafterHutView hut : huts) {
            List<UUID> current = hut.currentRecipes();
            totalRecipesOnHuts += current.size();

            Set<UUID> tracked = tracker.getTrackedTokens(hut.key());
            for (UUID token : current) {
                if (tracked.contains(token)) {
                    autoTrackedRecipes++;
                }
            }

            if (!eligibilityFilter.isHutBlacklisted(hut, config)) {
                totalAvailableSlots += slotBudgetCalculator.computeAvailableSlots(hut, config);
            }
        }

        int manualRecipes = Math.max(0, totalRecipesOnHuts - autoTrackedRecipes);
        int openDemandCount = demandResolver.resolveOpenDemand(colony, huts).size();

        return new StatusSnapshot(
                colony.dimensionId(),
                colony.colonyId(),
                colony.colonyName(),
                config.isEnabled(),
                config.getTeachingMode(),
                config.getReservedFreeSlots(),
                config.getMaxRecipesPerScan(),
                config.getScanIntervalTicks(),
                huts.size(),
                totalRecipesOnHuts,
                autoTrackedRecipes,
                manualRecipes,
                totalAvailableSlots,
                openDemandCount
        );
    }

    private SyncReport runPass(ColonyBridge colony, String hutFilter, boolean manualTrigger, boolean dryRun) {
        ConfigBridge config = configSupplier.get();
        TeachingMode mode = config.getTeachingMode();

        if (!config.isEnabled() || (!manualTrigger && mode == TeachingMode.MANUAL_ONLY)) {
            return new SyncReport(
                    colony.dimensionId(),
                    colony.colonyId(),
                    colony.colonyName(),
                    config.isEnabled(),
                    mode,
                    List.of(),
                    Map.of(),
                    List.of()
            );
        }

        List<CrafterHutView> allHuts = colony.getCrafterHuts();
        if (!dryRun) {
            pruneStaleColonyState(colony, allHuts);
        }

        List<CrafterHutView> targetHuts = new ArrayList<>();
        Map<HutModuleKey, ModuleState> moduleStates = new LinkedHashMap<>();
        for (CrafterHutView hut : allHuts) {
            if (!matchesHutFilter(hut, hutFilter)) {
                continue;
            }
            Map<UUID, String> normalizedByToken = normalizeOutputsByToken(hut.currentRecipeOutputs());
            ModuleState state = new ModuleState(
                    hut,
                    slotBudgetCalculator.computeAvailableSlots(hut, config),
                    normalizedByToken,
                    normalizeOutputs(hut.currentOutputItemIds()),
                    normalizeRecipeIds(hut.currentRecipeIds())
            );
            moduleStates.put(hut.key(), state);
            if (eligibilityFilter.isHutBlacklisted(hut, config)) {
                state.recordSkip(SkipReason.HUT_BLACKLISTED);
            } else {
                targetHuts.add(hut);
            }
        }

        Set<String> colonyKnownOutputs = new HashSet<>();
        for (CrafterHutView hut : allHuts) {
            for (String output : hut.currentOutputItemIds()) {
                String normalized = ResourceIds.normalizeItemId(output);
                if (!normalized.isEmpty()) {
                    colonyKnownOutputs.add(normalized);
                }
            }
        }

        Set<String> activeDemandOutputs = normalizeOutputs(colony.getOpenRequestedItemIds());

        PassContext context = new PassContext(
                colony,
                config,
                dryRun,
                config.getMaxRecipesPerScan(),
                moduleStates,
                colonyKnownOutputs,
                activeDemandOutputs
        );

        List<String> openDemand = demandResolver.resolveOpenDemand(colony, allHuts);
        for (String demandedItem : openDemand) {
            if (context.colonyKnownOutputs.contains(demandedItem)) {
                continue;
            }
            for (CrafterHutView hut : targetHuts) {
                if (teachOutputOnHut(context, hut, demandedItem, true)) {
                    break;
                }
            }
        }

        if (mode == TeachingMode.PROACTIVE && config.isProactiveStaples()) {
            for (CrafterHutView hut : targetHuts) {
                ModuleState state = moduleStates.get(hut.key());
                List<String> staples = stapleResolver.resolveUntaughtStaples(hut, state.knownOutputs);
                for (String stapleItem : staples) {
                    if (state.knownOutputs.contains(stapleItem)) {
                        continue;
                    }
                    teachOutputOnHut(context, hut, stapleItem, false);
                }
            }
        }

        Map<SkipReason, Integer> totalSkips = new EnumMap<>(SkipReason.class);
        List<TeachingResult> moduleResults = new ArrayList<>(moduleStates.size());
        for (ModuleState state : moduleStates.values()) {
            moduleResults.add(new TeachingResult(state.hut.key(), state.taughtTokens, state.skips));
            for (Map.Entry<SkipReason, Integer> skip : state.skips.entrySet()) {
                totalSkips.merge(skip.getKey(), skip.getValue(), Integer::sum);
            }
        }

        return new SyncReport(
                colony.dimensionId(),
                colony.colonyId(),
                colony.colonyName(),
                config.isEnabled(),
                mode,
                context.taughtEntries,
                totalSkips,
                moduleResults
        );
    }

    private void pruneStaleColonyState(ColonyBridge colony, List<CrafterHutView> allHuts) {
        Set<HutModuleKey> activeKeys = new HashSet<>(allHuts.size());
        for (CrafterHutView hut : allHuts) {
            HutModuleKey key = hut.key();
            activeKeys.add(key);
            tracker.retainPresent(key, hut.currentRecipes());
        }
        tracker.retainColonyModules(colony.dimensionId(), colony.colonyId(), activeKeys);
    }

    private boolean teachOutputOnHut(PassContext context, CrafterHutView hut, String outputItemId, boolean allowPrune) {
        ModuleState state = context.moduleStates.get(hut.key());
        String targetOutput = ResourceIds.normalizeItemId(outputItemId);
        if (targetOutput.isEmpty()) {
            return false;
        }
        if (state.knownOutputs.contains(targetOutput)) {
            state.recordSkip(SkipReason.ALREADY_TAUGHT);
            return false;
        }

        List<RecipeCandidate> candidates = context.colony.findCandidatesForOutput(hut, targetOutput);
        if (candidates == null || candidates.isEmpty()) {
            return false;
        }

        for (RecipeCandidate candidate : candidates) {
            String normalizedOutput = ResourceIds.normalizeItemId(candidate.outputItemId());
            String normalizedRecipeId = ResourceIds.normalizeId(candidate.recipeId(), "minecraft");
            if (state.knownOutputs.contains(normalizedOutput) || state.knownRecipeIds.contains(normalizedRecipeId)) {
                state.recordSkip(SkipReason.ALREADY_TAUGHT);
                continue;
            }

            Optional<SkipReason> skipReason = eligibilityFilter.evaluate(context.colony, hut, candidate, context.config);
            if (skipReason.isPresent()) {
                state.recordSkip(skipReason.get());
                continue;
            }

            // Validate cheap compatibility before registering an IRecipeStorage token in MineColonies' RecipeManager.
            if (!hut.isRecipeCompatible(candidate)) {
                state.recordSkip(SkipReason.INCOMPATIBLE_WITH_MODULE);
                continue;
            }

            if (state.availableSlots <= 0 && (!allowPrune || !tryReclaimUnusedSlot(context, state))) {
                state.recordSkip(SkipReason.SLOT_BUDGET_EXHAUSTED);
                break;
            }

            if (context.remainingScanBudget <= 0) {
                state.recordSkip(SkipReason.SCAN_RATE_LIMITED);
                break;
            }

            UUID token;
            if (context.dryRun) {
                token = DRY_RUN_TOKEN;
            } else {
                token = hut.registerRecipeToken(candidate);
                if (token == null) {
                    state.recordSkip(SkipReason.INCOMPATIBLE_WITH_MODULE);
                    continue;
                }
                if (hut.holdsRecipe(token)) {
                    state.recordSkip(SkipReason.ALREADY_TAUGHT);
                    continue;
                }
                if (!hut.canRecipeBeAdded(token) || !hut.addRecipe(token)) {
                    state.recordSkip(SkipReason.INCOMPATIBLE_WITH_MODULE);
                    continue;
                }
                tracker.recordTaught(hut.key(), token);
            }

            state.availableSlots--;
            context.remainingScanBudget--;
            state.activeRecipeOutputs.put(token, normalizedOutput);
            state.knownOutputs.add(normalizedOutput);
            state.knownRecipeIds.add(normalizedRecipeId);
            context.colonyKnownOutputs.add(normalizedOutput);
            state.taughtTokens.add(token);
            context.taughtEntries.add(new SyncReport.TaughtEntry(
                    hut.key(),
                    hut.displayName(),
                    candidate.recipeId(),
                    normalizedOutput,
                    candidate.outputCount(),
                    token
            ));
            return true;
        }
        return false;
    }

    private boolean tryReclaimUnusedSlot(PassContext context, ModuleState state) {
        if (!context.config.isAutoPruneUnused()) {
            return false;
        }
        int usableCap = state.hut.maxRecipes() - Math.max(0, context.config.getReservedFreeSlots());
        if (usableCap <= 0) {
            return false;
        }
        int neededRemovals = state.activeRecipeOutputs.size() - usableCap + 1;
        if (neededRemovals <= 0) {
            state.availableSlots = usableCap - state.activeRecipeOutputs.size();
            return state.availableSlots > 0;
        }

        Set<UUID> trackedAuto = tracker.getTrackedTokens(state.hut.key());
        List<UUID> victims = new ArrayList<>(neededRemovals);

        for (Map.Entry<UUID, String> entry : state.activeRecipeOutputs.entrySet()) {
            UUID token = entry.getKey();
            if (trackedAuto.contains(token)
                    && !state.taughtTokens.contains(token)
                    && !context.activeDemandOutputs.contains(entry.getValue())) {
                victims.add(token);
                if (victims.size() == neededRemovals) {
                    break;
                }
            }
        }

        if (victims.size() < neededRemovals && !context.config.isProtectManualRecipes()) {
            for (Map.Entry<UUID, String> entry : state.activeRecipeOutputs.entrySet()) {
                UUID token = entry.getKey();
                if (!trackedAuto.contains(token)
                        && !state.taughtTokens.contains(token)
                        && !context.activeDemandOutputs.contains(entry.getValue())) {
                    victims.add(token);
                    if (victims.size() == neededRemovals) {
                        break;
                    }
                }
            }
        }

        if (victims.size() < neededRemovals) {
            return false;
        }

        for (UUID victim : victims) {
            if (!context.dryRun) {
                if (!state.hut.removeRecipe(victim)) {
                    return false;
                }
                tracker.removeTaught(state.hut.key(), victim);
            }
            String removedOutput = state.activeRecipeOutputs.remove(victim);
            if (removedOutput != null && !state.activeRecipeOutputs.containsValue(removedOutput)) {
                state.knownOutputs.remove(removedOutput);
                if (!anyModuleKnowsOutput(context, removedOutput)) {
                    context.colonyKnownOutputs.remove(removedOutput);
                }
            }
        }

        state.availableSlots = slotBudgetCalculator.computeAvailableSlots(
                state.hut.maxRecipes(),
                state.activeRecipeOutputs.size(),
                context.config.getReservedFreeSlots()
        );
        return state.availableSlots > 0;
    }

    private static boolean anyModuleKnowsOutput(PassContext context, String normalizedOutput) {
        for (ModuleState moduleState : context.moduleStates.values()) {
            if (moduleState.knownOutputs.contains(normalizedOutput)) {
                return true;
            }
        }
        return false;
    }

    private static Map<UUID, String> normalizeOutputsByToken(Map<UUID, String> rawOutputs) {
        Map<UUID, String> normalized = new LinkedHashMap<>();
        for (Map.Entry<UUID, String> entry : rawOutputs.entrySet()) {
            if (entry.getKey() != null) {
                normalized.put(entry.getKey(), ResourceIds.normalizeItemId(entry.getValue()));
            }
        }
        return normalized;
    }

    private static boolean matchesHutFilter(CrafterHutView hut, String hutFilter) {
        if (hutFilter == null || hutFilter.isBlank() || "all".equalsIgnoreCase(hutFilter.trim())) {
            return true;
        }
        String normalizedFilter = hutFilter.trim().toLowerCase(Locale.ROOT);
        String normalizedType = ResourceIds.normalizeHutTypeId(hut.buildingTypeId());
        String typePath = normalizedType.contains(":")
                ? normalizedType.substring(normalizedType.indexOf(':') + 1)
                : normalizedType;
        return normalizedFilter.equals(normalizedType)
                || normalizedFilter.equals(typePath)
                || normalizedFilter.equals(hut.buildingKey().toLowerCase(Locale.ROOT))
                || normalizedFilter.equals(hut.moduleKey().toLowerCase(Locale.ROOT))
                || normalizedFilter.equals(hut.displayName().trim().toLowerCase(Locale.ROOT));
    }

    private static Set<String> normalizeOutputs(Set<String> rawOutputs) {
        Set<String> normalized = new HashSet<>();
        for (String output : rawOutputs) {
            String id = ResourceIds.normalizeItemId(output);
            if (!id.isEmpty()) {
                normalized.add(id);
            }
        }
        return normalized;
    }

    private static Set<String> normalizeRecipeIds(Set<String> rawIds) {
        Set<String> normalized = new HashSet<>();
        for (String recipeId : rawIds) {
            String id = ResourceIds.normalizeId(recipeId, "minecraft");
            if (!id.isEmpty()) {
                normalized.add(id);
            }
        }
        return normalized;
    }

    private static final class ModuleState {
        private final CrafterHutView hut;
        private final Map<UUID, String> activeRecipeOutputs;
        private final Set<String> knownOutputs;
        private final Set<String> knownRecipeIds;
        private final List<UUID> taughtTokens = new ArrayList<>();
        private final Map<SkipReason, Integer> skips = new EnumMap<>(SkipReason.class);
        private int availableSlots;

        private ModuleState(
                CrafterHutView hut,
                int availableSlots,
                Map<UUID, String> activeRecipeOutputs,
                Set<String> knownOutputs,
                Set<String> knownRecipeIds
        ) {
            this.hut = hut;
            this.availableSlots = availableSlots;
            this.activeRecipeOutputs = activeRecipeOutputs;
            this.knownOutputs = knownOutputs;
            this.knownRecipeIds = knownRecipeIds;
        }

        private void recordSkip(SkipReason reason) {
            skips.merge(reason, 1, Integer::sum);
        }
    }

    private static final class PassContext {
        private final ColonyBridge colony;
        private final ConfigBridge config;
        private final boolean dryRun;
        private final Map<HutModuleKey, ModuleState> moduleStates;
        private final Set<String> colonyKnownOutputs;
        private final Set<String> activeDemandOutputs;
        private final List<SyncReport.TaughtEntry> taughtEntries = new ArrayList<>();
        private int remainingScanBudget;

        private PassContext(
                ColonyBridge colony,
                ConfigBridge config,
                boolean dryRun,
                int remainingScanBudget,
                Map<HutModuleKey, ModuleState> moduleStates,
                Set<String> colonyKnownOutputs,
                Set<String> activeDemandOutputs
        ) {
            this.colony = colony;
            this.config = config;
            this.dryRun = dryRun;
            this.remainingScanBudget = remainingScanBudget;
            this.moduleStates = moduleStates;
            this.colonyKnownOutputs = colonyKnownOutputs;
            this.activeDemandOutputs = activeDemandOutputs;
        }
    }
}
