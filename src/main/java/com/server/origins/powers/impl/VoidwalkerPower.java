package com.server.origins.powers.impl;

import com.server.origins.abilities.Ability;
import com.server.origins.abilities.BlinkAbility;
import com.server.origins.abilities.ShadowMeldAbility;
import com.server.origins.powers.BasePower;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Voidwalker — a being of the in-between, teleporting through shadow and void.
 *
 * <p><b>Passive:</b> Occasional PORTAL and SOUL particles surround the player.
 * Leaves a faint purple trail when sprinting.
 *
 * <p><b>Abilities:</b>
 * <ol>
 *   <li><b>Blink</b> — short-range teleport (8 blocks)</li>
 *   <li><b>Shadow Meld</b> — temporary invisibility + Speed II</li>
 * </ol>
 *
 * <p><b>Easter Egg — Void Corruption:</b>
 * When the player's health drops below 4 hearts, they briefly phase through
 * the void, becoming semi-intangible and taking reduced fall damage.
 */
public class VoidwalkerPower extends BasePower {

    private static final String ID = "voidwalker";
    private static final String NAME = "<dark_purple><bold>✦ Voidwalker</bold></dark_purple>";
    private static final String DESCRIPTION =
            "You walk the edge of the void. Teleport through shadows, "
            + "vanish into darkness, and let the corruption carry you.";

    private static final double VOID_CORRUPTION_THRESHOLD = 8.0; // 4 hearts
    private static final long VOID_CORRUPTION_INTERVAL = 60000; // re-check every 60s

    /** Track phase state per player. */
    private final ConcurrentHashMap<UUID, Long> lastCorruptionCheck = new ConcurrentHashMap<>();

    private final List<Ability> abilities;

    public VoidwalkerPower() {
        this.abilities = List.of(new BlinkAbility(), new ShadowMeldAbility());
    }

    @Override
    public @NotNull String getId() {
        return ID;
    }

    @Override
    public @NotNull String getName() {
        return NAME;
    }

    @Override
    public @NotNull PowerTier getTier() {
        return PowerTier.RARE;
    }

    @Override
    public @NotNull String getDescription() {
        return DESCRIPTION;
    }

    @Override
    public @NotNull List<Ability> getAbilities() {
        return abilities;
    }

