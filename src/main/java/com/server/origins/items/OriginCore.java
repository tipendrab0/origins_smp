package com.server.origins.items;

import com.server.origins.Main;
import com.server.origins.utils.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

/**
 * The Origin Core — a Nether Star locked to hotbar slot 9.
 *
 * <p>Stores the player's selected ability index in PDC under the key
 * {@code ability_slot}. Right-clicking activates the selected ability;
 * sneaking + right-clicking opens the ability selector GUI.
 *
 * <p><b>Anti-Duplication:</b> Each core is tagged with a unique UUID via
 * {@link RelicItem#addAntiDuplicationUUID(ItemStack)},
 * preventing anvil renaming exploits and item duplication.
 */
public class OriginCore extends RelicItem {

    private static final String ITEM_ID = "origin_core";
    private final NamespacedKey abilitySlotKey;

    public OriginCore(@NotNull Main plugin) {
        super(plugin, ITEM_ID);
        this.abilitySlotKey = new NamespacedKey(plugin, "ability_slot");
    }

    @Override
    public @NotNull ItemStack create() {
        ItemStack item = new ItemBuilder(plugin, Material.NETHER_STAR)
                .name("<gradient:#FF6B35:#FFD700>✦ Origin Core</gradient>")
                .lore("<gray>Your origin's power source.</gray>")
                .lore("")
                .lore("<yellow>Right-click</yellow> <gray>to use selected ability</gray>")
                .lore("<yellow>Sneak + Right-click</yellow> <gray>to open ability menu</gray>")
                .lore("")
                .lore("<dark_gray>Bound to soul — cannot be dropped</dark_gray>")
                .pdcString("item_id", ITEM_ID)
                .pdcInt("ability_slot", 0)
                .customModelData(10001)
                .build();

        addAntiDuplicationUUID(item);
        return item;
    }

    // ──────────────────────────────────────────────
    //  Ability slot management
    // ──────────────────────────────────────────────

    /** Read the selected ability index from the item's PDC. */
    public int getSelectedAbility(@NotNull ItemStack item) {
        if (!isItem(item)) return 0;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return 0;
        return meta.getPersistentDataContainer()
                .getOrDefault(abilitySlotKey, PersistentDataType.INTEGER, 0);
    }

    /** Write the selected ability index into the item's PDC. */
    public void setSelectedAbility(@NotNull ItemStack item, int index) {
        if (!isItem(item)) return;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        meta.getPersistentDataContainer().set(abilitySlotKey, PersistentDataType.INTEGER, index);
        item.setItemMeta(meta);
    }

    public @NotNull NamespacedKey getAbilitySlotKey() {
        return abilitySlotKey;
    }
}
