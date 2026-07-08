package com.server.origins.items;

import com.server.origins.Main;
import com.server.origins.utils.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

/**
 * Nullification Shackles — a Chain item worn in the offhand.
 *
 * <p>While worn, the player's origin powers are suppressed (no abilities can
 * be activated). Identified via PDC {@code "item_id" = "shackles"} with a
 * unique UUID for anti-duplication.
 */
public class NullificationShackles extends RelicItem {

    private static final String ITEM_ID = "shackles";

    public NullificationShackles(@NotNull Main plugin) {
        super(plugin, ITEM_ID);
    }

    @Override
    public @NotNull ItemStack create() {
        ItemStack item = new ItemBuilder(plugin, Material.CHAIN)
                .name("<dark_gray><bold>❖ Nullification Shackles</bold></dark_gray>")
                .lore("<gray>Suppresses all origin powers</gray>")
                .lore("<gray>while worn in the offhand.</gray>")
                .lore("")
                .lore("<green>✦ Grants Resistance I while worn</green>")
                .lore("")
                .lore("<dark_gray>Forged to bind the impossible.</dark_gray>")
                .pdcString("item_id", ITEM_ID)
                .customModelData(10004)
                .build();

        // Enchanted glint (hidden for visual effect)
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.addEnchant(Enchantment.UNBREAKING, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            item.setItemMeta(meta);
        }

        addAntiDuplicationUUID(item);
        return item;
    }
}
