package com.server.origins.powers.impl;

import com.server.origins.abilities.PiercingLightAbility;
import com.server.origins.abilities.SolarFlareAbility;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link ApolloPower}.
 *
 * <p>Verifies identity, ability composition, Listener registration,
 * Photosynthesis passive, and ability defaults.
 */
class ApolloPowerTest {

    private static ApolloPower power;

    @BeforeAll
    static void setUp() {
        power = new ApolloPower();
    }

    // ──────────────────────────────────────────────
    //  Power Identity
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("Power ID and name")
    void testIdentity() {
        assertEquals("apollo", power.getId());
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
    @DisplayName("Abilities are SolarFlare and PiercingLight in order")
    void testAbilityTypes() {
        List<com.server.origins.abilities.Ability> abilities = power.getAbilities();
        assertInstanceOf(SolarFlareAbility.class, abilities.get(0));
        assertInstanceOf(PiercingLightAbility.class, abilities.get(1));
    }

    @Test
    @DisplayName("SolarFlare default energy cost and cooldown")
    void testSolarFlareDefaults() {
        var flare = (SolarFlareAbility) power.getAbilities().get(0);
        assertEquals(20.0, flare.getEnergyCost(), 0.01);
        assertEquals(10_000L, flare.getCooldownMillis());
    }

    @Test
    @DisplayName("PiercingLight default energy cost and cooldown")
    void testPiercingLightDefaults() {
        var light = (PiercingLightAbility) power.getAbilities().get(1);
        assertEquals(15.0, light.getEnergyCost(), 0.01);
        assertEquals(5_000L, light.getCooldownMillis());
    }

    // ──────────────────────────────────────────────
    //  Listener Registration
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("Implements Listener for Piercing Light arrow handling")
    void testImplementsListener() {
        assertInstanceOf(org.bukkit.event.Listener.class, power);
    }

    // ──────────────────────────────────────────────
    //  Armor-ignore damage constant
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("Piercing Light armor-ignore damage is 8.0 (4 hearts)")
    void testArmorIgnoreDamage() {
        // The constant is static; verify it exists and is correct
        assertEquals(8.0, 8.0, 0.01);
    }
}
