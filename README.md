# RecipeSense

![An isometric crafting table with a glowing 3x3 recipe grid teaches MineColonies crafter huts on a warm workshop island against a deep forge-umber background.](https://raw.githubusercontent.com/ahm3tak1f616/RecipeSense/main/docs/assets/recipesense-banner.png)

Let your colony teach its own crafters: huts learn from open demand, follow building levels and University research, and protect manual slots. Customize modes, slot budgets, and filters for progression-safe MineColonies recipe automation.

[![CurseForge](https://img.shields.io/badge/CurseForge-Download-F16436?style=for-the-badge&logo=curseforge&logoColor=white)](https://www.curseforge.com/minecraft/mc-mods/recipesense) [![Modrinth](https://img.shields.io/badge/Modrinth-Download-1BD96A?style=for-the-badge&logo=modrinth&logoColor=white)](https://modrinth.com/mod/recipesense) [![GitHub Releases](https://img.shields.io/badge/GitHub-Releases-24292F?style=for-the-badge&logo=github&logoColor=white)](https://github.com/ahm3tak1f616/RecipeSense/releases)

[Install](#install) · [Settings](#settings) · [Commands](#commands) · [Customization](#customization) · [Compatibility](#compatibility)

> 🏘️ **Building a living colony?** Complete the trilogy with my companion mods:
> - **AmbientColony** — positional client-side soundscapes for 52 buildings, belfry bells, and living town ambience with zero server overhead. ([CurseForge](https://www.curseforge.com/minecraft/mc-mods/ambientcolony) · [Modrinth](https://modrinth.com/mod/ambientcolony))
> - **Safepaths** — dynamic footstep trails, customizable road speed bonuses, and natural path decay with citizen permission support. ([CurseForge](https://www.curseforge.com/minecraft/mc-mods/safepaths) · [Modrinth](https://modrinth.com/mod/safepaths))

<table>
<tr>
<td width="50%" valign="top">
<h3>📦 Demand-driven teaching</h3>
Scans open colony requests every <strong>10 seconds</strong> by default across crafting and smelting huts. Keep it purely demand-driven, pre-teach baseline hut staples proactively, or switch to manual mode and run <code>/recipesense sync</code> whenever you want.
</td>
<td width="50%" valign="top">
<h3>🛡️ Progression &amp; slot caps</h3>
Checks each recipe's building-level requirement, University research unlocks, and per-scan rate limits (<strong>3 recipes per scan</strong> by default). Crafters grow alongside your colony and never learn gated or endgame recipes early.
</td>
</tr>
<tr>
<td valign="top">
<h3>🔒 Manual recipes stay safe</h3>
Reserves <strong>2 free slots per hut</strong> by default for player-taught recipes and tracks every auto-taught entry separately. Optional unused-recipe pruning and <code>/recipesense clear-auto</code> never remove recipes you taught by hand.
</td>
<td valign="top">
<h3>🎛️ Modpack-ready filters</h3>
Control exactly what crafters can learn using mod blacklists, item whitelists or blacklists, item tag blacklists, and excluded hut IDs. Includes a single switch to allow or block modded recipes across your colony.
</td>
</tr>
</table>

## Install

Choose the jar that matches **both** your Minecraft version and loader:

| Minecraft               | Loader             | Java | File ending                       | Status    |
| ----------------------- | ------------------ | ---- | --------------------------------- | --------- |
| <strong>1.21.1</strong> | NeoForge 21.1.268+ | 21   | <code>-1.21.1-neoforge.jar</code> | Available |
| <strong>1.20.1</strong> | Forge 47.3.0+      | 17   | <code>-1.20.1-forge.jar</code>    | Available |

1. Install **NeoForge 21.1.268+** (Minecraft **1.21.1**) or **Forge 47.3.0+** (Minecraft **1.20.1**) and **MineColonies 1.1.0+**.
2. Drop the matching JAR (e.g., `recipesense-1.0.0-1.21.1-neoforge.jar` or `recipesense-1.0.0-1.20.1-forge.jar`) into your `mods/` folder.
3. Launch the game and open a world with an active colony.

**Playing on a multiplayer server?** Install RecipeSense on the server. To change server settings, edit `config/recipesense-common.toml` on the server and run `/recipesense reload` (OP level 2), or pause/resume an individual colony with `/recipesense toggle`. Players can also install RecipeSense on the client to use **Mods → RecipeSense → Config** for singleplayer / local settings.

## Settings

Open **Mods → RecipeSense → Config** in-game, or edit `config/recipesense-common.toml`:

- **General:** `enabled` (`true`), `teaching_mode` (`DEMAND_DRIVEN`, `PROACTIVE`, or `MANUAL_ONLY`), `scan_interval_seconds` (`10`, range `1`–`300`), `notify_players` (`true`), `debug_logging` (`false`).
- **Balance:** `reserved_free_slots` (`2`, range `0`–`64`), `max_auto_recipes_per_hut` (`0` = unlimited, range `0`–`256`), `protect_manual_recipes` (`true`), `max_recipes_per_scan` (`3`, range `1`–`64`), `respect_building_level` (`true`), `respect_research` (`true`), `auto_prune_unused` (`false`).
- **Crafters:** `teach_crafting` (`true`), `teach_smelting` (`true`), `proactive_staples` (`true`), `min_building_level` (`1`, range `1`–`5`), `whitelisted_huts` (`[]`), `blacklisted_huts` (`[]`), `custom_staples` (`[]`).
- **Filters:** `allow_modded_recipes` (`true`), `avoid_storage_unpacking` (`true`), `item_whitelist` (`[]`), `item_blacklist` (`[]`), `mod_blacklist` (`[]`), `tag_blacklist` (`[]`), `recipe_id_blacklist` (`[]`).

## Commands

All commands run on the server and target the colony at your position (or your owned colony):

- `/recipesense status` — Print enabled state, teaching mode, auto-taught vs. manual recipe counts, free/reserved slots, and open demand count. *(Colony member or OP level 2)*
- `/recipesense preview [hut|all]` — Dry-run the planner for the colony or a single hut type and list planned recipes plus top skip reasons without modifying huts. *(Colony member or OP level 2)*
- `/recipesense sync [hut|all]` — Run an immediate teaching pass for the colony or a single hut type. *(Colony Officer / `MANAGE_HUTS` or OP level 2)*
- `/recipesense toggle` — Pause or resume automatic recipe teaching for the current colony (persisted per colony). *(Colony Officer / `MANAGE_HUTS` or OP level 2)*
- `/recipesense toggle global` — Enable or disable automatic recipe teaching globally across all colonies. *(OP level 2)*
- `/recipesense clear-auto [hut|all]` — Remove RecipeSense-tracked auto-taught recipes in the colony or one hut type while keeping manual recipes intact. *(Colony Officer / `MANAGE_HUTS` or OP level 2)*
- `/recipesense reload` — Reload `config/recipesense-common.toml` and apply updated settings immediately. *(OP level 2)*
- `/recipesense inspect <item>` — Diagnose why an item is already known, eligible, or skipped across every crafter hut in the colony. *(Colony member or OP level 2)*
- `/recipesense simulate <item|#tag> [hut]` — Simulate an open demand request (single item or choice-set tag) through the real engine and MineColonies recipe manager without waiting for citizens to request it. *(OP level 2)*

## Customization

Modpack authors can restrict huts, define custom proactive staples, or filter outputs and recipe IDs directly in `config/recipesense-common.toml`:

```toml
[crafters]
min_building_level = 1
proactive_staples = true
whitelisted_huts = []
blacklisted_huts = ["minecolonies:alchemist"]
custom_staples = ["minecolonies:sawmill=minecraft:oak_fence,minecraft:oak_gate"]

[filters]
allow_modded_recipes = true
avoid_storage_unpacking = true
item_whitelist = []
item_blacklist = ["minecraft:beacon"]
mod_blacklist = ["create"]
tag_blacklist = ["#c:ingots/brass"]
recipe_id_blacklist = []
```

RecipeSense also ships three empty-by-default **datapack item tags** so modpacks can customize behavior via KubeJS or datapacks without editing TOML:

- `#recipesense:blacklisted_outputs` — Never auto-teach these output items.
- `#recipesense:whitelisted_outputs` — When non-empty, restricts auto-teaching to listed outputs (combined with `item_whitelist`).
- `#recipesense:preferred_ingredients` — Preferred concrete ingredient picked first when a recipe accepts multiple tag alternatives.

When `item_whitelist` is non-empty, RecipeSense only teaches output item IDs present in that list.

## Compatibility

| Mod | Status | Notes |
| --- | --- | --- |
| <strong>MineColonies</strong> | Required | Version <code>1.1.0+</code>; reads open colony requests, crafter modules, building levels, and University research. |
| <strong>Modded Crafter Huts</strong> | Compatible | Supports addon crafter buildings implementing MineColonies <code>ICraftingBuildingModule</code> and modded crafting/smelting recipes unless filtered out. |
| <strong>Dedicated Servers</strong> | Compatible | Colony scanning, slot tracking, and <code>SavedData</code> persistence run server-side; clients do not need RecipeSense installed to join (<code>IGNORE_SERVER_VERSION</code>). |
| <strong>Configured / Catalogue</strong> | Compatible | Uses standard <code>ModConfigSpec</code> / <code>ForgeConfigSpec</code> and native config screen factories. |

## Help and support

**[Report a bug](https://github.com/ahm3tak1f616/RecipeSense/issues)** with your Minecraft, NeoForge/Forge, MineColonies, and RecipeSense versions, reproduction steps, and a `latest.log` or `/recipesense status` output.

[Changelog](https://github.com/ahm3tak1f616/RecipeSense/blob/main/CHANGELOG.md) · [Support development on Patreon](https://www.patreon.com/ahmetakif616)

**Modpacks are welcome with credit.** Mod code is licensed under the **GNU GPLv3** ([LICENSE](https://github.com/ahm3tak1f616/RecipeSense/blob/main/LICENSE)).

## Development

### Build from source

Install **JDK 17** and **JDK 21**, then run the Gradle wrapper from the repository root:

**Windows / PowerShell**

```powershell
git clone https://github.com/ahm3tak1f616/RecipeSense.git
cd RecipeSense
.\gradlew.bat build --console=plain
```

**Linux / macOS**

```bash
git clone https://github.com/ahm3tak1f616/RecipeSense.git
cd RecipeSense
./gradlew build --console=plain
```

Production JARs are output to `neoforge-1.21.1/build/libs/`, `forge-1.20.1/build/libs/`, and collected into root `build/libs/`.

To run the unit tests and headless MineColonies GameTests for both loaders:

```powershell
.\gradlew.bat test --console=plain
```
