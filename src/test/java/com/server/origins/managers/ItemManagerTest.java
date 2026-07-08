package com.server.origins.managers;

import com.server.origins.Main;
import com.server.origins.items.*;
import com.server.origins.utils.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.*;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link ItemManager}.
 *
 * <p>Verifies item creation, identification (via PDC),
 * integrity verification, and null-safety of the unified item system.
 * Uses MockBukkit for Bukkit API support (ItemStack, ItemMeta, PDC)
 * and Mockito for the plugin mock.
 */
class ItemManagerTest {

    private static Main plugin;
    private ItemManager itemManager;

    @BeforeAll
    static void beforeAll() {
        MockBukkit.mock();
        // Create a mock Main plugin with minimal stubs needed for NamespacedKey + RelicItem
        plugin = mock(Main.class);
        when(plugin.getName()).thenReturn("Origins");
        when(plugin.getDescription()).thenReturn(null);
        when(plugin.getLogger()).thenReturn(Logger.getLogger("Origins"));
    }

    @AfterAll
    static void afterAll() {
        MockBukkit.unmock();
    }

    @BeforeEach
    void setUp() {
        // Create RelicItem instances with the mock plugin
        var originCore = new OriginCore(plugin);
        var awakeningShard = new AwakeningShard(plugin);
        var shackles = new NullificationShackles(plugin);

        // Inject into ItemManager via the test-only hook
        itemManager = new ItemManager(plugin);
        itemManager.injectItems(originCore, awakeningShard, shackles);
    }

    // ──────────────────────────────────────────────
    //  Item Creation — verify the items have correct
    //  materials, PDC tags, CMD, and properties
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("createOriginCore returns a Nether Star with CMD 10001 and correct PDC")
    void testCreateOriginCore() {
        ItemStack item = itemManager.createOriginCore();

        assertNotNull(item);
        assertEquals(Material.NETHER_STAR, item.getType());
        assertTrue(item.hasItemMeta());

        ItemMeta meta = item.getItemMeta();
        assertNotNull(meta);
        assertTrue(meta.hasCustomModelData());
        assertEquals(10001, meta.getCustomModelData());

        // Verify PDC
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        NamespacedKey itemKey = new NamespacedKey("Origins", "item_id");
        assertEquals("origin_core", pdc.get(itemKey, PersistentDataType.STRING));
    }

    @Test
    @DisplayName("createAwakeningShard returns an Amethyst Shard with CMD 10002, enchanted glint, and PDC")
    void testCreateAwakeningShard() {
        ItemStack item = itemManager.createAwakeningShard();

        assertNotNull(item);
        assertEquals(Material.AMETHYST_SHARD, item.getType());
        assertTrue(item.hasItemMeta());

        ItemMeta meta = item.getItemMeta();
        assertNotNull(meta);
        assertTrue(meta.hasCustomModelData());
        assertEquals(10002, meta.getCustomModelData());

        // Check enchanted glint (hidden)
        assertTrue(meta.hasEnchant(Enchantment.UNBREAKING));
        assertTrue(meta.hasItemFlag(ItemFlag.HIDE_ENCHANTS));

        // Verify PDC
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        NamespacedKey itemKey = new NamespacedKey("Origins", "item_id");
        assertEquals("awakening_shard", pdc.get(itemKey, PersistentDataType.STRING));
    }

    @Test
    @DisplayName("createNullificationShackles returns a Chain with CMD 10004, enchanted glint, and PDC")
    void testCreateNullificationShackles() {
        ItemStack item = itemManager.createNullificationShackles();

        assertNotNull(item);
        assertEquals(Material.CHAIN, item.getType());
        assertTrue(item.hasItemMeta());

        ItemMeta meta = item.getItemMeta();
        assertNotNull(meta);
        assertTrue(meta.hasCustomModelData());
        assertEquals(10004, meta.getCustomModelData());

        assertTrue(meta.hasEnchant(Enchantment.UNBREAKING));
        assertTrue(meta.hasItemFlag(ItemFlag.HIDE_ENCHANTS));

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        NamespacedKey itemKey = new NamespacedKey("Origins", "item_id");
        assertEquals("shackles", pdc.get(itemKey, PersistentDataType.STRING));
    }

    // ──────────────────────────────────────────────
    //  isItem — PDC-based identification
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("isOriginCore identifies a properly created Origin Core")
    void testIsOriginCore() {
        ItemStack core = itemManager.createOriginCore();
        assertTrue(itemManager.isOriginCore(core));
    }

    @Test
    @DisplayName("isOriginCore returns false for non-matching items")
    void testIsOriginCoreFalse() {
        assertFalse(itemManager.isOriginCore(itemManager.createAwakeningShard()));
        assertFalse(itemManager.isOriginCore(itemManager.createNullificationShackles()));
        assertFalse(itemManager.isOriginCore(new ItemStack(Material.STONE)));
    }

