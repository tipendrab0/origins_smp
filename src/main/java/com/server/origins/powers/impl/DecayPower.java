package com.server.origins.powers.impl;

import com.server.origins.abilities.Ability;
import com.server.origins.abilities.CrumbleAbility;
import com.server.origins.abilities.AshWaveAbility;
import com.server.origins.powers.BasePower;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;

/**
 * Decay — the power of entropy and disintegration.
 *
 * <p><b>Passive:</b> Melee attacks have a 25% chance to inflict Wither II for 3 seconds.
 *
 * <p><b>Abilities:</b>
 * <ol>
 *   <li><b>Crumble</b> — collapse a 3×3×3 cube of blocks into dust</li>
 *   <li><b>Disintegration Wave</b> — ash wave dealing damage + Wither III</li>
 * </ol>
 */
public class DecayPower extends BasePower implements Listener {

    private static final String ID = "decay";
    private static final String NAME = "<dark_gray><bold>✦ Decay</bold></dark_gray>";
    private static final String DESCRIPTION =
            "Everything falls apart. Touch it, and it crumbles.";

    private static final double WITHER_CHANCE = 0.25;
    private static final int WITHER_DURATION = 60; // 3 seconds
    private static final int WITHER_AMPLIFIER = 1; // Wither II

    private final List<Ability> abilities;

    public DecayPower() {
        this.abilities = List.of(new CrumbleAbility(), new AshWaveAbility());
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
        player.sendMessage("§8✦ Entropy embraces you: §7Decay§8!");
        player.getWorld().playSound(player.getLocation(),
                Sound.ENTITY_WITHER_AMBIENT, 0.6f, 0.3f);
        player.getWorld().spawnParticle(Particle.ASH,
                player.getLocation().add(0, 1, 0), 30, 0.5, 0.5, 0.5, 0.02);
    }

    @Override
    public void onRemove(@NotNull Player player) {
        player.sendMessage("§7The decay subsides...");
    }

    // ──────────────────────────────────────────────
    //  Passive: Wither Touch (25% on melee)
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        if (!(event.getEntity() instanceof LivingEntity target)) return;

        // Check if this player has Decay power
        com.server.origins.Main plugin = com.server.origins.Main.getInstance();
        var power = plugin.getPowerManager().getPlayerPower(player);
        if (!(power instanceof DecayPower)) return;

        // Only melee attacks
        if (event.getCause() != org.bukkit.event.entity.EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;

        // 25% chance
        if (Math.random() < WITHER_CHANCE) {
            target.addPotionEffect(new PotionEffect(
                    PotionEffectType.WITHER, WITHER_DURATION, WITHER_AMPLIFIER, false, true, true));

            target.getWorld().spawnParticle(Particle.ASH,
                    target.getLocation().add(0, 1, 0), 10, 0.3, 0.3, 0.3, 0.01);

            player.sendMessage("§8☄ Decay spreads to your target!");
        }
    }
}
