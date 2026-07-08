package com.server.origins.gui;

import com.server.origins.Main;
import com.server.origins.data.PlayerData;
import com.server.origins.powers.Power;
import com.server.origins.utils.ItemBuilder;
import com.server.origins.gui.menus.AbilityMenu;
import com.server.origins.gui.menus.RerollMenu;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Main Origins menu.
 *
 * <p>Layout (3 rows):
 * <pre>
 *   Row 1: [power info display]
 *   Row 2: [Select Ability] [Reroll Power]
 *   Row 3: [energy / stats]
 * </pre>
 */
public class MainMenuGUI extends GUIBase {

    private static final int SIZE = 27;
    private static final String TITLE = "<dark_purple>✦ Origins</dark_purple>";

    private static final int SLOT_POWER_INFO   = 13;
    private static final int SLOT_ABILITY_SEL  = 10;
    private static final int SLOT_REROLL       = 12;
    private static final int SLOT_UPGRADE      = 14;
    private static final int SLOT_TRADE        = 16;

    private final PlayerData playerData;

    public MainMenuGUI(@NotNull Main plugin, @NotNull Player player, @NotNull PlayerData playerData) {
        super(plugin, player, SIZE, TITLE);
        this.playerData = playerData;
    }

    @Override
    public void build() {
        Power power = plugin.getPowerManager().getPlayerPower(player);

        // ── Power info display ──
        if (power != null) {
            inventory.setItem(SLOT_POWER_INFO, new ItemBuilder(plugin, Material.NETHER_STAR)
                    .name(power.getName())
                    .lore("<gray>" + power.getDescription() + "</gray>")
                    .lore("")
                    .lore("<yellow>Energy:</yellow> <green>" + (int) playerData.getEnergy()
                            + "</green><dark_gray>/</dark_gray><green>" + (int) playerData.getMaxEnergy() + "</green>")
                    .build());
        } else {
            inventory.setItem(SLOT_POWER_INFO, new ItemBuilder(plugin, Material.BARRIER)
                    .name("<red>No Power Assigned</red>")
                    .lore("<gray>Use an Awakening Shard to unlock</gray>")
                    .lore("<gray>your first origin power.</gray>")
                    .build());
        }

        // ── Select Ability ──
        inventory.setItem(SLOT_ABILITY_SEL, new ItemBuilder(plugin, Material.BLAZE_ROD)
                .name("<gold>⚡ Select Ability</gold>")
                .lore("<gray>Choose which ability to activate</gray>")
                .lore("<gray>with your Origin Core.</gray>")
                .build());

        // ── Reroll Power ──
        inventory.setItem(SLOT_REROLL, new ItemBuilder(plugin, Material.AMETHYST_SHARD)
                .name("<light_purple>⟳ Reroll Power</light_purple>")
                .lore("<gray>Spend Awakening Shards to</gray>")
                .lore("<gray>receive a random new power.</gray>")
                .lore("<gray>Minimum tier scales with cost.</gray>")
                .build());

        // ── Upgrade Power Tier ──
        inventory.setItem(SLOT_UPGRADE, new ItemBuilder(plugin, Material.EXPERIENCE_BOTTLE)
                .name("<green>⬆ Upgrade Tier</green>")
                .lore("<gray>Spend Awakening Shards to</gray>")
                .lore("<gray>upgrade your power's tier</gray>")
                .lore("<gray>for stronger passive buffs.</gray>")
                .build());

        // ── Trade Menu ──
        inventory.setItem(SLOT_TRADE, new ItemBuilder(plugin, Material.GOLDEN_SWORD)
                .name("<gold>✦ Trade Menu</gold>")
                .lore("<gray>Extract, claim, or swap</gray>")
                .lore("<gray>origin powers with others.</gray>")
                .lore("<dark_gray>Requires: Merchant's Contract</dark_gray>")
                .build());

        // ── Fill empty slots with glass ──
        ItemStack filler = new ItemBuilder(plugin, Material.BLACK_STAINED_GLASS_PANE)
                .name("")
                .build();
        for (int i = 0; i < SIZE; i++) {
            if (inventory.getItem(i) == null) {
                inventory.setItem(i, filler);
            }
        }
    }

    @Override
    public void handleClick(@NotNull InventoryClickEvent event) {
        int slot = event.getSlot();

        switch (slot) {
            case SLOT_ABILITY_SEL -> {
                Power power = plugin.getPowerManager().getPlayerPower(player);
                if (power != null && !power.getAbilities().isEmpty()) {
                    new AbilityMenu(plugin, player, playerData, power).open();
                } else {
                    player.sendMessage("§cYou don't have a power with abilities yet!");
                    player.closeInventory();
                }
            }
            case SLOT_REROLL -> new RerollMenu(plugin, player, playerData).open();
            case SLOT_UPGRADE -> new com.server.origins.gui.menus.UpgradeMenu(plugin, playerData, player).open();
            case SLOT_TRADE -> new com.server.origins.gui.menus.TradeMenu(plugin, playerData, player).open();
            default -> player.closeInventory();
        }
    }
}
