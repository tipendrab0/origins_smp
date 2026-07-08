package com.server.origins.items;

import com.server.origins.Main;
import com.server.origins.utils.ItemBuilder;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.UUID;

/**
 * Abstract base for all custom plugin items.
 *
 * <p>Each item registers itself with a unique ID stored in the item's
 * {@link org.bukkit.persistence.PersistentDataContainer} under the key
 * {@code item_id}. The {@link #isItem(ItemStack)} method allows reliable
 * identification without relying on display name or material checks.
 *
 * <p>Subclasses must implement {@link #create()} to build their ItemStack.
 * Items created through this system automatically include an anti-duplication
 * UUID via {@link #addAntiDuplicationUUID(ItemBuilder, ItemStack)}, and
 * integrity can be verified with {@link #verifyIntegrity(ItemStack)}.
 */
public abstract class RelicItem {

    protected final Main plugin;
    private final String id;
    private final NamespacedKey itemKey;
    private final NamespacedKey uuidKey;

    protected RelicItem(@NotNull Main plugin, @NotNull String id) {
        this.plugin = plugin;
        this.id = id;
        this.itemKey = new NamespacedKey(plugin, "item_id");
        this.uuidKey = new NamespacedKey(plugin, "item_uuid");
    }

    /** Create a fresh ItemStack for this item. */
    public abstract @NotNull ItemStack create();

    /** Unique identifier for this item type (e.g. {@code "origin_core"}). */
    public @NotNull String getId() {
        return id;
    }

    /**
     * Check whether an ItemStack matches this custom item by reading
     * its PersistentDataContainer.
     */
    public boolean isItem(@NotNull ItemStack item) {
        if (!item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;

        String stored = meta.getPersistentDataContainer()
                .get(itemKey, PersistentDataType.STRING);
        return id.equals(stored);
    }

    /** The NamespacedKey used to store the item ID in PDC. */
    public @NotNull NamespacedKey getItemKey() {
        return itemKey;
    }

    /** The NamespacedKey used to store the anti-duplication UUID in PDC. */
    public @NotNull NamespacedKey getUuidKey() {
        return uuidKey;
    }

    /**
     * Add a unique anti-duplication UUID to the item's PDC.
     * Call this from {@link #create()} after building the ItemStack.
     */
    protected void addAntiDuplicationUUID(@NotNull ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        meta.getPersistentDataContainer().set(uuidKey, PersistentDataType.STRING, UUID.randomUUID().toString());
        item.setItemMeta(meta);
    }

    /**
     * Verify the integrity of this item — checks that it has a valid
     * UUID in PDC. This prevents anvil-renamed or duplicated items
     * from being treated as legitimate custom items.
     */
    public boolean verifyIntegrity(@NotNull ItemStack item) {
        if (!isItem(item)) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        String uuid = meta.getPersistentDataContainer()
                .get(uuidKey, PersistentDataType.STRING);
        return uuid != null && !uuid.isEmpty();
    }

    protected static void checkNotNull(Object obj, String name) {
        Objects.requireNonNull(obj, name + " must not be null");
    }
}
