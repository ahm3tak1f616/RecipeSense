package com.ahmetakif.recipesense.command;

import com.ahmetakif.recipesense.RecipeSenseMod;
import com.ahmetakif.recipesense.bridge.ColonyPermissions;
import com.ahmetakif.recipesense.bridge.MinecoloniesRecipeIndex;
import com.ahmetakif.recipesense.config.RecipeSenseConfigData;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.buildings.IBuilding;
import com.minecolonies.api.colony.buildings.modules.ICraftingBuildingModule;
import com.minecolonies.api.colony.buildings.registry.BuildingEntry;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public final class RecipeSenseCommands {
    private static final int MAX_LISTED_ENTRIES = 8;

    private static final SuggestionProvider<CommandSourceStack> HUT_SUGGESTIONS = (context, builder) -> {
        IColony colony = resolveColonySilently(context.getSource());
        Set<String> suggestions = new TreeSet<>();
        suggestions.add("all");
        if (colony != null && colony.getServerBuildingManager() != null
                && colony.getServerBuildingManager().getBuildings() != null) {
            for (IBuilding building : colony.getServerBuildingManager().getBuildings().values()) {
                if (building == null || !building.isBuilt() || building.getBuildingLevel() <= 0) {
                    continue;
                }
                List<ICraftingBuildingModule> modules = building.getModules(ICraftingBuildingModule.class);
                if (modules == null || modules.isEmpty()) {
                    continue;
                }
                boolean hasCrafter = false;
                for (ICraftingBuildingModule module : modules) {
                    if (module != null && MinecoloniesRecipeIndex.supportsCraftingOrSmelting(module)) {
                        hasCrafter = true;
                        break;
                    }
                }
                if (hasCrafter) {
                    BuildingEntry entry = building.getBuildingType();
                    if (entry != null && entry.getRegistryName() != null) {
                        suggestions.add(entry.getRegistryName().getPath());
                    }
                }
            }
        }
        return SharedSuggestionProvider.suggest(suggestions, builder);
    };

    private RecipeSenseCommands() {
    }

    public static void register(IEventBus eventBus) {
        eventBus.addListener(RecipeSenseCommands::onRegisterCommands);
    }

    private static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("recipesense")
                        .then(Commands.literal("status").executes(RecipeSenseCommands::executeStatus))
                        .then(Commands.literal("sync")
                                .executes(ctx -> executeSync(ctx, null))
                                .then(Commands.argument("target", StringArgumentType.word())
                                        .suggests(HUT_SUGGESTIONS)
                                        .executes(ctx -> executeSync(ctx, StringArgumentType.getString(ctx, "target")))))
                        .then(Commands.literal("preview")
                                .executes(ctx -> executePreview(ctx, null))
                                .then(Commands.argument("target", StringArgumentType.word())
                                        .suggests(HUT_SUGGESTIONS)
                                        .executes(ctx -> executePreview(ctx, StringArgumentType.getString(ctx, "target")))))
                        .then(Commands.literal("toggle").executes(RecipeSenseCommands::executeToggle))
                        .then(Commands.literal("clear-auto")
                                .executes(ctx -> executeClearAuto(ctx, null))
                                .then(Commands.argument("target", StringArgumentType.word())
                                        .suggests(HUT_SUGGESTIONS)
                                        .executes(ctx -> executeClearAuto(ctx, StringArgumentType.getString(ctx, "target")))))
                        .then(Commands.literal("reload")
                                .requires(source -> source.hasPermission(2))
                                .executes(RecipeSenseCommands::executeReload))
        );
    }

    private static int executeStatus(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        IColony colony = resolveTargetColony(source);
        if (colony == null) {
            return 0;
        }
        if (!checkMemberPermission(source, colony)) {
            return 0;
        }

        StatusSnapshot status = RecipeSenseMod.getService().getStatus(source.getServer(), colony);
        Component stateLabel = Component.translatable(
                status.enabled() ? "recipesense.command.state.enabled" : "recipesense.command.state.disabled"
        );
        source.sendSuccess(() -> Component.translatable(
                "recipesense.command.status.header",
                status.colonyName(),
                stateLabel,
                status.teachingMode().name()
        ).withStyle(status.enabled() ? ChatFormatting.GREEN : ChatFormatting.YELLOW), false);
        source.sendSuccess(() -> Component.translatable(
                "recipesense.command.status.recipes",
                status.autoTrackedRecipes(),
                status.manualRecipes(),
                status.crafterModuleCount()
        ).withStyle(ChatFormatting.GRAY), false);
        source.sendSuccess(() -> Component.translatable(
                "recipesense.command.status.slots",
                status.totalAvailableSlots(),
                status.reservedFreeSlots(),
                status.openDemandCount()
        ).withStyle(ChatFormatting.GRAY), false);
        return 1;
    }

    private static int executeSync(CommandContext<CommandSourceStack> context, String hutFilter) {
        CommandSourceStack source = context.getSource();
        IColony colony = resolveTargetColony(source);
        if (colony == null) {
            return 0;
        }
        if (!checkManagePermission(source, colony)) {
            return 0;
        }

        SyncReport report = RecipeSenseMod.getService().syncColony(source.getServer(), colony, hutFilter);
        if (!report.enabled()) {
            source.sendSuccess(() -> Component.translatable("recipesense.command.disabled_notice")
                    .withStyle(ChatFormatting.YELLOW), false);
            return 1;
        }
        source.sendSuccess(() -> Component.translatable(
                "recipesense.command.sync.summary",
                report.colonyName(),
                report.totalTaught(),
                report.totalSkipped()
        ).withStyle(report.totalTaught() > 0 ? ChatFormatting.GREEN : ChatFormatting.YELLOW), false);

        List<SyncReport.TaughtEntry> taught = report.taught();
        int limit = Math.min(taught.size(), MAX_LISTED_ENTRIES);
        for (int i = 0; i < limit; i++) {
            SyncReport.TaughtEntry entry = taught.get(i);
            source.sendSuccess(() -> Component.translatable(
                    "recipesense.command.sync.entry",
                    entry.outputItemId(),
                    entry.hutDisplayName()
            ).withStyle(ChatFormatting.AQUA), false);
        }
        if (taught.size() > MAX_LISTED_ENTRIES) {
            int remaining = taught.size() - MAX_LISTED_ENTRIES;
            source.sendSuccess(() -> Component.translatable("recipesense.command.more", remaining)
                    .withStyle(ChatFormatting.GRAY), false);
        }
        return 1;
    }

    private static int executePreview(CommandContext<CommandSourceStack> context, String hutFilter) {
        CommandSourceStack source = context.getSource();
        IColony colony = resolveTargetColony(source);
        if (colony == null) {
            return 0;
        }
        if (!checkMemberPermission(source, colony)) {
            return 0;
        }

        PreviewReport report = RecipeSenseMod.getService().previewColony(source.getServer(), colony, hutFilter);
        if (!report.enabled()) {
            source.sendSuccess(() -> Component.translatable("recipesense.command.disabled_notice")
                    .withStyle(ChatFormatting.YELLOW), false);
            return 1;
        }
        if (report.totalPlanned() == 0) {
            source.sendSuccess(() -> Component.translatable(
                    "recipesense.command.preview.empty",
                    report.colonyName(),
                    report.totalSkipped()
            ).withStyle(ChatFormatting.YELLOW), false);
            return 1;
        }

        source.sendSuccess(() -> Component.translatable(
                "recipesense.command.preview.header",
                report.colonyName(),
                report.totalPlanned(),
                report.totalSkipped()
        ).withStyle(ChatFormatting.AQUA), false);

        List<PreviewReport.PlannedEntry> planned = report.planned();
        int limit = Math.min(planned.size(), MAX_LISTED_ENTRIES);
        for (int i = 0; i < limit; i++) {
            PreviewReport.PlannedEntry entry = planned.get(i);
            source.sendSuccess(() -> Component.translatable(
                    "recipesense.command.preview.entry",
                    entry.outputItemId(),
                    entry.hutDisplayName()
            ).withStyle(ChatFormatting.GRAY), false);
        }
        if (planned.size() > MAX_LISTED_ENTRIES) {
            int remaining = planned.size() - MAX_LISTED_ENTRIES;
            source.sendSuccess(() -> Component.translatable("recipesense.command.more", remaining)
                    .withStyle(ChatFormatting.GRAY), false);
        }
        return 1;
    }

    private static int executeToggle(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (!source.hasPermission(2)) {
            IColony colony = resolveTargetColony(source);
            if (colony == null || !checkManagePermission(source, colony)) {
                return 0;
            }
        }

        boolean next = RecipeSenseMod.getService().toggleEnabled();
        source.sendSuccess(() -> Component.translatable(
                next ? "recipesense.command.toggle.enabled" : "recipesense.command.toggle.disabled"
        ).withStyle(next ? ChatFormatting.GREEN : ChatFormatting.YELLOW), true);
        return 1;
    }

    private static int executeClearAuto(CommandContext<CommandSourceStack> context, String hutFilter) {
        CommandSourceStack source = context.getSource();
        IColony colony = resolveTargetColony(source);
        if (colony == null) {
            return 0;
        }
        if (!checkManagePermission(source, colony)) {
            return 0;
        }

        ClearReport report = RecipeSenseMod.getService().clearAuto(source.getServer(), colony, hutFilter);
        source.sendSuccess(() -> Component.translatable(
                "recipesense.command.clear_auto.summary",
                report.removedRecipes(),
                report.modulesCleared(),
                report.colonyName(),
                report.preservedManualRecipes()
        ).withStyle(report.removedRecipes() > 0 ? ChatFormatting.GREEN : ChatFormatting.YELLOW), false);
        return 1;
    }

    private static int executeReload(CommandContext<CommandSourceStack> context) {
        RecipeSenseConfigData reloaded = RecipeSenseMod.getService().reloadConfig();
        Component stateLabel = Component.translatable(
                reloaded.isEnabled() ? "recipesense.command.state.enabled" : "recipesense.command.state.disabled"
        );
        context.getSource().sendSuccess(() -> Component.translatable(
                "recipesense.command.reload.success",
                stateLabel,
                reloaded.getTeachingMode().name(),
                reloaded.getScanIntervalSeconds()
        ).withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static boolean checkMemberPermission(CommandSourceStack source, IColony colony) {
        if (source.hasPermission(2)) {
            return true;
        }
        if (source.getEntity() instanceof ServerPlayer player && ColonyPermissions.isColonyMember(player, colony)) {
            return true;
        }
        source.sendFailure(Component.translatable("recipesense.command.error.not_member"));
        return false;
    }

    private static boolean checkManagePermission(CommandSourceStack source, IColony colony) {
        if (source.hasPermission(2)) {
            return true;
        }
        if (source.getEntity() instanceof ServerPlayer player && ColonyPermissions.canManageColony(player, colony)) {
            return true;
        }
        source.sendFailure(Component.translatable("recipesense.command.error.no_permission"));
        return false;
    }

    private static IColony resolveTargetColony(CommandSourceStack source) {
        IColony colony = resolveColonySilently(source);
        if (colony != null) {
            return colony;
        }
        if (source.getEntity() instanceof ServerPlayer) {
            source.sendFailure(Component.translatable("recipesense.command.error.no_colony"));
        } else {
            source.sendFailure(Component.translatable("recipesense.command.error.player_only"));
        }
        return null;
    }

    private static IColony resolveColonySilently(CommandSourceStack source) {
        IColonyManager manager = IColonyManager.getInstance();
        if (manager == null) {
            return null;
        }
        if (source.getEntity() instanceof ServerPlayer player) {
            IColony atPos = manager.getColonyByPosFromWorld(player.level(), player.blockPosition());
            if (atPos != null && !atPos.isRemote()) {
                return atPos;
            }
            List<IColony> colonies = manager.getAllColonies();
            if (colonies == null || colonies.isEmpty()) {
                return null;
            }
            IColony memberFallback = null;
            for (IColony colony : colonies) {
                if (colony == null || colony.isRemote() || !colony.isActive()) {
                    continue;
                }
                if (ColonyPermissions.isColonyOwner(player, colony)) {
                    return colony;
                }
                if (memberFallback == null && ColonyPermissions.isColonyMember(player, colony)) {
                    memberFallback = colony;
                }
            }
            return memberFallback;
        }

        if (source.getLevel() != null) {
            IColony atPos = manager.getColonyByPosFromWorld(
                    source.getLevel(),
                    BlockPos.containing(source.getPosition())
            );
            if (atPos != null && !atPos.isRemote()) {
                return atPos;
            }
        }

        List<IColony> colonies = manager.getAllColonies();
        if (colonies == null || colonies.isEmpty()) {
            return null;
        }
        List<IColony> active = new ArrayList<>();
        for (IColony colony : colonies) {
            if (colony != null && !colony.isRemote() && colony.isActive()) {
                active.add(colony);
                if (active.size() > 1) {
                    return null;
                }
            }
        }
        return active.size() == 1 ? active.get(0) : null;
    }
}
