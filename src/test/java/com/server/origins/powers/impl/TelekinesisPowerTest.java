package com.server.origins.powers.impl;

import com.server.origins.abilities.GravityChokeAbility;
import com.server.origins.abilities.MeteorStrikeAbility;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link TelekinesisPower}.
 *
 * <p>Verifies identity, ability composition, Listener registration,
 * fall damage immunity passive, and ability defaults.
 */
class TelekinesisPowerTest {

    private static TelekinesisPower power;

    @BeforeAll
    static void setUp() {
        power = new TelekinesisPower();
    }

    // ──────────────────────────────────────────────
    //  Power Identity
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("Power ID and name")
    void testIdentity() {
        assertEquals("telekinesis", power.getId());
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
    @DisplayName("Abilities are GravityChoke and MeteorStrike in order")
    void testAbilityTypes() {
        List<com.server.origins.abilities.Ability> abilities = power.getAbilities();
        assertInstanceOf(GravityChokeAbility.class, abilities.get(0));
        assertInstanceOf(MeteorStrikeAbility.class, abilities.get(1));
    }

    @Test
    @DisplayName("GravityChoke default energy cost and cooldown")
    void testGravityChokeDefaults() {
        var choke = (GravityChokeAbility) power.getAbilities().get(0);
        assertEquals(20.0, choke.getEnergyCost(), 0.01);
        assertEquals(8_000L, choke.getCooldownMillis());
    }

    @Test
    @DisplayName("MeteorStrike default energy cost and cooldown")
    void testMeteorStrikeDefaults() {
        var strike = (MeteorStrikeAbility) power.getAbilities().get(1);
        assertEquals(25.0, strike.getEnergyCost(), 0.01);
        assertEquals(8_000L, strike.getCooldownMillis());
    }

    // ──────────────────────────────────────────────
    //  Listener Registration
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("Implements Listener for fall damage immunity passive")
    void testImplementsListener() {
        assertInstanceOf(org.bukkit.event.Listener.class, power);
    }
}
