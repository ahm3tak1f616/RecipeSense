package com.ahmetakif.recipesense.bridge;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.permissions.Action;
import com.minecolonies.api.colony.permissions.IPermissions;
import com.minecolonies.api.colony.permissions.Rank;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;

public final class ColonyPermissions {
    private ColonyPermissions() {
    }

    public static boolean canManageColony(ServerPlayer player, IColony colony) {
        if (player == null || colony == null) {
            return false;
        }
        if (player.hasPermissions(2)) {
            return true;
        }
        IPermissions permissions = colony.getPermissions();
        if (permissions == null) {
            return false;
        }
        return permissions.hasPermission(player, Action.MANAGE_HUTS) || isOfficerRank(permissions.getRank(player));
    }

    public static boolean isColonyMember(ServerPlayer player, IColony colony) {
        if (player == null || colony == null) {
            return false;
        }
        if (canManageColony(player, colony)) {
            return true;
        }
        Collection<?> messagePlayers = colony.getMessagePlayerEntities();
        if (messagePlayers != null && messagePlayers.contains(player)) {
            return true;
        }
        IPermissions permissions = colony.getPermissions();
        if (permissions == null) {
            return false;
        }
        Rank rank = permissions.getRank(player);
        return rank != null && rank.getId() <= IPermissions.OFFICER_RANK_ID + 1;
    }

    public static boolean isColonyOwner(ServerPlayer player, IColony colony) {
        if (player == null || colony == null) {
            return false;
        }
        IPermissions permissions = colony.getPermissions();
        if (permissions == null) {
            return false;
        }
        Rank rank = permissions.getRank(player);
        return rank != null && rank.getId() == IPermissions.OWNER_RANK_ID;
    }

    private static boolean isOfficerRank(Rank rank) {
        return rank != null && (rank.isColonyManager() || rank.getId() <= IPermissions.OFFICER_RANK_ID);
    }
}
