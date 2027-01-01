package com.ahmetakif.recipesense.bridge;

import com.ahmetakif.recipesense.api.ColonyBridge;
import com.ahmetakif.recipesense.api.CrafterHutView;
import com.ahmetakif.recipesense.api.RecipeCandidate;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.buildings.IBuilding;
import com.minecolonies.api.colony.buildings.modules.ICraftingBuildingModule;
import com.minecolonies.api.colony.requestsystem.manager.IRequestManager;
import com.minecolonies.api.colony.requestsystem.request.IRequest;
import com.minecolonies.api.colony.requestsystem.request.RequestState;
import com.minecolonies.api.colony.requestsystem.requestable.IConcreteDeliverable;
import com.minecolonies.api.colony.requestsystem.requestable.IDeliverable;
import com.minecolonies.api.colony.requestsystem.requestable.RequestTag;
import com.minecolonies.api.colony.requestsystem.requestable.crafting.AbstractCrafting;
import com.minecolonies.api.colony.requestsystem.token.IToken;
import com.minecolonies.api.research.IResearchManager;
import com.minecolonies.core.colony.requestsystem.management.IStandardRequestManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.tags.ITagManager;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class MinecoloniesColonyBridge implements ColonyBridge {
    private final ServerLevel level;
    private final IColony colony;
    private final MinecoloniesRecipeIndex recipeIndex;

    public MinecoloniesColonyBridge(
            ServerLevel level,
            IColony colony,
            MinecoloniesRecipeIndex recipeIndex
    ) {
        this.level = level;
        this.colony = colony;
        this.recipeIndex = recipeIndex;
    }

    @Override
    public String dimensionId() {
        return colony.getDimension().location().toString();
    }

    @Override
    public int colonyId() {
        return colony.getID();
    }

    @Override
    public String colonyName() {
        String name = colony.getName();
        return name != null && !name.isBlank() ? name : "Colony #" + colony.getID();
    }

    @Override
    public List<CrafterHutView> getCrafterHuts() {
        var buildingManager = colony.getServerBuildingManager();
        if (buildingManager == null) {
            return List.of();
        }
        Map<?, IBuilding> buildings = buildingManager.getBuildings();
        if (buildings == null || buildings.isEmpty()) {
            return List.of();
        }
        List<CrafterHutView> views = new ArrayList<>();
        for (IBuilding building : buildings.values()) {
            if (building == null || !building.isBuilt() || building.getBuildingLevel() <= 0) {
                continue;
            }
            List<ICraftingBuildingModule> modules = building.getModules(ICraftingBuildingModule.class);
            if (modules == null || modules.isEmpty()) {
                continue;
            }
            for (ICraftingBuildingModule module : modules) {
                if (module != null && MinecoloniesRecipeIndex.supportsCraftingOrSmelting(module)) {
                    views.add(new MinecoloniesCrafterHutView(level, colony, building, module, recipeIndex));
                }
            }
        }
        return List.copyOf(views);
    }

    @Override
    public Set<String> getOpenRequestedItemIds() {
        Set<String> items = new LinkedHashSet<>();
        for (Set<String> group : getOpenDemandGroups()) {
            items.addAll(group);
        }
        return Set.copyOf(items);
    }

    @Override
    public List<Set<String>> getOpenDemandGroups() {
        IRequestManager requestManager = colony.getRequestManager();
        if (requestManager == null) {
            return List.of();
        }

        Set<Set<String>> groups = new LinkedHashSet<>();
        try {
            var playerResolver = requestManager.getPlayerResolver();
            if (playerResolver != null) {
                collectTokens(requestManager, playerResolver.getAllAssignedRequests(), groups);
            }
        } catch (RuntimeException ignored) {
        }
        try {
            var retryingResolver = requestManager.getRetryingRequestResolver();
            if (retryingResolver != null) {
                collectTokens(requestManager, retryingResolver.getAllAssignedRequests(), groups);
            }
        } catch (RuntimeException ignored) {
        }

        if (requestManager instanceof IStandardRequestManager standard) {
            try {
                var store = standard.getRequestIdentitiesDataStore();
                if (store != null && store.getIdentities() != null) {
                    for (IRequest<?> request : store.getIdentities().values()) {
                        extractRequestGroups(request, groups);
                    }
                }
            } catch (RuntimeException ignored) {
            }
        }
        return List.copyOf(groups);
    }

    @Override
    public List<RecipeCandidate> findCandidatesForOutput(CrafterHutView hut, String outputItemId) {
        if (hut instanceof MinecoloniesCrafterHutView mcHut) {
            return mcHut.prepareCandidates(outputItemId);
        }
        return List.of();
    }

    private static final TagKey<Item> WHITELISTED_OUTPUTS = TagKey.create(
            net.minecraft.core.registries.Registries.ITEM,
            new ResourceLocation("recipesense", "whitelisted_outputs")
    );

    @Override
    public boolean hasDatapackOutputWhitelist() {
        ITagManager<Item> tagManager = ForgeRegistries.ITEMS.tags();
        return tagManager != null && !tagManager.getTag(WHITELISTED_OUTPUTS).isEmpty();
    }

    @Override
    public boolean hasCompletedResearch(String researchId) {
        ResourceLocation id = ResourceLocation.tryParse(researchId);
        if (id == null) {
            return false;
        }
        IResearchManager researchManager = colony.getResearchManager();
        if (researchManager == null) {
            return false;
        }
        var tree = researchManager.getResearchTree();
        if (tree != null && tree.hasCompletedResearch(id)) {
            return true;
        }
        var effects = researchManager.getResearchEffects();
        return effects != null && effects.getEffectStrength(id) > 0.0;
    }

    private static void collectTokens(
            IRequestManager requestManager,
            Collection<IToken<?>> tokens,
            Set<Set<String>> outGroups
    ) {
        if (tokens == null || tokens.isEmpty()) {
            return;
        }
        for (IToken<?> token : tokens) {
            if (token == null) {
                continue;
            }
            try {
                IRequest<?> request = requestManager.getRequestForToken(token);
                extractRequestGroups(request, outGroups);
            } catch (RuntimeException ignored) {
            }
        }
    }

    private static void extractRequestGroups(IRequest<?> request, Set<Set<String>> outGroups) {
        if (request == null || !isOpenState(request.getState())) {
            return;
        }
        try {
            Optional<IConcreteDeliverable> concrete = request.getRequestOfType(IConcreteDeliverable.class);
            if (concrete.isPresent()) {
                List<ItemStack> requested = concrete.get().getRequestedItems();
                if (requested != null && !requested.isEmpty()) {
                    Set<String> group = new LinkedHashSet<>();
                    for (ItemStack stack : requested) {
                        addStackItem(stack, group);
                    }
                    if (!group.isEmpty()) {
                        outGroups.add(Set.copyOf(group));
                    }
                }
                return;
            }

            Optional<RequestTag> tagRequest = request.getRequestOfType(RequestTag.class);
            if (tagRequest.isPresent()) {
                TagKey<Item> tag = tagRequest.get().getTag();
                ITagManager<Item> tagManager = ForgeRegistries.ITEMS.tags();
                if (tag != null && tagManager != null) {
                    Set<String> group = new LinkedHashSet<>();
                    for (Item item : tagManager.getTag(tag)) {
                        ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
                        if (key != null) {
                            group.add(key.toString());
                        }
                    }
                    if (!group.isEmpty()) {
                        outGroups.add(Set.copyOf(group));
                    }
                }
                return;
            }

            Optional<AbstractCrafting> crafting = request.getRequestOfType(AbstractCrafting.class);
            if (crafting.isPresent()) {
                Set<String> group = new LinkedHashSet<>();
                addStackItem(crafting.get().getStack(), group);
                if (!group.isEmpty()) {
                    outGroups.add(Set.copyOf(group));
                }
                return;
            }

            if (request.getRequest() instanceof IDeliverable) {
                List<ItemStack> displayStacks = request.getDisplayStacks();
                if (displayStacks != null && !displayStacks.isEmpty()) {
                    Set<String> group = new LinkedHashSet<>();
                    for (ItemStack stack : displayStacks) {
                        addStackItem(stack, group);
                    }
                    if (!group.isEmpty()) {
                        outGroups.add(Set.copyOf(group));
                    }
                }
            }
        } catch (RuntimeException ignored) {
        }
    }

    private static boolean isOpenState(RequestState state) {
        return state == RequestState.CREATED
                || state == RequestState.REPORTED
                || state == RequestState.ASSIGNING
                || state == RequestState.ASSIGNED
                || state == RequestState.IN_PROGRESS
                || state == RequestState.FOLLOWUP_IN_PROGRESS;
    }

    private static void addStackItem(ItemStack stack, Set<String> outItems) {
        if (stack != null && !stack.isEmpty()) {
            ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
            if (key != null) {
                outItems.add(key.toString());
            }
        }
    }
}
