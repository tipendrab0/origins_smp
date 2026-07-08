package com.server.origins.engine;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Represents an active drawback effect that ticks every second.
 *
 * <p>Each {@link com.server.origins.abilities.Ability} can have associated
 * drawbacks that accumulate {@code strain} on the player. When strain exceeds
 * 100, the drawback activates (e.g. deals damage, applies slowness, etc.).
 *
 * <p>Drawbacks are ticked by the {@link GameTickEngine} every second.
 */
public interface AbilityDrawback {

    /** Name of this drawback (e.g. "Heat", "Static Charge"). */
    @NotNull String getName();

    /** How much strain is added per ability use. */
    double getStrainPerUse();

    /** How much strain decays per second (when not using abilities). */
    double getDecayPerSecond();

    /** Maximum strain before the penalty kicks in. */
    double getMaxStrain();

    /**
     * Called every second when strain > maxStrain.
     * Must schedule sync tasks if modifying world state:
     * {@code Bukkit.getScheduler().runTask(plugin, () -> ...)}.
     */
    void applyPenalty(@NotNull Player player, double currentStrain);

}
