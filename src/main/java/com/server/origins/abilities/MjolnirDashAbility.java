package com.server.origins.abilities;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

/**
 * Thunder Rush — lunges the player forward with electric force.
 *
 * <p><b>Cost:</b> 20 Energy
 * <br><b>Cooldown:</b> 4 seconds
 * <br>Leaves a trail of electric sparks and plays a thunderous sound.
 */
public class MjolnirDashAbility extends BaseAbility {

    private static final double ENERGY_COST = 20.0;
    private static final long COOLDOWN_MS = 4_000;
    private static final double DASH_POWER = 1.8;
    private static final double UPWARD_BOOST = 0.15;

    @Override
    public @NotNull String getName() {
        return "Thunder Rush";
    }

    @Override
    public @NotNull String getDescription() {
        return "Rush forward like a thunderbolt, leaving crackling electricity in your wake.";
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
    public boolean execute(@NotNull Player player) {
        Vector direction = player.getLocation().getDirection();
        direction.setY(UPWARD_BOOST).normalize().multiply(DASH_POWER);

        player.setVelocity(direction);
        player.setFallDistance(0);

        // ── Electric trail ──
        var loc = player.getLocation();
        Vector backward = loc.getDirection().multiply(-0.8);
        for (int i = 0; i < 6; i++) {
            Location trail = loc.clone().add(0, 0.5, 0)
                    .add(backward.clone().multiply(i))
                    .add(Math.random() - 0.5, Math.random() - 0.3, Math.random() - 0.5);
            player.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, trail, 3, 0.1, 0.1, 0.1, 0.02);
        }

        // ── Sound ──
        player.getWorld().playSound(loc, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0f, 1.5f);
        player.getWorld().playSound(loc, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 0.6f, 1.2f);

        return true;
    }
}
