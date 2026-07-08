package com.server.origins.managers;

import com.server.origins.Main;
import com.server.origins.data.PlayerData;
import com.server.origins.items.OriginCore;
import com.server.origins.listeners.CombatLogListener;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * The Vitality (Soul Energy) Engine.
 *
 * <p>Tracks soul energy from -5.0 (Broken) to +5.0 (Pristine).
 * Handles combat stealing, state transitions, and recovery.
 *
 * <h3>State Transitions</h3>
 * <ul>
 *   <li><b>+5.0 (Pristine):</b> Double energy regen, glowing nametag</li>
 *   <li><b>-5.0 (Broken):</b> Locks abilities, Origin Core → Shattered Core</li>
 *   <li><b>Recovery:</b> Shift-right-click Awakening Shard → resets to 0.0</li>
 * </ul>
 */
public class VitalityManager implements Listener {

    private static final double KILL_STEAL = 1.0;
    private static final double ENVIRONMENTAL_LOSS = 0.5;
    private static final double KILLER_GAIN = 1.0;

    private static final String PRISTINE_TEAM = "origins_pristine";
    private static final String BROKEN_TEAM = "origins_broken";

    private final Main plugin;

    public VitalityManager(@NotNull Main plugin) {
        this.plugin = plugin;
    }

    public void register() {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        setupScoreboardTeams();
    }

    // ──────────────────────────────────────────────
    //  1. Combat Soul Stealing
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        PlayerData victimData = plugin.getPlayerDataManager().getCached(victim.getUniqueId());
        if (victimData == null) return;

        Player killer = victim.getKiller();

        // ── Track death ──
        victimData.incrementDeaths();

        if (killer != null) {
            // Player kill — steal 1.0 soul energy
            victimData.addSoulEnergy(-KILL_STEAL);
            PlayerData killerData = plugin.getPlayerDataManager().loadOrCreate(killer);
            killerData.addSoulEnergy(KILLER_GAIN);

            // ── Track kill if killer has an origin power ──
            var killerPower = plugin.getPowerManager().getPlayerPower(killer);
            if (killerPower != null) {
                killerData.incrementKills();
            }

            updatePlayerState(killer, killerData);
            killer.sendMessage("§5✦ Soul Steal: §d+" + KILLER_GAIN + " §5Soul Energy");
        } else {
            // Environmental death — check combat tag
            CombatLogListener combatLog = plugin.getCombatLogListener();
            if (combatLog != null) {
                UUID tagger = combatLog.getTagger(victim.getUniqueId());
                if (tagger != null) {
                    // Tagger gets credit
                    Player taggerPlayer = Bukkit.getPlayer(tagger);
                    if (taggerPlayer != null && taggerPlayer.isOnline()) {
                        PlayerData taggerData = plugin.getPlayerDataManager().loadOrCreate(taggerPlayer);
                        taggerData.addSoulEnergy(KILLER_GAIN);
                        updatePlayerState(taggerPlayer, taggerData);
                        taggerPlayer.sendMessage("§5✦ Soul Steal: §d+" + KILLER_GAIN + " §5Soul Energy");
                    }
                    // Victim loses 1.0 (same as player kill) since they were tagged
                    victimData.addSoulEnergy(-KILL_STEAL);
                } else {
                    // Untagged environmental death — lose 0.5
                    victimData.addSoulEnergy(-ENVIRONMENTAL_LOSS);
                }
            } else {
                // No combat log manager — default environmental loss
                victimData.addSoulEnergy(-ENVIRONMENTAL_LOSS);
            }
        }

