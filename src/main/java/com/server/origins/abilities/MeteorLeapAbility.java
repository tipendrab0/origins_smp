package com.server.origins.abilities;

import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

/**
 * Meteor Leap — launches the player high into the air.
 *
 * <p><b>Cost:</b> 15 Energy
 * <br><b>Cooldown:</b> 4 seconds
 * <br>Negates fall damage on landing via {@link Player#setFallDistance(int)}.
 */
public class MeteorLeapAbility extends BaseAbility {

    private static final double ENERGY_COST = 15.0;
    private static final long COOLDOWN_MS = 4_000;
    private static final double LAUNCH_POWER = 2.0;

    @Override
    public @NotNull String getName() {
        return "Meteor Leap";
    }

    @Override
    public @NotNull String getDescription() {
        return "Launch yourself sky-high, leaving a trail of light behind you.";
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
        Vector velocity = player.getVelocity();
        velocity.setY(LAUNCH_POWER);
        player.setVelocity(velocity);
        player.setFallDistance(-10); // negates fall damage for this height

        // ── Effects ──
        var loc = player.getLocation();
        player.getWorld().spawnParticle(Particle.CLOUD, loc.add(0, 0.5, 0), 20, 0.5, 0.1, 0.5, 0.02);
        player.getWorld().spawnParticle(Particle.END_ROD, loc, 15, 0.3, 0, 0.3, 0.05);
        player.getWorld().playSound(loc, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1.5f, 0.8f);
        player.getWorld().playSound(loc, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1.0f, 1.2f);

        return true;
    }
}
