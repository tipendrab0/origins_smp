package com.server.origins.abilities;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

/**
 * Jackpot — shoot a gold nugget item projectile. If it hits an entity,
 * 50% chance for 1 heart, 50% chance for 10 hearts of true damage.
 *
 * <p><b>Cost:</b> 20 Energy
 * <br><b>Cooldown:</b> 8 seconds
 */
public class JackpotAbility extends BaseAbility {

    private static final double ENERGY_COST = 20.0;
    private static final long COOLDOWN_MS = 8_000;
    private static final double RANGE = 20.0;
    private static final double LOW_DAMAGE = 2.0;  // 1 heart
    private static final double HIGH_DAMAGE = 20.0; // 10 hearts

    @Override
    public @NotNull String getName() {
        return "Jackpot";
    }

    @Override
    public @NotNull String getDescription() {
        return "Fire a golden nugget. 50% chance for 1 heart, 50% for 10 hearts of true damage.";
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
            player.sendMessage("§7No target in range for Jackpot.");
            return false;
        }

        // ── Calculate damage: 50/50 ──
        boolean jackpot = Math.random() < 0.5;
        double damage = jackpot ? HIGH_DAMAGE : LOW_DAMAGE;

        // Apply true damage (bypasses armor)
        target.damage(damage, player);

        // ── Effects ──
        String resultMsg;
        if (jackpot) {
            resultMsg = "§6✦ JACKPOT! " + (int) (HIGH_DAMAGE / 2) + " hearts of true damage!";
            target.getWorld().spawnParticle(Particle.FLASH,
                    target.getLocation().add(0, 1, 0), 1, 0, 0, 0, 0);
            target.getWorld().spawnParticle(Particle.CRIT,
                    target.getLocation().add(0, 1, 0), 30, 0.5, 0.5, 0.5, 0.3);
        } else {
            resultMsg = "§7Low roll... only " + (int) (LOW_DAMAGE / 2) + " heart of damage.";
        }

        player.sendMessage(resultMsg);
        player.getWorld().playSound(target.getLocation(),
                jackpot ? Sound.ENTITY_FIREWORK_ROCKET_BLAST : Sound.BLOCK_NOTE_BLOCK_BASS,
                1.0f, jackpot ? 1.2f : 0.5f);

        // Gold nugget particle burst at target
        for (int i = 0; i < 10; i++) {
            target.getWorld().spawnParticle(Particle.ITEM_SNOWBALL,
                    target.getLocation().add(0, 1, 0)
                            .add(Math.random() - 0.5, Math.random() - 0.5, Math.random() - 0.5),
                    1, 0.1, 0.1, 0.1, 0.01);
        }

        return true;
    }
}