        updatePlayerState(victim, victimData);
    }

    // ──────────────────────────────────────────────
    //  2. State Transitions
    // ──────────────────────────────────────────────

    /**
     * Called whenever soul energy changes. Applies visual/mechanical effects
     * based on the current level.
     */
    public void updatePlayerState(@NotNull Player player, @NotNull PlayerData data) {
        Scoreboard board = Bukkit.getScoreboardManager().getMainScoreboard();

        // ── Pristine (+5.0): glowing nametag, double energy regen ──
        if (data.isSoulPristine()) {
            data.incrementPristine();
            Team team = board.getTeam(PRISTINE_TEAM);
            if (team != null && !team.hasPlayer(player)) {
                team.addPlayer(player);
            }
            Team broken = board.getTeam(BROKEN_TEAM);
            if (broken != null) broken.removePlayer(player);
            player.sendMessage("§a✦ Your soul is Pristine! Energy flows through you.");
        }
        // ── Broken (-5.0): lock abilities, shatter core ──
        else if (data.isSoulBroken()) {
            data.incrementBroken();
            Team team = board.getTeam(BROKEN_TEAM);
            if (team != null && !team.hasPlayer(player)) {
                team.addPlayer(player);
            }
            Team pristine = board.getTeam(PRISTINE_TEAM);
            if (pristine != null) pristine.removePlayer(player);
            shatterCore(player);
            player.sendMessage("§c☠ Your soul is broken! Your Origin Core has shattered.");
        }
        // ── Normal range: remove both teams ──
        else {
            Team pristine = board.getTeam(PRISTINE_TEAM);
            Team broken = board.getTeam(BROKEN_TEAM);
            if (pristine != null) pristine.removePlayer(player);
            if (broken != null) broken.removePlayer(player);
        }
    }

    /**
     * Check if a player's soul is broken, preventing ability use.
     */
    public boolean isSoulBroken(@NotNull Player player) {
        PlayerData data = plugin.getPlayerDataManager().getCached(player.getUniqueId());
        return data != null && data.isSoulBroken();
    }

    // ──────────────────────────────────────────────
    //  Shattered Core
    // ──────────────────────────────────────────────

    private void shatterCore(@NotNull Player player) {
        OriginCore oc = plugin.getItemManager().getOriginCore();
        for (int i = 0; i < player.getInventory().getSize(); i++) {
            ItemStack item = player.getInventory().getItem(i);
            if (item != null && oc.isItem(item)) {
                ItemStack shattered = new ItemStack(Material.BEDROCK);
                ItemMeta meta = shattered.getItemMeta();
                if (meta != null) {
                    meta.displayName(net.kyori.adventure.text.Component.text("§8§lShattered Core"));
                    meta.lore(java.util.List.of(
                            net.kyori.adventure.text.Component.text("§7Your origin power is broken."),
                            net.kyori.adventure.text.Component.text("§7Shift-right-click an Awakening Shard"),
                            net.kyori.adventure.text.Component.text("§7to restore your soul.")
                    ));
                    meta.setCustomModelData(10003);
                    shattered.setItemMeta(meta);
                }
                player.getInventory().setItem(i, shattered);
                break;
            }
        }
    }

    // ──────────────────────────────────────────────
    //  3. Recovery: Shift-right-click Awakening Shard
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (!event.getPlayer().isSneaking()) return;

        Player player = event.getPlayer();
        PlayerData data = plugin.getPlayerDataManager().getCached(player.getUniqueId());
        if (data == null || !data.isSoulBroken()) return;

        ItemStack item = player.getInventory().getItemInMainHand();
        if (plugin.getItemManager().isItem(item, "awakening_shard")) {
            // Consume shard and restore soul
            item.setAmount(item.getAmount() - 1);
            data.setSoulEnergy(0.0);
            restoreCore(player);
            player.sendMessage("§d✦ Your soul is restored! The Shattered Core reforms.");
            player.getWorld().playSound(player.getLocation(),
                    org.bukkit.Sound.BLOCK_BEACON_POWER_SELECT, 1.0f, 1.0f);
            updatePlayerState(player, data);
            event.setCancelled(true);
        }
    }

    private void restoreCore(@NotNull Player player) {
        for (int i = 0; i < player.getInventory().getSize(); i++) {
            ItemStack item = player.getInventory().getItem(i);
            if (item != null && item.getType() == Material.BEDROCK) {
                player.getInventory().setItem(i, plugin.getItemManager().createOriginCore());
                break;
            }
        }
    }

    // ──────────────────────────────────────────────
    //  Scoreboard Team Setup
    // ──────────────────────────────────────────────

    private void setupScoreboardTeams() {
        Scoreboard board = Bukkit.getScoreboardManager().getMainScoreboard();

        // Pristine team — glowing aqua name
        Team pristine = board.getTeam(PRISTINE_TEAM);
        if (pristine == null) {
            pristine = board.registerNewTeam(PRISTINE_TEAM);
        }
        pristine.setColor(ChatColor.AQUA);
        pristine.setPrefix("✦ ");

        // Broken team — dark gray name
        Team broken = board.getTeam(BROKEN_TEAM);
        if (broken == null) {
            broken = board.registerNewTeam(BROKEN_TEAM);
        }
        broken.setColor(ChatColor.DARK_GRAY);
        broken.setPrefix("☠ ");
    }

    // ──────────────────────────────────────────────
    //  API: Energy regen multiplier
    // ──────────────────────────────────────────────

    public double getEnergyRegenMultiplier(@NotNull Player player) {
        PlayerData data = plugin.getPlayerDataManager().getCached(player.getUniqueId());
        if (data != null && data.isSoulPristine()) {
            return 2.0;
        }
        return 1.0;
    }
}
