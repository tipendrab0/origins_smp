package com.server.origins.managers;

import com.server.origins.data.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages the energy resource for all players.
 *
 * <p>Max energy: 100. Regeneration is handled by {@link com.server.origins.engine.GameTickEngine}.
 *
 * <p>Each player is assigned a persistent {@link BossBar} displaying their
 * current energy as a progress bar. When the player's soul is broken
 * ({@link PlayerData#isSoulBroken()}), the bar changes to red and shows
 * a "Shattered Core" message.
 */
public class EnergyManager {

    private static final double MAX_ENERGY = 100.0;

    private final Map<UUID, BossBar> playerBossBars = new ConcurrentHashMap<>();

    // ──────────────────────────────────────────────
    //  BossBar Management
    // ──────────────────────────────────────────────

    /**
     * Create (or retrieve) a persistent BossBar for the given player.
     * The bar starts with BLUE colour and SOLID style at full progress.
     */
    public @NotNull BossBar getOrCreateBossBar(@NotNull Player player) {
        return playerBossBars.computeIfAbsent(player.getUniqueId(), uuid -> {
            BossBar bar = Bukkit.createBossBar(
                    "§b§lSoul Energy: §f100/100",
                    BarColor.BLUE,
                    BarStyle.SOLID
            );
            bar.addPlayer(player);
            bar.setProgress(1.0);
            bar.setVisible(true);
            return bar;
        });
    }

    /**
     * Update the BossBar for a player based on their current energy
     * and soul state.
     *
     * @param player the player to update
     * @param data   the player's current data
     */
    public void updateBossBar(@NotNull Player player, @NotNull PlayerData data) {
        BossBar bar = playerBossBars.get(player.getUniqueId());
        if (bar == null) {
            bar = getOrCreateBossBar(player);
        }

        double energy = data.getEnergy();
        double progress = Math.max(0.0, Math.min(1.0, energy / MAX_ENERGY));

        if (data.isSoulBroken()) {
            bar.setColor(BarColor.RED);
            bar.setTitle("§c§lShattered Core");
            bar.setProgress(0.0);
        } else {
            bar.setColor(BarColor.BLUE);
            bar.setTitle("§b§lSoul Energy: §f" + (int) energy + "/100");
            bar.setProgress(progress);
        }
    }

    /**
     * Remove and delete a player's BossBar (e.g., on quit).
     */
    public void removeBossBar(@NotNull Player player) {
        BossBar bar = playerBossBars.remove(player.getUniqueId());
        if (bar != null) {
            bar.removePlayer(player);
            bar.setVisible(false);
        }
    }

    /**
     * Remove all BossBars (called during shutdown).
     */
    public void removeAllBossBars() {
        for (Map.Entry<UUID, BossBar> entry : playerBossBars.entrySet()) {
            BossBar bar = entry.getValue();
            bar.removeAll();
            bar.setVisible(false);
        }
        playerBossBars.clear();
    }

    /**
     * Get a player's BossBar, or {@code null} if not yet created.
     */
    public @Nullable BossBar getBossBar(@NotNull Player player) {
        return playerBossBars.get(player.getUniqueId());
    }

    // ──────────────────────────────────────────────
    //  Energy API
    // ──────────────────────────────────────────────

    public boolean hasEnergy(@NotNull PlayerData data, double amount) {
        return data.getEnergy() >= amount;
    }

    /**
     * Consume energy. Returns {@code false} if insufficient.
     */
    public boolean consumeEnergy(@NotNull PlayerData data, double amount) {
        if (data.getEnergy() < amount) return false;
        data.setEnergy(data.getEnergy() - amount);
        return true;
    }

    public void addEnergy(@NotNull PlayerData data, double amount) {
        data.setEnergy(Math.min(MAX_ENERGY, data.getEnergy() + amount));
    }

    public void setEnergy(@NotNull PlayerData data, double amount) {
        data.setEnergy(Math.max(0, Math.min(MAX_ENERGY, amount)));
    }

    public double getMaxEnergy() {
        return MAX_ENERGY;
    }

    /** Clean up all BossBars. */
    public void shutdown() {
        removeAllBossBars();
    }
}
