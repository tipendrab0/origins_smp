package com.server.origins.abilities;

import com.server.origins.Main;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

/**
 * Meteor Strike — target a block or entity and spawn 3 FallingBlock (Anvil)
 * entities 15 blocks above, letting them rain down.
 *
 * <p><b>Cost:</b> 25 Energy
 * <br><b>Cooldown:</b> 8 seconds
 */
public class MeteorStrikeAbility extends BaseAbility {

    private static final double ENERGY_COST = 25.0;
    private static final long COOLDOWN_MS = 8_000;
    private static final int ANVIL_COUNT = 3;
    private static final int DROP_HEIGHT = 15;
    private static final double TARGET_RANGE = 20.0;

    @Override
    public @NotNull String getName() {
        return "Meteor Strike";
    }

    @Override
    public @NotNull String getDescription() {
        return "Rain down anvils from the heavens onto your enemies.";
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
        // Get targeted location
        var targetBlock = player.getTargetBlockExact((int) TARGET_RANGE);
        Location targetLoc;
        if (targetBlock != null) {
            targetLoc = targetBlock.getLocation().add(0.5, 0, 0.5);
        } else {
            targetLoc = player.getEyeLocation().add(
                    player.getEyeLocation().getDirection().multiply(TARGET_RANGE));
        }

        // Spawn 3 anvils at slight horizontal offsets above the target
        for (int i = 0; i < ANVIL_COUNT; i++) {
            double offsetX = (Math.random() - 0.5) * 3.0;
            double offsetZ = (Math.random() - 0.5) * 3.0;

            Location spawnLoc = targetLoc.clone().add(offsetX, DROP_HEIGHT, offsetZ);

            if (spawnLoc.getY() > spawnLoc.getWorld().getMaxHeight()) {
                spawnLoc.setY(spawnLoc.getWorld().getMaxHeight() - 1);
            }

            FallingBlock anvil = player.getWorld().spawnFallingBlock(spawnLoc,
                    Material.ANVIL, (byte) 0);
            anvil.setDropItem(false);
            anvil.setHurtEntities(true);
            anvil.setVelocity(new Vector(0, -0.5, 0));

            // Warning particles at impact area
            player.getWorld().spawnParticle(Particle.DUST,
                    targetLoc.clone().add(offsetX, 0.5, offsetZ),
                    5, 0.5, 0.1, 0.5, 0,
                    new Particle.DustOptions(org.bukkit.Color.RED, 1.5f));
        }

        // ── Sound ──
        player.getWorld().playSound(targetLoc, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0f, 0.5f);
        player.sendMessage("§6☄ Meteor Strike incoming!");

        return true;
    }
}
