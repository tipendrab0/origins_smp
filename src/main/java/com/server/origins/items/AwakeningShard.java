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
 * An Awakening Shard — a rare item used to unlock a new power or
 * re-roll an existing one.
 *
 * <p>When a player uses this shard at the Reroll Menu, they forfeit
 * their current power and receive a random new one.
 *
 * <p>Identified via PDC {@code "item_id" = "awakening_shard"} with a
 * unique UUID for anti-duplication. Has an enchanted glint for visual
 * distinction.
 */
public class AwakeningShard extends RelicItem {

    private static final String ITEM_ID = "awakening_shard";

    public AwakeningShard(@NotNull Main plugin) {
        super(plugin, ITEM_ID);
    }

    @Override
    public @NotNull ItemStack create() {
        ItemStack item = new ItemBuilder(plugin, Material.AMETHYST_SHARD)
                .name("<light_purple><bold>✦ Awakening Shard</bold></light_purple>")
                .lore("<gray>A crystallised fragment of origin energy.</gray>")
                .lore("")
                .lore("<dark_purple>Collect 3 to re-roll your power.</dark_purple>")
                .pdcString("item_id", ITEM_ID)
                .customModelData(10002)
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
