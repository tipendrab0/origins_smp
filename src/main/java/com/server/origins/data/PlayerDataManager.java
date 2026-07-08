package com.server.origins.data;

import com.server.origins.Main;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Dedicated YAML persistence layer for player data.
 *
 * <p>Operations are performed <b>asynchronously</b> via {@link Bukkit#getScheduler()}
 * to prevent disk I/O from blocking the main server thread on login/logout.
 *
 * <p>Data is stored in {@code plugins/Origins/playerdata/<uuid>.yml}.
 * Each file contains: {@code power-id}, {@code selected-ability},
 * {@code energy}, {@code max-energy}, and {@code cooldowns}.
 */
public class PlayerDataManager {

    private final Main plugin;
    private final File dataFolder;
    private final Map<UUID, PlayerData> cache;

    public PlayerDataManager(@NotNull Main plugin) {
        this.plugin = plugin;
        this.dataFolder = new File(plugin.getDataFolder(), "playerdata");
        this.cache = new ConcurrentHashMap<>();
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
    }

    // ──────────────────────────────────────────────
    //  Public API
    // ──────────────────────────────────────────────

    /**
     * Load player data synchronously (called from main thread on join).
     * If no data exists, creates a fresh {@link PlayerData}.
     */
    public @NotNull PlayerData loadOrCreate(@NotNull Player player) {
        UUID uuid = player.getUniqueId();

        // Check cache first
        PlayerData cached = cache.get(uuid);
        if (cached != null) return cached;

        // Load from disk
        File file = playerFile(uuid);
        if (file.exists()) {
            YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
            PlayerData data = new PlayerData(uuid);
            data.setPowerId(config.getString("power-id", "none"));
            data.setSelectedAbilityIndex(config.getInt("selected-ability", 0));
            data.setEnergy(config.getDouble("energy", 100.0));
            data.setMaxEnergy(config.getDouble("max-energy", 100.0));
            data.setStrain(config.getDouble("strain", 0.0));
            data.setSoulEnergy(config.getDouble("soul-energy", 0.0));
            data.setCurrentMimic(config.getString("current-mimic", null));

            // Load tier override
            String tierStr = config.getString("tier-override", null);
            if (tierStr != null) {
                try {
                    data.setTierOverride(com.server.origins.powers.PowerTier.valueOf(tierStr));
                } catch (IllegalArgumentException ignored) {}
            }

            // Load stats
            data.setTotalKills(config.getInt("stats.total-kills", 0));
            data.setTotalDeaths(config.getInt("stats.total-deaths", 0));
            data.setPristineCount(config.getInt("stats.pristine-count", 0));
            data.setBrokenCount(config.getInt("stats.broken-count", 0));
            data.setHighestSoulEnergy(config.getDouble("stats.highest-soul", 0.0));
            data.setLowestSoulEnergy(config.getDouble("stats.lowest-soul", 0.0));
            var history = config.getStringList("stats.power-history");
            if (history != null) {
                data.getPowerHistory().addAll(history);
            }

            // Load cooldowns if present
            if (config.contains("cooldowns")) {
                var section = config.getConfigurationSection("cooldowns");
                if (section != null) {
                    section.getValues(false).forEach((key, val) -> {
                        if (val instanceof Number) {
                            plugin.getCooldownManager()
                                    .setCooldownRaw(uuid, key, ((Number) val).longValue());
                        }
                    });
                }
            }

            cache.put(uuid, data);
            return data;
        }

        // New player
        PlayerData data = new PlayerData(uuid);
        cache.put(uuid, data);
        return data;
    }

    /**
     * Save player data synchronously (used during plugin shutdown, or
     * immediately before uncaching on quit).
     */
    public void save(@NotNull PlayerData data) {
        File file = playerFile(data.getPlayerId());
        YamlConfiguration config = new YamlConfiguration();

        config.set("power-id", data.getPowerId());
        config.set("selected-ability", data.getSelectedAbilityIndex());
        config.set("energy", data.getEnergy());
        config.set("max-energy", data.getMaxEnergy());
        config.set("strain", data.getStrain());
        config.set("soul-energy", data.getSoulEnergy());
        if (data.getCurrentMimic() != null) {
            config.set("current-mimic", data.getCurrentMimic());
        }

        // Persist active cooldowns
        Map<String, Long> cooldowns = plugin.getCooldownManager().getAllCooldowns(data.getPlayerId());
        if (cooldowns != null && !cooldowns.isEmpty()) {
            config.createSection("cooldowns", cooldowns);
        }

        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING,
                    "Failed to save data for " + data.getPlayerId(), e);
        }
    }

    /**
     * Save player data <b>asynchronously</b> — use on player quit to
     * avoid blocking the server thread with disk I/O.
     */
    public void saveAsync(@NotNull PlayerData data) {
        File file = playerFile(data.getPlayerId());
        YamlConfiguration config = new YamlConfiguration();

        config.set("power-id", data.getPowerId());
        config.set("selected-ability", data.getSelectedAbilityIndex());
        config.set("energy", data.getEnergy());
        config.set("max-energy", data.getMaxEnergy());
        config.set("strain", data.getStrain());
        config.set("soul-energy", data.getSoulEnergy());
        if (data.getCurrentMimic() != null) {
            config.set("current-mimic", data.getCurrentMimic());
        }
        if (data.getTierOverride() != null) {
            config.set("tier-override", data.getTierOverride().name());
        }

        // Persist active cooldowns
        Map<String, Long> cooldowns = plugin.getCooldownManager().getAllCooldowns(data.getPlayerId());
        if (cooldowns != null && !cooldowns.isEmpty()) {
            config.createSection("cooldowns", cooldowns);
        }

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                config.save(file);
            } catch (IOException e) {
                plugin.getLogger().log(Level.WARNING,
                        "Async save failed for " + data.getPlayerId(), e);
            }
        });
    }

    /** Get cached data without disk read. */
    public @Nullable PlayerData getCached(@NotNull UUID playerId) {
        return cache.get(playerId);
    }

    /** Remove from cache (call after saving on quit). */
    public void uncache(@NotNull UUID playerId) {
        cache.remove(playerId);
    }

    /** Flush all cached data to disk (called during plugin shutdown). */
    public void flushAll() {
        plugin.getLogger().info("Flushing player data...");
        for (PlayerData data : cache.values()) {
            save(data);
        }
        cache.clear();
        plugin.getLogger().info("Player data flushed.");
    }

    // ──────────────────────────────────────────────
    //  Internal
    // ──────────────────────────────────────────────

    private @NotNull File playerFile(@NotNull UUID playerId) {
        return new File(dataFolder, playerId.toString() + ".yml");
    }
}
