package com.server.origins.powers;

import com.server.origins.Main;
import com.server.origins.abilities.Ability;
import com.server.origins.managers.PowerManager;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.*;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.util.*;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link PowerTier} and the weighted draft pool distribution
 * in {@link PowerManager}.
 *
 * <p>Covers:
 * <ul>
 *   <li>PowerTier enum constants — weights, effects, display strings</li>
 *   <li>Weighted pool distribution — copy counts, tier rarity, Sovereign exclusion</li>
 *   <li>Self-buff effects — correct types, durations, amplifiers per tier</li>
 *   <li>Edge cases — empty registry, single power, very large pools</li>
 * </ul>
 */
class PowerTierTest {

    private static Main plugin;

    @BeforeAll
    static void beforeAll() {
        MockBukkit.mock();
        plugin = mock(Main.class);
        when(plugin.getName()).thenReturn("Origins");
        when(plugin.getLogger()).thenReturn(Logger.getLogger("Origins"));
    }

    @AfterAll
    static void afterAll() {
        MockBukkit.unmock();
    }

    // ──────────────────────────────────────────────
    //  PowerTier Enum Constants
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("All 6 PowerTier constants are defined in order")
    void testEnumConstants() {
        PowerTier[] tiers = PowerTier.values();
        assertEquals(6, tiers.length, "Expected exactly 6 tier constants");

        // Verify order (ascending rarity)
        assertSame(PowerTier.COMMON, tiers[0]);
        assertSame(PowerTier.UNCOMMON, tiers[1]);
        assertSame(PowerTier.RARE, tiers[2]);
        assertSame(PowerTier.EPIC, tiers[3]);
        assertSame(PowerTier.LEGENDARY, tiers[4]);
        assertSame(PowerTier.MYTHIC, tiers[5]);
    }

    @Test
    @DisplayName("Pool weights are in descending order (higher tier = lower weight)")
    void testPoolWeightsDescending() {
        int[] weights = Arrays.stream(PowerTier.values())
                .mapToInt(PowerTier::getPoolWeight)
                .toArray();

        // Each weight should be <= the previous one
        for (int i = 1; i < weights.length; i++) {
            assertTrue(weights[i] <= weights[i - 1],
                    "Tier at index " + i + " (weight=" + weights[i]
                            + ") should have weight <= previous tier (weight=" + weights[i - 1] + ")");
        }
    }

    @Test
    @DisplayName("Mythic tier has weight 0 (admin-only, excluded from draft)")
    void testMythicWeightZero() {
        assertEquals(0, PowerTier.MYTHIC.getPoolWeight(),
                "Mythic tier should have weight 0 since it's admin-only");
    }

    @Test
    @DisplayName("Common tier has highest weight")
    void testCommonHighestWeight() {
        int common = PowerTier.COMMON.getPoolWeight();
        assertTrue(common > PowerTier.UNCOMMON.getPoolWeight());
        assertTrue(common > PowerTier.RARE.getPoolWeight());
        assertTrue(common > PowerTier.EPIC.getPoolWeight());
        assertTrue(common > PowerTier.LEGENDARY.getPoolWeight());
        assertTrue(common > PowerTier.MYTHIC.getPoolWeight());
    }

    // ──────────────────────────────────────────────
    //  Self-Buff Effects
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("Each tier has at least 1 self-buff effect")
    void testEachTierHasEffects() {
        for (PowerTier tier : PowerTier.values()) {
            assertFalse(tier.getSelfEffects().isEmpty(),
                    tier.name() + " should have at least 1 self-buff effect");
        }
    }

    @Test
    @DisplayName("Higher tiers have more (or equal) effects than lower tiers")
    void testEffectCountIncreasesWithTier() {
        int prevCount = 0;
        for (PowerTier tier : PowerTier.values()) {
            int count = tier.getSelfEffects().size();
            assertTrue(count >= prevCount,
                    tier.name() + " should have >= " + prevCount + " effects, but has " + count);
            prevCount = count;
        }
    }

    @Test
    @DisplayName("Common tier grants only Speed I")
    void testCommonEffects() {
        List<PotionEffect> effects = PowerTier.COMMON.getSelfEffects();
        assertEquals(1, effects.size());

        PotionEffect speed = effects.get(0);
        assertEquals(PotionEffectType.SPEED, speed.getType());
        assertEquals(0, speed.getAmplifier()); // Speed I
        assertEquals(60, speed.getDuration()); // 3 seconds
        assertFalse(speed.isAmbient());
        assertFalse(speed.hasParticles());
        assertTrue(speed.hasIcon());
    }

