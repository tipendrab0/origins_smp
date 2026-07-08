package com.server.origins.managers;

import com.server.origins.Main;
import com.server.origins.items.*;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Consumer;

/**
 * Registry and factory for all custom {@link RelicItem} items.
 *
 * <p>Handles creation, identification, and lookup of plugin-specific items.
 * This is the single unified entry point — use {@link #createOriginCore()},
 * {@link #createAwakeningShard()}, etc. to create items, and
 * {@link #isItem(ItemStack, String)} to identify them.
 */
public class ItemManager {

    private final Main plugin;
    private final Map<String, RelicItem> items;
    private OriginCore originCore;
    private AwakeningShard awakeningShard;
    private NullificationShackles nullificationShackles;
    private PowerCrystal powerCrystal;
    private TradeToken tradeToken;

    public ItemManager(@NotNull Main plugin) {
        this.plugin = plugin;
        this.items = new HashMap<>();
    }

    /** Register all custom items. Called during plugin startup. */
    public void registerItems() {
        this.originCore = new OriginCore(plugin);
        this.awakeningShard = new AwakeningShard(plugin);
        this.nullificationShackles = new NullificationShackles(plugin);
        this.powerCrystal = new PowerCrystal(plugin);
        this.tradeToken = new TradeToken(plugin);
        register(originCore);
        register(awakeningShard);
        register(nullificationShackles);
        register(powerCrystal);
        register(tradeToken);
    }

    private void register(@NotNull RelicItem item) {
        items.put(item.getId().toLowerCase(), item);
    }

    /**
     * Inject pre-created RelicItem instances for testing.
     * Package-private — used by unit tests to bypass plugin loading.
     */
    void injectItems(@NotNull OriginCore core, @NotNull AwakeningShard shard,
                     @NotNull NullificationShackles shackles) {
        this.originCore = core;
        this.awakeningShard = shard;
        this.nullificationShackles = shackles;
        this.powerCrystal = new PowerCrystal(plugin);
        this.tradeToken = new TradeToken(plugin);
        register(core);
        register(shard);
        register(shackles);
        register(powerCrystal);
        register(tradeToken);
    }

    // ──────────────────────────────────────────────
    //  Item creation (factories)
    // ──────────────────────────────────────────────

    /** Create a fresh Origin Core with anti-duplication UUID. */
    public @NotNull ItemStack createOriginCore() {
        return originCore.create();
    }

    /** Create a fresh Awakening Shard with anti-duplication UUID and enchanted glint. */
    public @NotNull ItemStack createAwakeningShard() {
        return awakeningShard.create();
    }

    /** Create fresh Nullification Shackles with anti-duplication UUID and enchanted glint. */
    public @NotNull ItemStack createNullificationShackles() {
        return nullificationShackles.create();
    }

    // ──────────────────────────────────────────────
    //  Item accessors (typed references)
    // ──────────────────────────────────────────────

    /** Get the OriginCore handler for reading/writing ability slots and verifying integrity. */
    public @NotNull OriginCore getOriginCore() {
        return Objects.requireNonNull(originCore, "OriginCore not yet registered");
    }

    /** Get the AwakeningShard handler. */
    public @NotNull AwakeningShard getAwakeningShard() {
        return Objects.requireNonNull(awakeningShard, "AwakeningShard not yet registered");
    }

    /** Get the NullificationShackles handler. */
    public @NotNull NullificationShackles getNullificationShackles() {
        return Objects.requireNonNull(nullificationShackles, "NullificationShackles not yet registered");
    }

    /** Get the PowerCrystal handler. */
    public @NotNull PowerCrystal getPowerCrystal() {
        return Objects.requireNonNull(powerCrystal, "PowerCrystal not yet registered");
    }

    /** Get the TradeToken handler. */
    public @NotNull TradeToken getTradeToken() {
        return Objects.requireNonNull(tradeToken, "TradeToken not yet registered");
    }

    // ──────────────────────────────────────────────
    //  Identification
    // ──────────────────────────────────────────────

    /** Check if an ItemStack matches the Origin Core. */
    public boolean isOriginCore(@Nullable ItemStack item) {
        return item != null && originCore != null && originCore.isItem(item);
    }

    /** Check if an ItemStack matches a specific item ID. */
    public boolean isItem(@Nullable ItemStack item, @NotNull String itemId) {
        if (item == null) return false;
        RelicItem relic = items.get(itemId.toLowerCase());
        return relic != null && relic.isItem(item);
    }

    /** Get the item ID for a custom item, or {@code null}. */
    public @Nullable String getItemId(@Nullable ItemStack item) {
        if (item == null) return null;
        for (RelicItem relic : items.values()) {
            if (relic.isItem(item)) return relic.getId();
        }
        return null;
    }
}
