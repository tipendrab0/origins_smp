package com.server.origins.managers;

import com.server.origins.Main;
import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Anti-grief Block Regeneration Engine.
 *
 * <p>Saves {@link BlockData} before breaking blocks and schedules a
 * {@link org.bukkit.scheduler.BukkitRunnable} to restore the exact
 * block data after a configurable delay.
 *
 * <p>Thread-safe for concurrent ability execution. Uses a version counter
 * to prevent stale restore tasks from overwriting newer placed blocks.
 */
public class BlockRegenManager {

    private final Main plugin;

    /** Map of block locations to their original block data. */
    private final Map<BlockLocation, BlockData> trackedBlocks = new ConcurrentHashMap<>();

    /** Map of block locations to their original block state (for tile entities like chests). */
    private final Map<BlockLocation, BlockState> trackedStates = new ConcurrentHashMap<>();

    /** Version counter to prevent stale restore tasks from wiping newer blocks. */
    private int currentVersion = 0;

    public BlockRegenManager(@NotNull Main plugin) {
        this.plugin = plugin;
    }

    // ──────────────────────────────────────────────
    //  Public API
    // ──────────────────────────────────────────────

    /**
     * Break a list of blocks, saving their data, and schedule restoration.
     *
     * <p>Each block's {@link BlockData} is saved. The block is set to AIR,
     * and break particles/sounds are spawned at each location.
     * After {@code delayTicks} ticks, the exact saved data is restored.
     *
     * @param blocks     the blocks to temporarily break
     * @param delayTicks ticks until restoration (20 ticks = 1 second)
     */
    public void breakAndRegen(@NotNull List<Block> blocks, int delayTicks) {
        if (blocks.isEmpty()) return;

        int version = ++currentVersion;

        for (Block block : blocks) {
            if (block.isEmpty() || block.isLiquid()) continue;
            BlockLocation loc = new BlockLocation(block);

            // Save original data
            trackedBlocks.putIfAbsent(loc, block.getBlockData().clone());

            // Save tile entity state if applicable (chests, signs, etc.)
            if (block.getState() instanceof org.bukkit.block.TileState) {
                trackedStates.putIfAbsent(loc, block.getState());
            }

            // Spawn break particles and sound
            block.getWorld().spawnParticle(
                    Particle.BLOCK,
                    block.getLocation().add(0.5, 0.5, 0.5),
                    10, 0.3, 0.3, 0.3, 0.1,
                    block.getBlockData()
            );
            block.getWorld().playSound(
                    block.getLocation(),
                    Sound.BLOCK_STONE_BREAK,
                    0.8f, 0.8f
            );

            // Set to AIR
            block.setType(org.bukkit.Material.AIR, false);
        }

        // Schedule restoration
        Bukkit.getScheduler().runTaskLater(plugin,
                () -> restoreBlocks(version),
                delayTicks
        );
    }

    /**
     * Overload that accepts a player for particle/sound visibility.
     */
    public void breakAndRegen(@NotNull Player player, @NotNull List<Block> blocks, int delayTicks) {
        if (blocks.isEmpty()) return;

        int version = ++currentVersion;

        for (Block block : blocks) {
            if (block.isEmpty() || block.isLiquid()) continue;
            BlockLocation loc = new BlockLocation(block);

            trackedBlocks.putIfAbsent(loc, block.getBlockData().clone());

            if (block.getState() instanceof org.bukkit.block.TileState) {
                trackedStates.putIfAbsent(loc, block.getState());
            }

            // Player-only particles
            player.spawnParticle(
                    Particle.BLOCK,
                    block.getLocation().add(0.5, 0.5, 0.5),
                    10, 0.3, 0.3, 0.3, 0.1,
                    block.getBlockData()
            );
            block.getWorld().playSound(
                    block.getLocation(),
                    Sound.BLOCK_STONE_BREAK,
                    0.8f, 0.8f
            );

            block.setType(org.bukkit.Material.AIR, false);
        }

        Bukkit.getScheduler().runTaskLater(plugin,
                () -> restoreBlocks(version),
                delayTicks
        );
    }

