package com.server.origins.abilities;

import com.server.origins.Main;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.jetbrains.annotations.NotNull;

/**
 * Gravity Choke — ray-trace an entity and apply Levitation V for 3 seconds.
 * While they float, apply 1 heart of damage per second.
 *
 * <p><b>Cost:</b> 20 Energy
 * <br><b>Cooldown:</b> 8 seconds
 */
public class GravityChokeAbility extends BaseAbility {

    private static final double ENERGY_COST = 20.0;
    private static final long COOLDOWN_MS = 8_000;
    private static final double RANGE = 15.0;
    private static final int LEVITATION_DURATION = 60; // 3 seconds
    private static final int LEVITATION_AMPLIFIER = 4; // Levitation V
    private static final double DAMAGE_PER_SECOND = 2.0; // 1 heart per second

    @Override
    public @NotNull String getName() {
        return "Gravity Choke";
    }

    @Override
    public @NotNull String getDescription() {
        return "Choke an enemy with gravity — they float helplessly while taking damage.";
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
        RayTraceResult result = player.getWorld().rayTrace(
                player.getEyeLocation(),
                player.getEyeLocation().getDirection(),
                RANGE,
                org.bukkit.FluidCollisionMode.NEVER,
                true,
                0.5,
                e -> e instanceof LivingEntity && e != player
        );

        if (result == null || !(result.getHitEntity() instanceof LivingEntity target)) {
            player.sendMessage("§7No target in range for Gravity Choke.");
            return false;
        }

        // Apply Levitation V
        target.addPotionEffect(new PotionEffect(
                PotionEffectType.LEVITATION, LEVITATION_DURATION, LEVITATION_AMPLIFIER,
                false, true, true));

        // ── Damage over time: 1 heart per second for 3 seconds ──
        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (ticks >= 3 || !target.isValid() || target.isDead()) {
                    this.cancel();
                    return;
                }
                target.damage(DAMAGE_PER_SECOND, player);
                target.getWorld().spawnParticle(Particle.CRIT,
                        target.getLocation().add(0, 1, 0), 8, 0.3, 0.5, 0.3, 0.1);
                ticks++;
            }
        }.runTaskTimer(Main.getInstance(), 20L, 20L); // Every 1 second

        // ── Initial effects ──
        target.getWorld().spawnParticle(Particle.PORTAL,
                target.getLocation().add(0, 1, 0), 20, 0.5, 0.5, 0.5, 0.1);
        target.getWorld().playSound(target.getLocation(),
                Sound.ENTITY_SHULKER_SHOOT, 1.0f, 0.3f);

        player.sendMessage("§d✦ Gravity Choke! " + target.getName()
                + " is crushed by gravity!");
        return true;
    }
}
