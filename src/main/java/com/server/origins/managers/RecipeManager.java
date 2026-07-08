package com.server.origins.managers;

import com.server.origins.Main;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;

import org.jetbrains.annotations.NotNull;

/**
 * Manages all vanilla crafting table recipes for custom items.
 *
 * <p>Recipes are registered on server startup via {@link #registerAll()}.
 * Each recipe uses a dedicated {@link NamespacedKey} to avoid conflicts.
 *
 * <h3>Recipes</h3>
 * <ul>
 *   <li><b>Awakening Shard</b> — Diamond + Obsidian + Netherite Ingot → 1 shard (shaped)</li>
 *   <li><b>Nullification Shackles</b> — Netherite Scrap + Echo Shard + Chain → 1 shackle (shaped)</li>
 *   <li><b>Trade Token</b> — Diamond + Gold Ingot + Emerald → 1 token (shaped)</li>
 * </ul>
 */
public class RecipeManager {

    private final Main plugin;

    public RecipeManager(@NotNull Main plugin) {
        this.plugin = plugin;
    }

    /**
     * Register all custom crafting recipes with the server.
     * Called during {@code onEnable()} after item registration.
     */
    public void registerAll() {
        registerAwakeningShard();
        registerNullificationShackles();
        registerTradeToken();
        plugin.getLogger().info("3 custom crafting recipes registered.");
    }

    // ──────────────────────────────────────────────
    //  Awakening Shard: Diamond + Obsidian + Netherite Ingot
    //  ┌───┬───┬───┐
    //  │ D │ O │ D │
    //  │ O │ N │ O │
    //  │ D │ O │ D │
    //  └───┴───┴───┘
    //  D=Diamond, O=Obsidian, N=Netherite Ingot
    //  Yields: 1 Awakening Shard
    //  ──────────────────────────────────────────────

    private void registerAwakeningShard() {
        NamespacedKey key = new NamespacedKey(plugin, "awakening_shard");
        ItemStack result = plugin.getItemManager().createAwakeningShard();
        result.setAmount(1);

        ShapedRecipe recipe = new ShapedRecipe(key, result);
        recipe.shape(
                "DOD",
                "ONO",
                "DOD"
        );
        recipe.setIngredient('D', Material.DIAMOND);
        recipe.setIngredient('O', Material.OBSIDIAN);
        recipe.setIngredient('N', Material.NETHERITE_INGOT);

        Bukkit.addRecipe(recipe);
    }

    // ──────────────────────────────────────────────
    //  Nullification Shackles: Netherite Scrap + Echo Shard + Chain
    //  ┌───┬───┬───┐
    //  │ N │ E │ N │
    //  │ E │ C │ E │
    //  │ N │ E │ N │
    //  └───┴───┴───┘
    //  N=Netherite Scrap, E=Echo Shard, C=Chain
    //  Yields: 1 Nullification Shackle
    // ──────────────────────────────────────────────

    private void registerNullificationShackles() {
        NamespacedKey key = new NamespacedKey(plugin, "nullification_shackles");
        ItemStack result = plugin.getItemManager().createNullificationShackles();
        result.setAmount(1);

        ShapedRecipe recipe = new ShapedRecipe(key, result);
        recipe.shape(
                "NEN",
                "ECE",
                "NEN"
        );
        recipe.setIngredient('N', Material.NETHERITE_SCRAP);
        recipe.setIngredient('E', Material.ECHO_SHARD);
        recipe.setIngredient('C', Material.CHAIN);

        Bukkit.addRecipe(recipe);
    }

    // ──────────────────────────────────────────────
    //  Trade Token: Diamond + Gold Ingot + Emerald
    //  ┌───┬───┬───┐
    //  │ D │ G │ D │
    //  │ G │ E │ G │
    //  │ D │ G │ D │
    //  └───┴───┴───┘
    //  D=Diamond, G=Gold Ingot, E=Emerald
    //  Yields: 1 Trade Token
    // ──────────────────────────────────────────────

    private void registerTradeToken() {
        NamespacedKey key = new NamespacedKey(plugin, "trade_token");
        ItemStack result = plugin.getItemManager().createTradeToken();
        result.setAmount(1);

        ShapedRecipe recipe = new ShapedRecipe(key, result);
        recipe.shape(
                "DGD",
                "GEG",
                "DGD"
        );
        recipe.setIngredient('D', Material.DIAMOND);
        recipe.setIngredient('G', Material.GOLD_INGOT);
        recipe.setIngredient('E', Material.EMERALD);

        Bukkit.addRecipe(recipe);
    }

    /**
     * Remove all custom recipes (called during plugin reload).
     */
    public void removeAll() {
        Bukkit.removeRecipe(new NamespacedKey(plugin, "awakening_shard"));
        Bukkit.removeRecipe(new NamespacedKey(plugin, "nullification_shackles"));
        Bukkit.removeRecipe(new NamespacedKey(plugin, "trade_token"));
    }
}