    @Test
    @DisplayName("Uncommon tier grants Speed I + Strength I")
    void testUncommonEffects() {
        List<PotionEffect> effects = PowerTier.UNCOMMON.getSelfEffects();
        assertEquals(2, effects.size());

        PotionEffect speed = effects.get(0);
        assertEquals(PotionEffectType.SPEED, speed.getType());
        assertEquals(0, speed.getAmplifier()); // Speed I
        assertEquals(80, speed.getDuration()); // 4 seconds

        PotionEffect strength = effects.get(1);
        assertEquals(PotionEffectType.STRENGTH, strength.getType());
        assertEquals(0, strength.getAmplifier()); // Strength I
        assertEquals(60, strength.getDuration()); // 3 seconds
    }

    @Test
    @DisplayName("Rare tier grants Speed II + Strength I")
    void testRareEffects() {
        List<PotionEffect> effects = PowerTier.RARE.getSelfEffects();
        assertEquals(2, effects.size());

        PotionEffect speed = effects.get(0);
        assertEquals(PotionEffectType.SPEED, speed.getType());
        assertEquals(1, speed.getAmplifier()); // Speed II
        assertEquals(60, speed.getDuration());

        PotionEffect strength = effects.get(1);
        assertEquals(PotionEffectType.STRENGTH, strength.getType());
        assertEquals(0, strength.getAmplifier()); // Strength I
        assertEquals(80, strength.getDuration());
    }

    @Test
    @DisplayName("Epic tier grants Speed II + Strength II + Resistance I")
    void testEpicEffects() {
        List<PotionEffect> effects = PowerTier.EPIC.getSelfEffects();
        assertEquals(3, effects.size());

        assertEquals(PotionEffectType.SPEED, effects.get(0).getType());
        assertEquals(1, effects.get(0).getAmplifier()); // Speed II
        assertEquals(80, effects.get(0).getDuration());

        assertEquals(PotionEffectType.STRENGTH, effects.get(1).getType());
        assertEquals(1, effects.get(1).getAmplifier()); // Strength II
        assertEquals(60, effects.get(1).getDuration());

        assertEquals(PotionEffectType.RESISTANCE, effects.get(2).getType());
        assertEquals(0, effects.get(2).getAmplifier()); // Resistance I
        assertEquals(60, effects.get(2).getDuration());
    }

    @Test
    @DisplayName("Legendary tier grants Speed II + Strength II + Resistance I with longer durations")
    void testLegendaryEffects() {
        List<PotionEffect> effects = PowerTier.LEGENDARY.getSelfEffects();
        assertEquals(3, effects.size());

        assertEquals(PotionEffectType.SPEED, effects.get(0).getType());
        assertEquals(1, effects.get(0).getAmplifier());
        assertEquals(100, effects.get(0).getDuration()); // 5 seconds

        assertEquals(PotionEffectType.STRENGTH, effects.get(1).getType());
        assertEquals(1, effects.get(1).getAmplifier());
        assertEquals(80, effects.get(1).getDuration());

        assertEquals(PotionEffectType.RESISTANCE, effects.get(2).getType());
        assertEquals(0, effects.get(2).getAmplifier());
        assertEquals(80, effects.get(2).getDuration());
    }

    @Test
    @DisplayName("Mythic tier grants Speed III + Strength III + Resistance II + Regen II")
    void testMythicEffects() {
        List<PotionEffect> effects = PowerTier.MYTHIC.getSelfEffects();
        assertEquals(4, effects.size());

        assertEquals(PotionEffectType.SPEED, effects.get(0).getType());
        assertEquals(2, effects.get(0).getAmplifier()); // Speed III
        assertEquals(100, effects.get(0).getDuration());

        assertEquals(PotionEffectType.STRENGTH, effects.get(1).getType());
        assertEquals(2, effects.get(1).getAmplifier()); // Strength III
        assertEquals(80, effects.get(1).getDuration());

        assertEquals(PotionEffectType.RESISTANCE, effects.get(2).getType());
        assertEquals(1, effects.get(2).getAmplifier()); // Resistance II
        assertEquals(80, effects.get(2).getDuration());

        assertEquals(PotionEffectType.REGENERATION, effects.get(3).getType());
        assertEquals(1, effects.get(3).getAmplifier()); // Regen II
        assertEquals(60, effects.get(3).getDuration());
    }

