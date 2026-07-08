package com.server.origins.powers;

import com.server.origins.abilities.Ability;
import com.server.origins.abilities.DashAbility;
import com.server.origins.abilities.LightningStrikeAbility;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * ⚡ Lightning Power — commands storms and lightning.
 *
 * <p>Abilities:
 * <ol>
 *   <li><b>Lightning Strike</b> — targeted lightning bolt with AoE damage</li>
 *   <li><b>Dash</b> — forward lunge with electric trail</li>
 * </ol>
 *
 * <p>To add a new power, implement {@link Power} and register it in
 * {@link com.server.origins.Main#onEnable()}.
 */
public class LightningPower implements Power {

    private static final String ID = "lightning";
    private static final String NAME = "<gold>⚡ Lightning</gold>";
    private static final String DESCRIPTION =
            "Command the power of storms. Strike foes from a distance " +
            "and surge forward with crackling speed.";

    private final List<Ability> abilities;

    public LightningPower() {
        this.abilities = List.of(
                new LightningStrikeAbility(),
                new DashAbility()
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
        return PowerTier.COMMON;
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
        player.sendMessage("§e⚡ You have awakened the §6Lightning §epower!");
        player.playSound(player.getLocation(),
                org.bukkit.Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.6f, 1.2f);
    }

    @Override
    public void onRemove(@NotNull Player player) {
        player.sendMessage("§7Your Lightning power fades away...");
    }
}