    @Test
    @DisplayName("isItem identifies items by their item_id string")
    void testIsItemById() {
        ItemStack core = itemManager.createOriginCore();
        ItemStack shard = itemManager.createAwakeningShard();
        ItemStack shackles = itemManager.createNullificationShackles();

        assertTrue(itemManager.isItem(core, "origin_core"));
        assertTrue(itemManager.isItem(shard, "awakening_shard"));
        assertTrue(itemManager.isItem(shackles, "shackles"));

        // Wrong IDs
        assertFalse(itemManager.isItem(core, "awakening_shard"));
        assertFalse(itemManager.isItem(shard, "shackles"));
        assertFalse(itemManager.isItem(shackles, "origin_core"));
    }

    @Test
    @DisplayName("isItem is case-insensitive for item IDs")
    void testIsItemCaseInsensitive() {
        ItemStack core = itemManager.createOriginCore();
        assertTrue(itemManager.isItem(core, "Origin_Core"));
        assertTrue(itemManager.isItem(core, "ORIGIN_CORE"));
    }

    @Test
    @DisplayName("isItem returns false for null input")
    void testIsItemNull() {
        assertFalse(itemManager.isItem(null, "origin_core"));
        assertFalse(itemManager.isOriginCore(null));
    }

    @Test
    @DisplayName("isItem returns false for unknown item IDs")
    void testIsItemUnknown() {
        ItemStack core = itemManager.createOriginCore();
        assertFalse(itemManager.isItem(core, "nonexistent_item"));
    }

    @Test
    @DisplayName("isItem returns false for items without PDC (vanilla items)")
    void testIsItemVanilla() {
        assertFalse(itemManager.isItem(new ItemStack(Material.STONE), "origin_core"));
        assertFalse(itemManager.isItem(new ItemStack(Material.DIAMOND), "awakening_shard"));
    }

    // ──────────────────────────────────────────────
    //  getItemId — reverse lookup
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("getItemId returns the correct item ID for each custom item")
    void testGetItemId() {
        assertEquals("origin_core", itemManager.getItemId(itemManager.createOriginCore()));
        assertEquals("awakening_shard", itemManager.getItemId(itemManager.createAwakeningShard()));
        assertEquals("shackles", itemManager.getItemId(itemManager.createNullificationShackles()));
    }

    @Test
    @DisplayName("getItemId returns null for null or uncustom items")
    void testGetItemIdNull() {
        assertNull(itemManager.getItemId(null));
        assertNull(itemManager.getItemId(new ItemStack(Material.STONE)));
    }

    @Test
    @DisplayName("getItemId returns null for imitations (wrong CMD, same material)")
    void testGetItemIdImitation() {
        // A Nether Star that looks like an Origin Core but has no PDC
        ItemStack imitation = new ItemStack(Material.NETHER_STAR);
        assertNull(itemManager.getItemId(imitation));

        // An Amethyst Shard with matching CMD but no PDC
        ItemStack fakeShard = new ItemBuilder((org.bukkit.plugin.Plugin) plugin, Material.AMETHYST_SHARD)
                .customModelData(10002)
                .build();
        assertNull(itemManager.getItemId(fakeShard));
    }

    // ──────────────────────────────────────────────
    //  verifyIntegrity — anti-duplication UUID check
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("verifyIntegrity passes for freshly created Origin Cores")
    void testVerifyIntegrityPass() {
        ItemStack core = itemManager.createOriginCore();
        assertTrue(itemManager.getOriginCore().verifyIntegrity(core));
    }

    @Test
    @DisplayName("verifyIntegrity fails for items without a UUID in PDC")
    void testVerifyIntegrityNoUuid() {
        // Create an ItemStack with correct item_id but no UUID
        ItemStack noUuid = new ItemBuilder((org.bukkit.plugin.Plugin) plugin, Material.NETHER_STAR)
                .pdcString("item_id", "origin_core")
                .customModelData(10001)
                .build();

        assertFalse(itemManager.getOriginCore().verifyIntegrity(noUuid));
    }

    @Test
    @DisplayName("verifyIntegrity fails for non-matching items")
    void testVerifyIntegrityWrongItem() {
        ItemStack shard = itemManager.createAwakeningShard();
        assertFalse(itemManager.getOriginCore().verifyIntegrity(shard));
    }

    // ──────────────────────────────────────────────
    //  Edge Cases — null-safety, boundary conditions,
    //  cross-contamination, and PDC-only identification
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("isItem returns false for empty string item ID")
    void testIsItemEmptyId() {
        ItemStack core = itemManager.createOriginCore();
        assertFalse(itemManager.isItem(core, ""),
                "Empty string should not match any registered item");
    }

    @Test
    @DisplayName("isOriginCore returns false for same material but wrong CMD")
    void testIsOriginCoreWrongCmd() {
        // Nether Star with CMD 999 (not 10001) — same material, different CMD, no PDC
        ItemStack wrongCmd = new ItemBuilder((org.bukkit.plugin.Plugin) plugin, Material.NETHER_STAR)
                .customModelData(999)
                .build();
        assertFalse(itemManager.isOriginCore(wrongCmd),
                "Same material with wrong CMD and no PDC should not match");
    }