    @Test
    @DisplayName("All potion effects are non-ambient, no particles, with icon")
    void testEffectProperties() {
        for (PowerTier tier : PowerTier.values()) {
            for (PotionEffect effect : tier.getSelfEffects()) {
                assertFalse(effect.isAmbient(),
                        tier.name() + " effect " + effect.getType() + " should not be ambient");
                assertFalse(effect.hasParticles(),
                        tier.name() + " effect " + effect.getType() + " should not show particles");
                assertTrue(effect.hasIcon(),
                        tier.name() + " effect " + effect.getType() + " should show icon");
            }
        }
    }

    @Test
    @DisplayName("Duration increases from Common to higher tiers for the same effect type")
    void testDurationProgression() {
        // Speed duration should generally increase with tier
        int[] speedDurations = Arrays.stream(PowerTier.values())
                .mapToInt(t -> t.getSelfEffects().get(0).getDuration())
                .toArray();

        // Speed effect is always first. Duration should not decrease
        for (int i = 1; i < speedDurations.length; i++) {
            assertTrue(speedDurations[i] >= speedDurations[i - 1],
                    "Speed duration at index " + i + " should not be less than previous");
        }
    }

    @Test
    @DisplayName("Self-effects list is unmodifiable")
    void testEffectsUnmodifiable() {
        List<PotionEffect> effects = PowerTier.COMMON.getSelfEffects();
        assertThrows(UnsupportedOperationException.class, () -> effects.add(
                new PotionEffect(PotionEffectType.SPEED, 20, 0, false, false, true)
        ));
        assertThrows(UnsupportedOperationException.class, () -> effects.remove(0));
    }

    // ──────────────────────────────────────────────
    //  Display Strings
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("Each tier has a unique, non-empty display string with color codes")
    void testDisplayStrings() {
        Set<String> displays = new HashSet<>();
        for (PowerTier tier : PowerTier.values()) {
            String display = tier.getDisplay();
            assertNotNull(display);
            assertFalse(display.isEmpty(), tier.name() + " display should not be empty");
            assertTrue(display.contains("§"), tier.name() + " display should contain color codes");
            assertTrue(displays.add(display), tier.name() + " display should be unique");
        }
    }

    @Test
    @DisplayName("Display strings contain tier names in a recognizable format")
    void testDisplayContainsName() {
        assertEquals("§7【Common】", PowerTier.COMMON.getDisplay());
        assertEquals("§a【Uncommon】", PowerTier.UNCOMMON.getDisplay());
        assertEquals("§9【Rare】", PowerTier.RARE.getDisplay());
        assertEquals("§5【Epic】", PowerTier.EPIC.getDisplay());
        assertEquals("§6【Legendary】", PowerTier.LEGENDARY.getDisplay());
        assertEquals("§c§l【Mythic】", PowerTier.MYTHIC.getDisplay());
    }

    // ──────────────────────────────────────────────
    //  Weighted Draft Pool Distribution
    // ──────────────────────────────────────────────

    /**
     * Helper: register mock powers into a PowerManager with specific tiers.
     */
    private static PowerManager createManagerWithPowers(Map<String, PowerTier> powerTiers) {
        PowerManager manager = new PowerManager();
        for (Map.Entry<String, PowerTier> entry : powerTiers.entrySet()) {
            Power mockPower = createMockPower(entry.getKey(), entry.getValue());
            manager.registerPower(mockPower);
        }
        return manager;
    }

    /**
     * Create a minimal Power mock with the given ID and tier.
     */
    private static Power createMockPower(String id, PowerTier tier) {
        Power mock = mock(Power.class, withSettings().lenient());
        when(mock.getId()).thenReturn(id);
        when(mock.getName()).thenReturn(id);
        when(mock.getTier()).thenReturn(tier);
        when(mock.getDescription()).thenReturn("Test power: " + id);
        when(mock.getAbilities()).thenReturn(List.of());
        return mock;
    }

