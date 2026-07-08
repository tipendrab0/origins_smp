package com.server.origins.abilities;

import com.server.origins.Main;
import com.server.origins.managers.BlockRegenManager;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Solar Flare — flashbang effect. All entities looking towards Apollo within
 * a 15-block radius get Blindness for 5 seconds and catch on fire.
 *
 * <p><b>Cost:</b> 20 Energy
 * <br><b>Cooldown:</b> 10 seconds
 */
public class SolarFlareAbility extends BaseAbility {

    private static final double ENERGY_COST = 20.0;
    private static final long COOLDOWN_MS = 10_000;
    private static final double RADIUS = 15.0;
    private static final int BLIND_DURATION = 100; // 5 seconds
    private static final int FIRE_TICKS = 100; // 5 seconds

    @Override
    public @NotNull String getName() {
        return "Solar Flare";
    }

    @Override
    public @NotNull String getDescription() {
        return "Blind all enemies looking at you within " + (int) RADIUS
                + " blocks and set them ablaze.";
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
        Location origin = player.getEyeLocation();
        Vector lookDir = origin.getDirection().normalize();

        // ── Massive flash particle ──
        player.getWorld().spawnParticle(Particle.FLASH, origin, 1, 0, 0, 0, 0);
        for (int i = 0; i < 50; i++) {
            player.getWorld().spawnParticle(Particle.END_ROD,
                    origin.clone().add(
                            (Math.random() - 0.5) * RADIUS,
                            (Math.random() - 0.5) * RADIUS,
                            (Math.random() - 0.5) * RADIUS),
                    1, 0.1, 0.1, 0.1, 0.05);
        }

        // ── Affect entities looking towards Apollo ──
        for (Entity entity : player.getWorld().getNearbyEntities(origin, RADIUS, RADIUS, RADIUS)) {
            if (!(entity instanceof LivingEntity living) || living.equals(player)) continue;

            // Check if entity is looking towards Apollo (dot product)
            Vector toEntity = entity.getLocation().toVector().subtract(player.getLocation().toVector()).normalize();
            Vector entityLook = entity.getLocation().getDirection().normalize();
            double alignment = entityLook.dot(toEntity);

            // Entity must be looking roughly towards Apollo (alignment < -0.3 means facing away)
            if (alignment < -0.3) {
                living.addPotionEffect(new PotionEffect(
                        PotionEffectType.BLINDNESS, BLIND_DURATION, 0, false, true, true));
                living.setFireTicks(FIRE_TICKS);

                // Hit particle
                living.getWorld().spawnParticle(Particle.FLAME,
                        living.getLocation().add(0, 1, 0), 10, 0.3, 0.3, 0.3, 0.02);
            }
        }

        // ── Sound ──
        player.getWorld().playSound(origin, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 2.0f, 1.5f);
        player.getWorld().playSound(origin, Sound.ENTITY_BLAZE_SHOOT, 1.5f, 1.8f);

        player.sendMessage("§6✦ Solar Flare!");
        return true;
    }
}
