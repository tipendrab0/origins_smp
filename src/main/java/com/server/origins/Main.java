package com.server.origins;

import com.server.origins.data.PlayerDataManager;
import com.server.origins.engine.GameTickEngine;
import com.server.origins.gui.UIManager;

import com.server.origins.commands.OriginsCommand;
import com.server.origins.commands.OriginCommand;
import com.server.origins.listeners.*;
import com.server.origins.managers.*;
import com.server.origins.powers.LightningPower;
import com.server.origins.powers.impl.*;
import com.server.origins.utils.OriginsExpansion;
import com.server.origins.utils.WorldGuardHook;
import com.server.origins.listeners.DeathMessageListener;
import com.server.origins.listeners.ItemInteractionListener;
import com.server.origins.managers.RecipeManager;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Main plugin entry point for the Origins SMP plugin.
 *
 * <h3>Architecture (v8)</h3>
 * <pre>
 *   Main
 *    ├── PlayerDataManager   (async YAML persistence + cache)
 *    ├── EnergyManager       (energy consumption API)
 *    ├── CooldownManager     (per-player per-ability cooldowns)
 *    ├── AbilityManager      (ability registry)
 *    ├── PowerManager        (power registry + player assignment + draft pool)
 *    ├── BlockRegenManager   (anti-grief temporary block destruction/restoration)
 *    ├── VitalityManager     (soul energy engine - combat stealing, state transitions)
 *    ├── ItemManager         (custom RelicItem registration, creation + identification)
 *    ├── UIManager           (centralized menu opener)
 *    └── GameTickEngine      (1-second loop: energy regen, strain, action bar)
 * </pre>
 *
 * <h3>Listeners</h3>
 * <pre>
 *   ├── HotbarControllerListener  (Origin Core protection + combat controls + Sovereign Master Cycle)
 *   ├── InventoryListener         (GUI protection)
 *   ├── PlayerConnectionListener  (join/quit data persistence + guide book)
 *   ├── PowerPassiveListener      (power passive event handlers)
 *   ├── CombatLogListener         (15s tag, disconnect punishment)
 *   └── ChronosPower              (Timeless passive via self-registered Listener)
 * </pre>
 *
 * <h3>Powers (17 total)</h3>
 * <pre>
 *   ── Regular (16): Lightning, OneForAll, Blueflame, Thor, HalfColdHalfHot,
 *                     Loki, Hades, Voidwalker, Zeus, Poseidon, Chronos,
 *                     Decay, Gambler, Ares, Apollo, Telekinesis
 *   ── Hidden (1):   Sovereign (server owner only, via /origin set)
 * </pre>
 */
public final class Main extends JavaPlugin {

    private static Main instance;

    private ConfigManager configManager;
    private PlayerDataManager playerDataManager;
    private EnergyManager energyManager;
    private CooldownManager cooldownManager;
    private AbilityManager abilityManager;
    private PowerManager powerManager;
    private BlockRegenManager blockRegenManager;
    private VitalityManager vitalityManager;
    private ItemManager itemManager;
    private UIManager uiManager;
    private GameTickEngine gameTickEngine;
    private PowerPassiveListener powerPassiveListener;
    private CombatLogListener combatLogListener;

    // ──────────────────────────────────────────────
    //  Singleton
    // ──────────────────────────────────────────────

    public static Main getInstance() {
        return instance;
    }

    // ──────────────────────────────────────────────
    //  Lifecycle
    // ──────────────────────────────────────────────

    @Override
    public void onLoad() {
        instance = this;
    }

