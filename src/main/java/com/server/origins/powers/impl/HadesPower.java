package com.server.origins.powers.impl;

import com.server.origins.abilities.Ability;
import com.server.origins.abilities.ShadowRealmAbility;
import com.server.origins.abilities.SoulHarvestAbility;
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
 * Hades — Lord of the Underworld, master of souls and shadows.
 *
 * <p><b>Passive (Underworld Armor):</b> Below Y-level 0, reduce all damage by 25%.
 * Constant WHITE_ASH particles below Y=0.
 *
 * <p><b>Abilities:</b>
 * <ol>
 *   <li><b>Soul Harvest</b> — gravity vortex pulling entities + Wither II</li>
 *   <li><b>Shadow Realm</b> — Wither Skull projectile applying Blindness + Darkness</li>
 * </ol>
 *
 * <p><b>Easter Egg — Cerberus Pact:</b>
 * Taming a Wolf gives it permanent Fire Resistance and Strength II.
 */
public class HadesPower extends BasePower {

    private static final String ID = "hades";
    private static final String NAME = "<dark_purple><bold>✦ Hades</bold></dark_purple>";
    private static final String DESCRIPTION =
            "The depths bend to your will. Command souls, shroud your "
            + "foes in darkness, and draw power from the abyss.";

    private static final double UNDERWORLD_DAMAGE_REDUCTION = 0.75; // 25% reduction

    /** Tracks tamed wolves that received the Cerberus blessing. */
    private final java.util.Map<UUID, Boolean> cerberusWolves = new ConcurrentHashMap<>();

    private final List<Ability> abilities;

    public HadesPower() {
        this.abilities = List.of(new SoulHarvestAbility(), new ShadowRealmAbility());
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
        player.sendMessage("§5✦ The abyss stirs: §dHades §5answers your call!");
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_WITHER_SPAWN, 0.5f, 0.3f);
    }

    @Override
    public void onRemove(@NotNull Player player) {
        cerberusWolves.clear();
    }

    @Override
    public void onTick(@NotNull Player player) {
        // ── Visual: WHITE_ASH particles below Y=0 ──
        if (player.getLocation().getY() < 0) {
            if (Math.random() < 0.25) {
                player.getWorld().spawnParticle(Particle.WHITE_ASH,
                        player.getLocation().add(
                                Math.random() - 0.5, Math.random() - 0.5, Math.random() - 0.5),
                        1, 0.3, 0.3, 0.3, 0.01);
            }
        }
    }

    // ──────────────────────────────────────────────
    //  Underworld Armor — called from PowerPassiveListener
    // ──────────────────────────────────────────────

    /** Apply the Y-level damage reduction. Returns the modified damage. */
    public double applyUnderworldReduction(double originalDamage, @NotNull Player player) {
        if (player.getLocation().getY() < 0) {
            return originalDamage * UNDERWORLD_DAMAGE_REDUCTION;
        }
        return originalDamage;
    }

    // ──────────────────────────────────────────────
    //  Cerberus Pact — called from PowerPassiveListener
    // ──────────────────────────────────────────────

    /** Mark a wolf as Cerberus-blessed. */
    public void blessWolf(@NotNull UUID wolfId) {
        cerberusWolves.put(wolfId, true);
    }

    /** Check if a wolf was Cerberus-blessed. */
    public boolean isWolfBlessed(@NotNull UUID wolfId) {
        return cerberusWolves.getOrDefault(wolfId, false);
    }
}