    @Override
    public void onAssign(@NotNull Player player) {
        player.sendMessage("§5✦ You feel the void calling: §dVoidwalker§5!");
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.8f, 0.3f);
        player.getWorld().spawnParticle(Particle.PORTAL, player.getLocation().add(0, 1, 0),
                50, 0.5, 0.5, 0.5, 0.1);
    }

    @Override
    public void onRemove(@NotNull Player player) {
        lastCorruptionCheck.remove(player.getUniqueId());
        // Remove any phase effects
        player.setAllowFlight(false);
        if (player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.ADVENTURE) {
            player.setFlying(false);
        }
    }

    @Override
    public void onTick(@NotNull Player player) {
        // ── Visual: purple void particles ──
        var loc = player.getLocation();

        // Occasional portal particles
        if (Math.random() < 0.12) {
            player.getWorld().spawnParticle(Particle.PORTAL,
                    loc.clone().add(Math.random() - 0.5, 0.3 + Math.random() * 0.5, Math.random() - 0.5),
                    2, 0.1, 0.1, 0.1, 0.02);
        }

        // Sprint trail
        if (player.isSprinting() && player.isOnGround()) {
            player.getWorld().spawnParticle(Particle.SOUL,
                    loc.clone().add(0, 0.1, 0),
                    1, 0.3, 0, 0.3, 0.01);
        }

        // ── Easter Egg: Void Corruption ──
        checkVoidCorruption(player);
    }

    // ──────────────────────────────────────────────
    //  Easter Egg: Void Corruption
    // ──────────────────────────────────────────────

    private void checkVoidCorruption(@NotNull Player player) {
        double health = player.getHealth();
        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();
        Long lastCheck = lastCorruptionCheck.get(uuid);

        if (lastCheck != null && (now - lastCheck) < VOID_CORRUPTION_INTERVAL) return;
        lastCorruptionCheck.put(uuid, now);

        if (health <= VOID_CORRUPTION_THRESHOLD) {
            player.sendMessage("§5☠ The void corrupts you... you phase through reality!");

            // ── Phase through walls: brief spectator mode + entity collision off ──
            GameMode prevMode = player.getGameMode();
            player.setCollidable(false);
            player.setFallDistance(-10);

            // Brief spectator toggle so the player can pass through solid blocks
            if (isSurvivalLike(prevMode)) {
                player.setGameMode(GameMode.SPECTATOR);
            }

            Vector vel = player.getVelocity();
            vel.setY(Math.max(vel.getY() + 0.3, 0.4));
            player.setVelocity(vel);

            // Visual burst
            player.getWorld().spawnParticle(Particle.PORTAL,
                    player.getLocation().add(0, 1, 0),
                    60, 0.5, 0.5, 0.5, 0.15);
            player.getWorld().spawnParticle(Particle.SOUL,
                    player.getLocation().add(0, 1, 0),
                    30, 0.3, 0.3, 0.3, 0.05);
            player.getWorld().playSound(player.getLocation(),
                    Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 0.3f);

            // Restore game mode after 10 ticks (0.5s) — enough to pass through a wall
            org.bukkit.Bukkit.getScheduler().runTaskLater(
                    com.server.origins.Main.getInstance(),
                    () -> {
                        if (!player.isOnline()) return;

                        // ── Safety: teleport out of blocks / void ──
                        Location current = player.getLocation();
                        Location safe = findSafeLocation(player, current);
                        if (safe != null) {
                            player.teleport(safe);
                            player.setFallDistance(0);
                        }

                        // Restore game mode
                        if (player.getGameMode() == GameMode.SPECTATOR) {
                            player.setGameMode(prevMode);
                        }
                    },
                    10L
            );

            // Re-enable entity collision after 40 ticks (2s)
            org.bukkit.Bukkit.getScheduler().runTaskLater(
                    com.server.origins.Main.getInstance(),
                    () -> {
                        if (player.isOnline()) {
                            player.setCollidable(true);
                            player.getWorld().spawnParticle(Particle.SOUL,
                                    player.getLocation().add(0, 1, 0),
                                    15, 0.3, 0.3, 0.3, 0.03);
                        }
                    },
                    40L
            );
        }
    }

    // ──────────────────────────────────────────────
    //  Safety: find a safe location (not in blocks, not in void)
    // ──────────────────────────────────────────────

    /**
     * Find the nearest safe location. Scans upward for an air pocket;
     * if none found within 20 blocks, teleport to world spawn.
     * This prevents suffocation in walls and void death after phasing.
     */
    private @org.jetbrains.annotations.Nullable Location findSafeLocation(@NotNull Player player, @NotNull Location origin) {
        var world = origin.getWorld();
        if (world == null) return null;

        // ── If below build height (void risk), teleport to world surface ──
        if (origin.getY() < -60) {
            return world.getSpawnLocation();
        }

        // ── Check current location for safety ──
        if (isSafeStandingLocation(origin)) {
            return origin;
        }

        // ── Scan upward for an air pocket (avoid suffocation in walls) ──
        for (int dy = 1; dy <= 20; dy++) {
            Location check = origin.clone().add(0, dy, 0);
            if (isSafeStandingLocation(check)) {
                return check;
            }
        }

        // ── Scan downward ──
        for (int dy = -1; dy >= -10; dy--) {
            Location check = origin.clone().add(0, dy, 0);
            if (isSafeStandingLocation(check)) {
                return check;
            }
        }

        // ── Fallback: world spawn ──
        return world.getSpawnLocation();
    }

    /** Check if a location is safe to stand in (not inside a block, not void). */
    private boolean isSafeStandingLocation(@NotNull Location loc) {
        var block = loc.getBlock();
        var above = loc.clone().add(0, 1, 0).getBlock();
        var below = loc.clone().add(0, -1, 0).getBlock();

        // Player's head and feet must be in passable blocks (no suffocation),
        // not in liquid, not in the void, and there must be solid ground below.
        return block.isPassable() && above.isPassable()
                && !block.isLiquid()
                && loc.getY() > -60
                && (!below.isPassable() || below.isSolid());
    }

    private static boolean isSurvivalLike(GameMode mode) {
        return mode == GameMode.SURVIVAL || mode == GameMode.ADVENTURE;
    }
}