    @Test
    @DisplayName("refillPool creates correct number of weighted copies")
    void testWeightedPoolCopyCounts() {
        // Register one power per tier (6 powers across all 6 tiers)
        Map<String, PowerTier> powers = new LinkedHashMap<>();
        powers.put("lightning", PowerTier.COMMON);
        powers.put("blueflame", PowerTier.UNCOMMON);
        powers.put("thor", PowerTier.RARE);
        powers.put("zeus", PowerTier.EPIC);
        powers.put("hades", PowerTier.LEGENDARY);
        powers.put("sovereign", PowerTier.MYTHIC); // Should be excluded

        PowerManager manager = createManagerWithPowers(powers);
        manager.refillPool();

        List<String> pool = manager.getActivePool();

        // Count occurrences of each power
        Map<String, Integer> counts = new HashMap<>();
        for (String id : pool) {
            counts.merge(id, 1, Integer::sum);
        }

        // Expected copies: weight / 5 (min 1, but excluding Mythic weight 0→1 check)
        int common = counts.getOrDefault("lightning", 0);
        int uncommon = counts.getOrDefault("blueflame", 0);
        int rare = counts.getOrDefault("thor", 0);
        int epic = counts.getOrDefault("zeus", 0);
        int legendary = counts.getOrDefault("hades", 0);
        int sovereign = counts.getOrDefault("sovereign", 0);

        // Weight/5 rounding
        assertEquals(7, common, "COMMON(35) → 35/5 = 7 copies");
        assertEquals(5, uncommon, "UNCOMMON(25) → 25/5 = 5 copies");
        assertEquals(4, rare, "RARE(20) → 20/5 = 4 copies");
        assertEquals(2, epic, "EPIC(13) → 13/5 = 2 copies");
        assertEquals(1, legendary, "LEGENDARY(7) → 7/5 = 1 copy");
        assertEquals(0, sovereign, "Sovereign (MYTHIC) should be excluded from pool");

        // Total pool size check
        int expectedTotal = 7 + 5 + 4 + 2 + 1;
        assertEquals(expectedTotal, pool.size(),
                "Total pool size should be sum of all copies");
    }

    @Test
    @DisplayName("Pool is shuffled (not in predictable order)")
    void testPoolIsShuffled() {
        // Register many powers of the same tier to fill the pool
        Map<String, PowerTier> powers = new LinkedHashMap<>();
        for (int i = 0; i < 10; i++) {
            powers.put("power_" + i, PowerTier.COMMON);
        }

        PowerManager manager = createManagerWithPowers(powers);
        manager.refillPool();

        List<String> pool = manager.getActivePool();

        // Should have 10 powers × 7 copies = 70 entries
        assertEquals(70, pool.size(),
                "10 COMMON powers × 7 copies each = 70");

        // Verify all IDs appear in the pool
        Map<String, Integer> counts = new HashMap<>();
        for (String id : pool) {
            counts.merge(id, 1, Integer::sum);
        }

        // Each power should appear exactly 7 times
        for (int i = 0; i < 10; i++) {
            assertEquals(7, counts.getOrDefault("power_" + i, 0),
                    "power_" + i + " should appear 7 times");
        }

        // Pool should NOT be in alphabetical order (it's shuffled)
        // This is probabilistic but a good sanity check
        boolean notSorted = false;
        for (int i = 1; i < Math.min(20, pool.size()); i++) {
            if (pool.get(i).compareTo(pool.get(i - 1)) < 0) {
                notSorted = true;
                break;
            }
        }
        // With 70 randomly shuffled entries, there's a >99.99% chance at least one
        // pair is out of alphabetical order
        assertTrue(notSorted, "Pool should be randomly shuffled (not in sorted order)");
    }

    @Test
    @DisplayName("Higher-tier powers have fewer copies than lower-tier ones")
    void testHigherTierRarer() {
        // Create 2 COMMON and 2 LEGENDARY — LEGENDARY should be 7x rarer (per power)
        Map<String, PowerTier> powers = new LinkedHashMap<>();
        powers.put("common_1", PowerTier.COMMON);
        powers.put("common_2", PowerTier.COMMON);
        powers.put("legendary_1", PowerTier.LEGENDARY);
        powers.put("legendary_2", PowerTier.LEGENDARY);

        PowerManager manager = createManagerWithPowers(powers);
        manager.refillPool();

        List<String> pool = manager.getActivePool();

        Map<String, Integer> counts = new HashMap<>();
        for (String id : pool) {
            counts.merge(id, 1, Integer::sum);
        }

        // Each COMMON: 7 copies, Each LEGENDARY: 1 copy
        assertEquals(7, counts.get("common_1"));
        assertEquals(7, counts.get("common_2"));
        assertEquals(1, counts.get("legendary_1"));
        assertEquals(1, counts.get("legendary_2"));
    }

