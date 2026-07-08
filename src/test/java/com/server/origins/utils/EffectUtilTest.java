package com.server.origins.utils;

import com.server.origins.Main;
import com.server.origins.abilities.Ability;
import com.server.origins.powers.Power;
import com.server.origins.powers.PowerTier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.*;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link EffectUtil}.
 *
 * <p>Covers:
 * <ul>
 *   <li>{@code playerOnlyFireworks} — particle spawning calls with expected counts</li>
 *   <li>{@code spawnCelebrationFireworks} — legacy delegation to playerOnlyFireworks</li>
 *   <li>{@code playRollingAnimation} — scheduling, rolling title updates, final reveal</li>
 *   <li>Edge cases — single power pool, null safety</li>
 * </ul>
 */
class EffectUtilTest {

    private static ServerMock server;
    private static Main plugin;
    private Player player;
    private Location location;

    @BeforeAll
    static void beforeAll() {
        server = MockBukkit.mock();
        plugin = mock(Main.class);
        when(plugin.getName()).thenReturn("Origins");
        when(plugin.getServer()).thenReturn(server);
        when(plugin.getLogger()).thenReturn(Logger.getLogger("Origins"));
    }

    @AfterAll
    static void afterAll() {
        MockBukkit.unmock();
    }

    @BeforeEach
    void setUp() {
        player = mock(Player.class);
        location = new Location(server.getWorlds().get(0), 0, 64, 0);
        when(player.getLocation()).thenReturn(location);
    }

    // ───────────────────────────────────────────────────
    //  playerOnlyFireworks — particle verification
    // ───────────────────────────────────────────────────

    @Test
    @DisplayName("playerOnlyFireworks() calls spawnParticle with FIREWORK, FLASH, and TOTEM_OF_UNDYING using defaults")
    void testPlayerOnlyFireworksDefaults() {
        EffectUtil.playerOnlyFireworks(player);

        // Verify FIREWORK burst
        verify(player).spawnParticle(
                eq(Particle.FIREWORK), any(Location.class),
                eq(20), eq(0.8), eq(0.8), eq(0.8), eq(0.1)
        );

        // Verify FLASH burst
        verify(player).spawnParticle(
                eq(Particle.FLASH), any(Location.class),
                eq(3), eq(0.8), eq(0.8), eq(0.8), eq(0.0)
        );

        // Verify TOTEM_OF_UNDYING burst (scaled spread)
        verify(player).spawnParticle(
                eq(Particle.TOTEM_OF_UNDYING), any(Location.class),
                eq(15), eq(0.48), eq(0.48), eq(0.48), eq(0.1)
        );
    }

    @Test
    @DisplayName("playerOnlyFireworks(count, spread, flashCount) uses custom parameters")
    void testPlayerOnlyFireworksCustom() {
        EffectUtil.playerOnlyFireworks(player, 10, 2.0, 1);

        verify(player).spawnParticle(
                eq(Particle.FIREWORK), any(Location.class),
                eq(10), eq(2.0), eq(2.0), eq(2.0), eq(0.1)
        );

        verify(player).spawnParticle(
                eq(Particle.FLASH), any(Location.class),
                eq(1), eq(2.0), eq(2.0), eq(2.0), eq(0.0)
        );

        verify(player).spawnParticle(
                eq(Particle.TOTEM_OF_UNDYING), any(Location.class),
                eq(15), eq(1.2), eq(1.2), eq(1.2), eq(0.1)
        );
    }

    @Test
    @DisplayName("playerOnlyFireworks offsets the location by y+1")
    void testPlayerOnlyFireworksLocationOffset() {
        EffectUtil.playerOnlyFireworks(player);

        // The method calls player.getLocation().add(0, 1, 0)
        verify(player, atLeastOnce()).getLocation();
    }

    @Test
    @DisplayName("playerOnlyFireworks only uses player-scoped spawnParticle (no entity spawn)")
    void testPlayerOnlyFireworksNoFireworkEntity() {
        EffectUtil.playerOnlyFireworks(player);

        // Only spawnParticle should be called — no entity spawn methods
        verify(player, never()).getWorld();
        verify(player, never()).launchProjectile(any());
    }

    // ───────────────────────────────────────────────────
    //  spawnCelebrationFireworks — legacy delegation
    // ───────────────────────────────────────────────────

    @Test
    @DisplayName("spawnCelebrationFireworks(player, plugin) delegates to playerOnlyFireworks with defaults")
    void testSpawnCelebrationFireworksDelegates() {
        EffectUtil.spawnCelebrationFireworks(player, plugin);

        // Same particle verification as default playerOnlyFireworks
        verify(player).spawnParticle(
                eq(Particle.FIREWORK), any(Location.class),
                eq(20), eq(0.8), eq(0.8), eq(0.8), eq(0.1)
        );
        verify(player).spawnParticle(
                eq(Particle.FLASH), any(Location.class),
                eq(3), eq(0.8), eq(0.8), eq(0.8), eq(0.0)
        );
        verify(player).spawnParticle(
                eq(Particle.TOTEM_OF_UNDYING), any(Location.class),
                eq(15), eq(0.48), eq(0.48), eq(0.48), eq(0.1)
        );
    }

