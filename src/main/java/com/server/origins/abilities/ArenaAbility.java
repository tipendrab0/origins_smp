package com.server.origins.abilities;

import com.server.origins.Main;
import com.server.origins.managers.BlockRegenManager;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * The Colosseum — raytrace to an enemy player and generate a 10×10×10 hollow cage
 * of Tinted Glass and Bedrock around both Ares and the target.
 * Traps them in a 1v1 for 10 seconds before the cage vanishes.
 *
 * <p><b>Cost:</b> 40 Energy
 * <br><b>Cooldown:</b> 30 seconds
 */
public class ArenaAbility extends BaseAbility {

    private static final double ENERGY_COST = 40.0;
    private static final long COOLDOWN_MS = 30_000;
    private static final double RANGE = 20.0;
    private static final int CAGE_SIZE = 10;
    private static final int RESTORE_DELAY_TICKS = 200; // 10 seconds

    @Override
    public @NotNull String getName() {
        return "The Colosseum";
    }

    @Override
    public @NotNull String getDescription() {
        return "Trap an enemy and yourself in a 1v1 arena for 10 seconds.";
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
        var targetBlock = player.getTargetBlockExact((int) RANGE);
        if (targetBlock == null) {
            player.sendMessage("§7No target location for The Arena.");
            return false;
        }

        Location center = targetBlock.getLocation();
        World world = center.getWorld();
        if (world == null) return false;

        BlockRegenManager regen = Main.getInstance().getBlockRegenManager();
        List<Block> trackedBlocks = new ArrayList<>();

        // Build a 10×10×10 hollow cage
        int half = CAGE_SIZE / 2;
        for (int dx = -half; dx <= half; dx++) {
            for (int dy = -half; dy <= half; dy++) {
                for (int dz = -half; dz <= half; dz++) {
                    // Only build walls (hollow)
                    boolean isEdge = Math.abs(dx) == half || Math.abs(dy) == half || Math.abs(dz) == half;
                    if (!isEdge) continue;

                    Block block = world.getBlockAt(center.clone().add(dx, dy, dz));

                    // Don't replace air with the cage floor/ceiling edges that are far
                    if (block.getType() == Material.AIR || block.getType() == Material.CAVE_AIR) {
                        trackedBlocks.add(block);
                        // Use tinted glass for walls, bedrock for floor/ceiling borders
                        if (Math.abs(dy) == half) {
                            block.setType(Material.BEDROCK, false);
                        } else {
                            block.setType(Material.TINTED_GLASS, false);
                        }
                    }
                }
            }
        }

        // Track and schedule restoration
        if (!trackedBlocks.isEmpty()) {
            regen.trackBlocks(trackedBlocks, RESTORE_DELAY_TICKS);
        }

        // ── Effects ──
        player.getWorld().playSound(center, Sound.ENTITY_ENDER_DRAGON_GROWL, 1.0f, 0.5f);
        player.getWorld().spawnParticle(Particle.FLASH, center, 1, half, half, half, 0);            player.sendMessage("§c⚔ THE COLOSSEUM! Fight!");

        return true;
    }
}