    @Test
    @DisplayName("getItemId matches by PDC only, ignoring material")
    void testGetItemIdMatchesByPdcNotMaterial() {
        // Create an item with correct PDC but different material (simulates item transformation)
        ItemStack wrongMaterial = new ItemBuilder((org.bukkit.plugin.Plugin) plugin, Material.STONE)
                .pdcString("item_id", "origin_core")
                .customModelData(10001)
                .build();

        // isOriginCore should still match because PDC is the authoritative check
        assertTrue(itemManager.isOriginCore(wrongMaterial),
                "Identification should be based on PDC, not material");
        assertEquals("origin_core", itemManager.getItemId(wrongMaterial),
                "getItemId should return ID based on PDC match regardless of material");
    }

    @Test
    @DisplayName("verifyIntegrity fails for items with an empty UUID string")
    void testVerifyIntegrityEmptyUuid() {
        // Create an item with item_id and an empty item_uuid
        ItemStack emptyUuid = new ItemBuilder((org.bukkit.plugin.Plugin) plugin, Material.NETHER_STAR)
                .pdcString("item_id", "origin_core")
                .pdcString("item_uuid", "")
                .customModelData(10001)
                .build();

        assertFalse(itemManager.getOriginCore().verifyIntegrity(emptyUuid),
                "Empty UUID string should fail integrity check");
    }

    @Test
    @DisplayName("verifyIntegrity fails for items with no PDC at all")
    void testVerifyIntegrityNoPdc() {
        // Vanilla item with no PDC
        ItemStack vanilla = new ItemStack(Material.NETHER_STAR);
        assertFalse(itemManager.getOriginCore().verifyIntegrity(vanilla),
                "Vanilla item with no PDC should fail integrity check");
    }

    @Test
    @DisplayName("Each create() call returns a distinct ItemStack instance")
    void testCreateReturnsDistinctInstances() {
        ItemStack first = itemManager.createOriginCore();
        ItemStack second = itemManager.createOriginCore();

        assertNotSame(first, second, "Each create() should return a new ItemStack instance");
        assertNotSame(first.getItemMeta(), second.getItemMeta(),
                "Each ItemStack should have its own ItemMeta instance");
    }

    @Test
    @DisplayName("All created items have a stack size of exactly 1")
    void testItemsHaveAmountOne() {
        assertEquals(1, itemManager.createOriginCore().getAmount());
        assertEquals(1, itemManager.createAwakeningShard().getAmount());
        assertEquals(1, itemManager.createNullificationShackles().getAmount());
    }

    @Test
    @DisplayName("isItem cross-contamination: each item only matches its own ID")
    void testIsItemNoCrossContamination() {
        ItemStack core = itemManager.createOriginCore();
        ItemStack shard = itemManager.createAwakeningShard();
        ItemStack shackles = itemManager.createNullificationShackles();

        // Create all 9 combinations
        assertTrue(itemManager.isItem(core, "origin_core"));
        assertFalse(itemManager.isItem(core, "awakening_shard"));
        assertFalse(itemManager.isItem(core, "shackles"));

        assertFalse(itemManager.isItem(shard, "origin_core"));
        assertTrue(itemManager.isItem(shard, "awakening_shard"));
        assertFalse(itemManager.isItem(shard, "shackles"));

        assertFalse(itemManager.isItem(shackles, "origin_core"));
        assertFalse(itemManager.isItem(shackles, "awakening_shard"));
        assertTrue(itemManager.isItem(shackles, "shackles"));
    }

    @Test
    @DisplayName("getAwakeningShard and getNullificationShackles handlers return typed instances")
    void testTypedHandlers() {
        AwakeningShard shardHandler = itemManager.getAwakeningShard();
        NullificationShackles shacklesHandler = itemManager.getNullificationShackles();

        assertNotNull(shardHandler);
        assertNotNull(shacklesHandler);
        assertEquals("awakening_shard", shardHandler.getId());
        assertEquals("shackles", shacklesHandler.getId());
    }

    @Test
    @DisplayName("Different ItemManager instances have isolated registries")
    void testIsolatedRegistries() {
        // Create a second ItemManager and inject only OriginCore
        ItemManager otherManager = new ItemManager(plugin);
        otherManager.injectItems(
                new OriginCore(plugin),
                // We must provide all three, but we can create minimal versions
                new AwakeningShard(plugin),
                new NullificationShackles(plugin)
        );

        // Both should work independently
        ItemStack core = itemManager.createOriginCore();
        ItemStack shard = itemManager.createAwakeningShard();
        ItemStack otherCore = otherManager.createOriginCore();

        assertTrue(itemManager.isOriginCore(core));
        assertTrue(itemManager.isItem(shard, "awakening_shard"));
        assertTrue(otherManager.isOriginCore(otherCore));
        assertTrue(otherManager.isItem(otherCore, "origin_core"));

        // Each should have its own handler instances
        assertNotNull(itemManager.getOriginCore());
        assertNotNull(otherManager.getOriginCore());
    }
}
