package com.server.origins.powers.impl;

import com.server.origins.abilities.Ability;
import com.server.origins.abilities.SpartanRageAbility;
import com.server.origins.abilities.ArenaAbility;
import com.server.origins.powers.BasePower;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Ares — War Incarnate, embodying the raw fury of combat.
 *
 * <p><b>Passive (Bloodlust):</b> On killing any living entity, gain Strength I
 * and Regeneration I for 5 seconds.
 *
 * <p><b>Abilities:</b>
 * <ol>
 *   <li><b>Spartan Rage</b> — AOE roar, Weakness II + knockback</li>
 *   <li><b>The Arena</b> — trap in a 1v1 cage for 10 seconds</li>
 * </ol>
 */
public class AresPower extends BasePower implements Listener {

    private static final String ID = "ares";
    private static final String NAME = "<dark_red><bold>✦ Ares</bold></dark_red>";
    private static final String DESCRIPTION =
            "Battle is your domain. Every kill makes you stronger.";

    private static final int BUFF_DURATION = 100; // 5 seconds

    private final List<Ability> abilities;

    public AresPower() {
        this.abilities = List.of(new SpartanRageAbility(), new ArenaAbility());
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
        return PowerTier.LEGENDARY;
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
        player.sendMessage("§4⚔ War calls your name: §cAres§4!");
        player.getWorld().playSound(player.getLocation(),
                Sound.ENTITY_RAVAGER_ROAR, 1.0f, 0.6f);
        player.getWorld().spawnParticle(Particle.CRIT,
                player.getLocation().add(0, 1, 0), 40, 0.5, 0.5, 0.5, 0.2);
    }

    @Override
    public void onRemove(@NotNull Player player) {
        player.removePotionEffect(PotionEffectType.STRENGTH);
        player.removePotionEffect(PotionEffectType.REGENERATION);
        player.sendMessage("§7The war drums fade...");
    }

    // ──────────────────────────────────────────────
    //  Passive: Bloodlust
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof org.bukkit.entity.LivingEntity dead)) return;
        Player killer = dead.getKiller();
        if (killer == null) return;

        var plugin = com.server.origins.Main.getInstance();
        var power = plugin.getPowerManager().getPlayerPower(killer);
        if (!(power instanceof AresPower)) return;

        // Grant Strength I and Regeneration I for 5 seconds
        killer.addPotionEffect(new PotionEffect(
                PotionEffectType.STRENGTH, BUFF_DURATION, 0, false, true, true));
        killer.addPotionEffect(new PotionEffect(
                PotionEffectType.REGENERATION, BUFF_DURATION, 0, false, true, true));

        killer.sendMessage("§c⚔ Bloodlust! Strength and regeneration surge through you!");
        killer.getWorld().spawnParticle(Particle.CRIT,
                killer.getLocation().add(0, 1, 0), 20, 0.5, 0.5, 0.5, 0.15);
    }
}
