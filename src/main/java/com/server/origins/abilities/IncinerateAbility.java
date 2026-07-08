package com.server.origins.abilities;

import com.server.origins.Main;
import com.server.origins.engine.AbilityDrawback;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Incinerate — fires a ray-traced beam of soul flame particles up to 10 blocks.
 * Ignites hit entities and increases the player's heat gauge.
 *
 * <p><b>Cost:</b> 10 Energy
 * <br><b>Cooldown:</b> 3 seconds
 * <br><b>Drawback:</b> +30 heat strain per use
 *
 * <p><b>Easter Egg — Prometheus Fire:</b>
 * If the player has taken damage from a Blaze (flag set in {@link #prometheusFlag}),
 * particles turn white (END_ROD) and damage to Zombies/Skeletons is doubled.
 */
public class IncinerateAbility extends BaseAbility implements AbilityDrawback {

    private static final double ENERGY_COST = 10.0;
    private static final long COOLDOWN_MS = 3_000;
    private static final double RANGE = 10.0;
    private static final double FIRE_TICKS = 100; // 5 seconds
    private static final double BASE_DAMAGE = 4.0;
    private static final double PROMETHEUS_MULTIPLIER = 2.0;

    private static final double STRAIN_PER_USE = 30.0;

    /**
     * Per-player Prometheus fire flag — set when damaged by a Blaze.
     * Static so all instances (AbilityManager + BlueflamePower) share the same map.
     */
    private static final Map<UUID, Boolean> prometheusFlag = new ConcurrentHashMap<>();

    @Override
    public @NotNull String getName() {
        return "Incinerate";
    }

    @Override
    public @NotNull String getDescription() {
        return "Shoot a beam of soul flame that ignites anything in its path. "
                + "Builds up heat with each use.";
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
    public double getDamage() {
        return getConfigDamage(BASE_DAMAGE);
    }

    @Override
    public @NotNull String getDrawback() {
        return "Builds up heat (+" + (int) STRAIN_PER_USE + " strain). "
                + "Overheating deals damage to the caster.";
    }

    @Override
    public boolean execute(@NotNull Player player) {
        boolean prometheus = prometheusFlag.getOrDefault(player.getUniqueId(), false);
        Particle beamParticle = prometheus ? Particle.END_ROD : Particle.SOUL_FIRE_FLAME;
        Particle trailParticle = prometheus ? Particle.END_ROD : Particle.SMOKE;

        // Ray trace
        RayTraceResult result = player.getWorld().rayTrace(
                player.getEyeLocation(),
                player.getEyeLocation().getDirection(),
                RANGE,
                FluidCollisionMode.NEVER,
                true,
                0.5,
                e -> e instanceof LivingEntity && e != player
        );

        Location hitLoc;
        Entity hitEntity = null;

        if (result != null) {
            hitLoc = result.getHitPosition().toLocation(player.getWorld());
            hitEntity = result.getHitEntity();
        } else {
            hitLoc = player.getEyeLocation().add(
                    player.getEyeLocation().getDirection().multiply(RANGE));
        }

        // ── Beam particles ──
        Location cursor = player.getEyeLocation().clone();
        Vector direction = player.getEyeLocation().getDirection().normalize();
        double distance = cursor.distance(hitLoc);
        int steps = (int) (distance * 3);
        for (int i = 0; i <= steps; i++) {
            Location point = cursor.clone().add(direction.clone().multiply(distance * i / steps));
            player.getWorld().spawnParticle(beamParticle, point, 1, 0.1, 0.1, 0.1, 0.01);
            if (i % 3 == 0) {
                player.getWorld().spawnParticle(trailParticle, point, 1, 0.05, 0.05, 0.05, 0);
            }
        }

        // ── Ignite hit entity ──
        if (hitEntity instanceof LivingEntity living) {
            living.setFireTicks((int) FIRE_TICKS);

            double damage = BASE_DAMAGE;
            if (prometheus) {
                String type = living.getType().name().toLowerCase();
                if (type.contains("zombie") || type.contains("skeleton") || type.contains("wither")) {
                    damage *= PROMETHEUS_MULTIPLIER;
                    player.getWorld().spawnParticle(Particle.FLASH, living.getLocation(), 1, 0, 0, 0, 0);
                }
            }
            living.damage(damage, player);
        }

        // ── Effects ──
        player.getWorld().playSound(hitLoc, Sound.ENTITY_BLAZE_SHOOT, 1.0f, 0.6f);
        player.getWorld().playSound(hitLoc, Sound.ENTITY_BLAZE_BURN, 0.8f, 0.8f);
        player.getWorld().spawnParticle(Particle.FLAME, player.getEyeLocation(), 5, 0.2, 0.2, 0.2, 0.02);

        return true;
    }

    // ──────────────────────────────────────────────
    //  AbilityDrawback implementation
    // ──────────────────────────────────────────────

    @Override
    public double getStrainPerUse() {
        return STRAIN_PER_USE;
    }

    @Override
    public double getDecayPerSecond() {
        return 2.0;
    }

    @Override
    public double getMaxStrain() {
        return 100.0;
    }

    @Override
    public void applyPenalty(@NotNull Player player, double currentStrain) {
        // Overheating deals 1 heart of true damage per second while over 100
        player.damage(2.0);
        player.getWorld().spawnParticle(Particle.LAVA, player.getLocation().add(0, 1, 0), 3, 0.3, 0.5, 0.3, 0);
    }

    // ──────────────────────────────────────────────
    //  Prometheus Fire — Easter Egg API
    // ──────────────────────────────────────────────

    /** Mark a player as having been struck by a Blaze (Prometheus flag). */
    public void setPrometheusFlag(@NotNull UUID playerId) {
        prometheusFlag.put(playerId, true);
    }

    /** Check if a player has the Prometheus blessing. */
    public boolean hasPrometheusFlag(@NotNull UUID playerId) {
        return prometheusFlag.getOrDefault(playerId, false);
    }

    /**
     * Clean up per-player data when a player quits or loses their power.
     * Prevents memory leaks from the Prometheus flag map.
     */
    public static void clearPlayerData(@NotNull UUID playerId) {
        prometheusFlag.remove(playerId);
    }
}
