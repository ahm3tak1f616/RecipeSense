package com.ahmetakif.recipesense.state;

import com.ahmetakif.recipesense.api.HutModuleKey;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class TaughtRecipeTracker {
    public record ColonyKey(String dimensionId, int colonyId) {
        public ColonyKey {
            Objects.requireNonNull(dimensionId, "dimensionId must not be null");
        }
    }

    public record ModuleSnapshot(
            String dimensionId,
            int colonyId,
            String buildingKey,
            String moduleKey,
            Set<UUID> recipeTokens
    ) {
        public ModuleSnapshot {
            Objects.requireNonNull(dimensionId, "dimensionId must not be null");
            Objects.requireNonNull(buildingKey, "buildingKey must not be null");
            Objects.requireNonNull(moduleKey, "moduleKey must not be null");
            Objects.requireNonNull(recipeTokens, "recipeTokens must not be null");
            recipeTokens = Set.copyOf(recipeTokens);
        }
    }

    private final Map<HutModuleKey, Set<UUID>> trackedByModule = new LinkedHashMap<>();
    private final Set<ColonyKey> pausedColonies = new LinkedHashSet<>();
    private boolean dirty;

    public void recordTaught(HutModuleKey key, UUID recipeToken) {
        Objects.requireNonNull(key, "key must not be null");
        Objects.requireNonNull(recipeToken, "recipeToken must not be null");
        if (trackedByModule.computeIfAbsent(key, ignored -> new LinkedHashSet<>()).add(recipeToken)) {
            dirty = true;
        }
    }

    public boolean removeTaught(HutModuleKey key, UUID recipeToken) {
        Objects.requireNonNull(key, "key must not be null");
        Objects.requireNonNull(recipeToken, "recipeToken must not be null");
        Set<UUID> tokens = trackedByModule.get(key);
        if (tokens == null) {
            return false;
        }
        boolean removed = tokens.remove(recipeToken);
        if (tokens.isEmpty()) {
            trackedByModule.remove(key);
        }
        if (removed) {
            dirty = true;
        }
        return removed;
    }

    public boolean isAutoTaught(HutModuleKey key, UUID recipeToken) {
        Objects.requireNonNull(key, "key must not be null");
        Objects.requireNonNull(recipeToken, "recipeToken must not be null");
        Set<UUID> tokens = trackedByModule.get(key);
        return tokens != null && tokens.contains(recipeToken);
    }

    public Set<UUID> getTrackedTokens(HutModuleKey key) {
        Objects.requireNonNull(key, "key must not be null");
        Set<UUID> tokens = trackedByModule.get(key);
        return tokens == null ? Set.of() : Collections.unmodifiableSet(tokens);
    }

    public int getTrackedCountForColony(String dimensionId, int colonyId) {
        Objects.requireNonNull(dimensionId, "dimensionId must not be null");
        int count = 0;
        for (Map.Entry<HutModuleKey, Set<UUID>> entry : trackedByModule.entrySet()) {
            HutModuleKey key = entry.getKey();
            if (key.colonyId() == colonyId && key.dimensionId().equals(dimensionId)) {
                count += entry.getValue().size();
            }
        }
        return count;
    }

    // Prune tokens removed from the hut UI so a manually re-taught recipe with the same IToken is never treated as auto-removable.
    public void retainPresent(HutModuleKey key, Collection<UUID> presentOnHut) {
        Objects.requireNonNull(key, "key must not be null");
        Objects.requireNonNull(presentOnHut, "presentOnHut must not be null");
        Set<UUID> tokens = trackedByModule.get(key);
        if (tokens == null) {
            return;
        }
        Set<UUID> presentSet = presentOnHut instanceof Set<UUID> set ? set : new HashSet<>(presentOnHut);
        if (tokens.retainAll(presentSet)) {
            dirty = true;
        }
        if (tokens.isEmpty()) {
            trackedByModule.remove(key);
        }
    }

    public boolean isColonyPaused(String dimensionId, int colonyId) {
        Objects.requireNonNull(dimensionId, "dimensionId must not be null");
        return pausedColonies.contains(new ColonyKey(dimensionId, colonyId));
    }

    public boolean setColonyPaused(String dimensionId, int colonyId, boolean paused) {
        Objects.requireNonNull(dimensionId, "dimensionId must not be null");
        ColonyKey key = new ColonyKey(dimensionId, colonyId);
        boolean changed = paused ? pausedColonies.add(key) : pausedColonies.remove(key);
        if (changed) {
            dirty = true;
        }
        return changed;
    }

    public boolean toggleColonyPaused(String dimensionId, int colonyId) {
        Objects.requireNonNull(dimensionId, "dimensionId must not be null");
        ColonyKey key = new ColonyKey(dimensionId, colonyId);
        boolean nowPaused;
        if (pausedColonies.contains(key)) {
            pausedColonies.remove(key);
            nowPaused = false;
        } else {
            pausedColonies.add(key);
            nowPaused = true;
        }
        dirty = true;
        return nowPaused;
    }

    public Set<ColonyKey> snapshotPausedColonies() {
        return pausedColonies.isEmpty() ? Set.of() : Set.copyOf(pausedColonies);
    }

    public void restorePausedColonies(Collection<ColonyKey> paused) {
        Objects.requireNonNull(paused, "paused must not be null");
        pausedColonies.clear();
        for (ColonyKey key : paused) {
            if (key != null) {
                pausedColonies.add(key);
            }
        }
        dirty = false;
    }

    public Set<ColonyKey> getTrackedColonies() {
        if (trackedByModule.isEmpty() && pausedColonies.isEmpty()) {
            return Set.of();
        }
        Set<ColonyKey> colonies = new LinkedHashSet<>();
        for (HutModuleKey key : trackedByModule.keySet()) {
            colonies.add(new ColonyKey(key.dimensionId(), key.colonyId()));
        }
        colonies.addAll(pausedColonies);
        return Set.copyOf(colonies);
    }

    public void retainColonyModules(String dimensionId, int colonyId, Set<HutModuleKey> activeModules) {
        Objects.requireNonNull(dimensionId, "dimensionId must not be null");
        Objects.requireNonNull(activeModules, "activeModules must not be null");
        if (trackedByModule.keySet().removeIf(
                key -> key.colonyId() == colonyId
                        && key.dimensionId().equals(dimensionId)
                        && !activeModules.contains(key)
        )) {
            dirty = true;
        }
    }

    public void clearColony(String dimensionId, int colonyId) {
        Objects.requireNonNull(dimensionId, "dimensionId must not be null");
        boolean removedModules = trackedByModule.keySet().removeIf(
                key -> key.colonyId() == colonyId && key.dimensionId().equals(dimensionId)
        );
        boolean removedPaused = pausedColonies.remove(new ColonyKey(dimensionId, colonyId));
        if (removedModules || removedPaused) {
            dirty = true;
        }
    }

    public List<ModuleSnapshot> snapshot() {
        if (trackedByModule.isEmpty()) {
            return List.of();
        }
        List<ModuleSnapshot> snapshots = new ArrayList<>(trackedByModule.size());
        for (Map.Entry<HutModuleKey, Set<UUID>> entry : trackedByModule.entrySet()) {
            Set<UUID> tokens = entry.getValue();
            if (!tokens.isEmpty()) {
                HutModuleKey key = entry.getKey();
                snapshots.add(new ModuleSnapshot(
                        key.dimensionId(),
                        key.colonyId(),
                        key.buildingKey(),
                        key.moduleKey(),
                        tokens
                ));
            }
        }
        return List.copyOf(snapshots);
    }

    public void restore(Collection<ModuleSnapshot> snapshots) {
        Objects.requireNonNull(snapshots, "snapshots must not be null");
        trackedByModule.clear();
        for (ModuleSnapshot snapshot : snapshots) {
            if (snapshot == null || snapshot.recipeTokens().isEmpty()) {
                continue;
            }
            HutModuleKey key = new HutModuleKey(
                    snapshot.dimensionId(),
                    snapshot.colonyId(),
                    snapshot.buildingKey(),
                    snapshot.moduleKey()
            );
            trackedByModule.computeIfAbsent(key, ignored -> new LinkedHashSet<>()).addAll(snapshot.recipeTokens());
        }
        dirty = false;
    }

    public boolean consumeDirty() {
        if (!dirty) {
            return false;
        }
        dirty = false;
        return true;
    }
}
