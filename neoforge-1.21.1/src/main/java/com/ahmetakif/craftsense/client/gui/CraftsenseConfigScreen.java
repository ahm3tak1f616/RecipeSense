package com.ahmetakif.craftsense.client.gui;

import com.ahmetakif.craftsense.CraftsenseMod;
import com.ahmetakif.craftsense.api.TeachingMode;
import com.ahmetakif.craftsense.config.CraftsenseConfig;
import com.ahmetakif.craftsense.config.CraftsenseConfigData;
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

public class CraftsenseConfigScreen extends Screen {
    private static final int MAX_PANEL_HEIGHT = 258;
    private static final int ROW_STRIDE = 22;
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

    public CraftsenseConfigScreen(Screen parentScreen) {
        super(Component.translatable("craftsense.configuration.title"));
        this.parentScreen = parentScreen;

        if (CraftsenseConfig.SPEC.isLoaded()) {
            toggles.put("enabled", CraftsenseConfig.GENERAL.enabled.get());
            teachingMode = CraftsenseConfig.GENERAL.teachingMode.get();
            numbers.put("scanIntervalSeconds", String.valueOf(CraftsenseConfig.GENERAL.scanIntervalSeconds.get()));
            toggles.put("notifyPlayers", CraftsenseConfig.GENERAL.notifyPlayers.get());
            toggles.put("debugLogging", CraftsenseConfig.GENERAL.debugLogging.get());

            numbers.put("reservedFreeSlots", String.valueOf(CraftsenseConfig.BALANCE.reservedFreeSlots.get()));
            toggles.put("protectManualRecipes", CraftsenseConfig.BALANCE.protectManualRecipes.get());
            numbers.put("maxRecipesPerScan", String.valueOf(CraftsenseConfig.BALANCE.maxRecipesPerScan.get()));
            toggles.put("respectResearch", CraftsenseConfig.BALANCE.respectResearch.get());
            toggles.put("respectBuildingLevel", CraftsenseConfig.BALANCE.respectBuildingLevel.get());
            toggles.put("allowModdedRecipes", CraftsenseConfig.FILTERS.allowModdedRecipes.get());
            toggles.put("autoPruneUnused", CraftsenseConfig.BALANCE.autoPruneUnused.get());

            toggles.put("teachCrafting", CraftsenseConfig.CRAFTERS.teachCrafting.get());
            toggles.put("teachSmelting", CraftsenseConfig.CRAFTERS.teachSmelting.get());
            toggles.put("proactiveStaples", CraftsenseConfig.CRAFTERS.proactiveStaples.get());
            lists.put("blacklistedHuts", String.join(", ", CraftsenseConfig.CRAFTERS.blacklistedHuts.get()));

            lists.put("itemWhitelist", String.join(", ", CraftsenseConfig.FILTERS.itemWhitelist.get()));
            lists.put("itemBlacklist", String.join(", ", CraftsenseConfig.FILTERS.itemBlacklist.get()));
            lists.put("modBlacklist", String.join(", ", CraftsenseConfig.FILTERS.modBlacklist.get()));
            lists.put("tagBlacklist", String.join(", ", CraftsenseConfig.FILTERS.tagBlacklist.get()));
        } else {
            CraftsenseConfigData defaults = CraftsenseConfigData.defaults();
            toggles.put("enabled", defaults.isEnabled());
            teachingMode = defaults.getTeachingMode();
            numbers.put("scanIntervalSeconds", String.valueOf(defaults.getScanIntervalSeconds()));
            toggles.put("notifyPlayers", defaults.isNotifyPlayers());
            toggles.put("debugLogging", defaults.isDebugLogging());

            numbers.put("reservedFreeSlots", String.valueOf(defaults.getReservedFreeSlots()));
            toggles.put("protectManualRecipes", defaults.isProtectManualRecipes());
            numbers.put("maxRecipesPerScan", String.valueOf(defaults.getMaxRecipesPerScan()));
            toggles.put("respectResearch", defaults.isRespectResearch());
            toggles.put("respectBuildingLevel", defaults.isRespectBuildingLevel());
            toggles.put("allowModdedRecipes", defaults.isAllowModdedRecipes());
            toggles.put("autoPruneUnused", defaults.isAutoPruneUnused());

            toggles.put("teachCrafting", defaults.isTeachCrafting());
            toggles.put("teachSmelting", defaults.isTeachSmelting());
            toggles.put("proactiveStaples", defaults.isProactiveStaples());
            lists.put("blacklistedHuts", "");
            lists.put("itemWhitelist", "");
            lists.put("itemBlacklist", "");
            lists.put("modBlacklist", "");
            lists.put("tagBlacklist", "");
        }
    }

