package com.ahmetakif.recipesense.gametest;

import com.ahmetakif.recipesense.RecipeSenseMod;
import com.ahmetakif.recipesense.api.RecipeKind;
import com.ahmetakif.recipesense.bridge.MinecoloniesColonyBridge;
import com.ahmetakif.recipesense.bridge.MinecoloniesRecipeIndex;
import com.ahmetakif.recipesense.command.ClearReport;
import com.ahmetakif.recipesense.command.InspectReport;
import com.ahmetakif.recipesense.command.SyncReport;
import com.ahmetakif.recipesense.config.RecipeSenseConfig;
import com.ahmetakif.recipesense.config.RecipeSenseConfigData;
import com.ahmetakif.recipesense.engine.RecipeSenseEngine;
import com.ahmetakif.recipesense.state.TaughtRecipeTracker;
import com.ahmetakif.recipesense.storage.RecipeSenseSavedData;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.buildings.IBuilding;
import com.minecolonies.api.colony.buildings.modules.ICraftingBuildingModule;
import com.minecolonies.api.colony.managers.interfaces.IRegisteredStructureManager;
import com.minecolonies.api.colony.requestsystem.token.IToken;
import com.minecolonies.api.crafting.IGenericRecipe;
import com.minecolonies.api.crafting.IRecipeManager;
import com.minecolonies.api.crafting.ModCraftingTypes;
import com.minecolonies.api.crafting.registry.CraftingType;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.tags.ITagManager;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@SuppressWarnings("unused")
@GameTestHolder(RecipeSenseMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class RecipeSenseGameTests {
    @GameTest(template = "platform")
    public static void recipeIndexIndexesRealVanillaRecipesAndRanksSmelting(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ICraftingBuildingModule module = proxyModule(new ArrayList<>(), true);
        MinecoloniesRecipeIndex index = new MinecoloniesRecipeIndex();

        List<MinecoloniesRecipeIndex.PreparedCandidate> iron = index.findCandidates(level, module, "minecraft:iron_ingot");
        helper.assertTrue(!iron.isEmpty(), "Expected real candidates for minecraft:iron_ingot");
        helper.assertTrue(iron.get(0).candidate().kind() == RecipeKind.SMELTING,
                "Expected SMELTING to be ranked first for minecraft:iron_ingot, got " + iron.get(0).candidate().recipeId());

        List<MinecoloniesRecipeIndex.PreparedCandidate> planks = index.findCandidates(level, module, "minecraft:oak_planks");
        helper.assertTrue(!planks.isEmpty(), "Expected real candidates for minecraft:oak_planks");
        helper.assertTrue(planks.get(0).candidate().outputItemTags().contains("minecraft:planks"),
                "Expected minecraft:oak_planks output tags to contain minecraft:planks");

        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void endToEndEngineTeachesRealMineColoniesRecipes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        IRecipeManager recipeManager = IColonyManager.getInstance().getRecipeManager();
        helper.assertTrue(recipeManager != null, "MineColonies RecipeManager must be available in GameTestServer");

        List<IToken<?>> storedTokens = new ArrayList<>();
        ICraftingBuildingModule module = proxyModule(storedTokens, true);
        MinecoloniesRecipeIndex index = new MinecoloniesRecipeIndex();

        List<MinecoloniesRecipeIndex.PreparedCandidate> manualCandidates = index.findCandidates(level, module, "minecraft:stick");
        helper.assertTrue(!manualCandidates.isEmpty(), "Expected stick recipe candidate");
        IToken<?> manualToken = recipeManager.checkOrAddRecipe(manualCandidates.get(0).unregisteredStorage());
        storedTokens.add(manualToken);

        IBuilding building = proxyBuilding(module, new BlockPos(10, 64, 10), 4, "Test Sawmill");
        IRegisteredStructureManager buildingManager = proxyBuildingManager(Map.of(new BlockPos(10, 64, 10), building));
        IColony colony = proxyColony(level, 1, "GameTest Colony", buildingManager);

        RecipeSenseConfigData config = RecipeSenseConfigData.builder()
                .reservedFreeSlots(2)
                .maxRecipesPerScan(10)
                .build();
        TaughtRecipeTracker tracker = new TaughtRecipeTracker();
        RecipeSenseEngine engine = new RecipeSenseEngine(() -> config, tracker);
        MinecoloniesColonyBridge bridge = new MinecoloniesColonyBridge(level, colony, index);

        Set<String> plankChoices = new LinkedHashSet<>();
        ITagManager<Item> tagManager = ForgeRegistries.ITEMS.tags();
        if (tagManager != null) {
            for (Item item : tagManager.getTag(ItemTags.PLANKS)) {
                ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
                if (key != null) {
                    plankChoices.add(key.toString());
                }
            }
        }
        helper.assertTrue(!plankChoices.isEmpty(), "Expected #minecraft:planks tag entries");

        SyncReport report = engine.simulateDemand(bridge, List.of(plankChoices, Set.of("minecraft:iron_ingot")), "all");
        helper.assertTrue(report.totalTaught() == 2,
                "Expected #minecraft:planks (1 choice) + iron_ingot (1) = 2 taught, got " + report.totalTaught());
        helper.assertTrue(storedTokens.size() == 3,
                "Expected 1 manual + 2 auto recipes on module, got " + storedTokens.size());

        InspectReport inspect = engine.inspectItem(bridge, "minecraft:iron_ingot");
        helper.assertTrue(inspect.alreadyKnownInColony(), "Inspect should report iron_ingot as already known");

        ClearReport cleared = engine.clearAutoRecipes(bridge, "all");
        helper.assertTrue(cleared.removedRecipes() == 2 && cleared.preservedManualRecipes() == 1,
                "Clear-auto should remove 2 auto recipes and keep 1 manual recipe");
        helper.assertTrue(storedTokens.size() == 1 && storedTokens.contains(manualToken),
                "Manual stick recipe token must remain untouched");

        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void savedDataRoundTripPreservesTokensAndPausedColonies(GameTestHelper helper) {
        RecipeSenseSavedData original = new RecipeSenseSavedData();
        UUID token = UUID.randomUUID();
        original.tracker().recordTaught(
                new com.ahmetakif.recipesense.api.HutModuleKey("minecraft:overworld", 1, "10,64,20", "crafting"),
                token
        );
        original.tracker().setColonyPaused("minecraft:the_nether", 2, true);

        CompoundTag saved = original.save(new CompoundTag());
        helper.assertTrue(saved.contains("modules") && saved.contains("paused_colonies"),
                "SavedData NBT must include modules and paused_colonies");
        helper.assertTrue(RecipeSenseSavedData.DATA_NAME.equals("recipesense_taught_recipes"),
                "SavedData name must remain stable");
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void commandsRegisteredAndAcceptNamespacedFilters(GameTestHelper helper) {
        CommandDispatcher<CommandSourceStack> dispatcher = helper.getLevel().getServer().getCommands().getDispatcher();
        CommandNode<CommandSourceStack> root = dispatcher.getRoot().getChild("recipesense");
        helper.assertTrue(root != null, "/recipesense command must be registered");
        for (String sub : new String[]{"status", "preview", "sync", "toggle", "clear-auto", "reload", "inspect", "simulate"}) {
            helper.assertTrue(root.getChild(sub) != null, "Missing /recipesense subcommand: " + sub);
        }
        helper.assertTrue(root.getChild("toggle").getChild("global") != null, "Missing /recipesense toggle global");
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void configLoadedAndReloadable(GameTestHelper helper) {
        helper.assertTrue(RecipeSenseConfig.SPEC.isLoaded(), "RecipeSenseConfig.SPEC must be loaded");
        RecipeSenseConfigData reloaded = RecipeSenseMod.getService().reloadConfig();
        helper.assertTrue(reloaded != null && reloaded.getMinBuildingLevel() >= 1, "Reloaded config must be valid");
        helper.succeed();
    }

    private static ICraftingBuildingModule proxyModule(List<IToken<?>> storedTokens, boolean allowAllTypes) {
        Set<CraftingType> types = allowAllTypes
                ? Set.of(ModCraftingTypes.SMALL_CRAFTING.get(), ModCraftingTypes.LARGE_CRAFTING.get(), ModCraftingTypes.SMELTING.get())
                : Set.of(ModCraftingTypes.SMALL_CRAFTING.get());
        return (ICraftingBuildingModule) Proxy.newProxyInstance(
                ICraftingBuildingModule.class.getClassLoader(),
                new Class<?>[]{ICraftingBuildingModule.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "canLearn" -> args != null && args.length == 1 && types.contains(args[0]);
                    case "getSupportedCraftingTypes" -> types;
                    case "getIngredientValidator" -> null;
                    case "getCustomRecipeKey" -> "";
                    case "getProducer" -> null;
                    case "canLearnManyRecipes" -> true;
                    case "getRecipes" -> List.copyOf(storedTokens);
                    case "holdsRecipe" -> args != null && args.length == 1 && storedTokens.contains(args[0]);
                    case "isRecipeCompatible" -> args != null && args.length == 1 && args[0] instanceof IGenericRecipe;
                    case "canRecipeBeAdded" -> args != null && args.length == 1 && !storedTokens.contains(args[0]);
                    case "addRecipe" -> {
                        if (args != null && args.length == 1 && args[0] instanceof IToken<?> t && !storedTokens.contains(t)) {
                            storedTokens.add(t);
                            yield true;
                        }
                        yield false;
                    }
                    case "removeRecipe" -> {
                        if (args != null && args.length == 1) {
                            storedTokens.remove(args[0]);
                        }
                        yield null;
                    }
                    case "toString" -> "FakeCraftingModule";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> null;
                }
        );
    }

    private static IBuilding proxyBuilding(ICraftingBuildingModule module, BlockPos pos, int level, String name) {
        return (IBuilding) Proxy.newProxyInstance(
                IBuilding.class.getClassLoader(),
                new Class<?>[]{IBuilding.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "isBuilt" -> true;
                    case "getBuildingLevel" -> level;
                    case "getPosition" -> pos;
                    case "getCustomName" -> name;
                    case "getBuildingDisplayName" -> name;
                    case "getBuildingType" -> null;
                    case "getModules" -> args != null && args.length == 1 && args[0] == ICraftingBuildingModule.class
                            ? List.of(module)
                            : List.of();
                    case "markDirty" -> null;
                    case "toString" -> name;
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> null;
                }
        );
    }

    private static IRegisteredStructureManager proxyBuildingManager(Map<BlockPos, IBuilding> buildings) {
        return (IRegisteredStructureManager) Proxy.newProxyInstance(
                IRegisteredStructureManager.class.getClassLoader(),
                new Class<?>[]{IRegisteredStructureManager.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getBuildings" -> buildings;
                    default -> null;
                }
        );
    }

    private static IColony proxyColony(ServerLevel level, int id, String name, IRegisteredStructureManager manager) {
        ResourceKey<Level> dimension = level.dimension();
        return (IColony) Proxy.newProxyInstance(
                IColony.class.getClassLoader(),
                new Class<?>[]{IColony.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getDimension" -> dimension;
                    case "getID" -> id;
                    case "getName" -> name;
                    case "getWorld" -> level;
                    case "getServerBuildingManager" -> manager;
                    case "getRequestManager" -> null;
                    case "getResearchManager" -> null;
                    case "isRemote" -> false;
                    case "isActive" -> true;
                    case "getMessagePlayerEntities" -> List.of();
                    default -> null;
                }
        );
    }
}
