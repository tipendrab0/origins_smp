package com.server.origins.powers.impl;

import com.server.origins.abilities.Ability;
import com.server.origins.abilities.IllusionCloakAbility;
import com.server.origins.abilities.MindTrickAbility;
import com.server.origins.powers.BasePower;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shadowtongue — master of deception and backstabs.
 *
 * <p><b>Passive (Backstabber):</b> Attack is a backstab only if the dot product
 * of the victim's look vector (A) and the attacker's look vector (B) is > 0.8.
 * This mathematically confirms both are aligned in the same direction — the
 * attacker is directly behind the victim looking the same way. +40% damage.
 * Witch particles when sneaking.
 *
 * <p><b>Abilities:</b>
 * <ol>
 *   <li><b>Illusion & Cloak</b> — invisibility + zombie decoy</li>
 *   <li><b>Mind Trick</b> — teleport to looked-at location</li>
 * </ol>
 *
 * <p><b>Easter Egg — Infinity Gamble:</b>
 * Rename a stick to "The Infinity Stones" → permanent Luck II while held.
 */
public class LokiPower extends BasePower {

    private static final String ID = "shadowtongue";
    private static final String NAME = "<dark_green><bold>✦ Shadowtongue</bold></dark_green>";
    private static final String DESCRIPTION =
            "Every trick has a tell, but you'll never see them coming. "
            + "Strike from the shadows and vanish before they blink.";

    /** Tracks lucky sticks per player (Infinity Gamble). */
    private final java.util.Map<UUID, Boolean> luckyStickActive = new ConcurrentHashMap<>();

    private final List<Ability> abilities;

    public LokiPower() {
        this.abilities = List.of(new IllusionCloakAbility(), new MindTrickAbility());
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
        player.sendMessage("§a✦ A sly whisper echoes: §2Shadowtongue§a!");
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ILLUSIONER_AMBIENT, 1.0f, 0.8f);
    }

    @Override
    public void onRemove(@NotNull Player player) {
        luckyStickActive.remove(player.getUniqueId());
        player.removePotionEffect(PotionEffectType.LUCK);
    }

    @Override
    public void onTick(@NotNull Player player) {
        // ── Visual: witch particles when sneaking ──
        if (player.isSneaking()) {
            player.getWorld().spawnParticle(Particle.WITCH,
                    player.getLocation().add(0, 0.5, 0), 2, 0.3, 0.3, 0.3, 0.01);
        }

        // ── Easter Egg: Infinity Gamble ──
        checkInfinityGamble(player);
    }

    // ──────────────────────────────────────────────
    //  Backstab Detection
    // ──────────────────────────────────────────────

    /**
     * Advanced backstab detection using both directions.
     *
     * <p>A backstab is valid if the dot product of victim's look direction (A)
     * and attacker's look direction (B) is > 0.8. This guarantees the attacker
     * is behind the victim AND both are looking in approximately the same
     * direction — a true backstab.
     *
     * <p>Formula: A · B = |A||B|cos(θ) where θ is the angle between vectors.
     * cos(θ) > 0.8 means θ < ~36.9°, meaning the attacker and victim are
     * aligned within about 37 degrees — definitely behind.
     *
     * @return {@code true} if the attacker is performing a backstab
     */
    public boolean isBackstab(@NotNull Player victim, @NotNull Player attacker) {
        // Direction vectors
        Vector victimLook = victim.getEyeLocation().getDirection().normalize();
        Vector attackerLook = attacker.getEyeLocation().getDirection().normalize();

        // Vector from victim to attacker
        Vector toAttacker = attacker.getLocation().toVector()
                .subtract(victim.getLocation().toVector()).normalize();

        // Check 1: Attacker is behind victim (dot product of victim look vs vector to attacker < 0)
        double victimAlignment = victimLook.dot(toAttacker);

        // Check 2: Both are looking in the same direction (dot of both look vectors > 0.8)
        double lookAlignment = victimLook.dot(attackerLook);

        // Valid backstab: attacker behind victim AND both looking same way
        return victimAlignment < -0.3 && lookAlignment > 0.8;
    }

    // ──────────────────────────────────────────────
    //  Easter Egg: Infinity Gamble
    // ──────────────────────────────────────────────

    private void checkInfinityGamble(@NotNull Player player) {
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        boolean holdingLuckyStick = isInfinityStick(mainHand);
        UUID uuid = player.getUniqueId();
        boolean wasActive = luckyStickActive.getOrDefault(uuid, false);

        if (holdingLuckyStick && !wasActive) {
            luckyStickActive.put(uuid, true);
            player.addPotionEffect(new PotionEffect(
                    PotionEffectType.LUCK, 999999, 1, false, false, true));
            player.sendMessage("§d✦ The Infinity Stones grant you fortune!");
        } else if (!holdingLuckyStick && wasActive) {
            luckyStickActive.put(uuid, false);
            player.removePotionEffect(PotionEffectType.LUCK);
            player.sendMessage("§7The luck fades...");
        }
    }

    private boolean isInfinityStick(@NotNull ItemStack item) {
        if (item == null || item.getType() != Material.STICK) return false;
        if (!item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null || !meta.hasDisplayName()) return false;
        return meta.getDisplayName().toLowerCase(Locale.ROOT).contains("infinity stones");
    }

    /** Called from PowerPassiveListener — backstab multiplier. */
    public double getBackstabMultiplier() {
        return 1.4; // +40% damage
    }
}
