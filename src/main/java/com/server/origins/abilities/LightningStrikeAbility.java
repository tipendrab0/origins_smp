package com.server.origins.abilities;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Summons a lightning bolt on the block the player is targeting (up to 50 blocks).
 * Deals 8 damage to all entities within a 4-block radius.
 */
public class LightningStrikeAbility extends BaseAbility {

    private static final double DAMAGE = 8.0;
    private static final double ENERGY_COST = 35.0;
    private static final long COOLDOWN_MS = 5_000; // 5 seconds
    private static final double RADIUS = 4.0;

    @Override
    public @NotNull String getName() {
        return "Lightning Strike";
    }

    @Override
    public @NotNull String getDescription() {
        return "Strike a targeted location with lightning, dealing " + (int) DAMAGE
                + " damage to all enemies within " + (int) RADIUS + " blocks.";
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
        return "Can damage the caster if standing within the blast radius.";
    }

    @Override
    public boolean execute(@NotNull Player player) {
        Location target = getTargetLocation(player);
        if (target == null) return false;

        // ── Visual & audio effects ──
        player.getWorld().strikeLightning(target);
        player.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, target, 30, 1.5, 1.5, 1.5, 0.2);
        player.getWorld().spawnParticle(Particle.FLASH, target, 1, 0, 0, 0, 0);
        player.getWorld().playSound(target, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.5f, 0.8f);
        player.getWorld().playSound(target, Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 1.0f, 1.0f);

        // ── Damage nearby entities ──
        for (Entity entity : player.getWorld().getNearbyEntities(target, RADIUS, 2.0, RADIUS)) {
            if (entity instanceof LivingEntity living && entity != player) {
                living.damage(DAMAGE, player);
            }
        }

        return true;
    }

    /**
     * Get the block the player is looking at, or a point ~30 blocks ahead.
     */
    private Location getTargetLocation(@NotNull Player player) {
        var targetBlock = player.getTargetBlockExact(50);
        if (targetBlock != null) {
            return targetBlock.getLocation().add(0.5, 1.0, 0.5);
        }
        // Fallback: 30 blocks in the direction the player is looking
        return player.getLocation()
                .add(player.getLocation().getDirection().multiply(30));
    }
}
