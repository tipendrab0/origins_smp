package com.server.origins.abilities;

import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.entity.WitherSkull;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.projectiles.ProjectileSource;
import org.jetbrains.annotations.NotNull;

/**
 * Shadow Realm — fires a Wither Skull projectile. If it hits a player,
 * applies Blindness and Darkness for 5 seconds.
 *
 * <p><b>Cost:</b> 25 Energy
 * <br><b>Cooldown:</b> 8 seconds
 */
public class ShadowRealmAbility extends BaseAbility {

    private static final double ENERGY_COST = 25.0;
    private static final long COOLDOWN_MS = 8_000;
    private static final int EFFECT_DURATION = 100; // 5 seconds

    @Override
    public @NotNull String getName() {
        return "Shadow Realm";
    }

    @Override
    public @NotNull String getDescription() {
        return "Fire a cursed skull that plunges your enemy into darkness.";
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
        return "Skull is slow and can be dodged.";
    }

    @Override
    public boolean execute(@NotNull Player player) {
        // ── Shoot Wither Skull ──
        WitherSkull skull = player.launchProjectile(WitherSkull.class);
        skull.setVelocity(player.getEyeLocation().getDirection().multiply(1.5));
        skull.setShooter(player);
        skull.setIsIncendiary(false);
        skull.setYield(0);

        // ── Effects ──
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_WITHER_SHOOT, 1.0f, 0.8f);
        player.getWorld().spawnParticle(Particle.SOUL, player.getEyeLocation(), 10, 0.3, 0.3, 0.3, 0.02);

        // Apply effects on impact via a listener
        player.sendMessage("§5You unleashed a shadow skull!");

        return true;
    }
}
