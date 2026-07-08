package com.server.origins.powers.impl;

import com.server.origins.abilities.Ability;
import com.server.origins.abilities.DetroitSmashAbility;
import com.server.origins.abilities.MeteorLeapAbility;
import com.server.origins.powers.Power;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;

/**
 * Vanguard — taps into the core of raw strength.
 *
 * <p><b>Passive:</b> Permanent Speed II and Jump Boost II.
 * Leaves a white cloud particle trail when sprinting.
 * Uses {@link Attribute#MAX_HEALTH} with a unique UUID-tagged
 * {@link AttributeModifier} for +4 max hearts (safe, graceful strip).
 *
 * <p><b>Abilities:</b>
 * <ol>
 *   <li><b>Detroit Smash</b> — massive knockback, shockwave</li>
 *   <li><b>Meteor Leap</b> — launched high into the air</li>
 * </ol>
 */
public class OneForAllPower implements Power {

    private static final String ID = "vanguard";
    private static final String NAME = "<white><bold>✦ Vanguard</bold></white>";
    private static final String DESCRIPTION =
            "An unstoppable force of raw strength. Smash through your "
            + "limits and push beyond what should be possible.";

    /** Unique UUID for the health modifier, allowing clean removal on power strip. */
    private static final UUID HEALTH_MOD_UUID = UUID.fromString(
            "f47ac10b-58cc-4372-a567-0e02b2c3d479");
    private static final String HEALTH_MOD_NAME = "vanguard_health";

    private final List<Ability> abilities;

    public OneForAllPower() {
        this.abilities = List.of(
                new DetroitSmashAbility(),
                new MeteorLeapAbility()
        );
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
        return PowerTier.COMMON;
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
        player.sendMessage("§f✦ You are the §7Vanguard§f!");
        player.getWorld().playSound(player.getLocation(),
                Sound.ITEM_TOTEM_USE, 1.0f, 0.6f);
        applyHealthModifier(player);
    }

    @Override
    public void onRemove(@NotNull Player player) {
        player.sendMessage("§7The Vanguard's strength fades...");
        player.removePotionEffect(PotionEffectType.SPEED);
        player.removePotionEffect(PotionEffectType.JUMP_BOOST);
        removeHealthModifier(player);
    }

    @Override
    public void onTick(@NotNull Player player) {
        // ── Passive: Speed II & Jump Boost II ──
        addEffect(player, PotionEffectType.SPEED, 1);
        addEffect(player, PotionEffectType.JUMP_BOOST, 1);

        // ── Visual: sprint trail ──
        if (player.isSprinting() && player.isOnGround()) {
            player.getWorld().spawnParticle(
                    Particle.CLOUD,
                    player.getLocation().add(0, 0.1, 0),
                    2, 0.3, 0, 0.3, 0.01
            );
        }

        // ── Ensure health modifier is applied ──
        ensureHealthModifier(player);
    }

    // ──────────────────────────────────────────────
    //  Attribute-based health scaling
    // ──────────────────────────────────────────────

    /**
     * Apply +4 max hearts via a unique UUID-tagged AttributeModifier.
     * Uses ADD_NUMBER operation for safe stacking and removal.
     */
    private void applyHealthModifier(@NotNull Player player) {
        AttributeInstance attr = player.getAttribute(Attribute.MAX_HEALTH);
        if (attr == null) return;

        // Remove any existing OFA modifier first
        attr.getModifiers().stream()
                .filter(m -> HEALTH_MOD_NAME.equals(m.getName()))
                .toList()
                .forEach(attr::removeModifier);

        // Add the new modifier (+4 hearts = 8.0 half-hearts)
        attr.addTransientModifier(new AttributeModifier(
                HEALTH_MOD_UUID, HEALTH_MOD_NAME, 8.0,
                AttributeModifier.Operation.ADD_NUMBER));
    }

    /**
     * Cleanly remove the health modifier when the power is stripped.
     */
    private void removeHealthModifier(@NotNull Player player) {
        AttributeInstance attr = player.getAttribute(Attribute.MAX_HEALTH);
        if (attr == null) return;
        attr.getModifiers().stream()
                .filter(m -> HEALTH_MOD_NAME.equals(m.getName()))
                .toList()
                .forEach(attr::removeModifier);
    }

    /**
     * Ensure the health modifier is present (handles edge cases like
     * server reloads or power re-assignment without onRemove).
     */
    private void ensureHealthModifier(@NotNull Player player) {
        AttributeInstance attr = player.getAttribute(Attribute.MAX_HEALTH);
        if (attr == null) return;
        boolean hasMod = attr.getModifiers().stream()
                .anyMatch(m -> HEALTH_MOD_NAME.equals(m.getName()));
        if (!hasMod) {
            applyHealthModifier(player);
        }
    }

    private void addEffect(@NotNull Player player, @NotNull PotionEffectType type, int amplifier) {
        PotionEffect existing = player.getPotionEffect(type);
        if (existing == null || existing.getAmplifier() < amplifier
                || existing.getDuration() < 100) {
            player.addPotionEffect(new PotionEffect(type, 400, amplifier, false, false, false));
        }
    }
}
