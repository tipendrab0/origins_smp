package com.server.origins.powers.impl;

import com.server.origins.Main;
import com.server.origins.abilities.Ability;
import com.server.origins.abilities.RollTheDiceAbility;
import com.server.origins.abilities.JackpotAbility;
import com.server.origins.powers.BasePower;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Gambler — fortune favours the bold.
 *
 * <p><b>Passive (Lucky Coin):</b> Flat 15% chance to dodge any incoming damage.
 * Plays a Ding sound when dodged.
 *
 * <p><b>Abilities:</b>
 * <ol>
 *   <li><b>Roll the Dice</b> — RNG: heal, buffs, or lightning</li>
 *   <li><b>Jackpot</b> — 50/50 low or high damage projectile</li>
 * </ol>
 */
public class GamblerPower extends BasePower implements Listener {

    private static final String ID = "gambler";
    private static final String NAME = "<gold><bold>✦ The Gambler</bold></gold>";
    private static final String DESCRIPTION =
            "Fortune favours the bold. Every fight is a roll of the dice.";

    private static final double DODGE_CHANCE = 0.15;

    private final List<Ability> abilities;

    public GamblerPower() {
        this.abilities = List.of(new RollTheDiceAbility(), new JackpotAbility());
    }

    @Override
    public @NotNull String getId() {
        return ID;
    }

    @Override
    public @NotNull String getName() {
        return NAME;
    }

    @Override
    public @NotNull PowerTier getTier() {
        return PowerTier.UNCOMMON;
    }

    @Override
    public @NotNull String getDescription() {
        return DESCRIPTION;
    }

    @Override
    public @NotNull List<Ability> getAbilities() {
        return abilities;
    }

    @Override
    public void onAssign(@NotNull Player player) {
        player.sendMessage("§6✦ Your luck just changed: §eThe Gambler§6!");
        player.getWorld().playSound(player.getLocation(),
                Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.8f);
    }

    @Override
    public void onRemove(@NotNull Player player) {
        player.sendMessage("§7Your luck runs out...");
    }

    // ──────────────────────────────────────────────
    //  Passive: Lucky Coin (15% dodge)
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;

        Main plugin = Main.getInstance();
        var power = plugin.getPowerManager().getPlayerPower(player);
        if (!(power instanceof GamblerPower)) return;

        if (Math.random() < DODGE_CHANCE) {
            event.setCancelled(true);
            player.getWorld().playSound(player.getLocation(),
                    Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 2.0f);
            player.getWorld().spawnParticle(Particle.WAX_ON,
                    player.getLocation().add(0, 1, 0), 10, 0.3, 0.3, 0.3, 0);
            player.sendActionBar(
                    net.kyori.adventure.text.Component.text("§e✦ Dodged!"));
        }
    }
}
