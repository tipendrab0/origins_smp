package com.server.origins.abilities;

import com.server.origins.Main;
import com.server.origins.managers.BlockRegenManager;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.SpectralArrow;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Piercing Light — fire a glowing spectral arrow. If it hits a player,
 * manually subtract 4 hearts from their raw health (ignores armor).
 *
 * <p><b>Cost:</b> 15 Energy
 * <br><b>Cooldown:</b> 5 seconds
 */
public class PiercingLightAbility extends BaseAbility {

    private static final double ENERGY_COST = 15.0;
    private static final long COOLDOWN_MS = 5_000;
    private static final double ARROW_SPEED = 3.0;
    private static final double ARMOR_IGNORE_DAMAGE = 8.0; // 4 hearts true damage

    @Override
    public @NotNull String getName() {
        return "Piercing Light";
    }

    @Override
    public @NotNull String getDescription() {
        return "Fire a holy arrow that ignores armor completely.";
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
        Location eyeLoc = player.getEyeLocation();
        Vector direction = eyeLoc.getDirection().normalize();

        // Spawn a glowing spectral arrow
        SpectralArrow arrow = player.getWorld().spawn(
                eyeLoc.clone().add(direction.clone().multiply(1.5)),
                SpectralArrow.class
        );
        arrow.setShooter(player);
        arrow.setVelocity(direction.multiply(ARROW_SPEED));
        arrow.setGravity(false);
        arrow.setGlowing(true);
        arrow.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
        arrow.setDamage(0); // No base damage — we'll handle armor-ignore manually

        // ── Visual: bright beam trail ──
        for (int i = 0; i < 10; i++) {
            Location trail = eyeLoc.clone().add(direction.clone().multiply(i * 1.5));
            player.getWorld().spawnParticle(Particle.END_ROD, trail, 3, 0.05, 0.05, 0.05, 0.01);
            player.getWorld().spawnParticle(Particle.GLOW, trail, 2, 0.1, 0.1, 0.1, 0);
        }

        // ── Sound ──
        player.getWorld().playSound(eyeLoc, Sound.ENTITY_ARROW_SHOOT, 1.2f, 1.8f);
        player.getWorld().playSound(eyeLoc, Sound.ENTITY_BLAZE_SHOOT, 1.0f, 1.5f);

        return true;
    }

    /**
     * Handle the arrow hit event via a static listener.
     * Apply true damage (ignores armor) by directly subtracting from health.
     */
    public static void handleArrowHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof SpectralArrow arrow)) return;
        if (!(arrow.getShooter() instanceof Player)) return;
        if (!(event.getEntity() instanceof LivingEntity target)) return;

        // Only handle Piercing Light arrows (glowing, no base damage)
        if (!arrow.isGlowing() || arrow.getDamage() != 0) return;

        event.setCancelled(true); // Cancel the normal damage

        // Apply armor-ignoring true damage
        double newHealth = Math.max(0, target.getHealth() - ARMOR_IGNORE_DAMAGE);
        target.setHealth(newHealth);

        // Effects
        target.getWorld().spawnParticle(Particle.FLASH,
                target.getLocation().add(0, 1, 0), 1, 0, 0, 0, 0);
        target.getWorld().spawnParticle(Particle.END_ROD,
                target.getLocation().add(0, 1, 0), 15, 0.3, 0.5, 0.3, 0.05);
        target.getWorld().playSound(target.getLocation(),
                Sound.ENTITY_PLAYER_HURT, 1.0f, 0.5f);
    }
}
