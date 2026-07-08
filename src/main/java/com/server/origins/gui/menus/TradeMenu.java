package com.server.origins.gui.menus;

import com.server.origins.Main;
import com.server.origins.data.PlayerData;
import com.server.origins.gui.GUIBase;
import com.server.origins.items.PowerCrystal;
import com.server.origins.powers.Power;
import com.server.origins.utils.ItemBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Trade Menu — allows players to trade origins and power crystals.
 *
 * <p>Opened by right-clicking a {@link com.server.origins.items.TradeToken}.
 * Provides three functions:
 * <ol>
 *   <li><b>Extract Power</b> — Convert your current power into a tradeable {@link PowerCrystal}</li>
 *   <li><b>Claim Crystal</b> — Use a PowerCrystal to claim a stored power</li>
 *   <li><b>Swap Origins</b> — Initiate a 2-player origin swap with a nearby player</li>
 * </ol>
 *
 * <p>Layout (3 rows):
 * <pre>
 *   Row 1: [Extract Power]  [Claim Crystal]  [Swap Origins]
 *   Row 2: [Your Power Info]
 *   Row 3: [← Back]
 * </pre>
 */
public class TradeMenu extends GUIBase {

    private static final int SIZE = 27;
    private static final String TITLE = "<gold>✦ Trade Menu</gold>";

    private static final int SLOT_EXTRACT      = 11;
    private static final int SLOT_CLAIM        = 13;
    private static final int SLOT_SWAP         = 15;
    private static final int SLOT_POWER_INFO   = 22;

    private final PlayerData data;

    public TradeMenu(@NotNull Main plugin, @NotNull com.server.origins.data.PlayerData data, @NotNull org.bukkit.entity.Player player) {
        super(plugin, player, SIZE, TITLE);
        this.data = data;
    }

