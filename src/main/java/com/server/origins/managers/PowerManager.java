package com.server.origins.managers;

import com.server.origins.data.PlayerData;
import com.server.origins.powers.Power;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.logging.Level;
import java.util.stream.Collectors;

/**
 * Manages power types, per-player power assignment, and the unique
 * "Draft Pool" distribution system.
 *
 * <h3>Draft Pool System</h3>
 * <p>The first X players to join get unique powers — no one gets a duplicate
 * until every power has been claimed once. When the pool is empty, it is
 * automatically refilled with every registered power (except Sovereign).
 *
 * <p>Pool state is persisted to {@code server_data.yml} so it survives
 * server restarts.
 */
public class PowerManager {

    private static final String SOVEREIGN_ID = "sovereign";
    private static final String SERVER_DATA_FILE = "server_data.yml";

    private final Map<String, Power> powerRegistry;     // id → power
    private final Map<UUID, Power> playerPowers;        // player → power
    private final List<String> activePool;              // draft pool of available power IDs

    public PowerManager() {
        this.powerRegistry = new HashMap<>();
        this.playerPowers = new HashMap<>();
        this.activePool = new ArrayList<>();
    }

    // ──────────────────────────────────────────────
    //  Registration
    // ──────────────────────────────────────────────

    /** Register a power type. */
    public void registerPower(@NotNull Power power) {
        powerRegistry.put(power.getId().toLowerCase(), power);
    }

    /** Look up a registered power by ID (case-insensitive). */
    public @Nullable Power getPower(@NotNull String id) {
        return powerRegistry.get(id.toLowerCase());
    }

    /** All registered powers. */
    public @NotNull Collection<Power> getAllPowers() {
        return Collections.unmodifiableCollection(powerRegistry.values());
    }

    /**
     * All registered powers EXCEPT Sovereign (for random assignment / GUI display).
     */
    public @NotNull Collection<Power> getAssignablePowers() {
        return powerRegistry.values().stream()
                .filter(p -> !SOVEREIGN_ID.equals(p.getId()))
                .collect(Collectors.toUnmodifiableList());
    }

    /** Number of registered powers. */
    public int getPowerCount() {
        return powerRegistry.size();
    }

    /**
     * Get a random power from the full registry (for rerolls).
     * Excludes Sovereign from random selection.
     */
    public @Nullable Power getRandomPower() {
        var assignable = getAssignablePowers();
        if (assignable.isEmpty()) return null;
        List<Power> values = List.copyOf(assignable);
        return values.get(new Random().nextInt(values.size()));
    }

    // ──────────────────────────────────────────────
    //  Draft Pool API
    // ──────────────────────────────────────────────

    /**
     * Initialize or refill the draft pool with all assignable powers.
     * Higher-tier powers have fewer copies, making them rarer.
     * The pool is shuffled for random distribution.
     */
    public void refillPool() {
        activePool.clear();
        for (Power power : getAssignablePowers()) {
            // Add weighted copies based on tier (higher tier = rarer)
            int copies = power.getTier().getPoolWeight() / 5;
            if (copies < 1) copies = 1;
            for (int i = 0; i < copies; i++) {
                activePool.add(power.getId().toLowerCase());
            }
        }
        Collections.shuffle(activePool, new Random());
        persistPool();
    }

    /**
     * Draft a power from the active pool. If the pool is empty, it is
     * automatically refilled first.
     *
     * @return a randomly drafted power, or {@code null} if no powers are registered
     */
    public @Nullable Power draftPower() {
        if (activePool.isEmpty()) {
            refillPool();
        }

        if (activePool.isEmpty()) return null; // No assignable powers

        String draftedId = activePool.remove(0);
        persistPool();
        return getPower(draftedId);
    }

    /**
     * Get the current active pool (unmodifiable snapshot).
     */
    public @NotNull List<String> getActivePool() {
        return List.copyOf(activePool);
    }

    /**
     * Get the number of powers remaining in the draft pool.
     */
    public int getPoolSize() {
        return activePool.size();
    }

    /**
     * Return a power ID to the pool (e.g., when a player resets).
     * Does nothing if the power is already in the pool or is Sovereign.
     */
    public void returnToPool(@NotNull String powerId) {
        String lower = powerId.toLowerCase();
        if (SOVEREIGN_ID.equals(lower)) return;
        if (activePool.contains(lower)) return;
        if (getPower(lower) == null) return;

        activePool.add(lower);
        Collections.shuffle(activePool, new Random());
        persistPool();
    }

    // ──────────────────────────────────────────────
    //  Pool Persistence (server_data.yml)
    // ──────────────────────────────────────────────