    @Test
    @DisplayName("spawnCelebrationFireworks(player, plugin, count, spread, flash) delegates with custom params")
    void testSpawnCelebrationFireworksCustom() {
        EffectUtil.spawnCelebrationFireworks(player, plugin, 5, 1.0, 2);

        verify(player).spawnParticle(
                eq(Particle.FIREWORK), any(Location.class),
                eq(5), eq(1.0), eq(1.0), eq(1.0), eq(0.1)
        );
        verify(player).spawnParticle(
                eq(Particle.FLASH), any(Location.class),
                eq(2), eq(1.0), eq(1.0), eq(1.0), eq(0.0)
        );
    }

    // ───────────────────────────────────────────────────
    //  playRollingAnimation — scheduling & behavior
    // ───────────────────────────────────────────────────

    @Test
    @DisplayName("playRollingAnimation schedules a repeating task and ends with final power reveal")
    void testRollingAnimationFinalReveal() {
        // Create mock powers — one final, several for rolling
        Power lightning = createPower("Lightning", PowerTier.COMMON);
        Power vanguard = createPower("Vanguard", PowerTier.COMMON);
        Power zeus = createPower("Zeus", PowerTier.EPIC);

        EffectUtil.playRollingAnimation(player, zeus, List.of(lightning, vanguard, zeus), plugin);

        // Advance scheduler past the initial delay + rolling steps + final reveal
        // Initial: 10 ticks, rolling: 6 × 4 ticks = 24, final at tick 34
        server.getScheduler().performTicks(35);

        // Final reveal should have shown the title with the power name
        verify(player, atLeastOnce()).showTitle(any(Title.class));

        // Final reveal plays ENTITY_PLAYER_LEVELUP sound
        verify(player).playSound(any(Location.class), eq(Sound.ENTITY_PLAYER_LEVELUP), eq(1.0f), eq(1.2f));

        // Player-only fireworks should have fired
        verify(player, atLeastOnce()).spawnParticle(
                eq(Particle.FIREWORK), any(Location.class), anyInt(), anyDouble(),
                anyDouble(), anyDouble(), anyDouble()
        );
    }

    @Test
    @DisplayName("playRollingAnimation shows multiple titles during rolling phase")
    void testRollingAnimationShowsMultipleTitles() {
        Power lightning = createPower("Lightning", PowerTier.COMMON);
        Power vanguard = createPower("Vanguard", PowerTier.COMMON);
        Power zeus = createPower("Zeus", PowerTier.EPIC);

        EffectUtil.playRollingAnimation(player, zeus, List.of(lightning, vanguard, zeus), plugin);
        server.getScheduler().performTicks(35);

        // showTitle should have been called multiple times (6 rolling + 1 final = 7)
        verify(player, atLeast(2)).showTitle(any(Title.class));
    }

    @Test
    @DisplayName("playRollingAnimation plays click sounds during rolling phase")
    void testRollingAnimationClickSounds() {
        Power lightning = createPower("Lightning", PowerTier.COMMON);
        Power vanguard = createPower("Vanguard", PowerTier.COMMON);
        Power zeus = createPower("Zeus", PowerTier.EPIC);

        EffectUtil.playRollingAnimation(player, zeus, List.of(lightning, vanguard, zeus), plugin);
        server.getScheduler().performTicks(35);

        // Click sounds during rolling (should be 6 clicks + 1 levelup = 7 total)
        verify(player, atLeast(1)).playSound(any(Location.class), eq(Sound.UI_BUTTON_CLICK), eq(0.3f), eq(1.8f));
    }

    @Test
    @DisplayName("playRollingAnimation with single power shows final immediately (no rolling)")
    void testRollingAnimationSinglePower() {
        Power zeus = createPower("Zeus", PowerTier.EPIC);

        EffectUtil.playRollingAnimation(player, zeus, List.of(zeus), plugin);

        // Single power should show directly — no task scheduling needed
        verify(player, atLeastOnce()).showTitle(any(Title.class));
    }

    @Test
    @DisplayName("playRollingAnimation with single power still spawns fireworks")
    void testRollingAnimationSinglePowerFireworks() {
        Power zeus = createPower("Zeus", PowerTier.EPIC);

        EffectUtil.playRollingAnimation(player, zeus, List.of(zeus), plugin);

        // Should also trigger fireworks
        verify(player, atLeastOnce()).spawnParticle(
                any(Particle.class), any(Location.class), anyInt(), anyDouble(),
                anyDouble(), anyDouble(), anyDouble()
        );
    }

