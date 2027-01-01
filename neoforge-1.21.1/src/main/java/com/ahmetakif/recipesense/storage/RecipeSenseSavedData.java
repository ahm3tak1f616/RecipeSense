package com.ahmetakif.recipesense.storage;

import com.ahmetakif.recipesense.state.TaughtRecipeTracker;
import com.minecolonies.api.colony.requestsystem.StandardFactoryController;
import com.minecolonies.api.colony.requestsystem.token.IToken;
import com.minecolonies.api.colony.requestsystem.token.StandardToken;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class RecipeSenseSavedData extends SavedData {
    public static final String DATA_NAME = "recipesense_taught_recipes";

    private static final String TAG_MODULES = "modules";
    private static final String TAG_PAUSED_COLONIES = "paused_colonies";
    private static final String TAG_DIMENSION = "dimension";
    private static final String TAG_COLONY_ID = "colony_id";
    private static final String TAG_BUILDING_KEY = "building_key";
    private static final String TAG_MODULE_KEY = "module_key";
    private static final String TAG_TOKENS = "tokens";

    private static final SavedData.Factory<RecipeSenseSavedData> FACTORY = new SavedData.Factory<>(
            RecipeSenseSavedData::new,
            RecipeSenseSavedData::load
    );

    private final TaughtRecipeTracker tracker = new TaughtRecipeTracker();

    public static RecipeSenseSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public TaughtRecipeTracker tracker() {
        return tracker;
    }

    public void syncDirtyState() {
        if (tracker.consumeDirty()) {
            setDirty();
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag modulesTag = new ListTag();
        StandardFactoryController factory = StandardFactoryController.getInstance();

        for (TaughtRecipeTracker.ModuleSnapshot module : tracker.snapshot()) {
            CompoundTag moduleTag = new CompoundTag();
            moduleTag.putString(TAG_DIMENSION, module.dimensionId());
            moduleTag.putInt(TAG_COLONY_ID, module.colonyId());
            moduleTag.putString(TAG_BUILDING_KEY, module.buildingKey());
            moduleTag.putString(TAG_MODULE_KEY, module.moduleKey());

            ListTag tokensTag = new ListTag();
            for (UUID recipeId : module.recipeTokens()) {
                tokensTag.add(factory.serializeTag(provider, new StandardToken(recipeId)));
            }
            moduleTag.put(TAG_TOKENS, tokensTag);
            modulesTag.add(moduleTag);
        }

        tag.put(TAG_MODULES, modulesTag);

        ListTag pausedTag = new ListTag();
        for (TaughtRecipeTracker.ColonyKey colonyKey : tracker.snapshotPausedColonies()) {
            CompoundTag entry = new CompoundTag();
            entry.putString(TAG_DIMENSION, colonyKey.dimensionId());
            entry.putInt(TAG_COLONY_ID, colonyKey.colonyId());
            pausedTag.add(entry);
        }
        tag.put(TAG_PAUSED_COLONIES, pausedTag);
        return tag;
    }

    private static RecipeSenseSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        RecipeSenseSavedData data = new RecipeSenseSavedData();
        if (!tag.contains(TAG_MODULES, Tag.TAG_LIST)) {
            return data;
        }

        ListTag modulesTag = tag.getList(TAG_MODULES, Tag.TAG_COMPOUND);
        List<TaughtRecipeTracker.ModuleSnapshot> snapshots = new ArrayList<>(modulesTag.size());
        StandardFactoryController factory = StandardFactoryController.getInstance();

        for (int i = 0; i < modulesTag.size(); i++) {
            CompoundTag moduleTag = modulesTag.getCompound(i);
            String dimension = moduleTag.getString(TAG_DIMENSION);
            int colonyId = moduleTag.getInt(TAG_COLONY_ID);
            String buildingKey = moduleTag.getString(TAG_BUILDING_KEY);
            String moduleKey = moduleTag.getString(TAG_MODULE_KEY);
            if (dimension.isBlank() || buildingKey.isBlank() || moduleKey.isBlank()) {
                continue;
            }

            ListTag tokensTag = moduleTag.getList(TAG_TOKENS, Tag.TAG_COMPOUND);
            Set<UUID> tokens = new LinkedHashSet<>();
            for (int j = 0; j < tokensTag.size(); j++) {
                CompoundTag tokenTag = tokensTag.getCompound(j);
                try {
                    IToken<?> token = factory.deserializeTag(provider, tokenTag);
                    if (token != null && token.getIdentifier() instanceof UUID id) {
                        tokens.add(id);
                    }
                } catch (RuntimeException ignored) {
                }
            }

            if (!tokens.isEmpty()) {
                snapshots.add(new TaughtRecipeTracker.ModuleSnapshot(dimension, colonyId, buildingKey, moduleKey, tokens));
            }
        }

        data.tracker.restore(snapshots);

        if (tag.contains(TAG_PAUSED_COLONIES, Tag.TAG_LIST)) {
            ListTag pausedTag = tag.getList(TAG_PAUSED_COLONIES, Tag.TAG_COMPOUND);
            Set<TaughtRecipeTracker.ColonyKey> paused = new LinkedHashSet<>();
            for (int i = 0; i < pausedTag.size(); i++) {
                CompoundTag entry = pausedTag.getCompound(i);
                String dimension = entry.getString(TAG_DIMENSION);
                if (!dimension.isBlank()) {
                    paused.add(new TaughtRecipeTracker.ColonyKey(dimension, entry.getInt(TAG_COLONY_ID)));
                }
            }
            data.tracker.restorePausedColonies(paused);
        }
        return data;
    }
}
