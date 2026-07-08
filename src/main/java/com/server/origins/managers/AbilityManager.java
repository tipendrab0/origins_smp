package com.server.origins.managers;

import com.server.origins.abilities.Ability;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Central registry for all {@link Ability} implementations.
 *
 * <p>Abilities are registered here and can be looked up by name.
 * This allows abilities to be referenced from configuration or
 * data without needing the class directly.
 */
public class AbilityManager {

    private final Map<String, Ability> abilities;

    public AbilityManager() {
        this.abilities = new HashMap<>();
    }

    /** Register an ability (lowercase name as key). */
    public void registerAbility(@NotNull Ability ability) {
        abilities.put(ability.getName().toLowerCase(), ability);
    }

    /** Look up an ability by name (case-insensitive). */
    public @Nullable Ability getAbility(@NotNull String name) {
        return abilities.get(name.toLowerCase());
    }

    /** All registered abilities. */
    public @NotNull Collection<Ability> getAllAbilities() {
        return Collections.unmodifiableCollection(abilities.values());
    }

    /** Check if an ability is registered. */
    public boolean isRegistered(@NotNull String name) {
        return abilities.containsKey(name.toLowerCase());
    }
}