    @Test
    @DisplayName("Sovereign (MYTHIC tier) is excluded from the pool")
    void testSovereignExcluded() {
        PowerManager manager = new PowerManager();

        // Register Sovereign and one common power
        Power common = createMockPower("lightning", PowerTier.COMMON);
        Power sovereign = createMockPower("sovereign", PowerTier.MYTHIC);

        manager.registerPower(common);
        manager.registerPower(sovereign);
        manager.refillPool();

        // Sovereign should not appear in the pool
        assertFalse(manager.getActivePool().contains("sovereign"),
                "Sovereign should not be in the draft pool");
        assertEquals(7, manager.getPoolSize(),
                "Pool should only contain 7 copies of the COMMON power");
    }

    @Test
    @DisplayName("draftPower returns a power and removes it from the pool")
    void testDraftPowerRemovesFromPool() {
        PowerManager manager = createManagerWithPowers(Map.of(
                "lightning", PowerTier.COMMON
        ));
        manager.refillPool();

        int initialSize = manager.getPoolSize();

        Power drafted = manager.draftPower();
        assertNotNull(drafted);
        assertEquals("lightning", drafted.getId());

        // Pool should have decreased by 1
        assertEquals(initialSize - 1, manager.getPoolSize(),
                "Pool size should decrease by 1 after drafting");
    }

    @Test
    @DisplayName("draftPower auto-refills empty pool")
    void testDraftPowerAutoRefill() {
        PowerManager manager = createManagerWithPowers(Map.of(
                "test_power", PowerTier.COMMON
        ));

        // Refill and drain the pool
        manager.refillPool();
        int poolSize = manager.getPoolSize();
        for (int i = 0; i < poolSize; i++) {
            manager.draftPower();
        }

        // Pool should now be empty
        assertEquals(0, manager.getPoolSize(),
                "Pool should be empty after drafting all entries");

        // Next draft should auto-refill
        Power drafted = manager.draftPower();
        assertNotNull(drafted);
        assertEquals("test_power", drafted.getId());

        // Pool should be refilled (7 copies - 1 just drafted)
        assertEquals(poolSize - 1, manager.getPoolSize(),
                "Pool should be auto-refilled with full weight");
    }

    @Test
    @DisplayName("returnToPool adds a power back to the pool")
    void testReturnToPool() {
        PowerManager manager = createManagerWithPowers(Map.of(
                "lightning", PowerTier.COMMON,
                "blueflame", PowerTier.COMMON
        ));
        manager.refillPool();

        int beforeReturn = manager.getPoolSize();

        // Draft a power
        Power drafted = manager.draftPower();
        assertNotNull(drafted);

        // Return it
        manager.returnToPool(drafted.getId());

        // Pool size should be back to original
        assertEquals(beforeReturn, manager.getPoolSize(),
                "returnToPool should restore the pool size");
    }

    @Test
    @DisplayName("returnToPool silently ignores Sovereign")
    void testReturnToPoolSovereignIgnored() {
        PowerManager manager = createManagerWithPowers(Map.of(
                "lightning", PowerTier.COMMON
        ));
        manager.refillPool();

        int size = manager.getPoolSize();

        // Trying to return Sovereign should do nothing
        manager.returnToPool("sovereign");
        assertEquals(size, manager.getPoolSize(),
                "Sovereign return should be silently ignored");
    }

    @Test
    @DisplayName("returnToPool silently ignores unknown powers")
    void testReturnToPoolUnknown() {
        PowerManager manager = createManagerWithPowers(Map.of(
                "lightning", PowerTier.COMMON
        ));
        manager.refillPool();

        int size = manager.getPoolSize();

        manager.returnToPool("nonexistent_power");
        assertEquals(size, manager.getPoolSize(),
                "Unknown power return should be silently ignored");
    }

    @Test
    @DisplayName("Refill with empty registry results in empty pool")
    void testEmptyRegistry() {
        PowerManager manager = new PowerManager();
        manager.refillPool();

        assertEquals(0, manager.getPoolSize(),
                "Pool should be empty when no powers are registered");
        assertNull(manager.draftPower(),
                "draftPower should return null when no powers registered");
    }

    @Test
    @DisplayName("Refill with only Sovereign results in empty pool")
    void testOnlySovereign() {
        PowerManager manager = new PowerManager();
        Power sovereign = createMockPower("sovereign", PowerTier.MYTHIC);
        manager.registerPower(sovereign);

        manager.refillPool();

        assertEquals(0, manager.getPoolSize(),
                "Pool should be empty when only Sovereign is registered");
        assertNull(manager.draftPower(),
                "draftPower should return null when only Sovereign registered");
    }

