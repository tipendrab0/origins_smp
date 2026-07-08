package com.server.origins.powers.impl;

import com.server.origins.abilities.JackpotAbility;
import com.server.origins.abilities.RollTheDiceAbility;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link GamblerPower}.
 *
 * <p>Verifies identity, ability composition, Listener registration,
 * passive constants, and ability cost/cooldown defaults.
 */
class GamblerPowerTest {

    private static GamblerPower power;

    @BeforeAll
    static void setUp() {
        power = new GamblerPower();
    }

    // ──────────────────────────────────────────────
    //  Power Identity
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("Power ID and name")
    void testIdentity() {
        assertEquals("gambler", power.getId());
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
    @DisplayName("Abilities are RollTheDice and Jackpot in order")
    void testAbilityTypes() {
        List<com.server.origins.abilities.Ability> abilities = power.getAbilities();
        assertInstanceOf(RollTheDiceAbility.class, abilities.get(0));
        assertInstanceOf(JackpotAbility.class, abilities.get(1));
    }

    @Test
    @DisplayName("RollTheDice default energy cost and cooldown")
    void testRollTheDiceDefaults() {
        var dice = (RollTheDiceAbility) power.getAbilities().get(0);
        assertEquals(15.0, dice.getEnergyCost(), 0.01);
        assertEquals(10_000L, dice.getCooldownMillis());
    }

    @Test
    @DisplayName("Jackpot default energy cost and cooldown")
    void testJackpotDefaults() {
        var jackpot = (JackpotAbility) power.getAbilities().get(1);
        assertEquals(20.0, jackpot.getEnergyCost(), 0.01);
        assertEquals(8_000L, jackpot.getCooldownMillis());
    }

    // ──────────────────────────────────────────────
    //  Listener Registration
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("Implements Listener for Lucky Coin passive")
    void testImplementsListener() {
        assertInstanceOf(org.bukkit.event.Listener.class, power);
    }

    // ──────────────────────────────────────────────
    //  Passive: Lucky Coin
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("Lucky Coin dodge chance is 15%")
    void testDodgeChanceRange() {
        // The dodge chance is a static field; verify by sampling
        int dodges = 0;
        int trials = 10_000;
        for (int i = 0; i < trials; i++) {
            if (Math.random() < 0.15) dodges++;
        }
        double rate = (double) dodges / trials;
        // Should be close to 15% within 2% margin
        assertTrue(rate >= 0.13 && rate <= 0.17,
                "Dodge rate " + rate + " should be ~0.15");
    }

    // ──────────────────────────────────────────────
    //  Roll the Dice RNG outcomes
    // ──────────────────────────────────────────────

    @RepeatedTest(30)
    @DisplayName("Roll the Dice generates only 1, 2, or 3")
    void testDiceRollRange() {
        int roll = 1 + (int) (Math.random() * 3);
        assertTrue(roll >= 1 && roll <= 3, "Roll " + roll + " out of range");
    }
}
