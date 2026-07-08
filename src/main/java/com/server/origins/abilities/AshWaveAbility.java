package com.server.origins.abilities;

import com.server.origins.Main;
import com.server.origins.managers.BlockRegenManager;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Ash Wave — spawn a massive wave of ash particles in an 8-block radius.
 * Deals high flat damage and severe Wither to all caught inside.
 *
 * <p><b>Cost:</b> 30 Energy
 * <br><b>Cooldown:</b> 10 seconds
 */
public class AshWaveAbility extends BaseAbility {

    private static final double ENERGY_COST = 30.0;
    private static final long COOLDOWN_MS = 10_000;
    private static final double RADIUS = 8.0;
    private static final double DAMAGE = 12.0;
    private static final int WITHER_DURATION = 140; // 7 seconds
    private static final int WITHER_AMPLIFIER = 2; // Wither III

    @Override
    public @NotNull String getName() {
        return "Ash Wave";
    }

    @Override
    public @NotNull String getDescription() {
        return "Release a wave of decay that deals " + (int) DAMAGE
                + " damage and applies Wither III to all enemies within "
                + (int) RADIUS + " blocks.";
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
    public boolean execute(@NotNull Player player) {
        Location origin = player.getLocation();

        // ── Expanding ash ring ──
        for (double r = 0; r <= RADIUS; r += 0.5) {
            for (double theta = 0; theta < Math.PI * 2; theta += 0.3) {
                double x = r * Math.cos(theta);
                double z = r * Math.sin(theta);
                Location point = origin.clone().add(x, 0.5, z);
                player.getWorld().spawnParticle(Particle.ASH, point, 1, 0.1, 0.1, 0.1, 0.01);
            }
        }

        // ── Ash cloud above ──
        for (int i = 0; i < 40; i++) {
            Location cloudLoc = origin.clone().add(
                    (Math.random() - 0.5) * RADIUS * 2,
                    1.0 + Math.random() * 3,
                    (Math.random() - 0.5) * RADIUS * 2
            );
            player.getWorld().spawnParticle(Particle.ASH, cloudLoc, 3, 0.3, 0.2, 0.3, 0.01);
        }

        // ── Damage and Wither all entities in radius ──
        for (org.bukkit.entity.Entity entity : player.getWorld().getNearbyEntities(origin, RADIUS, 3.0, RADIUS)) {
            if (entity instanceof org.bukkit.entity.LivingEntity living && !living.equals(player)) {
                living.damage(DAMAGE, player);
                living.addPotionEffect(new org.bukkit.potion.PotionEffect(
                        org.bukkit.potion.PotionEffectType.WITHER, WITHER_DURATION, WITHER_AMPLIFIER, false, true, true));
                living.getWorld().spawnParticle(Particle.FLASH,
                        living.getLocation().add(0, 1, 0), 1, 0, 0, 0, 0);
            }
        }

        // ── Sound ──
        player.getWorld().playSound(origin, Sound.ENTITY_WITHER_SHOOT, 1.5f, 0.5f);
        player.getWorld().playSound(origin, Sound.ENTITY_WITHER_SPAWN, 0.8f, 0.6f);

        player.sendMessage("§8☄ Ash Wave unleashed!");
        return true;
    }
}
