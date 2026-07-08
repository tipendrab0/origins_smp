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
 * War Cry — AOE roar that applies Weakness II to all enemies within 8 blocks
 * and pushes them backward with velocity.
 *
 * <p><b>Cost:</b> 20 Energy
 * <br><b>Cooldown:</b> 8 seconds
 */
public class SpartanRageAbility extends BaseAbility {

    private static final double ENERGY_COST = 20.0;
    private static final long COOLDOWN_MS = 8_000;
    private static final double RADIUS = 8.0;
    private static final double KNOCKBACK_STRENGTH = 2.0;
    private static final int WEAKNESS_DURATION = 100; // 5 seconds
    private static final int WEAKNESS_AMPLIFIER = 1; // Weakness II

    @Override
    public @NotNull String getName() {
        return "War Cry";
    }

    @Override
    public @NotNull String getDescription() {
        return "Unleash a mighty roar that weakens enemies and sends them flying.";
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
        Location origin = player.getLocation();

        // ── Angry villager particle burst ──
        for (int i = 0; i < 30; i++) {
            player.getWorld().spawnParticle(Particle.ANGRY_VILLAGER,
                    origin.clone().add(
                            (Math.random() - 0.5) * RADIUS * 2,
                            Math.random() * 2,
                            (Math.random() - 0.5) * RADIUS * 2),
                    1, 0.2, 0.2, 0.2, 0);
        }

        // ── Apply Weakness and knockback to all nearby entities ──
        for (Entity entity : player.getWorld().getNearbyEntities(origin, RADIUS, 3.0, RADIUS)) {
            if (entity instanceof LivingEntity living && !living.equals(player)) {
                // Weakness II
                living.addPotionEffect(new PotionEffect(
                        PotionEffectType.WEAKNESS, WEAKNESS_DURATION, WEAKNESS_AMPLIFIER, false, true, true));

                // Knockback away from Ares
                Vector knockback = living.getLocation().toVector()
                        .subtract(origin.toVector()).normalize();
                knockback.setY(0.4);
                living.setVelocity(knockback.multiply(KNOCKBACK_STRENGTH));

                // Hit particle
                living.getWorld().spawnParticle(Particle.CRIT,
                        living.getLocation().add(0, 1, 0), 10, 0.3, 0.3, 0.3, 0.1);
            }
        }

        // ── Sound ──
        player.getWorld().playSound(origin, Sound.ENTITY_RAVAGER_ROAR, 1.5f, 0.7f);
        player.getWorld().playSound(origin, Sound.ENTITY_PLAYER_ATTACK_CRIT, 1.2f, 0.5f);            player.sendMessage("§c⚔ WAR CRY!");
        return true;
    }
}
