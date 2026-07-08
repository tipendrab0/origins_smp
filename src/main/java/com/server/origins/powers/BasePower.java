package com.server.origins.powers;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

import com.server.origins.abilities.Ability;

/**
 * Convenience base class for {@link Power} implementations.
 *
 * <p>Provides empty defaults for {@link #onAssign(Player)},
 * {@link #onRemove(Player)}, and {@link #onTick(Player)} so
 * subclasses only need to implement the core methods:
 * {@link #getId()}, {@link #getName()}, {@link #getDescription()},
 * and {@link #getAbilities()}.
 */
public abstract class BasePower implements Power {

    @Override
    public void onAssign(@NotNull Player player) {
        // Subclasses may override
    }

    @Override
    public void onRemove(@NotNull Player player) {
        // Subclasses may override
    }

    @Override
    public void onTick(@NotNull Player player) {
        // Subclasses may override
    }
}
