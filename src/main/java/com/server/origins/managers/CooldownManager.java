package com.server.origins.managers;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * Tracks per-player, per-ability cooldowns using system millis.
 *
 * <p>Cooldowns are stored as {@code player UUID → (ability name → expiry millis)}.
 * Expired entries are cleaned up lazily on lookup.
 */
public class CooldownManager {

    private final Map<UUID, Map<String, Long>> cooldowns;

    public CooldownManager() {
        this.cooldowns = new HashMap<>();
    }

    /**
     * Check if an ability is on cooldown for a player.
     * Automatically removes expired entries.
     */
    public boolean isOnCooldown(@NotNull Player player, @NotNull String abilityName) {
        Map<String, Long> playerCooldowns = cooldowns.get(player.getUniqueId());
        if (playerCooldowns == null) return false;

        Long expiry = playerCooldowns.get(abilityName.toLowerCase());
        if (expiry == null) return false;

        if (System.currentTimeMillis() >= expiry) {
            playerCooldowns.remove(abilityName.toLowerCase());
            return false;
        }
        return true;
    }

    /** Milliseconds remaining, or 0 if not on cooldown. */
    public long getRemaining(@NotNull Player player, @NotNull String abilityName) {
        Map<String, Long> playerCooldowns = cooldowns.get(player.getUniqueId());
        if (playerCooldowns == null) return 0;

        Long expiry = playerCooldowns.get(abilityName.toLowerCase());
        if (expiry == null) return 0;

        long remaining = expiry - System.currentTimeMillis();
        return Math.max(0, remaining);
    }

    /** Seconds remaining (rounded down). */
    public int getRemainingSeconds(@NotNull Player player, @NotNull String abilityName) {
        return (int) (getRemaining(player, abilityName) / 1000);
    }

    /** Set a cooldown of {@code millis} milliseconds. */
    public void setCooldown(@NotNull Player player, @NotNull String abilityName, long millis) {
        cooldowns
                .computeIfAbsent(player.getUniqueId(), k -> new HashMap<>())
                .put(abilityName.toLowerCase(), System.currentTimeMillis() + millis);
    }

    /** Clear all cooldowns for a player (e.g. on power change). */
    public void clearPlayer(@NotNull Player player) {
        cooldowns.remove(player.getUniqueId());
    }

    /**
     * Set a raw cooldown expiry (used when loading persisted cooldowns from disk).
     *
     * @param playerId   player UUID
     * @param abilityKey ability name (lowercase)
     * @param expiryMillis absolute epoch millis when the cooldown expires
     */
    public void setCooldownRaw(@NotNull UUID playerId, @NotNull String abilityKey, long expiryMillis) {
        cooldowns
                .computeIfAbsent(playerId, k -> new HashMap<>())
                .put(abilityKey.toLowerCase(), expiryMillis);
    }

    /**
     * Get all active cooldowns for a player (for persistence / display).
     * Returns {@code null} if the player has no cooldowns.
     *
     * @param playerId player UUID
     * @return map of ability name (lowercase) → expiry epoch millis, or null
     */
    public @Nullable Map<String, Long> getAllCooldowns(@NotNull UUID playerId) {
        Map<String, Long> playerCooldowns = cooldowns.get(playerId);
        if (playerCooldowns == null || playerCooldowns.isEmpty()) return null;

        // Filter out expired entries and return a snapshot
        long now = System.currentTimeMillis();
        Map<String, Long> active = new HashMap<>();
        playerCooldowns.forEach((key, expiry) -> {
            if (expiry > now) {
                active.put(key, expiry);
            }
        });
        return active.isEmpty() ? null : active;
    }

    /** Clear all cooldowns for all players. */
    public void clearAll() {
        cooldowns.clear();
    }
}