    /**
     * Load the draft pool from disk. Should be called after all powers
     * are registered in {@code onEnable()}.
     */
    public void loadPool(@NotNull com.server.origins.Main plugin) {
        File file = new File(plugin.getDataFolder(), SERVER_DATA_FILE);
        if (!file.exists()) {
            refillPool();
            return;
        }

        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        List<String> saved = config.getStringList("draft-pool");
        if (saved.isEmpty()) {
            refillPool();
            return;
        }

        activePool.clear();
        for (String id : saved) {
            // Only include valid, registered, non-Sovereign powers
            Power power = getPower(id);
            if (power != null && !SOVEREIGN_ID.equals(power.getId())) {
                activePool.add(id);
            }
        }

        // If pool is empty after validation, refill
        if (activePool.isEmpty()) {
            refillPool();
        }
    }

    /**
     * Persist the draft pool to disk using the Main singleton.
     */
    private void persistPool() {
        com.server.origins.Main plugin = com.server.origins.Main.getInstance();
        if (plugin == null || !plugin.isEnabled()) return;

        File file = new File(plugin.getDataFolder(), SERVER_DATA_FILE);
        if (!file.getParentFile().exists()) {
            file.getParentFile().mkdirs();
        }

        YamlConfiguration config = new YamlConfiguration();
        config.set("draft-pool", new ArrayList<>(activePool));

        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to save draft pool to " + SERVER_DATA_FILE, e);
        }
    }

    /**
     * Save the current draft pool to disk (public, called from Main.onDisable).
     */
    public void savePool(@NotNull com.server.origins.Main plugin) {
        persistPool();
    }

    // ──────────────────────────────────────────────
    //  Player assignment
    // ──────────────────────────────────────────────

    /**
     * Assign a power to a player, calling lifecycle hooks.
     * If the power is not Sovereign and was assigned through the draft
     * system, it is removed from the active pool.
     */
    public void setPlayerPower(@NotNull Player player, @Nullable Power power) {
        UUID uuid = player.getUniqueId();

        // Remove old power
        Power old = playerPowers.remove(uuid);
        if (old != null) {
            old.onRemove(player);
            // Return old power to pool if it was a non-Sovereign power
            returnToPool(old.getId());
        }

        // Assign new
        if (power != null) {
            playerPowers.put(uuid, power);
            power.onAssign(player);

            // Record power in player's history
            PlayerData data = com.server.origins.Main.getInstance()
                    .getPlayerDataManager().getCached(uuid);
            if (data != null) {
                data.recordPower(power.getId());
            }

            // Remove from active pool if it's a non-Sovereign power
            String lowerId = power.getId().toLowerCase();
            if (!SOVEREIGN_ID.equals(lowerId)) {
                activePool.remove(lowerId);
            }

            // ── Apply tier-based bonus health ──
            applyTierHealth(player, power);
        } else {
            // ── No power — reset to base health ──
            var attr = player.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH);
            if (attr != null) {
                attr.setBaseValue(20.0);
                if (player.getHealth() > 20.0) {
                    player.setHealth(20.0);
                }
            }
        }
    }

    /**
     * Apply bonus max health based on the power's tier.
     * Base health is 10 hearts (20.0). Cap is 20 hearts (40.0).
     */
    private static void applyTierHealth(@NotNull Player player, @NotNull Power power) {
        double bonus = power.getTier().getBonusHealth();
        double newMax = Math.min(40.0, 20.0 + bonus); // Cap at 20 hearts

        var attr = player.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH);
        if (attr != null) {
            attr.setBaseValue(newMax);
        }

        // Heal the player proportionally if above old max
        if (player.getHealth() > newMax) {
            player.setHealth(newMax);
        }
    }

    /**
     * Assign a power to a player via the draft pool system.
     * This automatically drafts a random unique power from the pool.
     *
     * @return the drafted power, or {@code null} if none available
     */
    public @Nullable Power assignDraftPower(@NotNull Player player) {
        Power drafted = draftPower();
        if (drafted == null) return null;

        setPlayerPower(player, drafted);
        return drafted;
    }

    /** Get the player's currently assigned power. */
    public @Nullable Power getPlayerPower(@NotNull Player player) {
        return playerPowers.get(player.getUniqueId());
    }

    /** Whether the player has a power assigned. */
    public boolean hasPower(@NotNull Player player) {
        return playerPowers.containsKey(player.getUniqueId());
    }

    /** Remove a player's power without assigning a new one. */
    public void removePlayerPower(@NotNull Player player) {
        setPlayerPower(player, null);
    }

    /**
     * Check if a power ID is the Sovereign power.
     */
    public static boolean isSovereign(@NotNull String powerId) {
        return SOVEREIGN_ID.equals(powerId.toLowerCase());
    }

    /**
     * Check if a power is the Sovereign power.
     */
    public static boolean isSovereign(@NotNull Power power) {
        return SOVEREIGN_ID.equals(power.getId());
    }
}
