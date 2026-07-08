package com.server.origins.powers;

import com.server.origins.abilities.Ability;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Represents a player's origin power.
 *
 * <p>Each power contains a list of {@link Ability abilities} that the player
 * can activate through the Origin Core item. New powers implement this
 * interface and are registered in {@link com.server.origins.managers.PowerManager}.
 */
public interface Power {

    /** Unique identifier, e.g. {@code "lightning"}. Used for data storage. */
    @NotNull String getId();

    /** Display name shown to players. */
    @NotNull String getName();

    /** Description of the power and its theme. */
    @NotNull String getDescription();

    /** All abilities available under this power. */
    @NotNull List<Ability> getAbilities();

    /** Called when a player first receives this power. */
    default void onAssign(@NotNull Player player) {}

    /** Called when a player loses this power (e.g. by rerolling). */
    default void onRemove(@NotNull Player player) {}

    /**
     * The rarity tier of this power. Determines draft pool weight
     * and the self-buff potion effects granted on ability cast.
     */
    @NotNull PowerTier getTier();

    /**
     * Called every second by {@link com.server.origins.engine.GameTickEngine}.
     * Used for passive effects, particles, and potion effects.
     */
    default void onTick(@NotNull Player player) {}
}
