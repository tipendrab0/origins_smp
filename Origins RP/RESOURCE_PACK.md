# Origins SMP — Resource Pack Guide

This document explains how the **Origins SMP** plugin uses `CustomModelData` to apply custom item textures and models through a Minecraft Resource Pack.

## 📦 CustomModelData Reference

| CMD   | Item                 | Vanilla Base      | Model Path                        | Texture Path                                     |
|-------|----------------------|-------------------|-----------------------------------|--------------------------------------------------|
| 10001 | Origin Core          | `minecraft:nether_star`  | `origins:item/origin_core`        | `assets/origins/textures/item/origin_core.png`   |
| 10002 | Awakening Shard      | `minecraft:amethyst_shard` | `origins:item/awakening_shard`    | `assets/origins/textures/item/awakening_shard.png` |
| 10003 | Shattered Core       | `minecraft:bedrock`      | `origins:item/shattered_core`     | `assets/origins/textures/item/shattered_core.png` |
| 10004 | Nullification Shackles | `minecraft:chain`       | `origins:item/nullification_shackles` | `assets/origins/textures/item/nullification_shackles.png` |

## 📁 Resource Pack Structure

```
Origins RP/
├── pack.mcmeta
├── RESOURCE_PACK.md                         (this file)
├── assets/
│   ├── origins/
│   │   ├── lang/
│   │   │   └── en_us.json                   (item name translations)
│   │   ├── models/
│   │   │   └── item/
│   │   │       ├── origin_core.json
│   │   │       ├── awakening_shard.json
│   │   │       ├── shattered_core.json
│   │   │       └── nullification_shackles.json
│   │   └── textures/
│   │       └── item/
│   │           ├── origin_core.png
│   │           ├── awakening_shard.png
│   │           ├── shattered_core.png       ← needs custom texture
│   │           └── nullification_shackles.png ← needs custom texture
│   └── minecraft/
│       └── models/
│           └── item/
│               ├── nether_star.json         (CMD 10001 → origins:item/origin_core)
│               ├── amethyst_shard.json      (CMD 10002 → origins:item/awakening_shard)
│               ├── bedrock.json             (CMD 10003 → origins:item/shattered_core)
│               └── chain.json               (CMD 10004 → origins:item/nullification_shackles)
```

## 🎨 How It Works

### Model Overrides

Each vanilla base item has a model JSON that uses `overrides` — a list of predicates that trigger a different model when `custom_model_data` matches. For example:

**`assets/minecraft/models/item/nether_star.json`**
```json
{
  "parent": "minecraft:item/generated",
  "textures": {
    "layer0": "minecraft:item/nether_star"
  },
  "overrides": [
    {
      "predicate": {
        "custom_model_data": 10001
      },
      "model": "origins:item/origin_core"
    }
  ]
}
```

When the plugin creates an `ItemStack` and calls `.setCustomModelData(10001)` on its `ItemMeta`, Minecraft automatically swaps the Nether Star texture for the custom `origin_core.png` texture.

### Custom Models

The referenced model files (under `assets/origins/models/item/`) can either:
- **Just change the texture** — keep `parent: "minecraft:item/generated"` and swap `layer0`
- **Use a completely custom model** — set a different `parent` and add `elements` blocks (requires Blockbench or similar)

## 🖌️ Adding Custom Textures

### Step 1: Create a Texture PNG

Place your 16×16 (or higher-res) PNG texture at:

```
assets/origins/textures/item/<your_item>.png
```

### Step 2: Create a Model JSON

**Simple item (default generated shape):**
```json
{
  "parent": "minecraft:item/generated",
  "textures": {
    "layer0": "origins:item/<your_item>"
  }
}
```

**Block-based item (like bedrock):**
```json
{
  "parent": "minecraft:block/<block_name>",
  "textures": {
    "layer0": "minecraft:block/<block_name>"
  },
  "overrides": [ ... ]
}
```

### Step 3: Register the Override

Add an override entry in the vanilla base item's model:

```json
"overrides": [
  {
    "predicate": {
      "custom_model_data": <CMD>
    },
    "model": "origins:item/<your_item>"
  }
]
```

## 🚀 Applying the Resource Pack

### Method 1: Server Resource Pack (Recommended)

1. Zip the `Origins RP/` folder into a `.zip` file
2. Upload it to a file host (e.g., Dropbox, Google Drive, or a dedicated MC pack host)
3. Get a **direct download URL** (must end in `.zip` and serve raw bytes)
4. Add to your `server.properties`:
   ```properties
   resource-pack=https://your-host.com/origins-rp.zip
   resource-pack-sha1=<sha1-hash-of-zip>
   ```
5. Optional — enforce the pack:
   ```properties
   require-resource-pack=true
   ```
   Players without the pack will be disconnected.

### Method 2: Client-Side Installation

1. Zip the `Origins RP/` folder
2. Place it in `%appdata%/.minecraft/resourcepacks/` (Windows) or `~/Library/Application Support/minecraft/resourcepacks/` (Mac)
3. Enable it in-game: Options → Resource Packs → Select the pack

## ⚠️ Important Notes

- **CMD values (10001–10004)** are reserved exclusively for the Origins plugin. Do not use these CMD values for other items in your resource pack.
- **Texture dimensions** should be powers of 2 (16×16, 32×32, etc.) for best results.
- **File names** must be lowercase, with underscores as separators (e.g., `shattered_core.png`).
- **Pack format** must match your server version. Current pack_format `34` = Minecraft 1.21.4.
- **Missing textures** will display as the purple/black checkerboard pattern. Create the appropriate `.png` files to fix this.
