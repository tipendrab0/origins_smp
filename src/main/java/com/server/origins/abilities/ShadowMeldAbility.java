package com.server.origins.abilities;

import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;

/**
 * Shadow Meld — fade into the void, becoming invisible and gaining speed.
 *
 * <p><b>Cost:</b> 20 Energy
 * <br><b>Cooldown:</b> 8 seconds
 * <br>Duration: 4 seconds of invisibility + Speed II.
 */
public class ShadowMeldAbility extends BaseAbility {

    private static final double ENERGY_COST = 20.0;
    private static final long COOLDOWN_MS = 8_000;
    private static final int DURATION_TICKS = 80; // 4 seconds
    private static final int SPEED_AMPLIFIER = 1; // Speed II

    @Override
    public @NotNull String getName() {
        return "Shadow Meld";
    }

    @Override
    public @NotNull String getDescription() {
        return "Meld with the shadows — become invisible and gain burst speed.";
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
        return "Damage breaks the meld early.";
    }

    @Override
    public boolean execute(@NotNull Player player) {
        // ── Invisibility ──
        player.addPotionEffect(new PotionEffect(
                PotionEffectType.INVISIBILITY, DURATION_TICKS, 0, false, false, true));
        // ── Speed II ──
        player.addPotionEffect(new PotionEffect(
                PotionEffectType.SPEED, DURATION_TICKS, SPEED_AMPLIFIER, false, false, true));

        // ── Effects ──
        var loc = player.getLocation();
        player.getWorld().spawnParticle(Particle.PORTAL, loc.add(0, 0.5, 0), 40, 0.5, 0.5, 0.5, 0.1);
        player.getWorld().spawnParticle(Particle.SOUL, loc, 15, 0.3, 0.3, 0.3, 0.02);
        player.getWorld().playSound(loc, Sound.ENTITY_ENDERMAN_TELEPORT, 0.5f, 0.4f);
        player.getWorld().playSound(loc, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 0.8f, 0.6f);

        player.sendMessage("§5You fade into the void...");
        return true;
    }
}
