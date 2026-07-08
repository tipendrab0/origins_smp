package com.server.origins.abilities;

import com.server.origins.Main;
import com.server.origins.managers.BlockRegenManager;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Glacier — generates a 3×3 wall of FROSTED_ICE in front of the player.
 *
 * <p><b>Cost:</b> 20 Energy
 * <br><b>Cooldown:</b> 6 seconds
 * <br><b>Drawback:</b> If used repeatedly without alternating to fire, applies Slowness II.
 *
 * <p><b>Anti-Grief:</b> Uses {@link BlockRegenManager} to track and restore
 * all replaced blocks after 10 seconds, preventing permanent map damage.
 *
 * <p><b>Easter Egg — Thermal Sprint:</b>
 * If cast directly targeting a water block, creates a temporary Frosted Ice bridge
 * (Frost Walker style) instead of a wall.
 */
public class GlacierAbility extends BaseAbility {

    private static final double ENERGY_COST = 20.0;
    private static final long COOLDOWN_MS = 6_000;
    private static final int RANGE = 5;
    private static final int WALL_WIDTH = 3;
    private static final int WALL_HEIGHT = 3;
    private static final int RESTORE_DELAY_TICKS = 200; // 10 seconds

    @Override
    public @NotNull String getName() {
        return "Glacier";
    }

    @Override
    public @NotNull String getDescription() {
        return "Erect a wall of Frosted Ice in front of you. "
                + "Alternate with Flashfire to avoid penalties.";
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
        return "Repeated ice use without fire applies Slowness II.";
    }

    @Override
    public boolean execute(@NotNull Player player) {
        Location origin = player.getEyeLocation();
        Vector direction = origin.getDirection().normalize();

        // Find the target block surface
        Block target = player.getTargetBlockExact(RANGE);
        if (target == null) {
            target = origin.add(direction.clone().multiply(RANGE)).getBlock();
        }

        // ── Easter Egg: Thermal Sprint on water ──
        if (target.isLiquid() && target.getType() == Material.WATER) {
            spawnIceBridge(player, target);
            return true;
        }

        // ── Build a 3x3 frosted ice wall ──
        BlockFace face = getCardinalFace(player);
        Block anchor = target.getRelative(face);

        BlockRegenManager regen = Main.getInstance().getBlockRegenManager();
        List<Block> trackedBlocks = new ArrayList<>();

        // First pass: collect all blocks that will be replaced
        for (int dy = 0; dy < WALL_HEIGHT; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                Block iceBlock;
                if (face == BlockFace.NORTH || face == BlockFace.SOUTH) {
                    iceBlock = anchor.getRelative(dx, dy, 0);
                } else {
                    iceBlock = anchor.getRelative(0, dy, dx);
                }

                if (iceBlock.getType() == Material.AIR
                        || iceBlock.getType() == Material.WATER
                        || iceBlock.getType() == Material.CAVE_AIR) {
                    trackedBlocks.add(iceBlock);
                }
            }
        }

        // Track original block data BEFORE placing ice
        if (!trackedBlocks.isEmpty()) {
            regen.trackBlocks(trackedBlocks, RESTORE_DELAY_TICKS);
        }

        // Second pass: place the ice blocks
        for (Block iceBlock : trackedBlocks) {
            iceBlock.setType(Material.FROSTED_ICE, false);
        }

        // ── Effects ──
        player.getWorld().spawnParticle(Particle.SNOWFLAKE, target.getLocation().add(0.5, 1, 0.5),
                40, 1, 1, 1, 0.1);
        player.getWorld().playSound(target.getLocation(), Sound.BLOCK_GLASS_PLACE, 1.5f, 0.3f);
        player.getWorld().playSound(target.getLocation(), Sound.ENTITY_PLAYER_HURT_FREEZE, 1.0f, 0.5f);

        return true;
    }

    private void spawnIceBridge(@NotNull Player player, @NotNull Block waterBlock) {
        Location origin = waterBlock.getLocation();
        BlockRegenManager regen = Main.getInstance().getBlockRegenManager();
        List<Block> trackedBlocks = new ArrayList<>();

        // Collect water blocks
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                Block b = origin.getBlock().getRelative(dx, 0, dz);
                if (b.getType() == Material.WATER) {
                    trackedBlocks.add(b);
                }
            }
        }

        // Track original data BEFORE placing ice
        if (!trackedBlocks.isEmpty()) {
            regen.trackBlocks(trackedBlocks, RESTORE_DELAY_TICKS);
        }

        // Place the ice bridge
        for (Block b : trackedBlocks) {
            b.setType(Material.FROSTED_ICE, false);
        }

        player.getWorld().spawnParticle(Particle.SNOWFLAKE, origin.add(0, 1, 0), 30, 1.5, 0, 1.5, 0.05);
        player.getWorld().playSound(origin, Sound.BLOCK_GLASS_STEP, 1.0f, 0.5f);
        player.sendMessage("§b✦ Thermal Sprint! A frozen bridge forms beneath you!");
    }

    private @NotNull BlockFace getCardinalFace(@NotNull Player player) {
        float yaw = player.getLocation().getYaw();
        if (yaw < 0) yaw += 360;
        if (yaw < 45 || yaw >= 315) return BlockFace.SOUTH;
        if (yaw < 135) return BlockFace.WEST;
        if (yaw < 225) return BlockFace.NORTH;
        return BlockFace.EAST;
    }
}
