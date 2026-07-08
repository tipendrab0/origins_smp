package com.server.origins.abilities;

import com.server.origins.powers.impl.ChronosPower;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.BoundingBox;
import org.jetbrains.annotations.NotNull;

/**
 * Time Rewind — read the snapshot from 5 seconds ago, teleport the player back
 * to those coordinates, and restore their health.
 *
 * <p><b>Cost:</b> 30 Energy
 * <br><b>Cooldown:</b> 15 seconds
 * <br>Includes safety checks to prevent suffocation in blocks.
 */
public class TimeRewindAbility extends BaseAbility {

    private static final double ENERGY_COST = 30.0;
    private static final long COOLDOWN_MS = 15_000;
    private static final int SNAPSHOT_INDEX = 5; // 5 ticks ago in the 20-tick buffer = 5 seconds

    @Override
    public @NotNull String getName() {
        return "Time Rewind";
    }

    @Override
    public @NotNull String getDescription() {
        return "Rewind time to your state 5 seconds ago — position and health restored.";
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
        return "Long cooldown; snapshot may be interrupted if state changed.";
    }

    @Override
    public boolean execute(@NotNull Player player) {
        com.server.origins.powers.Power power =
                com.server.origins.Main.getInstance().getPowerManager().getPlayerPower(player);
        if (!(power instanceof ChronosPower chronos)) {
            player.sendMessage("§cTime energy does not respond...");
            return false;
        }

        ChronosPower.MemorySnapshot snapshot = chronos.getSnapshot(player, SNAPSHOT_INDEX);
        if (snapshot == null) {
            player.sendMessage("§cNo memory snapshot available! Wait a few seconds.");
            return false;
        }

        Location dest = snapshot.location();
        double health = snapshot.health();

        // ── Safety: check destination for solid blocks ──
        Location safeLoc = findSafeLocation(dest, player);
        if (safeLoc == null) {
            player.sendMessage("§cCannot rewind — destination is obstructed!");
            return false;
        }

        // ── Visual: time reversal effect ──
        player.getWorld().spawnParticle(Particle.PORTAL,
                player.getLocation().add(0, 1, 0), 40, 0.5, 0.5, 0.5, 0.15);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 0.3f);

        // ── Rewind ──
        player.teleport(safeLoc);
        player.setHealth(Math.min(health, player.getMaxHealth()));
        player.setFallDistance(0);

        // ── Arrival effect ──
        player.getWorld().spawnParticle(Particle.REVERSE_PORTAL,
                safeLoc.add(0, 1, 0), 40, 0.5, 0.5, 0.5, 0.15);
        player.getWorld().playSound(safeLoc, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.5f);

        player.sendMessage("§d⏪ Time rewound! Restored to 5 seconds ago.");
        return true;
    }

    /**
     * Find a safe location. If the destination block is solid, search for
     * the nearest air block to prevent suffocation.
     */
    private Location findSafeLocation(@NotNull Location loc, @NotNull Player player) {
        if (isSafe(loc)) return loc;

        // Search in a 3x3x3 radius
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    Location check = loc.clone().add(dx, dy, dz);
                    if (isSafe(check)) return check;
                }
            }
        }
        return null;
    }

    private boolean isSafe(@NotNull Location loc) {
        var block = loc.getBlock();
        var above = loc.clone().add(0, 1, 0).getBlock();
        return block.isPassable() && above.isPassable() && block.getType().isAir();
    }
}