    private static Component label(String key) {
        return Component.translatable("craftsense.configuration." + key);
    }

    private static Component tooltip(String key) {
        return Component.translatable("craftsense.configuration." + key + ".tooltip");
    }

    private static Component modeLabel(TeachingMode mode) {
        return Component.translatable("craftsense.configuration.mode." + mode.name().toLowerCase(Locale.ROOT));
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
        boolean loaded = CraftsenseConfig.SPEC.isLoaded();
        boolean remoteMultiplayer = mc.level != null && mc.getSingleplayerServer() == null;
        boolean nonOpRemote = remoteMultiplayer && (mc.player == null || !mc.player.hasPermissions(2));

        canSave = loaded && !nonOpRemote;
        if (!loaded) {
            notice = Component.translatable("craftsense.gui.settings.not_loaded");
            noticeColor = 0x882222;
        } else if (nonOpRemote) {
            notice = Component.translatable("craftsense.gui.settings.no_permission");
            noticeColor = 0x884400;
        } else if (remoteMultiplayer) {
            notice = Component.translatable("craftsense.gui.settings.remote_server");
            noticeColor = 0x664400;
        } else {
            notice = null;
            noticeColor = 0x303030;
        }

        left = Math.max(12, (width - 384) / 2);
        contentWidth = width - left * 2;
        int panelHeight = switch (category) {
            case 0 -> 214;
            case 1 -> 258;
            default -> 192;
        };
        top = Math.max(8, (height - MAX_PANEL_HEIGHT) / 2);
        bottom = top + panelHeight;

        int tabWidth = (contentWidth - (CATEGORIES.length - 1) * 6) / CATEGORIES.length;
        for (int index = 0; index < CATEGORIES.length; index++) {
            int selected = index;
            Button tab = addRenderableWidget(Button.builder(
                    Component.translatable("craftsense.gui.settings." + CATEGORIES[index]),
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
                toggle("protectManualRecipes", 1);
                number("maxRecipesPerScan", 2);
                toggle("respectResearch", 3);
                toggle("respectBuildingLevel", 4);
                toggle("allowModdedRecipes", 5);
                toggle("autoPruneUnused", 6);
            }
            case 2 -> {
                toggle("teachCrafting", 0);
                toggle("teachSmelting", 1);
                toggle("proactiveStaples", 2);
                listBox("blacklistedHuts", 3);
            }
            case 3 -> {
                listBox("itemWhitelist", 0);
                listBox("itemBlacklist", 1);
                listBox("modBlacklist", 2);
                listBox("tagBlacklist", 3);
            }
        }

        int third = (contentWidth - 12) / 3;
        Button defaultsButton = addRenderableWidget(Button.builder(Component.translatable("craftsense.gui.defaults"), button -> {
            captureInputs();
            openScreen(new ConfirmScreen(confirmed -> {
                if (confirmed) {
                    restoreDefaults();
                }
                openScreen(this);
            }, Component.translatable("craftsense.gui.settings.reset_title"),
                    Component.translatable("craftsense.gui.settings.reset_message"),
                    Component.translatable("craftsense.gui.restore_defaults.confirm"),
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
        toggles.put("enabled", CraftsenseConfig.GENERAL.enabled.getDefault());
        teachingMode = CraftsenseConfig.GENERAL.teachingMode.getDefault();
        numbers.put("scanIntervalSeconds", String.valueOf(CraftsenseConfig.GENERAL.scanIntervalSeconds.getDefault()));
        toggles.put("notifyPlayers", CraftsenseConfig.GENERAL.notifyPlayers.getDefault());
        toggles.put("debugLogging", CraftsenseConfig.GENERAL.debugLogging.getDefault());

        numbers.put("reservedFreeSlots", String.valueOf(CraftsenseConfig.BALANCE.reservedFreeSlots.getDefault()));
        toggles.put("protectManualRecipes", CraftsenseConfig.BALANCE.protectManualRecipes.getDefault());
        numbers.put("maxRecipesPerScan", String.valueOf(CraftsenseConfig.BALANCE.maxRecipesPerScan.getDefault()));
        toggles.put("respectResearch", CraftsenseConfig.BALANCE.respectResearch.getDefault());
        toggles.put("respectBuildingLevel", CraftsenseConfig.BALANCE.respectBuildingLevel.getDefault());
        toggles.put("allowModdedRecipes", CraftsenseConfig.FILTERS.allowModdedRecipes.getDefault());
        toggles.put("autoPruneUnused", CraftsenseConfig.BALANCE.autoPruneUnused.getDefault());

        toggles.put("teachCrafting", CraftsenseConfig.CRAFTERS.teachCrafting.getDefault());
        toggles.put("teachSmelting", CraftsenseConfig.CRAFTERS.teachSmelting.getDefault());
        toggles.put("proactiveStaples", CraftsenseConfig.CRAFTERS.proactiveStaples.getDefault());
        lists.put("blacklistedHuts", String.join(", ", CraftsenseConfig.CRAFTERS.blacklistedHuts.getDefault()));

        lists.put("itemWhitelist", String.join(", ", CraftsenseConfig.FILTERS.itemWhitelist.getDefault()));
        lists.put("itemBlacklist", String.join(", ", CraftsenseConfig.FILTERS.itemBlacklist.getDefault()));
        lists.put("modBlacklist", String.join(", ", CraftsenseConfig.FILTERS.modBlacklist.getDefault()));
        lists.put("tagBlacklist", String.join(", ", CraftsenseConfig.FILTERS.tagBlacklist.getDefault()));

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
        listBoxes.put(key, box);
        addRenderableWidget(box);
        box.setResponder(value -> lists.put(key, value));
    }

    private Component toggleLabel(String key) {
        return Component.translatable(toggles.get(key) ? "options.on" : "options.off");
    }

    private void toggle(String key, int row) {
        addRenderableWidget(Button.builder(toggleLabel(key), button -> {
            toggles.put(key, !toggles.get(key));
            button.setMessage(toggleLabel(key));
        }).bounds(left + contentWidth - 98, rowY(row), 64, 20)
                .tooltip(Tooltip.create(tooltip(key))).build());
    }

    private void modeCycle(int row) {
        addRenderableWidget(Button.builder(modeLabel(teachingMode), button -> {
            TeachingMode[] values = TeachingMode.values();
            teachingMode = values[(teachingMode.ordinal() + 1) % values.length];
            button.setMessage(modeLabel(teachingMode));
        }).bounds(left + contentWidth - 114, rowY(row), 110, 20)
                .tooltip(Tooltip.create(tooltip("teachingMode"))).build());
    }

    private int intValue(String key) {
        return Integer.parseInt(numbers.get(key).trim());
    }

    private boolean valid(String key) {
        try {
            int value = intValue(key);
            return switch (key) {
                case "scanIntervalSeconds" -> value >= CraftsenseConfigData.MIN_SCAN_INTERVAL_SECONDS
                        && value <= CraftsenseConfigData.MAX_SCAN_INTERVAL_SECONDS;
                case "reservedFreeSlots" -> value >= 0 && value <= CraftsenseConfigData.MAX_RESERVED_FREE_SLOTS;
                case "maxRecipesPerScan" -> value >= 1 && value <= CraftsenseConfigData.MAX_RECIPES_PER_SCAN_LIMIT;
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
                done.setTooltip(Tooltip.create(Component.translatable("craftsense.gui.settings.invalid", label(invalidKey))));
            } else {
                done.setTooltip(null);
            }
        }
    }

    private void saveAndClose() {
        captureInputs();
        validate();
        if (!CraftsenseConfig.SPEC.isLoaded() || !canSave || invalidKey != null) {
            return;
        }

        CraftsenseConfig.GENERAL.enabled.set(toggles.get("enabled"));
        CraftsenseConfig.GENERAL.teachingMode.set(teachingMode);
        CraftsenseConfig.GENERAL.scanIntervalSeconds.set(intValue("scanIntervalSeconds"));
        CraftsenseConfig.GENERAL.notifyPlayers.set(toggles.get("notifyPlayers"));
        CraftsenseConfig.GENERAL.debugLogging.set(toggles.get("debugLogging"));

        CraftsenseConfig.BALANCE.reservedFreeSlots.set(intValue("reservedFreeSlots"));
        CraftsenseConfig.BALANCE.protectManualRecipes.set(toggles.get("protectManualRecipes"));
        CraftsenseConfig.BALANCE.maxRecipesPerScan.set(intValue("maxRecipesPerScan"));
        CraftsenseConfig.BALANCE.respectResearch.set(toggles.get("respectResearch"));
        CraftsenseConfig.BALANCE.respectBuildingLevel.set(toggles.get("respectBuildingLevel"));
        CraftsenseConfig.FILTERS.allowModdedRecipes.set(toggles.get("allowModdedRecipes"));
        CraftsenseConfig.BALANCE.autoPruneUnused.set(toggles.get("autoPruneUnused"));

        CraftsenseConfig.CRAFTERS.teachCrafting.set(toggles.get("teachCrafting"));
        CraftsenseConfig.CRAFTERS.teachSmelting.set(toggles.get("teachSmelting"));
        CraftsenseConfig.CRAFTERS.proactiveStaples.set(toggles.get("proactiveStaples"));
        CraftsenseConfig.CRAFTERS.blacklistedHuts.set(parseList(lists.get("blacklistedHuts")));

        CraftsenseConfig.FILTERS.itemWhitelist.set(parseList(lists.get("itemWhitelist")));
        CraftsenseConfig.FILTERS.itemBlacklist.set(parseList(lists.get("itemBlacklist")));
        CraftsenseConfig.FILTERS.modBlacklist.set(parseList(lists.get("modBlacklist")));
        CraftsenseConfig.FILTERS.tagBlacklist.set(parseList(lists.get("tagBlacklist")));

        CraftsenseConfig.SPEC.save();
        CraftsenseMod.getService().onConfigChanged();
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
                    "reservedFreeSlots", "protectManualRecipes", "maxRecipesPerScan",
                    "respectResearch", "respectBuildingLevel", "allowModdedRecipes", "autoPruneUnused"
            };
            case 2 -> new String[]{"teachCrafting", "teachSmelting", "proactiveStaples", "blacklistedHuts"};
            default -> new String[]{"itemWhitelist", "itemBlacklist", "modBlacklist", "tagBlacklist"};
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
                graphics.drawString(font, Component.translatable("craftsense.gui.unit.seconds"),
                        box.getX() + box.getWidth() + 5, box.getY() + 6, 0x555555, false);
            }
        });
        listBoxes.forEach((key, box) -> {
            String name = label(key).getString();
            graphics.drawString(font, font.plainSubstrByWidth(name, box.getX() - left - 10), left + 3, box.getY() + 6, 0x303030, false);
        });
    }
}
