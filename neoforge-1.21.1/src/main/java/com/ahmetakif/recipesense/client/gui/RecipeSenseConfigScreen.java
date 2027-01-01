package com.ahmetakif.recipesense.client.gui;

import com.ahmetakif.recipesense.RecipeSenseMod;
import com.ahmetakif.recipesense.api.TeachingMode;
import com.ahmetakif.recipesense.config.RecipeSenseConfig;
import com.ahmetakif.recipesense.config.RecipeSenseConfigData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class RecipeSenseConfigScreen extends Screen {
    private static final int MAX_PANEL_HEIGHT = 246;
    private static final int ROW_STRIDE = 21;
    private static final String[] CATEGORIES = {"general", "balance", "crafters", "filters"};

    private final Screen parentScreen;
    private final Map<String, Boolean> toggles = new LinkedHashMap<>();
    private final Map<String, String> numbers = new LinkedHashMap<>();
    private final Map<String, String> lists = new LinkedHashMap<>();
    private final Map<String, EditBox> numberBoxes = new LinkedHashMap<>();
    private final Map<String, EditBox> listBoxes = new LinkedHashMap<>();

    private TeachingMode teachingMode;
    private int category;
    private int left;
    private int top;
    private int bottom;
    private int contentWidth;
    private Button done;
    private String invalidKey;
    private boolean canSave;
    private Component notice;
    private int noticeColor;

    public RecipeSenseConfigScreen(Screen parentScreen) {
        super(Component.translatable("recipesense.configuration.title"));
        this.parentScreen = parentScreen;

        if (RecipeSenseConfig.SPEC.isLoaded()) {
            toggles.put("enabled", RecipeSenseConfig.GENERAL.enabled.get());
            teachingMode = RecipeSenseConfig.GENERAL.teachingMode.get();
            numbers.put("scanIntervalSeconds", String.valueOf(RecipeSenseConfig.GENERAL.scanIntervalSeconds.get()));
            toggles.put("notifyPlayers", RecipeSenseConfig.GENERAL.notifyPlayers.get());
            toggles.put("debugLogging", RecipeSenseConfig.GENERAL.debugLogging.get());

            numbers.put("reservedFreeSlots", String.valueOf(RecipeSenseConfig.BALANCE.reservedFreeSlots.get()));
            numbers.put("maxAutoRecipesPerHut", String.valueOf(RecipeSenseConfig.BALANCE.maxAutoRecipesPerHut.get()));
            toggles.put("protectManualRecipes", RecipeSenseConfig.BALANCE.protectManualRecipes.get());
            numbers.put("maxRecipesPerScan", String.valueOf(RecipeSenseConfig.BALANCE.maxRecipesPerScan.get()));
            toggles.put("respectResearch", RecipeSenseConfig.BALANCE.respectResearch.get());
            toggles.put("respectBuildingLevel", RecipeSenseConfig.BALANCE.respectBuildingLevel.get());
            toggles.put("allowModdedRecipes", RecipeSenseConfig.FILTERS.allowModdedRecipes.get());
            toggles.put("avoidStorageUnpacking", RecipeSenseConfig.FILTERS.avoidStorageUnpacking.get());
            toggles.put("autoPruneUnused", RecipeSenseConfig.BALANCE.autoPruneUnused.get());

            toggles.put("teachCrafting", RecipeSenseConfig.CRAFTERS.teachCrafting.get());
            toggles.put("teachSmelting", RecipeSenseConfig.CRAFTERS.teachSmelting.get());
            toggles.put("proactiveStaples", RecipeSenseConfig.CRAFTERS.proactiveStaples.get());
            numbers.put("minBuildingLevel", String.valueOf(RecipeSenseConfig.CRAFTERS.minBuildingLevel.get()));
            lists.put("whitelistedHuts", String.join(", ", RecipeSenseConfig.CRAFTERS.whitelistedHuts.get()));
            lists.put("blacklistedHuts", String.join(", ", RecipeSenseConfig.CRAFTERS.blacklistedHuts.get()));
            lists.put("customStaples", String.join(", ", RecipeSenseConfig.CRAFTERS.customStaples.get()));

            lists.put("itemWhitelist", String.join(", ", RecipeSenseConfig.FILTERS.itemWhitelist.get()));
            lists.put("itemBlacklist", String.join(", ", RecipeSenseConfig.FILTERS.itemBlacklist.get()));
            lists.put("modBlacklist", String.join(", ", RecipeSenseConfig.FILTERS.modBlacklist.get()));
            lists.put("tagBlacklist", String.join(", ", RecipeSenseConfig.FILTERS.tagBlacklist.get()));
            lists.put("recipeIdBlacklist", String.join(", ", RecipeSenseConfig.FILTERS.recipeIdBlacklist.get()));
        } else {
            RecipeSenseConfigData defaults = RecipeSenseConfigData.defaults();
            toggles.put("enabled", defaults.isEnabled());
            teachingMode = defaults.getTeachingMode();
            numbers.put("scanIntervalSeconds", String.valueOf(defaults.getScanIntervalSeconds()));
            toggles.put("notifyPlayers", defaults.isNotifyPlayers());
            toggles.put("debugLogging", defaults.isDebugLogging());

            numbers.put("reservedFreeSlots", String.valueOf(defaults.getReservedFreeSlots()));
            numbers.put("maxAutoRecipesPerHut", String.valueOf(defaults.getMaxAutoRecipesPerHut()));
            toggles.put("protectManualRecipes", defaults.isProtectManualRecipes());
            numbers.put("maxRecipesPerScan", String.valueOf(defaults.getMaxRecipesPerScan()));
            toggles.put("respectResearch", defaults.isRespectResearch());
            toggles.put("respectBuildingLevel", defaults.isRespectBuildingLevel());
            toggles.put("allowModdedRecipes", defaults.isAllowModdedRecipes());
            toggles.put("avoidStorageUnpacking", defaults.isAvoidStorageUnpacking());
            toggles.put("autoPruneUnused", defaults.isAutoPruneUnused());

            toggles.put("teachCrafting", defaults.isTeachCrafting());
            toggles.put("teachSmelting", defaults.isTeachSmelting());
            toggles.put("proactiveStaples", defaults.isProactiveStaples());
            numbers.put("minBuildingLevel", String.valueOf(defaults.getMinBuildingLevel()));
            lists.put("whitelistedHuts", "");
            lists.put("blacklistedHuts", "");
            lists.put("customStaples", "");
            lists.put("itemWhitelist", "");
            lists.put("itemBlacklist", "");
            lists.put("modBlacklist", "");
            lists.put("tagBlacklist", "");
            lists.put("recipeIdBlacklist", "");
        }
    }

    private static Component label(String key) {
        return Component.translatable("recipesense.configuration." + key);
    }

    private static Component tooltip(String key) {
        return Component.translatable("recipesense.configuration." + key + ".tooltip");
    }

    private static Component modeLabel(TeachingMode mode) {
        return Component.translatable("recipesense.configuration.mode." + mode.name().toLowerCase(Locale.ROOT));
    }

    private static List<String> parseList(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(entry -> !entry.isEmpty())
                .toList();
    }

    private void captureInputs() {
        numberBoxes.forEach((key, box) -> numbers.put(key, box.getValue()));
        listBoxes.forEach((key, box) -> lists.put(key, box.getValue()));
    }

    private void openScreen(Screen screen) {
        (minecraft != null ? minecraft : Minecraft.getInstance()).setScreen(screen);
    }

    private void rebuild() {
        captureInputs();
        numberBoxes.clear();
        listBoxes.clear();
        init(minecraft != null ? minecraft : Minecraft.getInstance(), width, height);
    }

    @Override
    protected void init() {
        captureInputs();
        numberBoxes.clear();
        listBoxes.clear();

        Minecraft mc = minecraft != null ? minecraft : Minecraft.getInstance();
        boolean loaded = RecipeSenseConfig.SPEC.isLoaded();
        boolean remoteMultiplayer = mc.level != null && mc.getSingleplayerServer() == null;
        boolean nonOpRemote = remoteMultiplayer && (mc.player == null || !mc.player.hasPermissions(2));

        canSave = loaded && !nonOpRemote;
        if (!loaded) {
            notice = Component.translatable("recipesense.gui.settings.not_loaded");
            noticeColor = 0x882222;
        } else if (nonOpRemote) {
            notice = Component.translatable("recipesense.gui.settings.no_permission");
            noticeColor = 0x884400;
        } else if (remoteMultiplayer) {
            notice = Component.translatable("recipesense.gui.settings.remote_server");
            noticeColor = 0x664400;
        } else {
            notice = null;
            noticeColor = 0x303030;
        }

        left = Math.max(12, (width - 384) / 2);
        contentWidth = width - left * 2;
        int panelHeight = switch (category) {
            case 0 -> 204;
            default -> 246;
        };
        top = Math.max(8, (height - MAX_PANEL_HEIGHT) / 2);
        bottom = top + panelHeight;

        int tabWidth = (contentWidth - (CATEGORIES.length - 1) * 6) / CATEGORIES.length;
        for (int index = 0; index < CATEGORIES.length; index++) {
            int selected = index;
            Button tab = addRenderableWidget(Button.builder(
                    Component.translatable("recipesense.gui.settings." + CATEGORIES[index]),
                    button -> {
                        category = selected;
                        rebuild();
                    }
            ).bounds(left + index * (tabWidth + 6), top + 28, tabWidth, 20).build());
            tab.active = index != category;
        }

        switch (category) {
            case 0 -> {
                toggle("enabled", 0);
                modeCycle(1);
                number("scanIntervalSeconds", 2);
                toggle("notifyPlayers", 3);
                toggle("debugLogging", 4);
            }
            case 1 -> {
                number("reservedFreeSlots", 0);
                number("maxAutoRecipesPerHut", 1);
                toggle("protectManualRecipes", 2);
                number("maxRecipesPerScan", 3);
                toggle("respectResearch", 4);
                toggle("respectBuildingLevel", 5);
                toggle("autoPruneUnused", 6);
            }
            case 2 -> {
                toggle("teachCrafting", 0);
                toggle("teachSmelting", 1);
                toggle("proactiveStaples", 2);
                number("minBuildingLevel", 3);
                listBox("whitelistedHuts", 4);
                listBox("blacklistedHuts", 5);
                listBox("customStaples", 6);
            }
            case 3 -> {
                toggle("allowModdedRecipes", 0);
                toggle("avoidStorageUnpacking", 1);
                listBox("itemWhitelist", 2);
                listBox("itemBlacklist", 3);
                listBox("modBlacklist", 4);
                listBox("tagBlacklist", 5);
                listBox("recipeIdBlacklist", 6);
            }
        }

        int third = (contentWidth - 12) / 3;
        Button defaultsButton = addRenderableWidget(Button.builder(Component.translatable("recipesense.gui.defaults"), button -> {
            captureInputs();
            openScreen(new ConfirmScreen(confirmed -> {
                if (confirmed) {
                    restoreDefaults();
                }
                openScreen(this);
            }, Component.translatable("recipesense.gui.settings.reset_title"),
                    Component.translatable("recipesense.gui.settings.reset_message"),
                    Component.translatable("recipesense.gui.restore_defaults.confirm"),
                    CommonComponents.GUI_CANCEL));
        }).bounds(left, bottom - 26, third, 20).build());
        defaultsButton.active = canSave;

        done = addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> saveAndClose())
                .bounds(left + third + 6, bottom - 26, third, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose())
                .bounds(left + (third + 6) * 2, bottom - 26, third, 20).build());

        validate();
    }

    private void restoreDefaults() {
        toggles.put("enabled", RecipeSenseConfig.GENERAL.enabled.getDefault());
        teachingMode = RecipeSenseConfig.GENERAL.teachingMode.getDefault();
        numbers.put("scanIntervalSeconds", String.valueOf(RecipeSenseConfig.GENERAL.scanIntervalSeconds.getDefault()));
        toggles.put("notifyPlayers", RecipeSenseConfig.GENERAL.notifyPlayers.getDefault());
        toggles.put("debugLogging", RecipeSenseConfig.GENERAL.debugLogging.getDefault());

        numbers.put("reservedFreeSlots", String.valueOf(RecipeSenseConfig.BALANCE.reservedFreeSlots.getDefault()));
        numbers.put("maxAutoRecipesPerHut", String.valueOf(RecipeSenseConfig.BALANCE.maxAutoRecipesPerHut.getDefault()));
        toggles.put("protectManualRecipes", RecipeSenseConfig.BALANCE.protectManualRecipes.getDefault());
        numbers.put("maxRecipesPerScan", String.valueOf(RecipeSenseConfig.BALANCE.maxRecipesPerScan.getDefault()));
        toggles.put("respectResearch", RecipeSenseConfig.BALANCE.respectResearch.getDefault());
        toggles.put("respectBuildingLevel", RecipeSenseConfig.BALANCE.respectBuildingLevel.getDefault());
        toggles.put("allowModdedRecipes", RecipeSenseConfig.FILTERS.allowModdedRecipes.getDefault());
        toggles.put("avoidStorageUnpacking", RecipeSenseConfig.FILTERS.avoidStorageUnpacking.getDefault());
        toggles.put("autoPruneUnused", RecipeSenseConfig.BALANCE.autoPruneUnused.getDefault());

        toggles.put("teachCrafting", RecipeSenseConfig.CRAFTERS.teachCrafting.getDefault());
        toggles.put("teachSmelting", RecipeSenseConfig.CRAFTERS.teachSmelting.getDefault());
        toggles.put("proactiveStaples", RecipeSenseConfig.CRAFTERS.proactiveStaples.getDefault());
        numbers.put("minBuildingLevel", String.valueOf(RecipeSenseConfig.CRAFTERS.minBuildingLevel.getDefault()));
        lists.put("whitelistedHuts", String.join(", ", RecipeSenseConfig.CRAFTERS.whitelistedHuts.getDefault()));
        lists.put("blacklistedHuts", String.join(", ", RecipeSenseConfig.CRAFTERS.blacklistedHuts.getDefault()));
        lists.put("customStaples", String.join(", ", RecipeSenseConfig.CRAFTERS.customStaples.getDefault()));

        lists.put("itemWhitelist", String.join(", ", RecipeSenseConfig.FILTERS.itemWhitelist.getDefault()));
        lists.put("itemBlacklist", String.join(", ", RecipeSenseConfig.FILTERS.itemBlacklist.getDefault()));
        lists.put("modBlacklist", String.join(", ", RecipeSenseConfig.FILTERS.modBlacklist.getDefault()));
        lists.put("tagBlacklist", String.join(", ", RecipeSenseConfig.FILTERS.tagBlacklist.getDefault()));
        lists.put("recipeIdBlacklist", String.join(", ", RecipeSenseConfig.FILTERS.recipeIdBlacklist.getDefault()));

        numberBoxes.clear();
        listBoxes.clear();
    }

    private int rowY(int row) {
        return top + 58 + row * ROW_STRIDE;
    }

    private void number(String key, int row) {
        EditBox box = new EditBox(font, left + contentWidth - 98, rowY(row), 64, 20, label(key));
        box.setMaxLength(16);
        box.setValue(numbers.get(key));
        box.setTooltip(Tooltip.create(tooltip(key)));
        box.setEditable(canSave);
        numberBoxes.put(key, box);
        addRenderableWidget(box);
        box.setResponder(value -> {
            numbers.put(key, value);
            validate();
        });
    }

    private void listBox(String key, int row) {
        EditBox box = new EditBox(font, left + contentWidth - 174, rowY(row), 170, 20, label(key));
        box.setMaxLength(1024);
        box.setValue(lists.get(key));
        box.setTooltip(Tooltip.create(tooltip(key)));
        box.setEditable(canSave);
        listBoxes.put(key, box);
        addRenderableWidget(box);
        box.setResponder(value -> lists.put(key, value));
    }

    private Component toggleLabel(String key) {
        return Component.translatable(toggles.get(key) ? "options.on" : "options.off");
    }

    private void toggle(String key, int row) {
        Button button = addRenderableWidget(Button.builder(toggleLabel(key), btn -> {
            toggles.put(key, !toggles.get(key));
            btn.setMessage(toggleLabel(key));
        }).bounds(left + contentWidth - 98, rowY(row), 64, 20)
                .tooltip(Tooltip.create(tooltip(key))).build());
        button.active = canSave;
    }

    private void modeCycle(int row) {
        Button button = addRenderableWidget(Button.builder(modeLabel(teachingMode), btn -> {
            TeachingMode[] values = TeachingMode.values();
            teachingMode = values[(teachingMode.ordinal() + 1) % values.length];
            btn.setMessage(modeLabel(teachingMode));
        }).bounds(left + contentWidth - 114, rowY(row), 110, 20)
                .tooltip(Tooltip.create(tooltip("teachingMode"))).build());
        button.active = canSave;
    }

    private int intValue(String key) {
        return Integer.parseInt(numbers.get(key).trim());
    }

    private boolean valid(String key) {
        try {
            int value = intValue(key);
            return switch (key) {
                case "scanIntervalSeconds" -> value >= RecipeSenseConfigData.MIN_SCAN_INTERVAL_SECONDS
                        && value <= RecipeSenseConfigData.MAX_SCAN_INTERVAL_SECONDS;
                case "reservedFreeSlots" -> value >= 0 && value <= RecipeSenseConfigData.MAX_RESERVED_FREE_SLOTS;
                case "maxAutoRecipesPerHut" -> value >= 0 && value <= RecipeSenseConfigData.MAX_AUTO_RECIPES_PER_HUT_LIMIT;
                case "maxRecipesPerScan" -> value >= 1 && value <= RecipeSenseConfigData.MAX_RECIPES_PER_SCAN_LIMIT;
                case "minBuildingLevel" -> value >= RecipeSenseConfigData.MIN_BUILDING_LEVEL_LIMIT
                        && value <= RecipeSenseConfigData.MAX_BUILDING_LEVEL_LIMIT;
                default -> false;
            };
        } catch (NumberFormatException ignored) {
            return false;
        }
    }

    private void validate() {
        invalidKey = null;
        for (String key : numbers.keySet()) {
            if (!valid(key)) {
                invalidKey = key;
                break;
            }
        }
        numberBoxes.forEach((key, box) -> box.setTextColor(valid(key) ? 0xE0E0E0 : 0xFF7777));
        if (done != null) {
            done.active = canSave && invalidKey == null;
            if (!canSave && notice != null) {
                done.setTooltip(Tooltip.create(notice));
            } else if (invalidKey != null) {
                done.setTooltip(Tooltip.create(Component.translatable("recipesense.gui.settings.invalid", label(invalidKey))));
            } else {
                done.setTooltip(null);
            }
        }
    }

    private void saveAndClose() {
        captureInputs();
        validate();
        if (!RecipeSenseConfig.SPEC.isLoaded() || !canSave || invalidKey != null) {
            return;
        }

        RecipeSenseConfig.GENERAL.enabled.set(toggles.get("enabled"));
        RecipeSenseConfig.GENERAL.teachingMode.set(teachingMode);
        RecipeSenseConfig.GENERAL.scanIntervalSeconds.set(intValue("scanIntervalSeconds"));
        RecipeSenseConfig.GENERAL.notifyPlayers.set(toggles.get("notifyPlayers"));
        RecipeSenseConfig.GENERAL.debugLogging.set(toggles.get("debugLogging"));

        RecipeSenseConfig.BALANCE.reservedFreeSlots.set(intValue("reservedFreeSlots"));
        RecipeSenseConfig.BALANCE.maxAutoRecipesPerHut.set(intValue("maxAutoRecipesPerHut"));
        RecipeSenseConfig.BALANCE.protectManualRecipes.set(toggles.get("protectManualRecipes"));
        RecipeSenseConfig.BALANCE.maxRecipesPerScan.set(intValue("maxRecipesPerScan"));
        RecipeSenseConfig.BALANCE.respectResearch.set(toggles.get("respectResearch"));
        RecipeSenseConfig.BALANCE.respectBuildingLevel.set(toggles.get("respectBuildingLevel"));
        RecipeSenseConfig.FILTERS.allowModdedRecipes.set(toggles.get("allowModdedRecipes"));
        RecipeSenseConfig.FILTERS.avoidStorageUnpacking.set(toggles.get("avoidStorageUnpacking"));
        RecipeSenseConfig.BALANCE.autoPruneUnused.set(toggles.get("autoPruneUnused"));

        RecipeSenseConfig.CRAFTERS.teachCrafting.set(toggles.get("teachCrafting"));
        RecipeSenseConfig.CRAFTERS.teachSmelting.set(toggles.get("teachSmelting"));
        RecipeSenseConfig.CRAFTERS.proactiveStaples.set(toggles.get("proactiveStaples"));
        RecipeSenseConfig.CRAFTERS.minBuildingLevel.set(intValue("minBuildingLevel"));
        RecipeSenseConfig.CRAFTERS.whitelistedHuts.set(parseList(lists.get("whitelistedHuts")));
        RecipeSenseConfig.CRAFTERS.blacklistedHuts.set(parseList(lists.get("blacklistedHuts")));
        RecipeSenseConfig.CRAFTERS.customStaples.set(parseList(lists.get("customStaples")));

        RecipeSenseConfig.FILTERS.itemWhitelist.set(parseList(lists.get("itemWhitelist")));
        RecipeSenseConfig.FILTERS.itemBlacklist.set(parseList(lists.get("itemBlacklist")));
        RecipeSenseConfig.FILTERS.modBlacklist.set(parseList(lists.get("modBlacklist")));
        RecipeSenseConfig.FILTERS.tagBlacklist.set(parseList(lists.get("tagBlacklist")));
        RecipeSenseConfig.FILTERS.recipeIdBlacklist.set(parseList(lists.get("recipeIdBlacklist")));

        RecipeSenseConfig.SPEC.save();
        RecipeSenseMod.getService().onConfigChanged();
        onClose();
    }

    @Override
    public void onClose() {
        openScreen(parentScreen);
    }

    @Override
    public void renderBackground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        renderPanel(graphics);
    }

    private String[] currentRowKeys() {
        return switch (category) {
            case 0 -> new String[]{"enabled", "teachingMode", "scanIntervalSeconds", "notifyPlayers", "debugLogging"};
            case 1 -> new String[]{
                    "reservedFreeSlots", "maxAutoRecipesPerHut", "protectManualRecipes", "maxRecipesPerScan",
                    "respectResearch", "respectBuildingLevel", "autoPruneUnused"
            };
            case 2 -> new String[]{
                    "teachCrafting", "teachSmelting", "proactiveStaples",
                    "minBuildingLevel", "whitelistedHuts", "blacklistedHuts", "customStaples"
            };
            default -> new String[]{
                    "allowModdedRecipes", "avoidStorageUnpacking", "itemWhitelist",
                    "itemBlacklist", "modBlacklist", "tagBlacklist", "recipeIdBlacklist"
            };
        };
    }

    private void renderPanel(GuiGraphics graphics) {
        int x = left - 10;
        int y = top;
        int w = contentWidth + 20;
        int h = bottom - top;
        graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF101010);
        graphics.fill(x, y, x + w, y + h, 0xFFC6C6C6);
        graphics.fill(x, y, x + w - 1, y + 2, 0xFFFFFFFF);
        graphics.fill(x, y, x + 2, y + h - 1, 0xFFFFFFFF);
        graphics.fill(x + 2, y + h - 2, x + w, y + h, 0xFF555555);
        graphics.fill(x + w - 2, y + 2, x + w, y + h, 0xFF555555);

        graphics.drawString(font, title, width / 2 - font.width(title) / 2, top + 10, 0x303030, false);

        String[] keys = currentRowKeys();
        for (int row = 0; row < keys.length; row++) {
            int ry = rowY(row);
            graphics.fill(left - 3, ry - 1, left + contentWidth + 3, ry + 21, row % 2 == 0 ? 0xFFB5B5B5 : 0xFFBCBCBC);
            String key = keys[row];
            if (!numberBoxes.containsKey(key) && !listBoxes.containsKey(key)) {
                int reserve = "teachingMode".equals(key) ? 122 : 110;
                String name = font.plainSubstrByWidth(label(key).getString(), contentWidth - reserve);
                graphics.drawString(font, name, left + 3, ry + 6, 0x303030, false);
            }
        }

        if (notice != null) {
            String trimmed = font.plainSubstrByWidth(notice.getString(), contentWidth);
            graphics.drawString(font, trimmed, width / 2 - font.width(trimmed) / 2, bottom - 40, noticeColor, false);
        }
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        numberBoxes.forEach((key, box) -> {
            String name = label(key).getString();
            graphics.drawString(font, font.plainSubstrByWidth(name, box.getX() - left - 10), left + 3, box.getY() + 6, 0x303030, false);
            if ("scanIntervalSeconds".equals(key)) {
                graphics.drawString(font, Component.translatable("recipesense.gui.unit.seconds"),
                        box.getX() + box.getWidth() + 5, box.getY() + 6, 0x555555, false);
            }
        });
        listBoxes.forEach((key, box) -> {
            String name = label(key).getString();
            graphics.drawString(font, font.plainSubstrByWidth(name, box.getX() - left - 10), left + 3, box.getY() + 6, 0x303030, false);
        });
    }
}