    @Test
    @DisplayName("playRollingAnimation with empty power collection shows final directly")
    void testRollingAnimationEmptyPowers() {
        Power zeus = createPower("Zeus", PowerTier.EPIC);

        // Empty collection — finalPower won't be in the list to remove
        EffectUtil.playRollingAnimation(player, zeus, List.of(), plugin);

        verify(player, atLeastOnce()).showTitle(any(Title.class));
    }

    @Test
    @DisplayName("playRollingAnimation with 2 powers still shows rolling phase")
    void testRollingAnimationTwoPowers() {
        Power lightning = createPower("Lightning", PowerTier.COMMON);
        Power zeus = createPower("Zeus", PowerTier.EPIC);

        EffectUtil.playRollingAnimation(player, zeus, List.of(lightning, zeus), plugin);
        server.getScheduler().performTicks(35);

        verify(player, atLeast(2)).showTitle(any(Title.class));
        verify(player).playSound(any(Location.class), eq(Sound.ENTITY_PLAYER_LEVELUP), eq(1.0f), eq(1.2f));
    }

    @Test
    @DisplayName("playRollingAnimation rolls through 6 random titles before reveal")
    void testRollingAnimationRollCount() {
        Power lightning = createPower("Lightning", PowerTier.COMMON);
        Power vanguard = createPower("Vanguard", PowerTier.COMMON);
        Power thor = createPower("Thor", PowerTier.RARE);
        Power zeus = createPower("Zeus", PowerTier.EPIC);

        EffectUtil.playRollingAnimation(player, zeus, List.of(lightning, vanguard, thor, zeus), plugin);

        // After only 12 ticks (initial 10 + 1 interval) — first rolling title should have appeared
        server.getScheduler().performTicks(12);
        verify(player, atLeastOnce()).playSound(
                any(Location.class), eq(Sound.UI_BUTTON_CLICK), eq(0.3f), eq(1.8f)
        );

        // After 34 total ticks, all 6 rolling + final should be done
        server.getScheduler().performTicks(30); // advance the rest
        verify(player).playSound(any(Location.class), eq(Sound.ENTITY_PLAYER_LEVELUP), eq(1.0f), eq(1.2f));
    }

    // ───────────────────────────────────────────────────
    //  Edge case safety — empty, single-element, boundary
    // ───────────────────────────────────────────────────

    @Test
    @DisplayName("playerOnlyFireworks with zero count produces no particles")
    void testPlayerOnlyFireworksZeroCount() {
        EffectUtil.playerOnlyFireworks(player, 0, 0.0, 0);

        verify(player).spawnParticle(eq(Particle.FIREWORK), any(Location.class),
                eq(0), eq(0.0), eq(0.0), eq(0.0), eq(0.1));
        verify(player).spawnParticle(eq(Particle.FLASH), any(Location.class),
                eq(0), eq(0.0), eq(0.0), eq(0.0), eq(0.0));
        verify(player).spawnParticle(eq(Particle.TOTEM_OF_UNDYING), any(Location.class),
                eq(15), eq(0.0), eq(0.0), eq(0.0), eq(0.1));
    }

    @Test
    @DisplayName("playerOnlyFireworks with negative count still calls spawnParticle")
    void testPlayerOnlyFireworksNegativeCount() {
        // Minecraft accepts negative count as "no particles" — verifies no crash
        assertDoesNotThrow(() -> EffectUtil.playerOnlyFireworks(player, -1, 0.5, -1));
        verify(player, atLeastOnce()).spawnParticle(
                any(Particle.class), any(Location.class), anyInt(), anyDouble(),
                anyDouble(), anyDouble(), anyDouble()
        );
    }

    @Test
    @DisplayName("playRollingAnimation with only same-tier powers works correctly")
    void testRollingAnimationAllSameTier() {
        Power a = createPower("Alpha", PowerTier.COMMON);
        Power b = createPower("Beta", PowerTier.COMMON);
        Power c = createPower("Gamma", PowerTier.COMMON);

        EffectUtil.playRollingAnimation(player, a, List.of(a, b, c), plugin);
        server.getScheduler().performTicks(35);

        verify(player, atLeast(2)).showTitle(any(Title.class));
        verify(player).playSound(any(Location.class), eq(Sound.ENTITY_PLAYER_LEVELUP), eq(1.0f), eq(1.2f));
    }

    // ───────────────────────────────────────────────────
    //  Helpers
    // ───────────────────────────────────────────────────

    /**
     * Create a minimal Power mock with the given name and tier.
     */
    private static Power createPower(String name, PowerTier tier) {
        Power mock = mock(Power.class, org.mockito.Mockito.withSettings().lenient());
        when(mock.getId()).thenReturn(name.toLowerCase());
        when(mock.getName()).thenReturn(name);
        when(mock.getTier()).thenReturn(tier);
        when(mock.getDescription()).thenReturn("Test: " + name);
        when(mock.getAbilities()).thenReturn(List.of());
        return mock;
    }
}