    /**
     * Track a list of blocks and schedule restoration without breaking them.
     * Used by abilities like Glacier that temporarily replace blocks (e.g., ice walls)
     * rather than destroying them.
     *
     * <p>Saves the current {@link BlockData} for each block (including AIR and liquid blocks)
     * and schedules restoration after {@code delayTicks} ticks. Callers should invoke this
     * <b>before</b> modifying the blocks to ensure the original data is captured.
     *
     * @param blocks     the blocks whose data should be saved and later restored
     * @param delayTicks ticks until restoration
     */
    public void trackBlocks(@NotNull List<Block> blocks, int delayTicks) {
        if (blocks.isEmpty()) return;

        int version = ++currentVersion;

        for (Block block : blocks) {
            BlockLocation loc = new BlockLocation(block);

            trackedBlocks.putIfAbsent(loc, block.getBlockData().clone());

            if (block.getState() instanceof org.bukkit.block.TileState) {
                trackedStates.putIfAbsent(loc, block.getState());
            }
        }

        Bukkit.getScheduler().runTaskLater(plugin,
                () -> restoreBlocks(version),
                delayTicks
        );
    }

    /**
     * Schedule a single block for restoration after a delay.
     * Useful when blocks are being broken dynamically over time.
     *
     * @param block      the block to restore
     * @param delayTicks ticks until restoration
     */
    public void scheduleRestore(@NotNull Block block, int delayTicks) {
        BlockLocation loc = new BlockLocation(block);
        BlockData data = trackedBlocks.get(loc);
        if (data == null) return;

        int version = currentVersion;
        Bukkit.getScheduler().runTaskLater(plugin,
                () -> restoreSingleBlock(loc, data, version),
                delayTicks
        );
    }

    // ──────────────────────────────────────────────
    //  Restoration
    // ──────────────────────────────────────────────

    /**
     * Restore all tracked blocks if no newer version has been started.
     */
    private void restoreBlocks(int version) {
        if (version < currentVersion) return; // Stale task — skip

        trackedBlocks.forEach((loc, data) -> {
            var world = Bukkit.getWorld(loc.world);
            if (world == null) return;

            Block block = world.getBlockAt(loc.x, loc.y, loc.z);
            if (block.getType() == org.bukkit.Material.AIR
                    || block.getType() == org.bukkit.Material.CAVE_AIR) {
                block.setBlockData(data, false);

                // Restore tile entity state if tracked
                BlockState state = trackedStates.get(loc);
                if (state != null) {
                    try {
                        state.update(true, false);
                    } catch (Exception ignored) {
                        // Best-effort tile entity restoration
                    }
                }
            }
        });

        trackedBlocks.clear();
        trackedStates.clear();
    }

    /**
     * Restore a single tracked block.
     */
    private void restoreSingleBlock(BlockLocation loc, BlockData data, int version) {
        if (version < currentVersion) return;

        var world = Bukkit.getWorld(loc.world);
        if (world == null) return;

        Block block = world.getBlockAt(loc.x, loc.y, loc.z);
        if (block.getType() == org.bukkit.Material.AIR
                || block.getType() == org.bukkit.Material.CAVE_AIR) {
            block.setBlockData(data, false);

            BlockState state = trackedStates.get(loc);
            if (state != null) {
                try {
                    state.update(true, false);
                } catch (Exception ignored) {}
            }
        }

        trackedBlocks.remove(loc);
        trackedStates.remove(loc);
    }

    // ──────────────────────────────────────────────
    //  Cleanup
    // ──────────────────────────────────────────────

    /**
     * Clear all tracked data (e.g., on plugin disable).
     */
    public void clearAll() {
        trackedBlocks.clear();
        trackedStates.clear();
    }

    // ──────────────────────────────────────────────
    //  Internal: immutable block location key
    // ──────────────────────────────────────────────

    public record BlockLocation(String world, int x, int y, int z) {
        public BlockLocation(@NotNull Block block) {
            this(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
        }
    }
}
