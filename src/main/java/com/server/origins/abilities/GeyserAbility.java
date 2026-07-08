package com.server.origins.abilities;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

/**
 * Geyser — target a block via ray-tracing, spawn a 5-block vertical pillar of
 * bubble particles, and launch any entity standing on those blocks upward.
 *
 * <p><b>Cost:</b> 25 Energy
 * <br><b>Cooldown:</b> 7 seconds
 */
public class GeyserAbility extends BaseAbility {

    private static final double ENERGY_COST = 25.0;
    private static final long COOLDOWN_MS = 7_000;
    private static final int RANGE = 20;
    private static final int PILLAR_HEIGHT = 5;
    private static final double LAUNCH_VELOCITY = 1.8;

    @Override
    public @NotNull String getName() {
        return "Geyser";
    }

    @Override
    public @NotNull String getDescription() {
        return "Create a geyser that launches entities upward.";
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
        return "Can launch yourself if standing on target block.";
    }

    @Override
    public boolean execute(@NotNull Player player) {
        Block target = player.getTargetBlockExact(RANGE);
        if (target == null) {
            player.sendMessage("§bNo target block in range!");
            return false;
        }

        Location origin = target.getLocation().add(0.5, 0, 0.5);

        // ── Bubble pillar ──
        for (int y = 0; y < PILLAR_HEIGHT; y++) {
            Location pillarLoc = origin.clone().add(0, y, 0);
            for (int i = 0; i < 5; i++) {
                player.getWorld().spawnParticle(Particle.BUBBLE_COLUMN_UP,
                        pillarLoc.clone().add(Math.random() - 0.5, 0, Math.random() - 0.5),
                        1, 0, 0.3, 0, 0);
            }
        }

        // ── Launch entities ──
        for (int y = 0; y < PILLAR_HEIGHT; y++) {
            Block pillarBlock = target.getRelative(0, y, 0);
            Location checkLoc = pillarBlock.getLocation().add(0.5, 0, 0.5);
            for (Entity e : player.getWorld().getNearbyEntities(checkLoc, 0.6, 0.6, 0.6)) {
                if (e instanceof LivingEntity le) {
                    le.setVelocity(new Vector(0, LAUNCH_VELOCITY, 0));
                    le.damage(2.0, player);
                    le.getWorld().spawnParticle(Particle.SPLASH,
                            le.getLocation(), 15, 0.3, 0.3, 0.3, 0.1);
                }
            }
        }

        player.getWorld().playSound(origin, Sound.ENTITY_FISHING_BOBBER_SPLASH, 1.0f, 0.6f);
        player.getWorld().playSound(origin, Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_INSIDE, 1.0f, 0.8f);
        return true;
    }
}
