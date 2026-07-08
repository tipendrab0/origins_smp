package com.server.origins.powers.impl;

import com.server.origins.Main;
import com.server.origins.abilities.Ability;
import com.server.origins.abilities.SolarFlareAbility;
import com.server.origins.abilities.PiercingLightAbility;
import com.server.origins.data.PlayerData;
import com.server.origins.powers.BasePower;
import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Apollo — God of the Sun, light, and healing.
 *
 * <p><b>Passive (Photosynthesis):</b> If daytime with sky access (block light > 13),
 * naturally regenerate Soul Energy and Hunger 2× as fast.
 *
 * <p><b>Abilities:</b>
 * <ol>
 *   <li><b>Solar Flare</b> — flashbang blind + fire in 15-block radius</li>
 *   <li><b>Piercing Light</b> — arrow that ignores armor</li>
 * </ol>
 */
public class ApolloPower extends BasePower implements Listener {

    private static final String ID = "apollo";
    private static final String NAME = "<gold><bold>✦ Apollo</bold></gold>";
    private static final String DESCRIPTION =
            "The sun empowers you. Light bends to your will.";

    private final List<Ability> abilities;

    public ApolloPower() {
        this.abilities = List.of(new SolarFlareAbility(), new PiercingLightAbility());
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
        player.sendMessage("§6✦ The sun smiles upon you: §eApollo§6, God of the Sun!");
        player.getWorld().playSound(player.getLocation(),
                Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1.2f, 1.5f);
        player.getWorld().spawnParticle(Particle.END_ROD,
                player.getLocation().add(0, 1, 0), 40, 0.5, 0.5, 0.5, 0.05);
    }

    @Override
    public void onRemove(@NotNull Player player) {
        player.sendMessage("§7The sun sets on your power...");
    }

    @Override
    public void onTick(@NotNull Player player) {
        // ── Passive: Photosynthesis ──
        // Daytime + sky access (block light > 13) = 2× hunger/soul regen
        long time = player.getWorld().getTime();
        boolean isDaytime = time >= 0 && time < 12300; // Minecraft daytime
        if (isDaytime && player.getLocation().getBlock().getLightFromSky() > 13) {
            // Boost hunger recovery
            if (player.getFoodLevel() < 20 && Math.random() < 0.02) {
                player.setFoodLevel(Math.min(20, player.getFoodLevel() + 1));
            }

            // Boost Soul Energy recovery
            PlayerData data = Main.getInstance().getPlayerDataManager()
                    .getCached(player.getUniqueId());
            if (data != null && data.getSoulEnergy() < 0) {
                data.addSoulEnergy(0.05); // Fast recovery while in sunlight
            }

            // Visual: golden particles in sunlight
            if (Math.random() < 0.1) {
                player.getWorld().spawnParticle(Particle.END_ROD,
                        player.getLocation().add(
                                Math.random() - 0.5, 0.5, Math.random() - 0.5),
                        1, 0.1, 0.1, 0.1, 0.01);
            }
        }
    }

    // ──────────────────────────────────────────────
    //  Route Piercing Light arrow hits
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        // Delegate to PiercingLight's static handler
        com.server.origins.abilities.PiercingLightAbility.handleArrowHit(event);
    }
}
