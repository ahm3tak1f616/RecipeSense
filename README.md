# Craftsense

![An isometric crafting table with a glowing 3x3 recipe grid teaches MineColonies crafter huts on a warm workshop island against a deep forge-umber background.](https://raw.githubusercontent.com/ahm3tak1f616/Craftsense/main/docs/assets/craftsense-banner.png)

Automatic, rule-abiding recipe teaching for MineColonies crafters: teaches open colony demand and optional hut staples on a slot budget while respecting building levels, University research, and player-taught recipes.

[![CurseForge](https://img.shields.io/badge/CurseForge-Download-F16436?style=for-the-badge&logo=curseforge&logoColor=white)](https://www.curseforge.com/minecraft/mc-mods/craftsense) [![Modrinth](https://img.shields.io/badge/Modrinth-Download-1BD96A?style=for-the-badge&logo=modrinth&logoColor=white)](https://modrinth.com/mod/craftsense) [![GitHub Releases](https://img.shields.io/badge/GitHub-Releases-24292F?style=for-the-badge&logo=github&logoColor=white)](https://github.com/ahm3tak1f616/Craftsense/releases)

[Install](#install) · [Settings](#settings) · [Commands](#commands) · [Customization](#customization) · [Compatibility](#compatibility)

|                                                                                                                                                                                                                                                                                                                             |                                                                                                                                                                                                                                                                                                                             |
| --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| <h3>📦 Demand-Driven Teaching</h3>Scans open colony requests every <strong>10 seconds</strong> by default across crafting and smelting modules (<code>DEMAND_DRIVEN</code>), optionally pre-teaches baseline hut staples (<code>PROACTIVE</code>), or waits for <code>/craftsense sync</code> (<code>MANUAL_ONLY</code>). | <h3>🛡️ Progression &amp; Slot Caps</h3>Checks each recipe's building-level requirement, University research unlocks, and per-scan rate limits (<strong>3 recipes/scan</strong> by default) so huts never learn gated or endgame recipes early.                                                                                   |
| <h3>🔒 Manual Recipe Protection</h3>Reserves free slots (<strong>2 per hut</strong> by default) for player-taught recipes and tracks Craftsense-added recipes in <code>SavedData</code> so <code>auto_prune_unused</code> and <code>/craftsense clear-auto</code> never remove manual recipes.                                   | <h3>🎛️ Modpack-Ready Filters</h3>Filter outputs by mod namespace, item ID whitelist or blacklist, item tag blacklist, or excluded hut IDs, plus a global switch for modded recipes (<code>allow_modded_recipes</code>).                                                                                                   |

## Install

Choose the jar that matches **both** your Minecraft version and loader:

| Minecraft               | Loader             | Java | MineColonies | File ending                       |
| ----------------------- | ------------------ | ---- | ------------ | --------------------------------- |
| <strong>1.21.1</strong> | NeoForge 21.1.268+ | 21   | 1.1.0+       | <code>-1.21.1-neoforge.jar</code> |
| <strong>1.20.1</strong> | Forge 47.3.0+      | 17   | 1.1.0+       | <code>-1.20.1-forge.jar</code>    |

1. Install **NeoForge 21.1.268+** (Minecraft **1.21.1**) or **Forge 47.3.0+** (Minecraft **1.20.1**) and **MineColonies 1.1.0+**.
2. Drop the matching JAR (for example, `craftsense-1.0.0-1.21.1-neoforge.jar` or `craftsense-1.0.0-1.20.1-forge.jar`) into your `mods/` folder.
3. Launch the game and open a world with an active colony.

**Playing on a multiplayer server?** Install Craftsense on the server. Players can also install it on the client to use **Mods → Craftsense → Config**; saving edits on a remote server requires OP level 2 or editing `config/craftsense-common.toml` on the server.

## Settings

Open **Mods → Craftsense → Config** in-game, or edit `config/craftsense-common.toml`:

- **General:** `enabled` (`true`), `teaching_mode` (`DEMAND_DRIVEN`, `PROACTIVE`, or `MANUAL_ONLY`), `scan_interval_seconds` (`10`, range `1`–`300`), `notify_players` (`true`), `debug_logging` (`false`).
- **Balance:** `reserved_free_slots` (`2`, range `0`–`64`), `protect_manual_recipes` (`true`), `max_recipes_per_scan` (`3`, range `1`–`64`), `respect_building_level` (`true`), `respect_research` (`true`), `auto_prune_unused` (`false`).
- **Crafters:** `teach_crafting` (`true`), `teach_smelting` (`true`), `proactive_staples` (`true`), `blacklisted_huts` (`[]`).
- **Filters:** `allow_modded_recipes` (`true`), `item_whitelist` (`[]`), `item_blacklist` (`[]`), `mod_blacklist` (`[]`), `tag_blacklist` (`[]`).

## Commands

All commands run on the server and target the colony at your position (or your owned colony):

- `/craftsense status` — Print enabled state, teaching mode, auto-taught vs. manual recipe counts, free/reserved slots, and open demand count. *(Colony member or OP level 2)*
- `/craftsense preview [hut|all]` — Dry-run the planner for the colony or a single hut type and list planned vs. skipped recipes without modifying huts. *(Colony member or OP level 2)*
- `/craftsense sync [hut|all]` — Run an immediate teaching pass for the colony or a single hut type. *(Colony Officer / `MANAGE_HUTS` or OP level 2)*
- `/craftsense toggle` — Enable or disable automatic recipe teaching. *(Colony Officer / `MANAGE_HUTS` or OP level 2)*
- `/craftsense clear-auto [hut|all]` — Remove Craftsense-tracked auto-taught recipes in the colony or one hut type while keeping manual recipes intact. *(Colony Officer / `MANAGE_HUTS` or OP level 2)*
- `/craftsense reload` — Reload `config/craftsense-common.toml` and apply updated settings immediately. *(OP level 2)*

## Customization

Modpack authors can restrict huts, disable staple pre-teaching, or filter outputs directly in `config/craftsense-common.toml`:

```toml
[crafters]
proactive_staples = true
blacklisted_huts = ["minecolonies:alchemist"]

[filters]
allow_modded_recipes = true
item_whitelist = []
item_blacklist = ["minecraft:beacon"]
mod_blacklist = ["create"]
tag_blacklist = ["#c:ingots/brass"]
```

When `item_whitelist` is non-empty, Craftsense only teaches output item IDs present in that list.

## Compatibility

| Mod | Status | Notes |
| --- | --- | --- |
| <strong>MineColonies</strong> | Required | Version <code>1.1.0+</code>; reads open colony requests, crafter modules, building levels, and University research. |
| <strong>Modded Crafter Huts</strong> | Compatible | Supports addon crafter buildings implementing MineColonies <code>ICraftingBuildingModule</code> and modded crafting/smelting recipes unless filtered out. |
| <strong>Dedicated Servers</strong> | Compatible | Colony scanning, slot tracking, and <code>SavedData</code> persistence run server-side; client config changes on remote servers require OP level 2. |
| <strong>Configured / Catalogue</strong> | Compatible | Uses standard <code>ModConfigSpec</code> / <code>ForgeConfigSpec</code> and native config screen factories. |

## Help and support

[**Report a bug**](https://github.com/ahm3tak1f616/Craftsense/issues) with your Minecraft, NeoForge/Forge, MineColonies, and Craftsense versions, reproduction steps, and a `latest.log` or `/craftsense status` output.

[GitHub](https://github.com/ahm3tak1f616) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/craftsense) · [Modrinth](https://modrinth.com/mod/craftsense) · DevStand · [Changelog](CHANGELOG.md)

**Modpacks are welcome with credit.** Mod code is licensed under the **GNU GPLv3** ([LICENSE](LICENSE)).

## Development

### Build from source

Install **JDK 17** and **JDK 21**, then run the Gradle wrapper from the repository root:

**Windows / PowerShell**

```powershell
git clone https://github.com/ahm3tak1f616/Craftsense.git
cd Craftsense
.\gradlew.bat build --console=plain
```

**Linux / macOS**

```bash
git clone https://github.com/ahm3tak1f616/Craftsense.git
cd Craftsense
./gradlew build --console=plain
```

Production JARs are output to `neoforge-1.21.1/build/libs/`, `forge-1.20.1/build/libs/`, and collected into root `build/libs/`.
