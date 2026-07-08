package com.server.origins.gui.menus;

import com.server.origins.Main;
import com.server.origins.data.PlayerData;
import com.server.origins.gui.OriginsGUI;
import com.server.origins.powers.Power;
import com.server.origins.powers.PowerTier;
import com.server.origins.utils.EffectUtil;
import com.server.origins.utils.ItemBuilder;
import com.server.origins.utils.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Reroll confirmation menu with guaranteed minimum tier.
 *
 * <p>Players can spend Awakening Shards to re-roll their power.
 * The more shards they spend, the higher the guaranteed minimum tier:
 *
 * <ul>
 *   <li>3 shards — random (no guarantee)</li>
 *   <li>5 shards — guarantees at least Uncommon</li>
 *   <li>10 shards — guarantees at least Rare</li>
 *   <li>18 shards — guarantees at least Epic</li>
 *   <li>36 shards — guarantees at least Legendary</li>
 * </ul>
 */
public class RerollMenu implements OriginsGUI {

    private static final int SIZE = 27;

    private static final int SLOT_INFO          = 4;
    private static final int SLOT_CURRENT_TIER  = 13;
    private static final int[] SLOT_OPTIONS     = {10, 11, 12, 14, 15, 16};
    private static final int SLOT_CANCEL        = 22;

    private static final int[] COSTS           = {3, 5, 10, 18, 36};
    private static final PowerTier[] GUARANTEES = {
            PowerTier.COMMON, PowerTier.UNCOMMON, PowerTier.RARE,
            PowerTier.EPIC, PowerTier.LEGENDARY
    };
    private static final String[] GUARANTEE_NAMES = {
            "Random", "≥ Uncommon", "≥ Rare", "≥ Epic", "≥ Legendary"
    };

    private static final String SHARD_ID = "awakening_shard";

    private final Main plugin;
    private final Player player;
    private final PlayerData playerData;
    private final Inventory inventory;

