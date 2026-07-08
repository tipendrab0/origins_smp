package com.server.origins.powers.impl;

import com.server.origins.abilities.Ability;
import com.server.origins.abilities.GravityChokeAbility;
import com.server.origins.abilities.MeteorStrikeAbility;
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

/**
 * Telekinesis — the power to manipulate gravity and matter with the mind.
 *
 * <p><b>Passive:</b> Total immunity to Fall Damage.
 *
 * <p><b>Abilities:</b>
 * <ol>
 *   <li><b>Gravity Choke</b> — Levitation + crush damage over time</li>
 *   <li><b>Meteor Strike</b> — rain anvils on your enemies</li>
 * </ol>
 */
public class TelekinesisPower extends BasePower implements Listener {

    private static final String ID = "telekinesis";
    private static final String NAME = "<light_purple><bold>✦ Telekinesis</bold></light_purple>";
    private static final String DESCRIPTION =
            "The mind is the ultimate weapon. Bend gravity to your will.";

    private final List<Ability> abilities;

    public TelekinesisPower() {
        this.abilities = List.of(new GravityChokeAbility(), new MeteorStrikeAbility());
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
        player.sendMessage("§d✦ Your mind awakens: §5Telekinesis§d!");
        player.getWorld().playSound(player.getLocation(),
                Sound.ENTITY_ENDERMAN_TELEPORT, 0.8f, 0.6f);
        player.getWorld().spawnParticle(Particle.PORTAL,
                player.getLocation().add(0, 1, 0), 30, 0.5, 0.5, 0.5, 0.1);
    }

    @Override
    public void onRemove(@NotNull Player player) {
        player.sendMessage("§7Your telekinetic powers fade...");
    }

    // ──────────────────────────────────────────────
    //  Passive: Fall Damage Immunity
    // ──────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;

        var plugin = com.server.origins.Main.getInstance();
        var power = plugin.getPowerManager().getPlayerPower(player);
        if (power instanceof TelekinesisPower) {
            event.setCancelled(true);
        }
    }
}
