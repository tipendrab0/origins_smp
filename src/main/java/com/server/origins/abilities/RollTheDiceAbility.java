package com.server.origins.abilities;

import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;

/**
 * Roll the Dice — pure RNG with three possible outcomes.
 * 1: Fully heals. 2: Strength III + Speed III for 10s. 3: Lightning + Nausea.
 *
 * <p><b>Cost:</b> 15 Energy
 * <br><b>Cooldown:</b> 10 seconds
 */
public class RollTheDiceAbility extends BaseAbility {

    private static final double ENERGY_COST = 15.0;
    private static final long COOLDOWN_MS = 10_000;

    @Override
    public @NotNull String getName() {
        return "Roll the Dice";
    }

    @Override
    public @NotNull String getDescription() {
        return "Roll the dice! Heal fully, gain strength, or get struck by lightning — lady luck decides.";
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
        int roll = 1 + (int) (Math.random() * 3); // 1-3

        switch (roll) {
            case 1 -> {
                // Fully heal
                player.setHealth(player.getMaxHealth());
                player.setFoodLevel(20);
                player.setSaturation(10);
                player.sendMessage("§a✦ Lucky roll! You are fully healed!");
                player.getWorld().playSound(player.getLocation(),
                        Sound.BLOCK_BEACON_POWER_SELECT, 1.0f, 1.5f);
            }
            case 2 -> {
                // Strength III + Speed III for 10 seconds
                player.addPotionEffect(new PotionEffect(
                        PotionEffectType.STRENGTH, 200, 2, false, true, true));
                player.addPotionEffect(new PotionEffect(
                        PotionEffectType.SPEED, 200, 2, false, true, true));
                player.sendMessage("§6✦ Lucky roll! Strength and Speed surge through you!");
                player.getWorld().playSound(player.getLocation(),
                        Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1.0f, 1.2f);
            }
            case 3 -> {
                // Unlucky: lightning + nausea
                player.getWorld().strikeLightning(player.getLocation());
                player.addPotionEffect(new PotionEffect(
                        PotionEffectType.NAUSEA, 200, 0, false, true, true));
                player.sendMessage("§c☠ Unlucky! The dice betray you!");
                player.getWorld().playSound(player.getLocation(),
                        Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0f, 0.5f);
            }
        }

        // Particle burst regardless of outcome
        for (int i = 0; i < 20; i++) {
            player.getWorld().spawnParticle(org.bukkit.Particle.WAX_ON,
                    player.getLocation().add(0, 1, 0)
                            .add(Math.random() - 0.5, Math.random() - 0.5, Math.random() - 0.5),
                    1, 0, 0, 0, 0);
        }

        return true;
    }
}
