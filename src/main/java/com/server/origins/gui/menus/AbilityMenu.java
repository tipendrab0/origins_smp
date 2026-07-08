package com.server.origins.gui.menus;

import com.server.origins.Main;
import com.server.origins.abilities.Ability;
import com.server.origins.data.PlayerData;
import com.server.origins.gui.OriginsGUI;
import com.server.origins.powers.Power;
import com.server.origins.utils.ItemBuilder;
import com.server.origins.utils.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Ability selection menu.
 *
 * <p>Shows all abilities available within the player's current power.
 * Clicking an ability sets it as the active ability in {@link PlayerData}
 * and updates the Origin Core's PDC so right-clicking the core casts it.
 *
 * <p>Layout (3 rows):
 * <pre>
 *   Row 1-2: [ability 1] [ability 2] ... (centred, up to 7)
 *   Row 3:   [← Back to main menu]
 * </pre>
 */
public class AbilityMenu implements OriginsGUI {

    private static final int SIZE = 27;

    private final Main plugin;
    private final Player player;
    private final PlayerData playerData;
    private final Power power;
    private final Inventory inventory;

    public AbilityMenu(@NotNull Main plugin, @NotNull Player player,
                       @NotNull PlayerData playerData, @NotNull Power power) {
        this.plugin = plugin;
        this.player = player;
        this.playerData = playerData;
        this.power = power;
        this.inventory = Bukkit.createInventory(this, SIZE,
                TextUtil.parse("<gold>✦ Select Ability</gold>"));
    }

    @Override
    public Main getPlugin() {
        return plugin;
    }

    @Override
    public Player getPlayer() {
        return player;
    }

    @Override
    public void build() {
        List<Ability> abilities = power.getAbilities();
        int currentIndex = playerData.getSelectedAbilityIndex();

        // Centre the abilities in the middle row (slots 10-16)
        int startSlot = abilities.size() == 1 ? 13 : 11;

        for (int i = 0; i < abilities.size() && i < 7; i++) {
            Ability ability = abilities.get(i);
            boolean isSelected = (i == currentIndex);

            Material icon = isSelected ? Material.ENCHANTED_BOOK : Material.BOOK;
            var builder = new ItemBuilder(plugin, icon)
                    .name((isSelected ? "<green>✔ </green>" : "") + "<gold>" + ability.getName() + "</gold>")
                    .lore("<gray>" + ability.getDescription() + "</gray>")
                    .lore("")
                    .lore("<yellow>Energy:</yellow> <dark_aqua>" + (int) ability.getEnergyCost() + "</dark_aqua>")
                    .lore("<yellow>Cooldown:</yellow> <aqua>" + (ability.getCooldownMillis() / 1000) + "s</aqua>")
                    .lore("");
            if (isSelected) {
                builder.lore("<green>← Currently selected</green>");
            } else {
                builder.lore("<gray>Click to select</gray>");
            }
            inventory.setItem(startSlot + i, builder.build());
        }

        // ── Back button ──
        inventory.setItem(22, new ItemBuilder(plugin, Material.ARROW)
                .name("<gray>← Back</gray>")
                .build());

        // ── Filler ──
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

        if (slot == 22) {
            // Back to main menu
            PlayerData data = plugin.getPlayerDataManager().getCached(player.getUniqueId());
            if (data != null) {
                new com.server.origins.gui.MainMenuGUI(plugin, player, data).open();
            } else {
                player.closeInventory();
            }
            return;
        }

        List<Ability> abilities = power.getAbilities();
        int startSlot = abilities.size() == 1 ? 13 : 11;
        int index = slot - startSlot;

        if (index >= 0 && index < abilities.size()) {
            // Update PlayerData
            playerData.setSelectedAbilityIndex(index);

            // Update Origin Core PDC
            var oc = plugin.getItemManager().getOriginCore();
            var mainHand = player.getInventory().getItemInMainHand();
            if (oc.isItem(mainHand)) {
                oc.setSelectedAbility(mainHand, index);
            } else {
                var offHand = player.getInventory().getItemInOffHand();
                if (oc.isItem(offHand)) {
                    oc.setSelectedAbility(offHand, index);
                }
            }

            player.sendMessage("§aSelected ability: §e" + abilities.get(index).getName());
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.8f);
            player.closeInventory();
        }
    }

    @Override
    public void onClose(InventoryCloseEvent event) {}

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    @Override
    public void open() {
        build();
        player.openInventory(inventory);
    }
}
