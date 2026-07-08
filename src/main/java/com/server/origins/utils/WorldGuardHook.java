package com.server.origins.utils;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Soft-depend hook into WorldGuard.
 *
 * <p>If WorldGuard is not installed on the server, all checks default to
 * {@code true} (allowed). When installed, {@link #canCast(Player, Location)}
 * verifies that both {@link StateFlag#PVP} and {@link StateFlag#BLOCK_BREAK}
 * are {@code ALLOW} at the given location. If either is {@code DENY}, the
 * ability cast is blocked.
 */
public final class WorldGuardHook {

    private static boolean loaded = false;

    private WorldGuardHook() {
    }

    /** Check whether WorldGuard is loaded. Must be called after {@code onEnable()} begins. */
    public static boolean isLoaded() {
        return loaded;
    }

    /**
     * Attempt to detect WorldGuard. Safe to call during {@code onEnable()}.
     */
    public static void init() {
        loaded = Bukkit.getPluginManager().getPlugin("WorldGuard") != null;
    }

    /**
     * Check whether the given player is allowed to cast an ability at the
     * given location.
     *
     * <p>Returns {@code true} if WorldGuard is not installed, or if both
     * {@code PVP} and {@code BLOCK_BREAK} flags are {@code ALLOW} at the
     * location. Returns {@code false} if either flag is {@code DENY}.
     *
     * @param player  the player trying to cast
     * @param location the location to check
     * @return {@code true} if the cast is allowed
     */
    public static boolean canCast(@NotNull Player player, @NotNull Location location) {
        if (!loaded) return true;

        try {
            RegionQuery query = WorldGuard.getInstance()
                    .getPlatform()
                    .getRegionContainer()
                    .createQuery();
            com.sk89q.worldedit.util.Location wgLoc = BukkitAdapter.adapt(location);
            com.sk89q.worldedit.entity.Player wePlayer = BukkitAdapter.adapt(player);

            boolean canPvp = query.testState(wgLoc, wePlayer, StateFlag.PVP);
            boolean canBreak = query.testState(wgLoc, wePlayer, StateFlag.BLOCK_BREAK);
            return canPvp && canBreak;
        } catch (Exception e) {
            // Defensive: if the API changes, silently allow the cast
            return true;
        }
    }
}
