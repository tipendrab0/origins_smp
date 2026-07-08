package com.server.origins.powers.impl;

import com.server.origins.abilities.Ability;
import com.server.origins.abilities.IncinerateAbility;
import com.server.origins.abilities.PropulsionAbility;
import com.server.origins.powers.Power;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;

/**
 * Blueflame — commands the cold fires of the soul.
 *
 * <p><b>Passive:</b> Permanent Fire Resistance.
 * Occasional SOUL_FIRE_FLAME particles at the player's feet.
 *
 * <p><b>Abilities:</b>
 * <ol>
 *   <li><b>Incinerate</b> — ray-traced soul flame beam, ignites targets</li>
 *   <li><b>Propulsion</b> — rocket forward with flame/smoke trail</li>
 * </ol>
 *
 * <p><b>Easter Egg — Prometheus Fire:</b>
 * After being damaged by a Blaze, Incinerate's particles turn white
 * and double damage against Zombies/Skeletons.
 */
public class BlueflamePower implements Power {

    private static final String ID = "blueflame";
    private static final String NAME = "<dark_aqua><bold>✦ Blueflame</bold></dark_aqua>";
    private static final String DESCRIPTION =
            "The cold fires of the abyss answer your call. Burn through "
            + "your foes and ride the flames to victory.";

    private final IncinerateAbility incinerate;
    private final List<Ability> abilities;

    public BlueflamePower() {
        this.incinerate = new IncinerateAbility();
        this.abilities = List.of(incinerate, new PropulsionAbility());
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
        return PowerTier.UNCOMMON;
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
        player.sendMessage("§3✦ The cold flame awakens: §bBlueflame§3!");
        player.getWorld().playSound(player.getLocation(),
                Sound.ENTITY_BLAZE_AMBIENT, 0.8f, 0.5f);
    }

    @Override
    public void onRemove(@NotNull Player player) {
        player.sendMessage("§7The cold flames subside...");
        player.removePotionEffect(PotionEffectType.FIRE_RESISTANCE);
    }

    @Override
    public void onTick(@NotNull Player player) {
        // ── Passive: Fire Resistance ──
        PotionEffect existing = player.getPotionEffect(PotionEffectType.FIRE_RESISTANCE);
        if (existing == null || existing.getDuration() < 100) {
            player.addPotionEffect(new PotionEffect(
                    PotionEffectType.FIRE_RESISTANCE, 400, 0, false, false, false));
        }

        // ── Visual: occasional soul flame at feet ──
        if (Math.random() < 0.15) { // ~15% chance per tick
            player.getWorld().spawnParticle(
                    Particle.SOUL_FIRE_FLAME,
                    player.getLocation().add(0, 0.1, 0),
                    1, 0.2, 0, 0.2, 0.01
            );
        }
    }

    // ──────────────────────────────────────────────
    //  Prometheus Fire — Easter Egg
    // ──────────────────────────────────────────────

    /** Called by PowerPassiveListener when a Blaze damages this player. */
    public void setPrometheusFlag(@NotNull UUID playerId) {
        incinerate.setPrometheusFlag(playerId);
    }
}