    public RerollMenu(@NotNull Main plugin, @NotNull Player player, @NotNull PlayerData playerData) {
        this.plugin = plugin;
        this.player = player;
        this.playerData = playerData;
        this.inventory = Bukkit.createInventory(this, SIZE,
                TextUtil.parse("<light_purple>⟳ Reroll Power</light_purple>"));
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
        Power current = plugin.getPowerManager().getPlayerPower(player);
        int shardCount = countShards(player);

        // ── Current power info (top center) ──
        if (current != null) {
            String rawName = current.getName()
                    .replaceAll("§[0-9a-fk-or]", "")
                    .replaceAll("<[^>]+>", "").trim();
            PowerTier tier = playerData.getEffectiveTier(current);
            inventory.setItem(SLOT_INFO, new ItemBuilder(plugin, Material.NETHER_STAR)
                    .name(current.getName())
                    .lore("<gray>" + current.getDescription() + "</gray>")
                    .lore("")
                    .lore("<yellow>Tier:</yellow> " + tier.getDisplay())
                    .lore("<yellow>Abilities:</yellow> <gray>" + current.getAbilities().size() + "</gray>")
                    .lore("")
                    .lore("<gray>Current power — will be replaced</gray>")
                    .build());
        } else {
            inventory.setItem(SLOT_INFO, new ItemBuilder(plugin, Material.BARRIER)
                    .name("<red>No Power</red>")
                    .lore("<gray>Use an Awakening Shard</gray>")
                    .lore("<gray>to unlock your first power.</gray>")
                    .build());
        }

        // ── Current tier display ──
        inventory.setItem(SLOT_CURRENT_TIER, new ItemBuilder(plugin, Material.EXPERIENCE_BOTTLE)
                .name("<yellow>Your Shards: " + shardCount + "</yellow>")
                .lore("<gray>Choose a reroll tier below:</gray>")
                .build());

        // ── Reroll options row ──
        for (int i = 0; i < SLOT_OPTIONS.length; i++) {
            int slot = SLOT_OPTIONS[i];
            int cost = COSTS[i];
            String name = GUARANTEE_NAMES[i];
            boolean canAfford = shardCount >= cost;

            inventory.setItem(slot, new ItemBuilder(plugin,
                    canAfford ? Material.GREEN_STAINED_GLASS_PANE : Material.RED_STAINED_GLASS_PANE)
                    .name((canAfford ? "<green>" : "<red>") + cost + " Shards — " + name + "</color>")
                    .lore(canAfford
                            ? "<gray>Click to reroll (guarantees " + GUARANTEES[i].name() + "+)</gray>"
                            : "<gray>Need " + (cost - shardCount) + " more shards</gray>")
                    .lore("<gray>(you have " + shardCount + "/" + cost + ")</gray>")
                    .build());
        }

        // ── Cancel button ──
        inventory.setItem(SLOT_CANCEL, new ItemBuilder(plugin, Material.ARROW)
                .name("<gray>← Back to Menu</gray>")
                .build());

        // ── Fill remaining ──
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

        if (slot == SLOT_CANCEL) {
            PlayerData data = plugin.getPlayerDataManager().getCached(player.getUniqueId());
            if (data != null) {
                new com.server.origins.gui.MainMenuGUI(plugin, player, data).open();
            } else {
                player.closeInventory();
            }
            return;
        }

        // Map slot to option index
        for (int i = 0; i < SLOT_OPTIONS.length; i++) {
            if (slot == SLOT_OPTIONS[i]) {
                handleConfirm(i);
                return;
            }
        }

        player.closeInventory();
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

    // ──────────────────────────────────────────────
    //  Core Logic
    // ──────────────────────────────────────────────

    private void handleConfirm(int optionIndex) {
        int cost = COSTS[optionIndex];
        int shardCount = countShards(player);

        if (shardCount < cost) {
            player.sendMessage("§cYou need " + cost + " Awakening Shards! (You have " + shardCount + ")");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 0.5f);
            return;
        }

        PowerTier minTier = GUARANTEES[optionIndex];

        // Consume shards
        consumeShards(player, cost);

        // Find a random power that meets the minimum tier guarantee
        Power newPower = getRandomPowerWithMinTier(minTier);
        if (newPower == null) {
            player.sendMessage("§cNo powers available that meet the " + minTier.name() + "+ tier requirement!");
            player.closeInventory();
            return;
        }

        // Assign power
        plugin.getPowerManager().setPlayerPower(player, newPower);
        playerData.setPowerId(newPower.getId());
        playerData.setSelectedAbilityIndex(0);
        playerData.setTierOverride(null); // Reset any previous tier upgrade

        // Update Origin Core PDC
        var oc = plugin.getItemManager().getOriginCore();
        var mainHand = player.getInventory().getItemInMainHand();
        if (oc.isItem(mainHand)) {
            oc.setSelectedAbility(mainHand, 0);
        } else {
            var offHand = player.getInventory().getItemInOffHand();
            if (oc.isItem(offHand)) {
                oc.setSelectedAbility(offHand, 0);
            }
        }

        // Effects
        String rawName = newPower.getName()
                .replaceAll("§[0-9a-fk-or]", "")
                .replaceAll("<[^>]+>", "").trim();
        String tierName = newPower.getTier().getDisplay();
        player.sendMessage("§a✦ You have awakened: §e" + rawName + " §a" + tierName);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);

        EffectUtil.spawnCelebrationFireworks(player, plugin, 40, 1.5, 3);
        player.spawnParticle(Particle.ENCHANT, player.getLocation().add(0, 1, 0), 50, 1, 1, 1, 0.5);

        player.closeInventory();
    }

    /**
     * Get a random power that has a tier >= the minimum.
     * Excludes Sovereign from random selection.
     */
    private @org.jetbrains.annotations.Nullable Power getRandomPowerWithMinTier(@NotNull PowerTier minTier) {
        List<Power> candidates = new ArrayList<>();
        for (Power p : plugin.getPowerManager().getAssignablePowers()) {
            // Check if the power's base tier meets the minimum
            if (p.getTier().ordinal() >= minTier.ordinal()) {
                candidates.add(p);
            }
        }
        if (candidates.isEmpty()) return null;
        return candidates.get(new Random().nextInt(candidates.size()));
    }

    private int countShards(@NotNull Player player) {
        int count = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && plugin.getItemManager().isItem(item, SHARD_ID)) {
                count += item.getAmount();
            }
        }
        return count;
    }

    private void consumeShards(@NotNull Player player, int amount) {
        int remaining = amount;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || !plugin.getItemManager().isItem(item, SHARD_ID)) continue;
            if (remaining <= 0) break;

            int stackAmount = item.getAmount();
            if (stackAmount <= remaining) {
                remaining -= stackAmount;
                player.getInventory().remove(item);
            } else {
                item.setAmount(stackAmount - remaining);
                remaining = 0;
            }
        }
    }
}
