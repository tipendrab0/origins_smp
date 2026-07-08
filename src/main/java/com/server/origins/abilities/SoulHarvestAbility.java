package com.server.origins.abilities;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

/**
 * Soul Harvest — creates a gravity vortex that pulls all nearby entities
 * toward the caster and applies Wither II for 3 seconds.
 *
 * <p><b>Cost:</b> 40 Energy
 * <br><b>Cooldown:</b> 10 seconds
 * <br>Uses safe velocity multipliers to prevent launching entities too aggressively.
 */
public class SoulHarvestAbility extends BaseAbility {

    private static final double ENERGY_COST = 40.0;
    private static final long COOLDOWN_MS = 10_000;
    private static final double RADIUS = 10.0;
    private static final double PULL_STRENGTH = 0.35;
    private static final double WITHER_DURATION = 60; // 3 seconds
    private static final int WITHER_AMPLIFIER = 1;

    @Override
    public @NotNull String getName() {
        return "Soul Harvest";
    }

    @Override
    public @NotNull String getDescription() {
        return "Drag souls toward you and afflict them with Wither.";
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
        return "High energy cost — use wisely.";
    }

    @Override
    public boolean execute(@NotNull Player player) {
        Location origin = player.getLocation();

        // ── Pull entities and apply Wither ──
        for (Entity entity : player.getWorld().getNearbyEntities(origin, RADIUS, 5, RADIUS)) {
            if (entity == player || !(entity instanceof LivingEntity living)) continue;

            // Apply Wither II
            living.addPotionEffect(new PotionEffect(
                    PotionEffectType.WITHER, (int) WITHER_DURATION, WITHER_AMPLIFIER, false, true, true));

            // Pull toward caster with safe velocity
            Vector pull = origin.toVector().subtract(living.getLocation().toVector())
                    .normalize().multiply(PULL_STRENGTH);
            pull.setY(Math.min(pull.getY() + 0.1, 0.3)); // gentle upward nudge, capped
            living.setVelocity(pull);
        }

        // ── Vortex visual ──
        for (int i = 0; i < 3; i++) {
            for (double angle = 0; angle < 2 * Math.PI; angle += Math.PI / 4) {
                double radius = 2 + i * 2;
                double x = Math.cos(angle + i * 0.5) * radius;
                double z = Math.sin(angle + i * 0.5) * radius;
                Location vortexLoc = origin.clone().add(x, 0.5 + i * 0.5, z);
                player.getWorld().spawnParticle(Particle.SOUL, vortexLoc, 1, 0, 0, 0, 0.02);
                player.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, vortexLoc, 1, 0, 0, 0, 0.01);
            }
        }

        // ── Effects ──
        player.getWorld().playSound(origin, Sound.ENTITY_WITHER_SHOOT, 1.5f, 0.7f);
        player.getWorld().playSound(origin, Sound.ENTITY_WITHER_SPAWN, 0.6f, 0.5f);
        player.getWorld().spawnParticle(Particle.SONIC_BOOM, origin.add(0, 1, 0), 1, 1, 1, 1, 0);

        return true;
    }
}
