package com.server.origins.abilities;

import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

/**
 * Launches the player forward with a burst of speed.
 * Low energy cost with a short cooldown — ideal for mobility.
 */
public class DashAbility extends BaseAbility {

    private static final double ENERGY_COST = 20.0;
    private static final long COOLDOWN_MS = 3_000; // 3 seconds
    private static final double DASH_POWER = 1.5;
    private static final double UPWARD_BOOST = 0.2;

    @Override
    public @NotNull String getName() {
        return "Dash";
    }

    @Override
    public @NotNull String getDescription() {
        return "Lunge forward at high speed, leaving a trail of sparks behind you.";
    }

    @Override
    public long getCooldownMillis() {
        return getConfigCooldown(COOLDOWN_MS);
    }

    @Override
    public double getEnergyCost() {
        return getConfigEnergyCost(ENERGY_COST);
    }

    @Override
    public @NotNull String getDrawback() {
        return "Pure movement — no damage dealt. Can send you off cliffs!";
    }

    @Override
    public boolean execute(@NotNull Player player) {
        Vector direction = player.getLocation().getDirection();
        direction.setY(UPWARD_BOOST).normalize().multiply(DASH_POWER);

        player.setVelocity(direction);
        player.setFallDistance(0); // negate fall damage from the dash

        // ── Effects ──
        player.getWorld().spawnParticle(
                Particle.ELECTRIC_SPARK,
                player.getLocation().add(0, 0.5, 0),
                15, 0.4, 0.4, 0.4, 0.05
        );
        player.getWorld().playSound(
                player.getLocation(),
                Sound.ENTITY_ENDERMAN_TELEPORT,
                0.6f, 1.5f
        );

        return true;
    }
}
