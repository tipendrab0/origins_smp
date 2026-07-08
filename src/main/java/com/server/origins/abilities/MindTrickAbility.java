package com.server.origins.abilities;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Mind Trick — ray-traces up to 15 blocks and teleports the caster
 * to the block they are looking at.
 *
 * <p><b>Cost:</b> 20 Energy
 * <br><b>Cooldown:</b> 5 seconds
 */
public class MindTrickAbility extends BaseAbility {

    private static final double ENERGY_COST = 20.0;
    private static final long COOLDOWN_MS = 5_000;
    private static final double RANGE = 15.0;

    @Override
    public @NotNull String getName() {
        return "Mind Trick";
    }

    @Override
    public @NotNull String getDescription() {
        return "Teleport to the location you're looking at. Great for escape or pursuit.";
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
        return "Cannot teleport through solid blocks.";
    }

    @Override
    public boolean execute(@NotNull Player player) {
        var targetBlock = player.getTargetBlockExact((int) RANGE);
        if (targetBlock == null) {
            player.sendMessage("§cNo valid target in range!");
            return false;
        }

        Location teleportLoc = targetBlock.getRelative(org.bukkit.block.BlockFace.UP).getLocation()
                .add(0.5, 0, 0.5);
        teleportLoc.setYaw(player.getLocation().getYaw());
        teleportLoc.setPitch(player.getLocation().getPitch());

        // ── Particles at origin ──
        player.getWorld().spawnParticle(Particle.WITCH,
                player.getLocation().add(0, 1, 0), 15, 0.3, 0.5, 0.3, 0.05);

        // ── Teleport ──
        player.teleport(teleportLoc);

        // ── Particles at destination ──
        player.getWorld().spawnParticle(Particle.WITCH,
                teleportLoc.add(0, 1, 0), 15, 0.3, 0.5, 0.3, 0.05);
        player.getWorld().playSound(teleportLoc, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f);

        player.setFallDistance(0);
        return true;
    }
}
