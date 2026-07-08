package com.server.origins.abilities;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.NotNull;

/**
 * Divine Wrath — spawns a visual indicator ring, then deals 15 flat damage
 * to all entities caught inside after a 1.5-second telegraph.
 *
 * <p><b>Cost:</b> 40 Energy
 * <br><b>Cooldown:</b> 12 seconds
 * <br>Uses precise trigonometric circle math for the telegraph ring.
 */
public class WrathOfOlympusAbility extends BaseAbility {

    private static final double ENERGY_COST = 40.0;
    private static final long COOLDOWN_MS = 12_000;
    private static final double DAMAGE = 15.0;
    private static final double RADIUS = 5.0;
    private static final long TELEGRAPH_TICKS = 30L; // 1.5 seconds
    private static final double ANGLE_STEP = 0.1;

    @Override
    public @NotNull String getName() {
        return "Divine Wrath";
    }

    @Override
    public @NotNull String getDescription() {
        return "Mark a location for divine retribution — 15 damage after 1.5 seconds.";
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
    public double getDamage() {
        return getConfigDamage(DAMAGE);
    }

    @Override
    public @NotNull String getDrawback() {
        return "Slow telegraph gives enemies time to escape.";
    }

    @Override
    public boolean execute(@NotNull Player player) {
        Location target = player.getTargetBlockExact(30) != null
                ? player.getTargetBlockExact(30).getLocation().add(0.5, 1, 0.5)
                : player.getLocation().clone().add(player.getLocation().getDirection().multiply(10));

        Location center = target.clone();

        // ── Telegraph: particle ring for 1.5 seconds ──
        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (ticks++ >= TELEGRAPH_TICKS) { // Show for 1.5s
                    this.cancel();
                    // ── Damage all entities in radius ──
                    for (Entity e : center.getWorld().getNearbyEntities(center, RADIUS, RADIUS, RADIUS)) {
                        if (e instanceof LivingEntity le && !le.equals(player)) {
                            le.damage(DAMAGE, player);
                            le.getWorld().spawnParticle(Particle.ELECTRIC_SPARK,
                                    le.getLocation().add(0, 1, 0), 15, 0.3, 0.5, 0.3, 0.1);
                        }
                    }

                    // ── Final explosion ──
                    center.getWorld().spawnParticle(Particle.FLASH, center, 1, 0, 0, 0, 0);
                    center.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, center, 50, RADIUS, 2, RADIUS, 0.15);
                    center.getWorld().playSound(center, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.5f, 0.6f);
                    center.getWorld().playSound(center, Sound.ENTITY_GENERIC_EXPLODE, 1.0f, 0.5f);
                    return;
                }

                // ── Circle of redstone particles using trig math ──
                for (double theta = 0; theta < Math.PI * 2; theta += ANGLE_STEP) {
                    double x = RADIUS * Math.cos(theta);
                    double z = RADIUS * Math.sin(theta);
                    center.getWorld().spawnParticle(Particle.DUST,
                            center.clone().add(x, 0.1, z),
                            1, 0, 0, 0, 0,
                            new Particle.DustOptions(org.bukkit.Color.RED, 1.5f));
                }
            }
        }.runTaskTimer(com.server.origins.Main.getInstance(), 0L, 1L);

        player.sendMessage("§e⚡ Divine Wrath incoming! Get clear!");
        player.getWorld().playSound(target, Sound.BLOCK_BEACON_ACTIVATE, 1.0f, 0.5f);
        return true;
    }
}