    @Override
    public void build() {
        Power power = plugin.getPowerManager().getPlayerPower(player);
        boolean hasPower = power != null;

        // ── Extract Power ──
        inventory.setItem(SLOT_EXTRACT, new ItemBuilder(plugin, Material.AMETHYST_CLUSTER)
                .name("<light_purple>✦ Extract Power</light_purple>")
                .lore("<gray>Convert your current power into</gray>")
                .lore("<gray>a tradeable Power Crystal.</gray>")
                .lore("")
                .lore(hasPower ? "<yellow>Click to extract</yellow>" : "<red>No power to extract</red>")
                .lore("")
                .lore("<red>⚠ This will remove your current power!</red>")
                .build());

        // ── Claim Crystal ──
        boolean hasCrystal = hasPowerCrystalInInventory();
        inventory.setItem(SLOT_CLAIM, new ItemBuilder(plugin,
                hasCrystal ? Material.AMETHYST_CLUSTER : Material.GRAY_DYE)
                .name(hasCrystal ? "<green>✦ Claim Power Crystal</green>" : "<gray>✦ Claim Power Crystal</gray>")
                .lore(hasCrystal
                        ? "<gray>Use a Power Crystal from your</gray>"
                        : "<gray>You don't have any Power Crystals</gray>")
                .lore(hasCrystal
                        ? "<gray>inventory to claim its stored power.</gray>"
                        : "<gray>in your inventory.</gray>")
                .lore("")
                .lore(hasCrystal ? "<yellow>Click to claim</yellow>" : "<red>No crystals found</red>")
                .build());

        // ── Swap Origins ──
        Player nearbyPartner = findNearbyPartner();
        inventory.setItem(SLOT_SWAP, new ItemBuilder(plugin,
                nearbyPartner != null ? Material.GOLDEN_SWORD : Material.STONE_SWORD)
                .name(nearbyPartner != null ? "<gold>✦ Swap with " + nearbyPartner.getName() + "</gold>" : "<gray>✦ Swap Origins</gray>")
                .lore(nearbyPartner != null
                        ? "<gray>Click to swap origins with</gray>"
                        : "<gray>Stand near another player to swap</gray>")
                .lore(nearbyPartner != null
                        ? "<yellow>" + nearbyPartner.getName() + "</yellow>"
                        : "<gray>origins (range: 5 blocks)</gray>")
                .lore("")
                .lore(nearbyPartner != null ? "<yellow>Click to swap</yellow>" : "<red>No player nearby</red>")
                .build());

        // ── Power info ──
        if (hasPower) {
            String rawName = power.getName()
                    .replaceAll("§[0-9a-fk-or]", "")
                    .replaceAll("<[^>]+>", "").trim();
            inventory.setItem(SLOT_POWER_INFO, new ItemBuilder(plugin, Material.NETHER_STAR)
                    .name(power.getName())
                    .lore("<gray>Current power</gray>")
                    .lore("")
                    .lore("<yellow>Tier:</yellow> " + getDisplayTier(power))
                    .lore("<yellow>Abilities:</yellow> <gray>" + power.getAbilities().size() + "</gray>")
                    .build());
        } else {
            inventory.setItem(SLOT_POWER_INFO, new ItemBuilder(plugin, Material.BARRIER)
                    .name("<red>No Power Assigned</red>")
                    .lore("<gray>Use an Awakening Shard to</gray>")
                    .lore("<gray>unlock your first power.</gray>")
                    .build());
        }

        // ── Fill ──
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
            case SLOT_EXTRACT -> handleExtractPower();
            case SLOT_CLAIM -> handleClaimCrystal();
            case SLOT_SWAP -> handleSwapOrigins();
            default -> closeToMain();
        }
    }

    // ──────────────────────────────────────────────
    //  Actions
    // ──────────────────────────────────────────────

    private void handleExtractPower() {
        Power power = plugin.getPowerManager().getPlayerPower(player);
        if (power == null) {
            player.sendMessage("§cYou don't have a power to extract!");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 0.5f);
            return;
        }

        // Create PowerCrystal
        PowerCrystal crystal = plugin.getItemManager().getPowerCrystal();
        ItemStack crystalItem = crystal.createForPower(power);
        crystalItem.setAmount(1);

        // Give to player
        var remaining = player.getInventory().addItem(crystalItem);
        if (!remaining.isEmpty()) {
            player.getWorld().dropItem(player.getLocation(), remaining.get(0));
        }

        // Remove current power
        plugin.getPowerManager().removePlayerPower(player);
        data.setPowerId("none");

        player.sendMessage("§d✦ Your power has been extracted into a Power Crystal!");
        player.sendMessage("§7You can trade it, or right-click it to reclaim.");
        player.playSound(player.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, 1.0f, 0.5f);
        player.closeInventory();
    }

    private void handleClaimCrystal() {
        // Find a PowerCrystal in inventory
        PowerCrystal crystalHandler = plugin.getItemManager().getPowerCrystal();
        ItemStack crystalItem = findPowerCrystal();

        if (crystalItem == null) {
            player.sendMessage("§cYou don't have any Power Crystals in your inventory!");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 0.5f);
            return;
        }

        String storedPowerId = crystalHandler.getStoredPowerId(crystalItem);
        if (storedPowerId == null || !crystalHandler.verifyIntegrity(crystalItem)) {
            player.sendMessage("§cThis Power Crystal is corrupted or invalid!");
            return;
        }

        // Verify the power still exists
        Power newPower = plugin.getPowerManager().getPower(storedPowerId);
        if (newPower == null) {
            player.sendMessage("§cThe power stored in this crystal no longer exists!");
            return;
        }

        // Remove old power if any
        Power oldPower = plugin.getPowerManager().getPlayerPower(player);
        if (oldPower != null) {
            plugin.getPowerManager().removePlayerPower(player);
        }

        // Assign new power
        plugin.getPowerManager().setPlayerPower(player, newPower);
        data.setPowerId(newPower.getId());
        data.setSelectedAbilityIndex(0);

        // Consume the crystal
        crystalItem.setAmount(crystalItem.getAmount() - 1);

        // Give a new Origin Core if they don't have one
        boolean hasCore = false;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && plugin.getItemManager().isOriginCore(item)) {
                hasCore = true;
                break;
            }
        }
        if (!hasCore) {
            player.getInventory().addItem(plugin.getItemManager().createOriginCore());
        }

        String rawName = newPower.getName()
                .replaceAll("§[0-9a-fk-or]", "")
                .replaceAll("<[^>]+>", "").trim();
        player.sendMessage("§a✦ You claimed: §e" + rawName);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.2f);
        player.getWorld().spawnParticle(org.bukkit.Particle.TOTEM_OF_UNDYING,
                player.getLocation().add(0, 1, 0), 30, 0.5, 0.5, 0.5, 0.1);
        player.closeInventory();
    }

    private void handleSwapOrigins() {
        Player partner = findNearbyPartner();
        if (partner == null) {
            player.sendMessage("§cNo other player is nearby to swap origins with!");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 0.5f);
            return;
        }

        // Both must have powers
        Power myPower = plugin.getPowerManager().getPlayerPower(player);
        Power theirPower = plugin.getPowerManager().getPlayerPower(partner);

        if (myPower == null || theirPower == null) {
            player.sendMessage("§cBoth players need to have an origin power to swap!");
            return;
        }

        // Execute swap
        String myPowerId = myPower.getId();
        String theirPowerId = theirPower.getId();

        // Remove both
        plugin.getPowerManager().removePlayerPower(player);
        plugin.getPowerManager().removePlayerPower(partner);

        // Assign swapped
        plugin.getPowerManager().setPlayerPower(player, plugin.getPowerManager().getPower(theirPowerId));
        plugin.getPowerManager().setPlayerPower(partner, plugin.getPowerManager().getPower(myPowerId));

        // Update data
        PlayerData partnerData = plugin.getPlayerDataManager().getCached(partner.getUniqueId());
        if (partnerData != null) {
            partnerData.setPowerId(myPowerId);
        }
        data.setPowerId(theirPowerId);

        player.sendMessage("§a✦ Origin swapped! You now have: §e" + stripColor(theirPower.getName()));
        partner.sendMessage("§a✦ " + player.getName() + " swapped origins with you! You now have: §e" + stripColor(myPower.getName()));

        player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1.0f, 1.0f);
        partner.playSound(partner.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1.0f, 1.0f);
        player.closeInventory();
    }

    // ──────────────────────────────────────────────
    //  Helpers
    // ──────────────────────────────────────────────

    private @NotNull String getDisplayTier(@NotNull Power power) {
        var override = data.getTierOverride();
        if (override != null) return override.getDisplay();
        return power.getTier().getDisplay();
    }

    private boolean hasPowerCrystalInInventory() {
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && plugin.getItemManager().isItem(item, "power_crystal")) {
                return true;
            }
        }
        return false;
    }

    private @org.jetbrains.annotations.Nullable ItemStack findPowerCrystal() {
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && plugin.getItemManager().isItem(item, "power_crystal")) {
                return item;
            }
        }
        return null;
    }

    /**
     * Find the nearest online player within 5 blocks who also has an origin power.
     */
    private @org.jetbrains.annotations.Nullable Player findNearbyPartner() {
        List<Player> candidates = new ArrayList<>();
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.equals(player)) continue;
            if (!online.getWorld().equals(player.getWorld())) continue;
            if (online.getLocation().distanceSquared(player.getLocation()) > 25) continue; // 5 blocks
            // Must have a power
            if (plugin.getPowerManager().getPlayerPower(online) == null) continue;
            candidates.add(online);
        }
        if (candidates.isEmpty()) return null;
        return candidates.get(0); // First valid candidate
    }

    private void closeToMain() {
        PlayerData d = plugin.getPlayerDataManager().getCached(player.getUniqueId());
        if (d != null) {
            new com.server.origins.gui.MainMenuGUI(plugin, player, d).open();
        } else {
            player.closeInventory();
        }
    }

    private static @NotNull String stripColor(@NotNull String input) {
        return input.replaceAll("§[0-9a-fk-or]", "")
                .replaceAll("<[^>]+>", "").trim();
    }
}
