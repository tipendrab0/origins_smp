package com.server.origins.managers;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link ConfigManager}.
 *
 * <p>Verifies the caching, default-fallback, and reload behavior of the
 * ability configuration system. Uses {@link ConfigManager#injectConfig}
 * to bypass disk I/O and MockBukkit, testing the core logic directly.
 */
class ConfigManagerTest {

    private ConfigManager configManager;

    /** A fully configured test YAML with two powers and three abilities. */
    private static final String SAMPLE_CONFIG =
            "powers:\n" +
            "  ares:\n" +
            "    abilities:\n" +
            "      SpartanRageAbility:\n" +
            "        cooldown: 8.0\n" +
            "        energy-cost: 20.0\n" +
            "        damage: 4.0\n" +
            "      ArenaAbility:\n" +
            "        cooldown: 30.0\n" +
            "        energy-cost: 40.0\n" +
            "  gambler:\n" +
            "    abilities:\n" +
            "      RollTheDiceAbility:\n" +
            "        cooldown: 10.0\n" +
            "        energy-cost: 15.0\n" +
            "      JackpotAbility:\n" +
            "        cooldown: 8.0\n" +
            "        energy-cost: 20.0\n";

    @BeforeEach
    void setUp() {
        // ConfigManager needs a non-null plugin reference for getLogger(),
        // but with injectConfig() the plugin is only used for logging.
        // We construct with null and rely on injectConfig() for testing.
        configManager = new ConfigManager(null);
    }

    // ──────────────────────────────────────────────
    //  Fallback Defaults (empty cache)
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("All lookup methods return the default when cache is empty")
    void testFallbackDefaults() {
        double cooldown = configManager.getCooldownMs("GhostAbility", 5000.0);
        assertEquals(5000.0, cooldown, 0.01, "Should return default cooldown");

        double energy = configManager.getEnergyCost("GhostAbility", 25.0);
        assertEquals(25.0, energy, 0.01, "Should return default energy cost");

        double damage = configManager.getDamage("GhostAbility", 6.0);
        assertEquals(6.0, damage, 0.01, "Should return default damage");
    }

    @Test
    @DisplayName("hasPowerConfig returns false with no config loaded")
    void testHasPowerConfigFalse() {
        assertFalse(configManager.hasPowerConfig(), "No config loaded means no powers section");
    }

    // ──────────────────────────────────────────────
    //  Configured Values
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("Configured cooldown, energy-cost, and damage are returned from cache")
    void testConfiguredValues() {
        configManager.injectConfig(YamlConfiguration.loadConfiguration(
                new java.io.StringReader(SAMPLE_CONFIG)));

        // SpartanRageAbility: cooldown=8.0s, energy=20, damage=4
        assertEquals(8_000.0, configManager.getCooldownMs("SpartanRageAbility", 999.0), 0.01,
                "Cooldown should be 8.0s → 8000ms");
        assertEquals(20.0, configManager.getEnergyCost("SpartanRageAbility", 999.0), 0.01,
                "Energy cost should be 20");
        assertEquals(4.0, configManager.getDamage("SpartanRageAbility", 999.0), 0.01,
                "Damage should be 4");

        // ArenaAbility: cooldown=30.0s, energy=40, no damage
        assertEquals(30_000.0, configManager.getCooldownMs("ArenaAbility", 999.0), 0.01,
                "Cooldown should be 30.0s → 30000ms");
        assertEquals(40.0, configManager.getEnergyCost("ArenaAbility", 999.0), 0.01,
                "Energy cost should be 40");
    }

    @Test
    @DisplayName("Cooldown values are converted from seconds to milliseconds")
    void testCooldownSecondsToMillis() {
        configManager.injectConfig(YamlConfiguration.loadConfiguration(
                new java.io.StringReader(SAMPLE_CONFIG)));

        // 8.0 seconds → 8000 ms
        assertEquals(8_000.0, configManager.getCooldownMs("SpartanRageAbility", 0), 0.01);
        // 10.0 seconds → 10000 ms
        assertEquals(10_000.0, configManager.getCooldownMs("RollTheDiceAbility", 0), 0.01);
        // 30.0 seconds → 30000 ms
        assertEquals(30_000.0, configManager.getCooldownMs("ArenaAbility", 0), 0.01);
    }

    @Test
    @DisplayName("hasPowerConfig returns true after injecting a config with powers")
    void testHasPowerConfigTrue() {
        configManager.injectConfig(YamlConfiguration.loadConfiguration(
                new java.io.StringReader(SAMPLE_CONFIG)));
        assertTrue(configManager.hasPowerConfig(), "Config with powers section should return true");
    }

    // ──────────────────────────────────────────────
    //  Partial / Missing Config
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("Missing ability falls back to defaults")
    void testMissingAbilityFallsBack() {
        configManager.injectConfig(YamlConfiguration.loadConfiguration(
                new java.io.StringReader(SAMPLE_CONFIG)));

        // This ability isn't in the config
        assertEquals(777.0, configManager.getCooldownMs("NonexistentAbility", 777.0), 0.01);
        assertEquals(888.0, configManager.getEnergyCost("NonexistentAbility", 888.0), 0.01);
        assertEquals(999.0, configManager.getDamage("NonexistentAbility", 999.0), 0.01);
    }

    @Test
    @DisplayName("Partial ability config (missing some keys) returns configured keys and falls back for missing")
    void testPartialAbilityConfig() {
        // Only cooldown is configured, no energy-cost or damage
        String partial =
                "powers:\n" +
                "  test:\n" +
                "    abilities:\n" +
                "      PartialAbility:\n" +
                "        cooldown: 5.0\n";

        configManager.injectConfig(YamlConfiguration.loadConfiguration(
                new java.io.StringReader(partial)));

        assertEquals(5_000.0, configManager.getCooldownMs("PartialAbility", 1000.0), 0.01,
                "Cooldown should come from config");
        assertEquals(777.0, configManager.getEnergyCost("PartialAbility", 777.0), 0.01,
                "Energy cost missing → fallback to default");
        assertEquals(888.0, configManager.getDamage("PartialAbility", 888.0), 0.01,
                "Damage missing → fallback to default");
    }

    @Test
    @DisplayName("Empty config with no powers section yields defaults")
    void testEmptyConfig() {
        configManager.injectConfig(YamlConfiguration.loadConfiguration(
                new java.io.StringReader("some-other-key: value\n")));

        assertEquals(123.0, configManager.getCooldownMs("AnyAbility", 123.0), 0.01);
        assertFalse(configManager.hasPowerConfig());
    }

    // ──────────────────────────────────────────────
    //  Reload — replaces old cache
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("Reloading with different config replaces cached values")
    void testReloadReplacesCache() {
        // Load initial config
        configManager.injectConfig(YamlConfiguration.loadConfiguration(
                new java.io.StringReader(SAMPLE_CONFIG)));
        assertEquals(20.0, configManager.getEnergyCost("SpartanRageAbility", 0), 0.01);

        // Reload with new values
        String reloaded =
                "powers:\n" +
                "  ares:\n" +
                "    abilities:\n" +
                "      SpartanRageAbility:\n" +
                "        energy-cost: 99.0\n" +
                "        cooldown: 60.0\n";

        configManager.injectConfig(YamlConfiguration.loadConfiguration(
                new java.io.StringReader(reloaded)));

        assertEquals(99.0, configManager.getEnergyCost("SpartanRageAbility", 0), 0.01,
                "Energy cost should update to new value");
        assertEquals(60_000.0, configManager.getCooldownMs("SpartanRageAbility", 0), 0.01,
                "Cooldown should update to new value");
    }

    @Test
    @DisplayName("Old cache entries are removed after reload")
    void testCacheClearedOnReload() {
        // Load initial
        configManager.injectConfig(YamlConfiguration.loadConfiguration(
                new java.io.StringReader(SAMPLE_CONFIG)));
        // Verify old ability exists
        assertEquals(4.0, configManager.getDamage("SpartanRageAbility", 0), 0.01);

        // Reload with empty config → nothing cached
        configManager.injectConfig(YamlConfiguration.loadConfiguration(
                new java.io.StringReader("powers:\n  empty:\n")));

        // Old ability should no longer be cached
        assertEquals(666.0, configManager.getDamage("SpartanRageAbility", 666.0), 0.01,
                "Old ability should fall back to default after reload");
    }

    // ──────────────────────────────────────────────
    //  Edge Cases
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("Zero values in config are correctly stored")
    void testZeroValues() {
        String zeroConfig =
                "powers:\n" +
                "  test:\n" +
                "    abilities:\n" +
                "      ZeroAbility:\n" +
                "        cooldown: 0.0\n" +
                "        energy-cost: 0.0\n" +
                "        damage: 0.0\n";

        configManager.injectConfig(YamlConfiguration.loadConfiguration(
                new java.io.StringReader(zeroConfig)));

        // Zero is a valid value (>= 0), so it should be cached, not defaulted
        assertEquals(0.0, configManager.getCooldownMs("ZeroAbility", 999.0), 0.01);
        assertEquals(0.0, configManager.getEnergyCost("ZeroAbility", 999.0), 0.01);
        assertEquals(0.0, configManager.getDamage("ZeroAbility", 999.0), 0.01);
    }

    @Test
    @DisplayName("Multiple abilities under one power are all cached")
    void testMultipleAbilitiesPerPower() {
        configManager.injectConfig(YamlConfiguration.loadConfiguration(
                new java.io.StringReader(SAMPLE_CONFIG)));

        assertEquals(8_000.0, configManager.getCooldownMs("SpartanRageAbility", 0), 0.01);
        assertEquals(30_000.0, configManager.getCooldownMs("ArenaAbility", 0), 0.01);
        assertEquals(10_000.0, configManager.getCooldownMs("RollTheDiceAbility", 0), 0.01);
        assertEquals(8_000.0, configManager.getCooldownMs("JackpotAbility", 0), 0.01);
    }

    @Test
    @DisplayName("getPowerSection returns section when power exists")
    void testGetPowerSection() {
        configManager.injectConfig(YamlConfiguration.loadConfiguration(
                new java.io.StringReader(SAMPLE_CONFIG)));

        var section = configManager.getPowerSection("ares");
        assertNotNull(section, "Power section should exist for 'ares'");
        assertTrue(section.contains("abilities"));
    }

    @Test
    @DisplayName("getPowerSection returns null for unknown power")
    void testGetPowerSectionUnknown() {
        configManager.injectConfig(YamlConfiguration.loadConfiguration(
                new java.io.StringReader(SAMPLE_CONFIG)));

        assertNull(configManager.getPowerSection("nonexistent_power"),
                "Unknown power should return null section");
    }
}
