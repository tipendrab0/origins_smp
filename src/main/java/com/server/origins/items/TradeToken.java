package com.server.origins.items;

import com.server.origins.Main;
import com.server.origins.utils.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * The Merchant's Contract — a craftable item that opens the Trade Menu.
 *
 * <p>When right-clicked, this item opens a GUI where players can:
 * <ul>
 *   <li>Extract their current power into a tradeable {@link PowerCrystal}</li>
 *   <li>Claim a power from a PowerCrystal</li>
 *   <li>Initiate a two-player origin swap</li>
 *   <li>Trade PowerCrystals for offered items</li>
 * </ul>
 *
 * <p>Recipe: Diamond + Gold Ingot + Emerald (shaped). Also grants Speed I on use.
 */
public class TradeToken extends RelicItem {

    private static final String ITEM_ID = "trade_token";

    public TradeToken(@NotNull Main plugin) {
        super(plugin, ITEM_ID);
    }

    @Override
    public @NotNull ItemStack create() {
        ItemStack item = new ItemBuilder(plugin, Material.PAPER)
                .name("<gold><bold>✦ Merchant's Contract</bold></gold>")
                .lore("<gray>A magically bound contract used</gray>")
                .lore("<gray>to trade origin powers and crystals.</gray>")
                .lore("")
                .lore("<yellow>Right-click</yellow> <gray>to open the Trade Menu</gray>")
                .lore("<green>✦ Grants Speed I for 10 seconds on use</green>")
                .lore("")
                .lore("<dark_gray>\"Signed in soul, bound by fate.\"</dark_gray>")
                .pdcString("item_id", ITEM_ID)
                .customModelData(10006)
                .build();

        addAntiDuplicationUUID(item);
        return item;
    }
}
