package com.server.origins.managers;

import com.server.origins.Main;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Manages externalized ability configuration values.
 *
 * <p>Loads ability-specific settings (cooldowns, energy costs, damage) from
 * {@code config.yml} under the {@code powers} section, organized by power ID:
 *
 * <pre>{@code
 * powers:
 *   one_for_all:
 *     abilities:
 *       DetroitSmash:
 *         cooldown: 6.0
 *         energy-cost: 20
 *         damage: 4.0
 * }</pre>
 *
 * <p>At startup, the config is flattened into an ability-name → values cache
 * so abilities can look up their settings by their {@code getName()} return value.
 * Missing entries fall back to reasonable defaults.
 *
 * <p>Server owners can tweak values and run {@code /origin reload} to apply
 * changes without a server restart.
 */
public class ConfigManager {

    private final Main plugin;
    private YamlConfiguration config;

    /** Flat cache: ability name → (property key → value). */
    private final Map<String, Map<String, Double>> abilityCache = new HashMap<>();

    public ConfigManager(@NotNull Main plugin) {
        this.plugin = plugin;
    }

    // ──────────────────────────────────────────────
    //  Initialization
    // ──────────────────────────────────────────────

    /**
     * Load config.yml from disk and build the internal ability cache.
     * Called during {@code onEnable()} and on {@code /origin reload}.
     */
    public void load() {
        plugin.reloadConfig();
        this.config = (YamlConfiguration) plugin.getConfig();
        buildCache();
    }

    /**
     * Flatten the per-power config structure into the ability-name-based cache.
     * Structure: powers.<powerId>.abilities.<abilityName>.<property>
     */
    private void buildCache() {
        abilityCache.clear();

        ConfigurationSection powersSection = config.getConfigurationSection("powers");
        if (powersSection == null) return;

        for (String powerId : powersSection.getKeys(false)) {
            ConfigurationSection abilitiesSection = powersSection.getConfigurationSection(powerId + ".abilities");
            if (abilitiesSection == null) continue;

            for (String abilityName : abilitiesSection.getKeys(false)) {
                ConfigurationSection abilitySection = abilitiesSection.getConfigurationSection(abilityName);
                if (abilitySection == null) continue;

                Map<String, Double> values = new HashMap<>();

                double cooldown = abilitySection.getDouble("cooldown", -1);
                if (cooldown >= 0) {
                    values.put("cooldown", cooldown * 1000); // Convert seconds → millis
                }

                double energyCost = abilitySection.getDouble("energy-cost", -1);
                if (energyCost >= 0) {
                    values.put("energy-cost", energyCost);
                }

                double damage = abilitySection.getDouble("damage", -1);
                if (damage >= 0) {
                    values.put("damage", damage);
                }

                if (!values.isEmpty()) {
                    abilityCache.put(abilityName, values);
                }
            }
        }

        if (plugin != null) {
            plugin.getLogger().fine("ConfigManager cached "
                    + abilityCache.size() + " ability configs.");
        }
    }

    // ──────────────────────────────────────────────
    //  Value Lookup API
    // ──────────────────────────────────────────────

    /**
     * Get the cooldown in milliseconds for an ability.
     *
     * @param abilityName the display name from {@code Ability.getName()}
     * @param defaultMs   the default cooldown in milliseconds
     * @return the configured cooldown in milliseconds, or the default
     */
    public double getCooldownMs(@NotNull String abilityName, double defaultMs) {
        Map<String, Double> values = abilityCache.get(abilityName);
        if (values != null && values.containsKey("cooldown")) {
            return values.get("cooldown");
        }
        return defaultMs;
    }

    /**
     * Get the energy cost for an ability.
     *
     * @param abilityName   the display name from {@code Ability.getName()}
     * @param defaultCost   the default energy cost
     * @return the configured energy cost, or the default
     */
    public double getEnergyCost(@NotNull String abilityName, double defaultCost) {
        Map<String, Double> values = abilityCache.get(abilityName);
        if (values != null && values.containsKey("energy-cost")) {
            return values.get("energy-cost");
        }
        return defaultCost;
    }

    /**
     * Get the base damage for an ability.
     *
     * @param abilityName   the display name from {@code Ability.getName()}
     * @param defaultDamage the default damage
     * @return the configured damage, or the default
     */
    public double getDamage(@NotNull String abilityName, double defaultDamage) {
        Map<String, Double> values = abilityCache.get(abilityName);
        if (values != null && values.containsKey("damage")) {
            return values.get("damage");
        }
        return defaultDamage;
    }

    // ──────────────────────────────────────────────
    //  Test support (package-private)
    // ──────────────────────────────────────────────

    /**
     * Inject a test configuration directly, bypassing disk I/O.
     * Used by unit tests to verify caching logic without MockBukkit.
     */
    void injectConfig(@NotNull YamlConfiguration testConfig) {
        this.config = testConfig;
        buildCache();
    }

    /**
     * Check if the config contains any power configuration.
     */
    public boolean hasPowerConfig() {
        return config != null && config.contains("powers");
    }

    /**
     * Get the raw configuration section for a power (for display/debugging).
     */
    public @Nullable ConfigurationSection getPowerSection(@NotNull String powerId) {
        return config.getConfigurationSection("powers." + powerId);
    }
}
