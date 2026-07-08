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
 * Flashfire — creates an expanding cone of fire particles in front of the player.
 * Entities caught in the cone are ignited.
 *
 * <p><b>Cost:</b> 25 Energy
 * <br><b>Cooldown:</b> 5 seconds
 * <br><b>Drawback:</b> If used repeatedly without alternating to ice, applies Nausea.
 */
public class FlashfireAbility extends BaseAbility {

    private static final double ENERGY_COST = 25.0;
    private static final long COOLDOWN_MS = 5_000;
    private static final double RANGE = 6.0;
    private static final double CONE_ANGLE = Math.toRadians(45); // 45° cone
    private static final int FIRE_TICKS = 80; // 4 seconds

    @Override
    public @NotNull String getName() {
        return "Flashfire";
    }

    @Override
    public @NotNull String getDescription() {
        return "Unleash a cone of scorching flames. Anything caught is set ablaze.";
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
        return "Repeated fire use without ice applies Nausea.";
    }

    @Override
    public boolean execute(@NotNull Player player) {
        Location origin = player.getEyeLocation();
        Vector lookDir = origin.getDirection().normalize();

        // ── Cone particles ──
        for (double dist = 0.5; dist <= RANGE; dist += 0.5) {
            for (int angleStep = 0; angleStep < 6; angleStep++) {
                double yawOffset = (angleStep / 6.0) * 2 * Math.PI;
                double spread = dist * 0.15;

                double px = Math.cos(yawOffset) * spread;
                double py = Math.sin(yawOffset) * spread * 0.5;

                Location point = origin.clone().add(lookDir.clone().multiply(dist))
                        .add(origin.getDirection().clone().rotateAroundY(yawOffset * 0.3)
                                .multiply(spread * 0.3));

                player.getWorld().spawnParticle(Particle.FLAME, point, 1, 0.05, 0.05, 0.05, 0.01);
                if (dist % 1.5 < 0.1) {
                    player.getWorld().spawnParticle(Particle.LARGE_SMOKE, point, 1, 0.1, 0.1, 0.1, 0);
                }
            }
        }

        // ── Ignite entities in cone ──
        for (Entity entity : player.getWorld().getNearbyEntities(origin, RANGE, 2, RANGE)) {
            if (entity == player || !(entity instanceof LivingEntity living)) continue;

            Vector toEntity = entity.getLocation().toVector().subtract(origin.toVector());
            double dist = toEntity.length();
            if (dist > RANGE) continue;

            double angle = lookDir.angle(toEntity.normalize());
            if (angle <= CONE_ANGLE) {
                living.setFireTicks(FIRE_TICKS);
                living.damage(2.0, player);
                player.getWorld().spawnParticle(Particle.FLASH, entity.getLocation(), 1, 0, 0, 0, 0);
            }
        }

        // ── Effects ──
        player.getWorld().playSound(origin, Sound.ENTITY_BLAZE_SHOOT, 1.5f, 0.6f);
        player.getWorld().playSound(origin, Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, 1.0f, 0.8f);

        return true;
    }
}