    @Override
    public void onEnable() {
        final long start = System.currentTimeMillis();

        // ── Core managers ──
        this.configManager = new ConfigManager(this);
        this.configManager.load(); // Load ability config from config.yml
        this.playerDataManager = new PlayerDataManager(this);
        this.energyManager = new EnergyManager();
        this.cooldownManager = new CooldownManager();
        this.abilityManager = new AbilityManager();
        this.powerManager = new PowerManager();
        this.blockRegenManager = new BlockRegenManager(this);
        this.vitalityManager = new VitalityManager(this);
        this.itemManager = new ItemManager(this);
        this.uiManager = new UIManager(this);

        // ── Game tick engine (1-second loop) ──
        this.gameTickEngine = new GameTickEngine(this);
        this.gameTickEngine.start();

        // ── Register abilities ──
        abilityManager.registerAbility(new com.server.origins.abilities.LightningStrikeAbility());
        abilityManager.registerAbility(new com.server.origins.abilities.DashAbility());
        abilityManager.registerAbility(new com.server.origins.abilities.ThorLightningStrikeAbility());
        abilityManager.registerAbility(new com.server.origins.abilities.CrumbleAbility());
        abilityManager.registerAbility(new com.server.origins.abilities.AshWaveAbility());
        abilityManager.registerAbility(new com.server.origins.abilities.RollTheDiceAbility());
        abilityManager.registerAbility(new com.server.origins.abilities.JackpotAbility());
        abilityManager.registerAbility(new com.server.origins.abilities.SpartanRageAbility());
        abilityManager.registerAbility(new com.server.origins.abilities.ArenaAbility());
        abilityManager.registerAbility(new com.server.origins.abilities.SolarFlareAbility());
        abilityManager.registerAbility(new com.server.origins.abilities.PiercingLightAbility());
        abilityManager.registerAbility(new com.server.origins.abilities.GravityChokeAbility());
        abilityManager.registerAbility(new com.server.origins.abilities.MeteorStrikeAbility());

        // ── Register powers (18 total: 17 regular + 1 hidden Sovereign) ──
        powerManager.registerPower(new LightningPower());
        powerManager.registerPower(new OneForAllPower());
        powerManager.registerPower(new BlueflamePower());
        powerManager.registerPower(new ThorPower());
        powerManager.registerPower(new HalfColdHalfHotPower());
        powerManager.registerPower(new LokiPower());
        powerManager.registerPower(new HadesPower());
        powerManager.registerPower(new VoidwalkerPower());
        powerManager.registerPower(new ZeusPower());
        powerManager.registerPower(new PoseidonPower());
        powerManager.registerPower(new ChronosPower());
        powerManager.registerPower(new DecayPower());
        powerManager.registerPower(new GamblerPower());
        powerManager.registerPower(new AresPower());
        powerManager.registerPower(new ApolloPower());
        powerManager.registerPower(new TelekinesisPower());
        powerManager.registerPower(new SovereignPower()); // Hidden — excluded from draft pool

        // ── Load draft pool from disk (must be after all power registration) ──
        powerManager.loadPool(this);

        // ── Register custom items ──
        itemManager.registerItems();

        // ── Register listeners ──
        new HotbarControllerListener(this).register();
        new InventoryListener(this).register();
        new PlayerConnectionListener(this).register();
        this.powerPassiveListener = new PowerPassiveListener(this);
        this.powerPassiveListener.register();
        this.combatLogListener = new CombatLogListener(this);
        this.combatLogListener.register();
        new ItemInteractionListener(this).register();

        // ── Register vanilla crafting recipes ──
        new RecipeManager(this).registerAll();

        // ── WorldGuard hook (soft-depend — defaults to no-op if absent) ──
        WorldGuardHook.init();
        if (WorldGuardHook.isLoaded()) {
            getLogger().info("WorldGuard detected — region protection enabled.");
        }

        // ── Death message listener ──
        new DeathMessageListener(this).register();

        // ── Vitality Manager (includes Soul Energy events) ──
        vitalityManager.register();

        // ── Register commands ──
        new OriginsCommand(this).register();
        new OriginCommand(this).register();

        // ── PlaceholderAPI integration (optional hook) ──
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new OriginsExpansion(this).register();
            getLogger().info("PlaceholderAPI expansion registered successfully.");
        } else {
            getLogger().info("PlaceholderAPI not found — placeholders disabled.");
        }

        getLogger().info("Origins plugin enabled in " + (System.currentTimeMillis() - start) + "ms");
        int powerCount = powerManager.getPowerCount();
        int regularCount = powerCount - 1; // Exclude Sovereign
        int itemCount = 5; // OriginCore, AwakeningShard, NullificationShackles, PowerCrystal, TradeToken
        getLogger().info(powerCount + " powers registered (" + regularCount + " regular + 1 hidden Sovereign), "
                + abilityManager.getAllAbilities().size() + " abilities, "
                + itemCount + " custom items, 3 crafting recipes");
    }

    @Override
    public void onDisable() {
        // Save draft pool to disk
        if (powerManager != null) {
            powerManager.savePool(this);
        }

        // Cancel block regen tracking
        if (blockRegenManager != null) {
            blockRegenManager.clearAll();
        }

        if (gameTickEngine != null && !gameTickEngine.isCancelled()) {
            gameTickEngine.cancel();
        }
        if (energyManager != null) {
            energyManager.shutdown();
        }
        if (playerDataManager != null) {
            playerDataManager.flushAll();
        }

        getLogger().info("Origins plugin disabled.");
    }

    // ──────────────────────────────────────────────
    //  Accessors
    // ──────────────────────────────────────────────

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public PlayerDataManager getPlayerDataManager() {
        return playerDataManager;
    }

    public EnergyManager getEnergyManager() {
        return energyManager;
    }

    public CooldownManager getCooldownManager() {
        return cooldownManager;
    }

    public AbilityManager getAbilityManager() {
        return abilityManager;
    }

    public PowerManager getPowerManager() {
        return powerManager;
    }

    public BlockRegenManager getBlockRegenManager() {
        return blockRegenManager;
    }

    public VitalityManager getVitalityManager() {
        return vitalityManager;
    }

    public ItemManager getItemManager() {
        return itemManager;
    }

    public UIManager getUIManager() {
        return uiManager;
    }

    public GameTickEngine getGameTickEngine() {
        return gameTickEngine;
    }

    public PowerPassiveListener getPowerPassiveListener() {
        return powerPassiveListener;
    }

    public CombatLogListener getCombatLogListener() {
        return combatLogListener;
    }
}
