package com.server.origins.powers.impl;

import com.server.origins.abilities.Ability;
import com.server.origins.abilities.ChainLightningAbility;
import com.server.origins.abilities.WrathOfOlympusAbility;
import com.server.origins.powers.BasePower;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Zeus — King of Olympus, master of the sky and storms.
 *
 * <p><b>Passive (Cloud Walker):</b> Above Y=100, cancel fall damage.
 * Below Y=100, apply Slow Falling for 5 seconds on fall.
 *
 * <p><b>Water Volatility:</b> In water/rain/waterlogged, random velocity jerk
 * and Mining Fatigue I.
 *
 * <p><b>Abilities:</b>
 * <ol>
 *   <li><b>Chain Lightning</b> — lightning bolt with 4 bounces</li>
 *   <li><b>Wrath of Olympus</b> — telegraph ring → 15 AoE damage</li>
 * </ol>
 *
 * <p><b>Easter Egg — Fragment of Uru:</b>
 * Striking an Anvil with Chain Lightning drops a Fragment of Uru.
 */
public class ZeusPower extends BasePower {

    private static final String ID = "zeus";
    private static final String NAME = "<gold><bold>✦ Zeus</bold></gold>";
    private static final String DESCRIPTION =
            "Lord of the sky. Lightning and thunder answer your "
            + "call, and the heavens themselves bow to your will.";

    private final List<Ability> abilities;

    public ZeusPower() {
        this.abilities = List.of(new ChainLightningAbility(), new WrathOfOlympusAbility());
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
        return PowerTier.EPIC;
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
        player.sendMessage("§e✦ The sky thunders your name: §6Zeus§e, Lord of the Sky!");
        player.getWorld().playSound(player.getLocation(),
                Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0f, 1.5f);
        player.getWorld().strikeLightningEffect(player.getLocation());
    }

    @Override
    public void onRemove(@NotNull Player player) {
        player.sendMessage("§7The storms within you fade...");
        player.removePotionEffect(PotionEffectType.SLOW_FALLING);
        player.removePotionEffect(PotionEffectType.MINING_FATIGUE);
    }

    @Override
    public void onTick(@NotNull Player player) {
        // ── Water Volatility: in water/rain → Mining Fatigue ──
        boolean inWater = player.getLocation().getBlock().isLiquid();
        boolean inRain = player.getWorld().hasStorm()
                && player.getWorld().getHighestBlockYAt(player.getLocation()) <= player.getLocation().getBlockY();

        if (inWater || inRain) {
            player.addPotionEffect(new PotionEffect(
                    PotionEffectType.MINING_FATIGUE, 40, 0, false, false, true));
            // Random velocity jerk
            if (Math.random() < 0.1) {
                player.setVelocity(player.getVelocity().add(
                        new org.bukkit.util.Vector(
                                (Math.random() - 0.5) * 0.2,
                                0,
                                (Math.random() - 0.5) * 0.2
                        )));
            }
        }
    }

    // ──────────────────────────────────────────────
    //  Passive: Cloud Walker — called from PowerPassiveListener
    // ──────────────────────────────────────────────

    /**
     * Handle fall damage. Above Y=100: cancel. Below Y=100: Slow Falling.
     * @return true if the fall was fully cancelled
     */
    public boolean handleFallDamage(@NotNull Player player) {
        if (player.getLocation().getY() >= 100) {
            return true; // Cancel entirely
        }
        player.addPotionEffect(new PotionEffect(
                PotionEffectType.SLOW_FALLING, 100, 0, false, false, true));
        return false;
    }
}
