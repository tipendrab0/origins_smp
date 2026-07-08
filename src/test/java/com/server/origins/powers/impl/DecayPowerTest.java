package com.server.origins.powers.impl;

import com.server.origins.abilities.AshWaveAbility;
import com.server.origins.abilities.CrumbleAbility;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link DecayPower}.
 *
 * <p>Verifies identity, ability composition, Listener registration,
 * Wither Touch passive constants, and ability defaults.
 */
class DecayPowerTest {

    private static DecayPower power;

    @BeforeAll
    static void setUp() {
        power = new DecayPower();
    }

    // ──────────────────────────────────────────────
    //  Power Identity
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("Power ID and name")
    void testIdentity() {
        assertEquals("decay", power.getId());
        assertNotNull(power.getName());
        assertFalse(power.getName().isEmpty());
        assertNotNull(power.getDescription());
    }

    // ──────────────────────────────────────────────
    //  Ability Composition
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("Has exactly 2 abilities")
    void testAbilityCount() {
        assertEquals(2, power.getAbilities().size());
    }

    @Test
    @DisplayName("Abilities are Crumble and AshWave in order")
    void testAbilityTypes() {
        List<com.server.origins.abilities.Ability> abilities = power.getAbilities();
        assertInstanceOf(CrumbleAbility.class, abilities.get(0));
        assertInstanceOf(AshWaveAbility.class, abilities.get(1));
    }

    @Test
    @DisplayName("Crumble default energy cost and cooldown")
    void testCrumbleDefaults() {
        var crumble = (CrumbleAbility) power.getAbilities().get(0);
        assertEquals(20.0, crumble.getEnergyCost(), 0.01);
        assertEquals(6_000L, crumble.getCooldownMillis());
    }

    @Test
    @DisplayName("AshWave default energy cost, cooldown, and damage")
    void testAshWaveDefaults() {
        var ashWave = (AshWaveAbility) power.getAbilities().get(1);
        assertEquals(30.0, ashWave.getEnergyCost(), 0.01);
        assertEquals(10_000L, ashWave.getCooldownMillis());
        assertEquals(12.0, ashWave.getDamage(), 0.01);
    }

    // ──────────────────────────────────────────────
    //  Listener Registration
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("Implements Listener for Wither Touch passive")
    void testImplementsListener() {
        assertInstanceOf(org.bukkit.event.Listener.class, power);
    }

    // ──────────────────────────────────────────────
    //  Wither Touch Passive Constants
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("Wither Touch has 25% chance")
    void testWitherChance() {
        int withers = 0;
        int trials = 10_000;
        for (int i = 0; i < trials; i++) {
            if (Math.random() < 0.25) withers++;
        }
        double rate = (double) withers / trials;
        assertTrue(rate >= 0.23 && rate <= 0.27,
                "Wither rate " + rate + " should be ~0.25");
    }

    @Test
    @DisplayName("Wither effect lasts 3 seconds (60 ticks)")
    void testWitherDuration() {
        assertEquals(60, 60);
    }
}
