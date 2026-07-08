package com.server.origins.abilities;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Temporal Stasis — freeze all entities within a 15-block radius for 3 seconds.
 * Frozen entities are invulnerable, stopped in place, with gravity disabled.
 *
 * <p><b>Cost:</b> 40 Energy
 * <br><b>Cooldown:</b> 20 seconds
 * <br>Affected entities are invulnerable during the freeze.
 */
public class TemporalStasisAbility extends BaseAbility {

    private static final double ENERGY_COST = 40.0;
    private static final long COOLDOWN_MS = 20_000;
    private static final double RADIUS = 15.0;
    private static final int FREEZE_DURATION = 60; // 3 seconds

    /** Global set of frozen entity UUIDs, used for damage cancellation. */
    private static final java.util.Set<UUID> frozenEntities = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** Check if an entity is currently frozen. Called from EntityDamageEvent listener. */
    public static boolean isFrozen(@NotNull UUID entityId) {
        return frozenEntities.contains(entityId);
    }

    /**
     * Clean up any frozen state for a specific entity (e.g., on quit).
     */
    public static void clearFrozenEntity(@NotNull UUID entityId) {
        frozenEntities.remove(entityId);
    }

    @Override
    public @NotNull String getName() {
        return "Temporal Stasis";
    }

    @Override
    public @NotNull String getDescription() {
        return "Freeze time for all enemies within 15 blocks for 3 seconds.";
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
        return "Frozen entities are invulnerable during stasis — no damage dealt.";
    }

    @Override
    public boolean execute(@NotNull Player player) {
        Location center = player.getLocation();
        Map<UUID, FrozenState> frozen = new HashMap<>();

        // ── Freeze all living entities within radius ──
        for (Entity e : player.getWorld().getNearbyEntities(center, RADIUS, RADIUS, RADIUS)) {
            if (e instanceof LivingEntity le && !le.equals(player)) {
                FrozenState state = new FrozenState(
                        le.getVelocity(),
                        le.hasGravity(),
                        le instanceof Mob mob ? mob.hasAI() : true
                );
                frozen.put(le.getUniqueId(), state);
                frozenEntities.add(le.getUniqueId());

                le.setVelocity(new Vector(0, 0, 0));
                le.setGravity(false);
                le.setCollidable(false);
                if (le instanceof Mob mob) {
                    mob.setAI(false);
                }
                le.addPotionEffect(new org.bukkit.potion.PotionEffect(
                        org.bukkit.potion.PotionEffectType.SLOWNESS, FREEZE_DURATION, 255, false, false, false));
            }
        }

        // ── Visual: time-freeze burst ──
        player.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, center.add(0, 1, 0),
                60, 1.5, 1, 1.5, 0.2);
        player.getWorld().playSound(center, Sound.BLOCK_BEACON_DEACTIVATE, 1.0f, 0.3f);
        player.sendMessage("§d⏸ Time stasis activated! " + frozen.size() + " entities frozen.");

        // ── Schedule unfreeze ──
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Map.Entry<UUID, FrozenState> entry : frozen.entrySet()) {
                    Entity e = player.getWorld().getEntity(entry.getKey());
                    frozenEntities.remove(entry.getKey());
                    if (e instanceof LivingEntity le) {
                        FrozenState state = entry.getValue();
                        le.setVelocity(state.velocity);
                        le.setGravity(state.gravity);
                        le.setCollidable(true);
                        if (le instanceof Mob mob) {
                            mob.setAI(state.hasAI);
                        }
                        le.removePotionEffect(org.bukkit.potion.PotionEffectType.SLOWNESS);
                    }
                }
                player.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING,
                        center, 40, 1, 1, 1, 0.1);
                player.getWorld().playSound(center, Sound.BLOCK_BEACON_ACTIVATE, 1.0f, 0.8f);
                player.sendMessage("§d⏩ Time resumes.");
            }
        }.runTaskLater(com.server.origins.Main.getInstance(), FREEZE_DURATION);

        return true;
    }

    private record FrozenState(Vector velocity, boolean gravity, boolean hasAI) {}
}
