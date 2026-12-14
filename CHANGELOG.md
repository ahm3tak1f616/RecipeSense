# Changelog

## [1.0.0] — 2026-12-14

### Added

- **Dual-Loader Release (NeoForge 1.21.1 + Forge 1.20.1):** Shared-sources multi-module build (`common/`, `neoforge-1.21.1/`, `forge-1.20.1/`) supporting **Minecraft 1.21.1 (NeoForge 21.1.268+, Java 21)** and **Minecraft 1.20.1 (Forge 47.3.0+, Java 17)** with **MineColonies 1.1.0+**.
- **Demand-Driven & Proactive Teaching:** Periodic colony scanner (`RecipeSenseEngine`) supporting `DEMAND_DRIVEN`, `PROACTIVE`, and `MANUAL_ONLY` modes for both crafting-grid and smelting crafter modules (`DemandResolver`, `StapleResolver`).
- **Progression & Slot Budgeting:** Enforces per-recipe building-level requirements, University research unlocks, per-scan rate limits (`max_recipes_per_scan`), reserved manual slots (`reserved_free_slots`), and optional unused-recipe eviction (`auto_prune_unused`).
- **Manual Recipe Protection:** Tracks RecipeSense-taught recipes per hut module in `SavedData` (`TaughtRecipeTracker`, `RecipeSenseSavedData`) so `auto_prune_unused` and `/recipesense clear-auto` preserve player-taught recipes.
- **Modpack & Server Filters:** Added `allow_modded_recipes`, `item_whitelist`, `item_blacklist`, `mod_blacklist`, `tag_blacklist`, and `blacklisted_huts` controls.
- **In-Game Settings & Config:** Tabbed config screen (`General`, `Balance`, `Crafters`, `Filters`) accessible via **Mods → RecipeSense → Config**, backed by `config/recipesense-common.toml` with live `ModConfigEvent.Reloading` updates.
- **Commands:** Added `/recipesense status`, `/recipesense preview`, `/recipesense sync`, `/recipesense toggle`, `/recipesense clear-auto`, and `/recipesense reload` with colony member, Officer/`MANAGE_HUTS`, and OP level 2 permission checks.