    @Test
    @DisplayName("Large pool with all 16 assignable powers has correct total size")
    void testFullPoolSize() {
        // Simulate all 16 assignable powers with their actual tiers
        PowerManager manager = new PowerManager();

        // Create powers matching the actual distribution
        registerTieredPower(manager, "lightning", PowerTier.COMMON);
        registerTieredPower(manager, "vanguard", PowerTier.COMMON);
        registerTieredPower(manager, "blueflame", PowerTier.UNCOMMON);
        registerTieredPower(manager, "gambler", PowerTier.UNCOMMON);
        registerTieredPower(manager, "telekinesis", PowerTier.UNCOMMON);
        registerTieredPower(manager, "stormforged", PowerTier.RARE);
        registerTieredPower(manager, "voidwalker", PowerTier.RARE);
        registerTieredPower(manager, "shadowtongue", PowerTier.RARE);
        registerTieredPower(manager, "decay", PowerTier.RARE);
        registerTieredPower(manager, "zeus", PowerTier.EPIC);
        registerTieredPower(manager, "poseidon", PowerTier.EPIC);
        registerTieredPower(manager, "chronos", PowerTier.EPIC);
        registerTieredPower(manager, "apollo", PowerTier.EPIC);
        registerTieredPower(manager, "equinox", PowerTier.LEGENDARY);
        registerTieredPower(manager, "hades", PowerTier.LEGENDARY);
        registerTieredPower(manager, "ares", PowerTier.LEGENDARY);

        manager.refillPool();

        // Expected: Common(2×7=14) + Uncommon(3×5=15) + Rare(4×4=16) + Epic(4×2=8) + Legendary(3×1=3)
        int expectedSize = 14 + 15 + 16 + 8 + 3;
        assertEquals(expectedSize, manager.getPoolSize(),
                "Full pool with 16 powers should have " + expectedSize + " entries");

        // Count by tier
        Map<String, Integer> counts = new HashMap<>();
        for (String id : manager.getActivePool()) {
            counts.merge(id, 1, Integer::sum);
        }

        assertEquals(7, counts.get("lightning"));
        assertEquals(7, counts.get("vanguard"));
        assertEquals(1, counts.get("ares"));
        assertEquals(1, counts.get("hades"));
        assertEquals(1, counts.get("equinox"));

        // Total should match
        int totalCopies = counts.values().stream().mapToInt(Integer::intValue).sum();
        assertEquals(expectedSize, totalCopies);
    }

    private static void registerTieredPower(PowerManager manager, String id, PowerTier tier) {
        manager.registerPower(createMockPower(id, tier));
    }

    // ──────────────────────────────────────────────
    //  Pool Persistence — getActivePool snapshot
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("getActivePool returns an unmodifiable snapshot")
    void testActivePoolSnapshot() {
        PowerManager manager = createManagerWithPowers(Map.of(
                "test", PowerTier.COMMON
        ));
        manager.refillPool();

        List<String> snapshot = manager.getActivePool();
        assertEquals(7, snapshot.size());

        // The snapshot should be unmodifiable
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add("extra"));
        assertThrows(UnsupportedOperationException.class, () -> snapshot.remove(0));
    }

    @Test
    @DisplayName("getPoolSize reflects the current pool state")
    void testPoolSize() {
        PowerManager manager = createManagerWithPowers(Map.of(
                "a", PowerTier.COMMON
        ));

        assertEquals(0, manager.getPoolSize(), "Empty pool should have size 0");

        manager.refillPool();
        assertEquals(7, manager.getPoolSize(), "After refill, size should be 7");

        manager.draftPower();
        assertEquals(6, manager.getPoolSize(), "After draft, size should be 6");
    }

    @Test
    @DisplayName("getAssignablePowers excludes Sovereign")
    void testAssignablePowersExcludesSovereign() {
        PowerManager manager = new PowerManager();
        manager.registerPower(createMockPower("lightning", PowerTier.COMMON));
        manager.registerPower(createMockPower("sovereign", PowerTier.MYTHIC));

        var assignable = manager.getAssignablePowers();
        assertEquals(1, assignable.size());
        assertTrue(assignable.stream().noneMatch(p -> "sovereign".equals(p.getId())),
                "Sovereign should not be in assignable powers");
    }
}
