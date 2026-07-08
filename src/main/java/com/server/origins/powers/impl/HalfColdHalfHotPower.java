package com.server.origins.powers.impl;

import com.server.origins.abilities.Ability;
import com.server.origins.abilities.FlashfireAbility;
import com.server.origins.abilities.GlacierAbility;
import com.server.origins.powers.BasePower;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Equinox — master of thermal equilibrium.
 *
 * <p><b>Passive:</b> Cannot be frozen; immune to fire tick damage.
 * Occasional SNOWFLAKE particles on one side and FLAME on the other.
 *
 * <p><b>Abilities:</b>
 * <ol>
 *   <li><b>Glacier</b> — 3×3 Frosted Ice wall</li>
 *   <li><b>Flashfire</b> — expanding fire cone</li>
 * </ol>
 *
 * <p><b>Drawback:</b> Repeated uses of the same element without alternating
 * apply debuffs (Slowness II for ice, Nausea for fire).
 *
 * <p><b>Easter Egg:</b> Glacier on water creates Frost Walker-style ice bridge.
 */
public class HalfColdHalfHotPower extends BasePower {

    private static final String ID = "thermal";
    private static final String NAME = "<aqua><bold>✦ Equinox</bold></aqua>";
    private static final String DESCRIPTION =
            "Balance the elements within. Fire and ice answer your call, "
            + "but favouring one over the other comes at a cost.";

    /** Track last ability used per player. "ice", "fire", or null. */
    private final java.util.Map<UUID, String> lastElement = new ConcurrentHashMap<>();

    private final List<Ability> abilities;

    public HalfColdHalfHotPower() {
        this.abilities = List.of(new GlacierAbility(), new FlashfireAbility());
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
        player.sendMessage("§b✦ Day and night converge: §3Equinox§b!");
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_FIRE_EXTINGUISH, 1.0f, 0.5f);
    }

    @Override
    public void onRemove(@NotNull Player player) {
        lastElement.remove(player.getUniqueId());
        player.removePotionEffect(PotionEffectType.SLOWNESS);
        player.removePotionEffect(PotionEffectType.NAUSEA);
    }

    @Override
    public void onTick(@NotNull Player player) {
        // ── Passive: freeze immunity ──
        player.setFreezeTicks(0);

        // ── Passive: fire tick immunity ──
        if (player.getFireTicks() > 0) {
            player.setFireTicks(0);
        }

        // ── Visual: snowflake on left side, flame on right ──
        var loc = player.getLocation();
        double yaw = Math.toRadians(loc.getYaw());
        double leftX = -Math.sin(yaw + Math.PI / 2) * 0.8;
        double leftZ = Math.cos(yaw + Math.PI / 2) * 0.8;
        double rightX = -Math.sin(yaw - Math.PI / 2) * 0.8;
        double rightZ = Math.cos(yaw - Math.PI / 2) * 0.8;

        if (Math.random() < 0.2) {
            player.getWorld().spawnParticle(Particle.SNOWFLAKE,
                    loc.clone().add(leftX, 0.5, leftZ), 1, 0.1, 0.1, 0.1, 0);
            player.getWorld().spawnParticle(Particle.FLAME,
                    loc.clone().add(rightX, 0.5, rightZ), 1, 0.1, 0.1, 0.1, 0);
        }
    }

    // ──────────────────────────────────────────────
    //  Element tracking — called from PowerPassiveListener
    // ──────────────────────────────────────────────

    public void onAbilityUsed(@NotNull Player player, @NotNull String element) {
        UUID uuid = player.getUniqueId();
        String prev = lastElement.get(uuid);

        if (prev != null && prev.equals(element)) {
            // Same element twice — apply debuff
            if (element.equals("ice")) {
                player.addPotionEffect(new PotionEffect(
                        PotionEffectType.SLOWNESS, 100, 1, false, true, true));
                player.sendMessage("§3❄ Your ice side grows heavy...");
            } else {
                player.addPotionEffect(new PotionEffect(
                        PotionEffectType.NAUSEA, 100, 0, false, true, true));
                player.sendMessage("§6🔥 Your fire side rages unchecked...");
            }
        }

        lastElement.put(uuid, element);
    }
}
