package com.server.origins.listeners;

import com.server.origins.Main;
import com.server.origins.powers.Power;
import com.server.origins.powers.impl.*;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityTameEvent;

import com.server.origins.abilities.TemporalStasisAbility;
import com.server.origins.powers.impl.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.projectiles.ProjectileSource;
import org.jetbrains.annotations.NotNull;

/**
 * Handles power-specific passive effects that require event listening.
 *
 * <p>Registered once in {@link Main#onEnable()}. Tick-based passives
 * (potions, particles) are handled in each power's {@link Power#onTick(Player)}.
 *
 * <p>Passives handled here:
 * <ul>
 *   <li><b>Thor:</b> 20% melee lightning reflection</li>
 *   <li><b>Loki:</b> Advanced backstab detection (both directions, dot > 0.8)</li>
 *   <li><b>Blueflame:</b> Prometheus Fire flag on Blaze damage</li>
 *   <li><b>Hades:</b> Underworld Armor (Y < 0 → -25% damage), Shadow Realm hit, Cerberus Pact</li>
 *   <li><b>Zeus:</b> Cloud Walker (fall damage cancel above Y=100, Slow Falling below)</li>
 *   <li><b>Chronos:</b> Timeless (negative potion effects cancelled) — registered via ChronosPower itself</li>
 * </ul>
 */
public class PowerPassiveListener implements Listener {

    private final Main plugin;

    public PowerPassiveListener(@NotNull Main plugin) {
        this.plugin = plugin;
    }

    public void register() {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);

        // Register any power that has its own event handlers (Listener implementors)
        for (Power p : plugin.getPowerManager().getAllPowers()) {
            if (p instanceof Listener listener) {
                plugin.getServer().getPluginManager().registerEvents(listener, plugin);
            }
        }
    }

    // ──────────────────────────────────────────────
    //  Thor: 20% melee lightning reflection
    //  Loki: Backstabber (advanced dot product)
    //  Blueflame: Prometheus Fire flag
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;

        Power power = plugin.getPowerManager().getPlayerPower(victim);

        // ── Thor: melee reflection ──
        if (power instanceof ThorPower && event.getDamager() instanceof LivingEntity attacker) {
            if (Math.random() < 0.2) {
                attacker.damage(4.0, victim);
                attacker.getWorld().strikeLightningEffect(attacker.getLocation());
            }
        }

        // ── Loki: Backstabber — attacker behind victim (dot > 0.8) → +40% damage ──
        if (power instanceof LokiPower loki && event.getDamager() instanceof Player attacker) {
            if (loki.isBackstab(victim, attacker)) {
                double original = event.getDamage();
                event.setDamage(original * loki.getBackstabMultiplier());
                attacker.sendMessage("§a✦ Backstab! (+40% damage)");
                attacker.getWorld().spawnParticle(org.bukkit.Particle.CRIT,
                        victim.getLocation().add(0, 1, 0), 15, 0.3, 0.5, 0.3, 0.1);
            }
        }

        // ── Blueflame: Prometheus Fire flag ──
        if (power instanceof BlueflamePower blueflame && event.getDamager() instanceof Blaze) {
            blueflame.setPrometheusFlag(victim.getUniqueId());
        }
    }

    // ──────────────────────────────────────────────
    //  Hades: Underworld Armor (Y < 0 → -25% damage)
    //  Zeus: Cloud Walker (fall damage)
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        Power power = plugin.getPowerManager().getPlayerPower(player);

        // ── Hades: Underworld Armor ──
        if (power instanceof HadesPower hades) {
            event.setDamage(hades.applyUnderworldReduction(event.getDamage(), player));
        }

        // ── Temporal Stasis: frozen entities are invulnerable ──
        if (event.getEntity() instanceof LivingEntity le && TemporalStasisAbility.isFrozen(le.getUniqueId())) {
            event.setCancelled(true);
            return;
        }

        // ── Zeus: Cloud Walker — cancel fall damage above Y=100 ──
        if (power instanceof ZeusPower zeus && event.getCause() == EntityDamageEvent.DamageCause.FALL) {
            if (zeus.handleFallDamage(player)) {
                event.setCancelled(true);
            }
        }
    }

    // ──────────────────────────────────────────────
    //  Hades: Shadow Realm — WitherSkull hit
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onProjectileHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof WitherSkull skull)) return;
        ProjectileSource shooter = skull.getShooter();
        if (!(shooter instanceof Player shooterPlayer)) return;

        Power power = plugin.getPowerManager().getPlayerPower(shooterPlayer);
        if (!(power instanceof HadesPower)) return;

        if (event.getHitEntity() instanceof Player hitPlayer) {
            hitPlayer.addPotionEffect(new PotionEffect(
                    PotionEffectType.BLINDNESS, 100, 0, false, true, true));
            hitPlayer.addPotionEffect(new PotionEffect(
                    PotionEffectType.DARKNESS, 100, 0, false, true, true));
            hitPlayer.sendMessage("§5You have been cast into the Shadow Realm!");
            hitPlayer.getWorld().spawnParticle(org.bukkit.Particle.SONIC_BOOM,
                    hitPlayer.getLocation().add(0, 1, 0), 1, 0.5, 0.5, 0.5, 0);
        }
    }

    // ──────────────────────────────────────────────
    //  Hades: Cerberus Pact — tamed Wolf gets buffs
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onEntityTame(EntityTameEvent event) {
        if (!(event.getOwner() instanceof Player owner)) return;
        Power power = plugin.getPowerManager().getPlayerPower(owner);
        if (!(power instanceof HadesPower hades)) return;

        if (event.getEntity() instanceof Wolf wolf) {
            wolf.addPotionEffect(new PotionEffect(
                    PotionEffectType.FIRE_RESISTANCE, 999999, 0, false, false, true));
            wolf.addPotionEffect(new PotionEffect(
                    PotionEffectType.STRENGTH, 999999, 1, false, false, true));
            wolf.setCustomName("§5Cerberus");
            wolf.setCustomNameVisible(true);
            hades.blessWolf(wolf.getUniqueId());
            owner.sendMessage("§5✦ Cerberus blesses your wolf with infernal strength!");
        }
    }

    // ──────────────────────────────────────────────
    //  Half-Cold Half-Hot: Thermal element tracking
    // ──────────────────────────────────────────────

    /** Call this from ability execute() methods to track alternating elements. */
    public void trackThermalAbility(@NotNull Player player, @NotNull String element) {
        Power power = plugin.getPowerManager().getPlayerPower(player);
        if (power instanceof HalfColdHalfHotPower thermal) {
            thermal.onAbilityUsed(player, element);
        }
    }
}
