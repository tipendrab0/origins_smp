package com.server.origins.abilities;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Blink — short-range teleport to the block the player is looking at (up to 8 blocks).
 *
 * <p><b>Cost:</b> 15 Energy
 * <br><b>Cooldown:</b> 3 seconds
 * <br>Leaves a trail of purple void particles at origin and destination.
 */
public class BlinkAbility extends BaseAbility {

    private static final double ENERGY_COST = 15.0;
    private static final long COOLDOWN_MS = 3_000;
    private static final double RANGE = 8.0;

    @Override
    public @NotNull String getName() {
        return "Blink";
    }

    @Override
    public @NotNull String getDescription() {
        return "Teleport a short distance through the void. Quick, silent, and disorienting.";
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
        return "Cannot pass through solid blocks normally — use Void Corruption to phase.";
    }

    @Override
    public boolean execute(@NotNull Player player) {
        var targetBlock = player.getTargetBlockExact((int) RANGE);
        if (targetBlock == null) {
            player.sendMessage("§5No valid target in range!");
            return false;
        }

        Location origin = player.getLocation().clone();
        Location dest = targetBlock.getRelative(org.bukkit.block.BlockFace.UP).getLocation()
                .add(0.5, 0, 0.5);
        dest.setYaw(origin.getYaw());
        dest.setPitch(origin.getPitch());

        // ── Void rift at origin ──
        player.getWorld().spawnParticle(Particle.PORTAL, origin.add(0, 1, 0), 30, 0.3, 0.5, 0.3, 0.1);
        player.getWorld().spawnParticle(Particle.SOUL, origin, 10, 0.3, 0.3, 0.3, 0.02);
        player.getWorld().playSound(origin, Sound.ENTITY_ENDERMAN_TELEPORT, 0.8f, 0.6f);

        // ── Teleport ──
        player.teleport(dest);

        // ── Void rift at destination ──
        player.getWorld().spawnParticle(Particle.PORTAL, dest.add(0, 1, 0), 30, 0.3, 0.5, 0.3, 0.1);
        player.getWorld().spawnParticle(Particle.SOUL, dest, 10, 0.3, 0.3, 0.3, 0.02);
        player.getWorld().playSound(dest, Sound.ENTITY_ENDERMAN_TELEPORT, 0.8f, 1.2f);

        player.setFallDistance(0);
        return true;
    }
}
