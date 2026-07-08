package com.server.origins.abilities;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

/**
 * Riptide Dash — launch forward with the force of the sea.
 *
 * <p><b>Cost:</b> 20 Energy
 * <br><b>Cooldown:</b> 6 seconds
 * <br>Velocity = look vector × 2.5. In rain, spawns an expanding water wave
 * that knocks back nearby enemies.
 */
public class RiptideDashAbility extends BaseAbility {

    private static final double ENERGY_COST = 20.0;
    private static final long COOLDOWN_MS = 6_000;
    private static final double VELOCITY_MULTIPLIER = 2.5;
    private static final double WAVE_RADIUS = 6.0;
    private static final double KNOCKBACK_STRENGTH = 1.5;

    @Override
    public @NotNull String getName() {
        return "Riptide Dash";
    }

    @Override
    public @NotNull String getDescription() {
        return "Launch forward with the force of the sea. In rain, create a knockback wave.";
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
        return "Difficult to control; can dash into hazards.";
    }

    @Override
    public boolean execute(@NotNull Player player) {
        Vector look = player.getEyeLocation().getDirection().normalize();
        Vector velocity = look.multiply(VELOCITY_MULTIPLIER);
        player.setVelocity(velocity);

        Location loc = player.getLocation();
        player.getWorld().spawnParticle(Particle.SPLASH, loc, 30, 0.5, 0.5, 0.5, 0.1);
        player.getWorld().playSound(loc, Sound.ENTITY_FISHING_BOBBER_THROW, 1.0f, 0.8f);

        // ── Rain wave: knockback enemies ──
        boolean isRaining = player.getWorld().hasStorm();
        boolean inWater = loc.getBlock().isLiquid();
        if (isRaining || inWater) {
            for (Entity e : player.getWorld().getNearbyEntities(loc, WAVE_RADIUS, WAVE_RADIUS, WAVE_RADIUS)) {
                if (e instanceof LivingEntity le && !le.equals(player)) {
                    Vector knockback = le.getLocation().toVector()
                            .subtract(player.getLocation().toVector()).normalize();
                    knockback.setY(0.4);
                    le.setVelocity(knockback.multiply(KNOCKBACK_STRENGTH));
                }
            }
            // Expanding wave ring
            spawnExpandingWave(loc);
        }

        return true;
    }

    private void spawnExpandingWave(@NotNull Location center) {
        for (double r = 0; r <= WAVE_RADIUS; r += 0.5) {
            for (double theta = 0; theta < Math.PI * 2; theta += 0.3) {
                double x = r * Math.cos(theta);
                double z = r * Math.sin(theta);
                center.getWorld().spawnParticle(Particle.SPLASH,
                        center.clone().add(x, 0.2, z), 1, 0, 0, 0, 0);
            }
        }
    }
}
