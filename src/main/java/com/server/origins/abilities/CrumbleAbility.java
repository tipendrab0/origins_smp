package com.server.origins.abilities;

import com.server.origins.Main;
import com.server.origins.managers.BlockRegenManager;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Crumble — ray-trace a block and collapse a 3×3×3 cube around it.
 * Blocks are temporarily broken and restored after a delay via
 * {@link BlockRegenManager}.
 *
 * <p><b>Cost:</b> 20 Energy
 * <br><b>Cooldown:</b> 6 seconds
 */
public class CrumbleAbility extends BaseAbility {

    private static final double ENERGY_COST = 20.0;
    private static final long COOLDOWN_MS = 6_000;
    private static final int RANGE = 15;
    private static final int CUBE_RADIUS = 1; // 1 block radius = 3x3x3
    private static final int REGEN_DELAY_TICKS = 100; // 5 seconds

    @Override
    public @NotNull String getName() {
        return "Crumble";
    }

    @Override
    public @NotNull String getDescription() {
        return "Collapse a 3×3×3 cube of blocks into dust. The terrain regenerates after a few seconds.";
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
        Block target = player.getTargetBlockExact(RANGE);
        if (target == null) {
            player.sendMessage("§7No block in range to crumble.");
            return false;
        }

        Location center = target.getLocation();
        BlockRegenManager regen = Main.getInstance().getBlockRegenManager();
        List<Block> blocksToBreak = new ArrayList<>();

        for (int dx = -CUBE_RADIUS; dx <= CUBE_RADIUS; dx++) {
            for (int dy = -CUBE_RADIUS; dy <= CUBE_RADIUS; dy++) {
                for (int dz = -CUBE_RADIUS; dz <= CUBE_RADIUS; dz++) {
                    Block block = center.getBlock().getRelative(dx, dy, dz);
                    if (!block.isEmpty() && !block.isLiquid()) {
                        blocksToBreak.add(block);
                    }
                }
            }
        }

        if (!blocksToBreak.isEmpty()) {
            regen.breakAndRegen(player, blocksToBreak, REGEN_DELAY_TICKS);
        }

        // ── Falling dust particles ──
        for (int i = 0; i < 20; i++) {
            Location dustLoc = center.clone().add(
                    (Math.random() - 0.5) * 3,
                    (Math.random() - 0.5) * 3,
                    (Math.random() - 0.5) * 3
            );
            player.getWorld().spawnParticle(Particle.FALLING_DUST, dustLoc, 1,
                    0.5, 0.5, 0.5, 0.05, center.getBlock().getBlockData());
        }

        player.getWorld().playSound(center, Sound.BLOCK_GRAVEL_BREAK, 1.5f, 0.6f);
        player.getWorld().playSound(center, Sound.ENTITY_WITHER_BREAK_BLOCK, 1.0f, 0.7f);

        return true;
    }
}
