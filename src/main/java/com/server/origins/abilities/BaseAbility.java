package com.server.origins.abilities;

import com.server.origins.Main;
import com.server.origins.managers.ConfigManager;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Convenience base class for {@link Ability} implementations.
 *
 * <p>Provides defaults for {@link #getDamage()}, {@link #getDrawback()},
 * and {@link #canUse(Player)} so subclasses only need to implement the
 * ability-specific fields and {@link #execute(Player)}.
 *
 * <p>Cooldown, energy cost, and damage values are fetched from
 * {@link ConfigManager} if configured, falling back to built-in defaults.
 */
public abstract class BaseAbility implements Ability {

    @Override
    public double getDamage() {
        return getConfigDamage(0);
    }

    @Override
    public @NotNull String getDrawback() {
        return "No drawbacks.";
    }

    @Override
    public boolean canUse(@NotNull Player player) {
        return true;
    }

    // ──────────────────────────────────────────────
    //  Config-backed value helpers
    //  Subclasses call these with their default constants.
    // ──────────────────────────────────────────────

    /**
     * Get the cooldown in milliseconds, checking ConfigManager first.
     *
     * @param defaultMs the built-in default cooldown in milliseconds
     * @return configured value, or {@code defaultMs}
     */
    protected long getConfigCooldown(long defaultMs) {
        ConfigManager cm = getConfigManager();
        if (cm != null) {
            return (long) cm.getCooldownMs(getConfigKey(), defaultMs);
        }
        return defaultMs;
    }

    /**
     * Get the energy cost, checking ConfigManager first.
     *
     * @param defaultCost the built-in default energy cost
     * @return configured value, or {@code defaultCost}
     */
    protected double getConfigEnergyCost(double defaultCost) {
        ConfigManager cm = getConfigManager();
        if (cm != null) {
            return cm.getEnergyCost(getConfigKey(), defaultCost);
        }
        return defaultCost;
    }

    /**
     * Get the base damage, checking ConfigManager first.
     *
     * @param defaultDamage the built-in default damage
     * @return configured value, or {@code defaultDamage}
     */
    protected double getConfigDamage(double defaultDamage) {
        ConfigManager cm = getConfigManager();
        if (cm != null) {
            return cm.getDamage(getConfigKey(), defaultDamage);
        }
        return defaultDamage;
    }

    // ──────────────────────────────────────────────
    //  Internal
    // ──────────────────────────────────────────────

    /**
     * Derive a unique config key from the class simple name.
     * E.g., {@code DetroitSmashAbility} → {@code DetroitSmashAbility}.
     * This avoids collisions between abilities that share the same display name.
     */
    private @NotNull String getConfigKey() {
        return getClass().getSimpleName();
    }

    private @Nullable ConfigManager getConfigManager() {
        Main plugin = Main.getInstance();
        if (plugin != null && plugin.isEnabled()) {
            return plugin.getConfigManager();
        }
        return null;
    }
}
