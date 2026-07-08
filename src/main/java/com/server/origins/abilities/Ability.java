package com.server.origins.abilities;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * A reusable ability component that belongs to a {@link com.server.origins.powers.Power}.
 *
 * <p>Abilities define a name, description, cooldown, energy cost, damage,
 * drawback description, and an {@link #execute(Player)} method where the
 * core logic lives.
 */
public interface Ability {

    /** Display name. */
    @NotNull String getName();

    /** Description of what the ability does. */
    @NotNull String getDescription();

    /** Cooldown duration in milliseconds. */
    long getCooldownMillis();

    /** Energy cost to activate. */
    double getEnergyCost();

    /** Base damage (0 if the ability is purely utility/movement). */
    double getDamage();

    /** Description of drawbacks or side effects. */
    @NotNull String getDrawback();

    /**
     * Execute the ability. Called <b>after</b> cooldown, energy, and
     * {@link #canUse(Player)} checks have passed.
     *
     * @return {@code true} if the ability executed successfully
     */
    boolean execute(@NotNull Player player);

    /**
     * Extra conditions beyond cooldown/energy (e.g. world whitelist, item check).
     */
    default boolean canUse(@NotNull Player player) {
        return true;
    }
}
