package com.server.origins.powers;

import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.List;

/**
 * Rarity tier for origin powers.
 *
 * <p>Each tier defines the power's rarity weight in the draft pool and
 * the self-buff potion effects applied to the player when they cast
 * an ability. Higher tiers are rarer and grant stronger effects.
 */
public enum PowerTier {

    /** Simple, fundamental powers (~35% of draft pool). */
    COMMON(35,
            List.of(new PotionEffect(PotionEffectType.SPEED, 60, 0, false, false, true))
    ),

    /** Intermediate powers (~25% of draft pool). */
    UNCOMMON(25,
            List.of(
                    new PotionEffect(PotionEffectType.SPEED, 80, 0, false, false, true),
                    new PotionEffect(PotionEffectType.STRENGTH, 60, 0, false, false, true)
            )
    ),

    /** Solid, well-rounded powers (~20% of draft pool). */
    RARE(20,
            List.of(
                    new PotionEffect(PotionEffectType.SPEED, 60, 1, false, false, true),
                    new PotionEffect(PotionEffectType.STRENGTH, 80, 0, false, false, true)
            )
    ),

    /** Very strong powers (~13% of draft pool). */
    EPIC(13,
            List.of(
                    new PotionEffect(PotionEffectType.SPEED, 80, 1, false, false, true),
                    new PotionEffect(PotionEffectType.STRENGTH, 60, 1, false, false, true),
                    new PotionEffect(PotionEffectType.RESISTANCE, 60, 0, false, false, true)
            )
    ),

    /** Extremely powerful — the rarest non-admin powers (~7% of draft pool). */
    LEGENDARY(7,
            List.of(
                    new PotionEffect(PotionEffectType.SPEED, 100, 1, false, false, true),
                    new PotionEffect(PotionEffectType.STRENGTH, 80, 1, false, false, true),
                    new PotionEffect(PotionEffectType.RESISTANCE, 80, 0, false, false, true)
            )
    ),

    /** Admin-only — not in the draft pool at all. */
    MYTHIC(0,
            List.of(
                    new PotionEffect(PotionEffectType.SPEED, 100, 2, false, false, true),
                    new PotionEffect(PotionEffectType.STRENGTH, 80, 2, false, false, true),
                    new PotionEffect(PotionEffectType.RESISTANCE, 80, 1, false, false, true),
                    new PotionEffect(PotionEffectType.REGENERATION, 60, 1, false, false, true)
            )
    );

    private final int poolWeight;
    private final List<PotionEffect> selfEffects;

    PowerTier(int poolWeight, @NotNull List<PotionEffect> selfEffects) {
        this.poolWeight = poolWeight;
        this.selfEffects = Collections.unmodifiableList(selfEffects);
    }

    /**
     * Relative weight in the draft pool.
     * Higher = more likely to be drawn.
     */
    public int getPoolWeight() {
        return poolWeight;
    }

    /**
     * Potion effects applied to the player when they cast any ability
     * of this tier. Effects are non-ambient, non-particles by default.
     */
    public @NotNull List<PotionEffect> getSelfEffects() {
        return selfEffects;
    }

    /**
     * Bonus maximum health granted by this tier (in half-hearts).
     * Each point = 0.5 hearts. Vanilla max is 20.0 (10 hearts).
     * Capped at 40.0 (20 hearts) when combined with base health.
     */
    public double getBonusHealth() {
        return switch (this) {
            case COMMON -> 0.0;
            case UNCOMMON -> 2.0;    // 11 hearts (+1)
            case RARE -> 4.0;        // 12 hearts (+2)
            case EPIC -> 8.0;        // 14 hearts (+4)
            case LEGENDARY -> 12.0;  // 16 hearts (+6)
            case MYTHIC -> 20.0;     // 20 hearts (+10)
        };
    }

    /** Formatted display string with tier color. */
    public @NotNull String getDisplay() {
        return switch (this) {
            case COMMON -> "§7【Common】";
            case UNCOMMON -> "§a【Uncommon】";
            case RARE -> "§9【Rare】";
            case EPIC -> "§5【Epic】";
            case LEGENDARY -> "§6【Legendary】";
            case MYTHIC -> "§c§l【Mythic】";
        };
    }
}
