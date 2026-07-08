package com.server.origins.powers.impl;

import com.server.origins.abilities.Ability;
import com.server.origins.abilities.MjolnirDashAbility;
import com.server.origins.abilities.ThorLightningStrikeAbility;
import com.server.origins.powers.Power;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Stormforged — blessed by the tempest, wielder of storms.
 *
 * <p><b>Passive:</b> 20% chance to reflect 2 hearts of lightning damage
 * when melee attacked (handled via {@link com.server.origins.listeners.PowerPassiveListener}).
 * Crackling electric particles during rain/storms.
 *
 * <p><b>Abilities:</b>
 * <ol>
 *   <li><b>Lightning Strike</b> — call down lightning on a targeted location</li>
 *   <li><b>Mjolnir Dash</b> — lunge forward with thunder</li>
 * </ol>
 *
 * <p><b>Easter Egg — Worthiness Test:</b>
 * Striking an Anvil with Lightning Strike drops a {@code Fragment of Uru}.
 */
public class ThorPower implements Power {

    private static final String ID = "stormforged";
    private static final String NAME = "<yellow><bold>✦ Stormforged</bold></yellow>";
    private static final String DESCRIPTION =
            "The tempest itself answers your call. Wield the power "
            + "of the storm and let the skies tremble.";

    private final List<Ability> abilities;

    public ThorPower() {
        this.abilities = List.of(
                new ThorLightningStrikeAbility(),
                new MjolnirDashAbility()
        );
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
        return PowerTier.RARE;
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
        player.sendMessage("§e✦ The storm surges within you: §6Stormforged§e!");
        player.getWorld().playSound(player.getLocation(),
                Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0f, 0.8f);
        player.getWorld().strikeLightningEffect(player.getLocation());
    }

    @Override
    public void onRemove(@NotNull Player player) {
        player.sendMessage("§7The storm within you quiets...");
    }

    @Override
    public void onTick(@NotNull Player player) {
        // ── Visual: electric sparks during rain/storms ──
        if (player.getWorld().hasStorm() || player.getWorld().isThundering()) {
            if (Math.random() < 0.12) { // ~12% chance per tick during rain
                player.getWorld().spawnParticle(
                        Particle.ELECTRIC_SPARK,
                        player.getLocation().add(
                                Math.random() - 0.5, 0.5, Math.random() - 0.5),
                        2, 0.2, 0.2, 0.2, 0.02
                );
            }
        }
    }
}
