package com.server.origins.abilities;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

/**
 * Propulsion — fires a jet of flame behind the player, pushing them backward.
 *
 * <p><b>Cost:</b> 15 Energy
 * <br><b>Cooldown:</b> 3 seconds
 * <br>Great for escaping melee combat or gaining height.
 */
public class PropulsionAbility extends BaseAbility {

    private static final double ENERGY_COST = 15.0;
    private static final long COOLDOWN_MS = 3_000;
    private static final double THRUST = 1.8;
    private static final double UPWARD_BOOST = 0.3;

    @Override
    public @NotNull String getName() {
        return "Propulsion";
    }

    @Override
    public @NotNull String getDescription() {
        return "Blast flames behind you to rocket forward at high speed.";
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
        // Push in the direction the player is looking, with a slight upward boost
        Vector direction = player.getLocation().getDirection();
        direction.setY(UPWARD_BOOST).normalize().multiply(THRUST);

        player.setVelocity(direction);
        player.setFallDistance(0);

        // ── Jet flame trail behind the player ──
        var loc = player.getLocation();
        Vector backward = loc.getDirection().multiply(-1);
        for (int i = 0; i < 8; i++) {
            Location flameLoc = loc.clone().add(0, 0.5, 0)
                    .add(backward.clone().multiply(1 + i * 0.8))
                    .add(Math.random() - 0.5, Math.random() - 0.3, Math.random() - 0.5);
            player.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, flameLoc, 3, 0.2, 0.2, 0.2, 0.02);
            player.getWorld().spawnParticle(Particle.LARGE_SMOKE, flameLoc, 2, 0.3, 0.3, 0.3, 0.01);
        }

        // ── Effects ──
        player.getWorld().playSound(loc, Sound.ENTITY_BLAZE_SHOOT, 1.2f, 0.7f);
        player.getWorld().playSound(loc, Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, 0.8f, 1.5f);

        return true;
    }
}
