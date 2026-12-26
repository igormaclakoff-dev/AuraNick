package ru.auracode.expansion.auranick;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkEffectMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * GUI-меню AuraNick: профиль игрока, редактор личного градиента, выбор цветов,
 * админ-список стилей, привязка групп LuckPerms и редактирование стилей.
 */
public final class MenuService implements Listener {
    private static final int[] OPTION_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };
    private static final int[] CATALOG_SLOTS = {
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };
    private static final String[] PRESET_COLORS = {
            "#FFFFFF", "#CBD5E1", "#94A3B8", "#64748B", "#334155", "#0F172A", "#000000",
            "#F87171", "#FB923C", "#FBBF24", "#FDE047", "#A3E635", "#4ADE80", "#34D399",
            "#22D3EE", "#38BDF8", "#60A5FA", "#818CF8", "#A78BFA", "#C084FC", "#F472B6",
            "#FB7185", "#FCA5A5", "#FDBA74", "#FCD34D", "#86EFAC", "#6EE7B7", "#93C5FD"
    };

    private final AuraNickPlugin plugin;

    public MenuService(AuraNickPlugin plugin) {
        this.plugin = plugin;
    }

    private String legacyTitle(String miniMessage) {
        return GradientRenderer.serialize(GradientRenderer.parse(miniMessage), GradientRenderer.Mode.LEGACY);
    }

    private Inventory create(AuraNickMenuHolder holder, int size, String title) {
        Inventory inv = Bukkit.createInventory(holder, size, legacyTitle(title));
        holder.setInventory(inv);
        return inv;
    }

    private boolean isBorderSlot(int slot, int size) {
        return slot < 9 || slot >= size - 9 || slot % 9 == 0 || slot % 9 == 8;
    }

    private void fillBorder(Inventory inv) {
        int size = inv.getSize();
        ItemStack pane = this.item(Material.GRAY_STAINED_GLASS_PANE, " ", List.of(), null);
        for (int i = 0; i < size; i++) {
            if (this.isBorderSlot(i, size)) {
                inv.setItem(i, pane);
            }
        }
    }

    private ItemStack item(Material material, String display, List<String> lore, Consumer<ItemMeta> customizer) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return stack;
        }
        if (display != null && !display.isBlank()) {
            meta.displayName(GradientRenderer.parse(display).decoration(TextDecoration.ITALIC, false));
        }
        if (lore != null && !lore.isEmpty()) {
            List<Component> lines = new ArrayList<>();
            for (String line : lore) {
                lines.add(GradientRenderer.parse(line).decoration(TextDecoration.ITALIC, false));
            }
            meta.lore(lines);
        }
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        if (customizer != null) {
            customizer.accept(meta);
        }
        stack.setItemMeta(meta);
        return stack;
    }

    private ItemStack colorItem(String hex, String display, List<String> lore) {
        int rgb = Integer.parseInt(hex.substring(1), 16);
        return item(Material.FIREWORK_STAR, display, lore, meta -> {
            if (meta instanceof FireworkEffectMeta firework) {
                firework.setEffect(FireworkEffect.builder().withColor(Color.fromRGB(rgb)).build());
            }
        });
    }

    private ItemStack headItem(Player owner, String display, List<String> lore) {
        return item(Material.PLAYER_HEAD, display, lore, meta -> {
            if (meta instanceof SkullMeta skull) {
                skull.setOwningPlayer(owner);
            }
        });
    }

    private int optionIndex(int slot) {
        for (int i = 0; i < OPTION_SLOTS.length; i++) {
            if (OPTION_SLOTS[i] == slot) {
                return i;
            }
        }
        return -1;
    }

    private String state(boolean value, String onText, String offText) {
        return value ? "<#4ADE80>" + onText : "<#94A3B8>" + offText;
    }

    private void click(Player player) {
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.55f, 1.25f);
    }

    private void deny(Player player) {
        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.55f, 1.0f);
    }

    private boolean canCustom(Player player) {
        return !this.plugin.getConfig().getBoolean("custom.require_permission", true)
                || this.plugin.hasPermission(player, "auranick.custom");
    }

    // ------------------------------------------------------------------ player menus

    public void openPlayerMenu(Player player) {
        AuraNickMenuHolder holder = new AuraNickMenuHolder(AuraNickMenuHolder.Kind.PLAYER);
        Inventory inv = this.create(holder, 54,
                "<#38BDF8>▪ <#E2E8F0>AuraNick <#64748B>» <#CBD5E1>профиль");
        this.fillBorder(inv);

        NickStyle effective = this.plugin.getExpansion().effectiveStyle(player);
        boolean customActive = this.plugin.getCustomGradientService().isActive(player);
        PlayerNickData data = this.plugin.getCustomGradientService().get(player);
        String display = this.plugin.getExpansion().formatFor(player, GradientRenderer.Mode.MINI_MESSAGE);
        if (display == null || display.isBlank()) {
            display = player.getName();
        }

        List<String> headLore = new ArrayList<>();
        headLore.add("");
        headLore.add("<#94A3B8>Текущий ник и активные настройки.");
        headLore.add("");
        headLore.add("<#64748B>▸ <#94A3B8>Стиль ранга: <#E2E8F0>" + effective.label());
        headLore.add("<#64748B>▸ <#94A3B8>Свой градиент: " + this.state(customActive, "включён", "выключен"));
        headLore.add("<#64748B>▸ <#94A3B8>Палитра: <#E2E8F0>" + String.join(" → ", data.colors()));
        headLore.add("<#64748B>▸ <#94A3B8>Готовых градиентов: <#E2E8F0>" + GradientCatalog.all().size());
        headLore.add("");
        headLore.add("<#4ADE80>▸ ЛКМ: <#94A3B8>Обновить профиль");
        inv.setItem(4, this.headItem(player, display, headLore));

        boolean allowed = this.canCustom(player);
        inv.setItem(20, this.colorItem("#38BDF8",
                "<#38BDF8>▪ <#E2E8F0>Каталог градиентов",
                List.of("",
                        "<#94A3B8>Готовые палитры для ника.",
                        "",
                        "<#64748B>▸ <#94A3B8>Разделов: <#E2E8F0>" + GradientCatalog.categories().size(),
                        "<#64748B>▸ <#94A3B8>Градиентов: <#E2E8F0>" + GradientCatalog.all().size(),
                        "<#64748B>▸ <#94A3B8>Просмотр: <#E2E8F0>на своём нике",
                        "",
                        "<#4ADE80>▸ ЛКМ: <#94A3B8>Открыть каталог")));

        inv.setItem(22, this.item(allowed ? Material.NAME_TAG : Material.BARRIER,
                "<#38BDF8>▪ <#E2E8F0>Свой градиент",
                allowed
                        ? List.of("",
                        "<#94A3B8>Ручная настройка цветов.",
                        "",
                        "<#64748B>▸ <#94A3B8>Цвета: <#E2E8F0>2–3 оттенка",
                        "<#64748B>▸ <#94A3B8>Стиль: <#E2E8F0>жирный и курсив",
                        "<#64748B>▸ <#94A3B8>Доступ: <#E2E8F0>открыт",
                        "",
                        "<#4ADE80>▸ ЛКМ: <#94A3B8>Настроить")
                        : List.of("",
                        "<#94A3B8>Ручная настройка цветов.",
                        "",
                        "<#64748B>▸ <#94A3B8>Доступ: <#F87171>закрыт",
                        "",
                        "<#F87171>▪ Нужно право <#E2E8F0>auranick.custom"),
                null));

        inv.setItem(24, this.item(Material.ENDER_EYE,
                "<#38BDF8>▪ <#E2E8F0>Случайный градиент",
                List.of("",
                        "<#94A3B8>Случайный готовый градиент.",
                        "",
                        "<#64748B>▸ <#94A3B8>Источник: <#E2E8F0>каталог AuraNick",
                        "<#64748B>▸ <#94A3B8>Применение: <#E2E8F0>сразу",
                        "",
                        "<#4ADE80>▸ ЛКМ: <#94A3B8>Испытать удачу"),
                null));

        inv.setItem(29, this.item(Material.CLOCK,
                "<#38BDF8>▪ <#E2E8F0>Обновить профиль",
                List.of("",
                        "<#94A3B8>Перечитать текущие настройки.",
                        "",
                        "<#4ADE80>▸ ЛКМ: <#94A3B8>Обновить"),
                null));

        inv.setItem(31, this.item(Material.BOOK,
                "<#38BDF8>▪ <#E2E8F0>Как это работает",
                List.of("",
                        "<#94A3B8>Краткая справка по плагину.",
                        "",
                        "<#64748B>▸ <#94A3B8>Каталог: <#E2E8F0>готовые палитры",
                        "<#64748B>▸ <#94A3B8>Свой градиент: <#E2E8F0>ручной редактор",
                        "<#64748B>▸ <#94A3B8>Ранги: <#E2E8F0>автоматически",
                        "",
                        "<#4ADE80>▸ ЛКМ: <#94A3B8>Прочитать подробнее"),
                null));

        inv.setItem(33, this.item(Material.BARRIER,
                "<#F87171>▪ <#E2E8F0>Сбросить градиент",
                List.of("",
                        "<#94A3B8>Выключить личный градиент.",
                        "",
                        "<#64748B>▸ <#94A3B8>Стили рангов: <#E2E8F0>сохранятся",
                        "<#64748B>▸ <#94A3B8>Цвета: <#E2E8F0>стандартные",
                        "",
                        "<#FBBF24>▸ ЛКМ: <#94A3B8>Сбросить"),
                null));

        inv.setItem(49, this.item(Material.BARRIER,
                "<#64748B>▪ <#E2E8F0>Закрыть",
                List.of(), null));
        player.openInventory(inv);
    }

    public void openGradientCatalog(Player player, String categoryId, int page) {
        String key = categoryId == null || categoryId.isBlank()
                ? GradientCatalog.ALL_ID : categoryId;
        GradientCatalog.Category category = GradientCatalog.category(key);
        if (!GradientCatalog.ALL_ID.equalsIgnoreCase(key) && category == null) {
            key = GradientCatalog.ALL_ID;
        }
        List<GradientPreset> presets = GradientCatalog.byCategory(key);
        int perPage = CATALOG_SLOTS.length;
        int pages = Math.max(1, (presets.size() + perPage - 1) / perPage);
        int safePage = Math.max(0, Math.min(page, pages - 1));

        AuraNickMenuHolder holder = new AuraNickMenuHolder(AuraNickMenuHolder.Kind.CATALOG);
        holder.category(key);
        holder.page(safePage);
        String categoryName = category == null ? "Все градиенты" : category.name();
        Inventory inv = this.create(holder, 54,
                "<#38BDF8>▪ <#E2E8F0>Каталог градиентов");
        this.fillBorder(inv);

        List<String> headerLore = new ArrayList<>();
        headerLore.add("");
        headerLore.add("<#94A3B8>Готовые палитры для ника.");
        headerLore.add("");
        headerLore.add("<#64748B>▸ <#94A3B8>Раздел: <#E2E8F0>" + categoryName);
        headerLore.add("<#64748B>▸ <#94A3B8>Страница: <#E2E8F0>" + (safePage + 1) + " / " + pages);
        headerLore.add("<#64748B>▸ <#94A3B8>В разделе: <#E2E8F0>" + presets.size());
        headerLore.add("<#64748B>▸ <#94A3B8>Всего: <#E2E8F0>" + GradientCatalog.all().size());
        headerLore.add("");
        headerLore.add("<#4ADE80>▸ ЛКМ: <#94A3B8>Выбрать градиент");
        inv.setItem(4, this.item(Material.BOOK,
                "<#38BDF8>▪ <#E2E8F0>Каталог градиентов", headerLore, null));

        List<GradientCatalog.Category> categories = GradientCatalog.categories();
        int tabSlot = 10;
        holder.slotOptions().put(tabSlot, GradientCatalog.ALL_ID);
        inv.setItem(tabSlot++, this.categoryTab("Все", GradientCatalog.all().size(),
                GradientCatalog.ALL_ID.equalsIgnoreCase(key)));
        for (int i = 0; i < categories.size() && tabSlot <= 16; i++) {
            GradientCatalog.Category tab = categories.get(i);
            holder.slotOptions().put(tabSlot, tab.id());
            inv.setItem(tabSlot++, this.categoryTab(tab.name(), tab.presets().size(),
                    tab.id().equalsIgnoreCase(key)));
        }

        PlayerNickData data = this.plugin.getCustomGradientService().get(player);
        boolean customActive = this.plugin.getCustomGradientService().isActive(player);
        int start = safePage * perPage;
        int end = Math.min(presets.size(), start + perPage);
        for (int i = start; i < end; i++) {
            GradientPreset preset = presets.get(i);
            int slot = CATALOG_SLOTS[i - start];
            holder.slotOptions().put(slot, preset.id());
            boolean active = customActive && this.matchesPreset(data, preset);
            List<String> lore = new ArrayList<>();
            lore.add("");
            lore.add("<#94A3B8>Предпросмотр ника:");
            lore.add(preset.preview(player.getName()));
            lore.add("");
            lore.add("<#64748B>▸ <#94A3B8>Палитра: <#E2E8F0>" + preset.colorPath());
            lore.add("<#64748B>▸ <#94A3B8>Стиль: <#E2E8F0>" + preset.styleNote());
            lore.add("<#64748B>▸ <#94A3B8>Категория: <#E2E8F0>" + preset.category());
            lore.add("");
            lore.add(active ? "<#4ADE80>▪ Активен сейчас" : "<#4ADE80>▸ ЛКМ: <#94A3B8>Применить");
            inv.setItem(slot, this.item(Material.PAPER,
                    "<#38BDF8>▪ <#E2E8F0>" + preset.name(), lore, null));
        }

        inv.setItem(45, this.item(Material.ARROW,
                "<#64748B>▪ <#E2E8F0>Назад",
                List.of("", "<#94A3B8>Вернуться в профиль.", "",
                        "<#4ADE80>▸ ЛКМ: <#94A3B8>Назад"), null));
        if (safePage > 0) {
            inv.setItem(48, this.item(Material.ARROW,
                    "<#38BDF8>▪ <#E2E8F0>Предыдущая",
                    List.of("", "<#64748B>▸ <#94A3B8>Страница: <#E2E8F0>" + safePage, "",
                            "<#4ADE80>▸ ЛКМ: <#94A3B8>Назад"), null));
        }
        inv.setItem(49, this.item(Material.BARRIER,
                "<#64748B>▪ <#E2E8F0>Закрыть", List.of(), null));
        if (safePage + 1 < pages) {
            inv.setItem(50, this.item(Material.ARROW,
                    "<#38BDF8>▪ <#E2E8F0>Следующая",
                    List.of("", "<#64748B>▸ <#94A3B8>Страница: <#E2E8F0>" + (safePage + 2), "",
                            "<#4ADE80>▸ ЛКМ: <#94A3B8>Вперёд"), null));
        }
        inv.setItem(53, this.item(Material.ENDER_EYE,
                "<#38BDF8>▪ <#E2E8F0>Случайный",
                List.of("", "<#94A3B8>Случайный градиент из каталога.", "",
                        "<#4ADE80>▸ ЛКМ: <#94A3B8>Применить"), null));
        player.openInventory(inv);
    }

    private ItemStack categoryTab(String name, int count, boolean selected) {
        List<String> lore = new ArrayList<>();
        lore.add("");
        lore.add("<#94A3B8>Раздел каталога.");
        lore.add("");
        lore.add("<#64748B>▸ <#94A3B8>Градиентов: <#E2E8F0>" + count);
        lore.add("");
        lore.add(selected ? "<#4ADE80>▪ Открыт" : "<#4ADE80>▸ ЛКМ: <#94A3B8>Открыть");
        String title = selected
                ? "<#4ADE80>▪ <#E2E8F0>" + name
                : "<#64748B>▪ <#94A3B8>" + name;
        return this.item(selected ? Material.BOOK : Material.PAPER, title, lore, null);
    }

    public void openCustomMenu(Player player) {
        if (!this.canCustom(player)) {
            this.plugin.message(player, "<#F87171>▪ Нужно право <#E2E8F0>auranick.custom<#F87171>.");
            this.deny(player);
            return;
        }
        AuraNickMenuHolder holder = new AuraNickMenuHolder(AuraNickMenuHolder.Kind.CUSTOM);
        Inventory inv = this.create(holder, 54,
                "<#38BDF8>▪ <#E2E8F0>Свой градиент");
        this.fillBorder(inv);

        PlayerNickData data = this.plugin.getCustomGradientService().get(player);
        NickStyle customStyle = this.plugin.getCustomGradientService().customStyle(player);
        String preview = this.plugin.getExpansion().previewFor(player, customStyle,
                GradientRenderer.Mode.MINI_MESSAGE);
        if (preview == null || preview.isBlank()) {
            preview = player.getName();
        }
        List<String> previewLore = new ArrayList<>();
        previewLore.add("");
        previewLore.add("<#94A3B8>Предпросмотр личного градиента.");
        previewLore.add("");
        previewLore.add("<#64748B>▸ <#94A3B8>Цвета: <#E2E8F0>" + String.join(" → ", data.colors()));
        previewLore.add("<#64748B>▸ <#94A3B8>Жирный: " + this.state(data.bold(), "да", "нет"));
        previewLore.add("<#64748B>▸ <#94A3B8>Курсив: " + this.state(data.italic(), "да", "нет"));
        previewLore.add("<#64748B>▸ <#94A3B8>Статус: " + this.state(data.enabled(), "включён", "выключен"));
        previewLore.add("");
        previewLore.add("<#94A3B8>Настройки ниже сохраняются сразу.");
        inv.setItem(4, this.item(Material.PAPER, preview, previewLore, null));

        inv.setItem(20, this.colorItem(data.colors().get(0),
                "<#38BDF8>▪ <#E2E8F0>Цвет 1",
                List.of("", "<#94A3B8>Первый цвет градиента.", "",
                        "<#64748B>▸ <#94A3B8>Значение: <#E2E8F0>" + data.colors().get(0), "",
                        "<#4ADE80>▸ ЛКМ: <#94A3B8>Изменить")));
        inv.setItem(22, this.colorItem(data.colors().get(1),
                "<#38BDF8>▪ <#E2E8F0>Цвет 2",
                List.of("", "<#94A3B8>Второй цвет градиента.", "",
                        "<#64748B>▸ <#94A3B8>Значение: <#E2E8F0>" + data.colors().get(1), "",
                        "<#4ADE80>▸ ЛКМ: <#94A3B8>Изменить")));
        if (data.colors().size() >= 3) {
            inv.setItem(24, this.colorItem(data.colors().get(2),
                    "<#38BDF8>▪ <#E2E8F0>Цвет 3",
                    List.of("", "<#94A3B8>Третий цвет градиента.", "",
                            "<#64748B>▸ <#94A3B8>Значение: <#E2E8F0>" + data.colors().get(2), "",
                            "<#4ADE80>▸ ЛКМ: <#94A3B8>Изменить")));
        } else {
            inv.setItem(24, this.item(Material.GRAY_DYE,
                    "<#64748B>▪ <#94A3B8>Цвет 3",
                    List.of("", "<#94A3B8>Третий цвет выключен.", "",
                            "<#64748B>▸ <#94A3B8>Статус: <#E2E8F0>не задан", "",
                            "<#4ADE80>▸ ЛКМ: <#94A3B8>Добавить"),
                    null));
        }

        inv.setItem(29, this.item(Material.NAME_TAG,
                "<#38BDF8>▪ <#E2E8F0>Жирный",
                List.of("", "<#94A3B8>Жирное начертание ника.", "",
                        "<#64748B>▸ <#94A3B8>Сейчас: " + this.state(data.bold(), "включён", "выключен"), "",
                        "<#4ADE80>▸ ЛКМ: <#94A3B8>Переключить"),
                null));
        inv.setItem(31, this.item(Material.WRITABLE_BOOK,
                "<#38BDF8>▪ <#E2E8F0>Курсив",
                List.of("", "<#94A3B8>Наклонное начертание ника.", "",
                        "<#64748B>▸ <#94A3B8>Сейчас: " + this.state(data.italic(), "включён", "выключен"), "",
                        "<#4ADE80>▸ ЛКМ: <#94A3B8>Переключить"),
                null));
        inv.setItem(33, this.item(data.enabled() ? Material.LIME_DYE : Material.GRAY_DYE,
                "<#38BDF8>▪ <#E2E8F0>Использовать градиент",
                List.of("", "<#94A3B8>Личный градиент перекрывает стиль ранга.", "",
                        "<#64748B>▸ <#94A3B8>Статус: " + this.state(data.enabled(), "включён", "выключен"), "",
                        "<#4ADE80>▸ ЛКМ: <#94A3B8>Переключить"),
                null));

        inv.setItem(45, this.item(Material.ARROW,
                "<#64748B>▪ <#E2E8F0>Назад",
                List.of("", "<#94A3B8>Вернуться в профиль.", "",
                        "<#4ADE80>▸ ЛКМ: <#94A3B8>Назад"), null));
        inv.setItem(49, this.item(Material.BARRIER,
                "<#64748B>▪ <#E2E8F0>Закрыть", List.of(), null));
        inv.setItem(50, this.item(Material.GRAY_DYE,
                "<#F87171>▪ <#E2E8F0>Сбросить настройки",
                List.of("", "<#94A3B8>Стандартные цвета без оформления.", "",
                        "<#64748B>▸ <#94A3B8>Стили рангов: <#E2E8F0>сохранятся", "",
                        "<#FBBF24>▸ ЛКМ: <#94A3B8>Сбросить"), null));
        player.openInventory(inv);
    }

    public void openColorPicker(Player player, int colorIndex) {
        if (!this.canCustom(player)) {
            this.deny(player);
            return;
        }
        AuraNickMenuHolder holder = new AuraNickMenuHolder(
                AuraNickMenuHolder.Kind.COLOR_PICKER, null, colorIndex);
        Inventory inv = this.create(holder, 54,
                "<#38BDF8>▪ <#E2E8F0>Выбор цвета <#64748B>» <#CBD5E1>цвет " + (colorIndex + 1));
        this.fillBorder(inv);
        PlayerNickData data = this.plugin.getCustomGradientService().get(player);
        String current = colorIndex < data.colors().size() ? data.colors().get(colorIndex) : null;

        for (int i = 0; i < PRESET_COLORS.length && i < OPTION_SLOTS.length; i++) {
            String hex = PRESET_COLORS[i];
            boolean selected = current != null && current.equalsIgnoreCase(hex);
            List<String> lore = new ArrayList<>();
            lore.add("");
            lore.add("<#94A3B8>Готовый цвет для градиента.");
            lore.add("");
            lore.add("<#64748B>▸ <#94A3B8>Значение: <#E2E8F0>" + hex);
            lore.add("");
            lore.add(selected ? "<#4ADE80>▪ Выбран сейчас" : "<#4ADE80>▸ ЛКМ: <#94A3B8>Выбрать");
            inv.setItem(OPTION_SLOTS[i], this.colorItem(hex,
                    (selected ? "<#4ADE80>▪ <#E2E8F0>" : "<#38BDF8>▪ <#E2E8F0>") + hex, lore));
        }

        inv.setItem(45, this.item(Material.ARROW,
                "<#64748B>▪ <#E2E8F0>Назад",
                List.of("", "<#94A3B8>К настройкам градиента.", "",
                        "<#4ADE80>▸ ЛКМ: <#94A3B8>Назад"), null));
        inv.setItem(49, this.item(Material.BARRIER,
                "<#64748B>▪ <#E2E8F0>Закрыть", List.of(), null));
        if (colorIndex == 2 && data.colors().size() >= 3) {
            inv.setItem(50, this.item(Material.GRAY_DYE,
                    "<#F87171>▪ <#E2E8F0>Убрать третий цвет",
                    List.of("", "<#94A3B8>Останется двухцветный градиент.", "",
                            "<#FBBF24>▸ ЛКМ: <#94A3B8>Убрать"), null));
        }
        inv.setItem(53, this.item(Material.BOOK,
                "<#38BDF8>▪ <#E2E8F0>Ввести HEX",
                List.of("", "<#94A3B8>Ручной ввод цвета в чат.", "",
                        "<#64748B>▸ <#94A3B8>Формат: <#E2E8F0>#RRGGBB",
                        "<#64748B>▸ <#94A3B8>Или: <#E2E8F0>RRGGBB", "",
                        "<#4ADE80>▸ ЛКМ: <#94A3B8>Ввести в чат"),
                null));
        player.openInventory(inv);
    }

    public void openStylesMenu(Player player) {
        AuraNickMenuHolder holder = new AuraNickMenuHolder(AuraNickMenuHolder.Kind.STYLES);
        Inventory inv = this.create(holder, 54,
                "<gradient:#38BDF8:#818CF8><b>Мои стили</b></gradient>");
        this.fillBorder(inv);
        List<NickStyle> styles = this.plugin.styles();
        NickStyle current = this.plugin.getExpansion().baseStyle(player);
        boolean customActive = this.plugin.getCustomGradientService().isActive(player);

        for (int i = 0; i < styles.size() && i < OPTION_SLOTS.length; i++) {
            NickStyle style = styles.get(i);
            boolean unlocked = NickStyleRegistry.isUnlocked(player, style,
                    this.plugin::hasPermission, this.plugin.getGroupBridge()::inGroup);
            String preview = this.plugin.getExpansion().previewFor(player, style,
                    GradientRenderer.Mode.MINI_MESSAGE);
            if (preview == null || preview.isBlank()) {
                preview = style.label();
            }
            List<String> lore = new ArrayList<>();
            lore.add("<#94A3B8>ID: <#CBD5E1>" + style.id() + " <#64748B>· вес " + style.weight());
            if (!style.groups().isEmpty()) {
                lore.add("<#94A3B8>Группа LuckPerms: <#38BDF8>" + style.groupPath());
            }
            if (!style.permissions().isEmpty()) {
                lore.add("<#94A3B8>Право: <#FBBF24>" + String.join(" | ", style.permissions()));
            }
            lore.add(unlocked ? "<#4ADE80>✓ Доступен" : "<#F87171>✖ Закрыт");
            if (!customActive && style.id().equalsIgnoreCase(current.id())) {
                lore.add("<#FBBF24>Активный стиль");
            }
            inv.setItem(OPTION_SLOTS[i], this.item(unlocked ? Material.PAPER : Material.GRAY_DYE,
                    preview, lore, null));
        }
        inv.setItem(45, this.item(Material.ARROW, "<#CBD5E1>Назад", List.of(), null));
        player.openInventory(inv);
    }

    // ------------------------------------------------------------------ admin menus

    public void openAdminMenu(Player player) {
        AuraNickMenuHolder holder = new AuraNickMenuHolder(AuraNickMenuHolder.Kind.ADMIN);
        Inventory inv = this.create(holder, 27,
                "<gradient:#FBBF24:#FB923C><b>AuraNick</b></gradient> <#64748B>— админ-меню");
        this.fillBorder(inv);

        List<String> info = new ArrayList<>();
        info.add("<#94A3B8>Версия: <#CBD5E1>" + AuraNickExpansion.VERSION);
        info.add("<#94A3B8>PlaceholderAPI: " + this.state(
                Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null, "да", "нет"));
        info.add("<#94A3B8>LuckPerms: " + this.state(
                this.plugin.getGroupBridge().available(), "подключён", "не найден"));
        info.add("<#94A3B8>Стилей: <#CBD5E1>" + this.plugin.styles().size());
        inv.setItem(4, this.headItem(player, "<#FBBF24><b>AuraNick Admin</b></#FBBF24>", info));

        inv.setItem(10, this.item(Material.CHEST,
                "<#FBBF24><b>Стили</b></#FBBF24>",
                List.of("<#94A3B8>Всего стилей: <#CBD5E1>" + this.plugin.styles().size(),
                        "<#64748B>Привязка групп LuckPerms, права, вес, формат.",
                        "<#FBBF24>Нажмите для списка."),
                null));
        inv.setItem(12, this.item(Material.NAME_TAG,
                "<#38BDF8><b>Группы LuckPerms</b></#38BDF8>",
                List.of("<#94A3B8>LuckPerms: " + this.state(
                                this.plugin.getGroupBridge().available(), "подключён", "не найден"),
                        "<#94A3B8>Загружено групп: <#CBD5E1>"
                                + this.plugin.getGroupBridge().loadedGroups().size(),
                        "<#64748B>Нажмите, чтобы привязать или создать стиль для группы."),
                null));
        inv.setItem(14, this.item(Material.CLOCK,
                "<#4ADE80><b>Перезагрузить конфиг</b></#4ADE80>",
                List.of("<#94A3B8>Перечитать config.yml и сбросить кэш."), null));
        inv.setItem(22, this.item(Material.ARROW, "<#F87171>Закрыть", List.of(), null));
        player.openInventory(inv);
    }

    public void openAdminStyles(Player player) {
        AuraNickMenuHolder holder = new AuraNickMenuHolder(AuraNickMenuHolder.Kind.ADMIN_STYLES);
        Inventory inv = this.create(holder, 54,
                "<gradient:#FBBF24:#FB923C><b>Стили AuraNick</b></gradient>");
        this.fillBorder(inv);
        List<NickStyle> styles = this.plugin.styles();
        for (int i = 0; i < styles.size() && i < OPTION_SLOTS.length; i++) {
            NickStyle style = styles.get(i);
            List<String> lore = new ArrayList<>();
            lore.add("<#94A3B8>ID: <#CBD5E1>" + style.id());
            lore.add("<#94A3B8>Группа LuckPerms: <#38BDF8>" + style.groupPath());
            lore.add("<#94A3B8>Права: <#FBBF24>"
                    + (style.permissions().isEmpty() ? "нет" : String.join(" | ", style.permissions())));
            lore.add("<#94A3B8>Вес: <#CBD5E1>" + style.weight());
            lore.add("<#94A3B8>Формат: <#CBD5E1>" + this.shortText(style.format(), 42));
            lore.add("<#FBBF24>Нажмите, чтобы открыть редактор.");
            String preview = this.plugin.getExpansion().previewFor(player, style,
                    GradientRenderer.Mode.MINI_MESSAGE);
            inv.setItem(OPTION_SLOTS[i], this.item(Material.PAPER,
                    (preview == null || preview.isBlank() ? style.label() : preview), lore, null));
        }
        inv.setItem(45, this.item(Material.ARROW, "<#CBD5E1>Назад", List.of(), null));
        inv.setItem(53, this.item(Material.NETHER_STAR,
                "<#4ADE80><b>Новый стиль</b></#4ADE80>",
                List.of("<#94A3B8>Создать стиль с нуля через чат.",
                        "<#64748B>ID: латиница, цифры, _ или -."), null));
        player.openInventory(inv);
    }

    public void openStyleEditor(Player player, String styleId) {
        NickStyle style = this.plugin.findStyle(styleId);
        if (style == null) {
            this.openAdminStyles(player);
            return;
        }
        AuraNickMenuHolder holder = new AuraNickMenuHolder(
                AuraNickMenuHolder.Kind.STYLE_EDITOR, style.id(), -1);
        Inventory inv = this.create(holder, 27,
                "<gradient:#FBBF24:#FB923C><b>Стиль</b></gradient> <#64748B>— " + style.id());
        this.fillBorder(inv);

        String preview = this.plugin.getExpansion().previewFor(player, style,
                GradientRenderer.Mode.MINI_MESSAGE);
        if (preview == null || preview.isBlank()) {
            preview = style.label();
        }
        List<String> info = new ArrayList<>();
        info.add("<#94A3B8>ID: <#CBD5E1>" + style.id());
        info.add("<#94A3B8>Название: <#CBD5E1>" + style.label());
        info.add("<#94A3B8>Группа LuckPerms: <#38BDF8>" + style.groupPath());
        info.add("<#94A3B8>Вес: <#CBD5E1>" + style.weight());
        info.add("<#94A3B8>Цвета: <#CBD5E1>" + style.colorPath());
        inv.setItem(4, this.item(Material.PAPER, preview, info, null));

        inv.setItem(10, this.item(Material.NAME_TAG,
                "<#38BDF8><b>Группа LuckPerms</b></#38BDF8>",
                List.of("<#94A3B8>Сейчас: <#CBD5E1>" + style.groupPath(),
                        "<#64748B>Игроки этой группы получат стиль.",
                        "<#FBBF24>Нажмите, чтобы выбрать группу."),
                null));
        inv.setItem(11, this.item(Material.PAPER,
                "<#FBBF24><b>Право доступа</b></#FBBF24>",
                List.of("<#94A3B8>Сейчас: <#CBD5E1>"
                                + (style.permissions().isEmpty() ? "нет" : String.join(" | ", style.permissions())),
                        "<#64748B>Можно несколько через |.",
                        "<#FBBF24>Нажмите, чтобы изменить в чате."),
                null));
        inv.setItem(12, this.item(Material.CLOCK,
                "<#4ADE80><b>Вес стиля</b></#4ADE80>",
                List.of("<#94A3B8>Сейчас: <#CBD5E1>" + style.weight(),
                        "<#64748B>Больший вес побеждает.",
                        "<#FBBF24>Нажмите, чтобы изменить в чате."),
                null));
        inv.setItem(13, this.item(Material.WRITABLE_BOOK,
                "<#38BDF8><b>Формат MiniMessage</b></#38BDF8>",
                List.of("<#94A3B8>Сейчас: <#CBD5E1>" + this.shortText(style.format(), 40),
                        "<#64748B>Обязательно содержит %player_name%.",
                        "<#FBBF24>Нажмите, чтобы изменить в чате."),
                null));
        inv.setItem(15, this.item(Material.NAME_TAG,
                "<#A78BFA><b>Название стиля</b></#A78BFA>",
                List.of("<#94A3B8>Сейчас: <#CBD5E1>" + style.label(),
                        "<#FBBF24>Нажмите, чтобы изменить в чате."),
                null));
        inv.setItem(16, style.groups().isEmpty()
                ? this.item(Material.GRAY_STAINED_GLASS_PANE, " ", List.of(), null)
                : this.item(Material.BARRIER,
                "<#F87171><b>Очистить привязку группы</b></#F87171>",
                List.of("<#94A3B8>Стиль перестанет выдаваться по группе LuckPerms."), null));
        inv.setItem(22, this.item(Material.ARROW, "<#CBD5E1>К списку стилей", List.of(), null));
        inv.setItem(26, this.item(Material.ARROW, "<#CBD5E1>В админ-меню", List.of(), null));
        player.openInventory(inv);
    }

    public void openGroupSelector(Player player, String styleId) {
        NickStyle style = this.plugin.findStyle(styleId);
        if (style == null) {
            this.openAdminStyles(player);
            return;
        }
        AuraNickMenuHolder holder = new AuraNickMenuHolder(
                AuraNickMenuHolder.Kind.GROUP_SELECTOR, style.id(), -1);
        Inventory inv = this.create(holder, 54,
                "<gradient:#38BDF8:#818CF8><b>Группа LuckPerms</b></gradient> <#64748B>— "
                        + style.id());
        this.fillBorder(inv);
        List<String> groups = this.plugin.getGroupBridge().loadedGroups();
        for (int i = 0; i < groups.size() && i < OPTION_SLOTS.length; i++) {
            String group = groups.get(i);
            boolean bound = style.groups().stream().anyMatch(g -> g.equalsIgnoreCase(group));
            holder.slotOptions().put(OPTION_SLOTS[i], group);
            List<String> lore = new ArrayList<>();
            lore.add("<#94A3B8>Стиль: <#CBD5E1>" + style.label() + " (" + style.id() + ")");
            lore.add(bound ? "<#4ADE80>✓ Уже привязана" : "<#FBBF24>Нажмите, чтобы привязать.");
            inv.setItem(OPTION_SLOTS[i], this.item(Material.NAME_TAG,
                    "<#38BDF8><b>" + group + "</b></#38BDF8>", lore, null));
        }
        if (groups.isEmpty()) {
            inv.setItem(22, this.item(Material.PAPER,
                    "<#F87171><b>Группы LuckPerms не найдены</b></#F87171>",
                    List.of("<#94A3B8>Установите LuckPerms и создайте группы.",
                            "<#64748B>Также можно задать luckperms_group в config.yml."), null));
        }
        inv.setItem(49, this.item(Material.BARRIER,
                "<#F87171><b>Без группы</b></#F87171>",
                List.of("<#94A3B8>Снять привязку группы со стиля."), null));
        inv.setItem(45, this.item(Material.ARROW, "<#CBD5E1>Назад к стилю", List.of(), null));
        player.openInventory(inv);
    }

    public void openGroupOverview(Player player) {
        AuraNickMenuHolder holder = new AuraNickMenuHolder(AuraNickMenuHolder.Kind.GROUP_OVERVIEW);
        Inventory inv = this.create(holder, 54,
                "<gradient:#38BDF8:#818CF8><b>Группы LuckPerms</b></gradient>");
        this.fillBorder(inv);
        List<String> groups = this.plugin.getGroupBridge().loadedGroups();
        List<NickStyle> styles = this.plugin.styles();
        for (int i = 0; i < groups.size() && i < OPTION_SLOTS.length; i++) {
            String group = groups.get(i);
            NickStyle bound = NickStyleRegistry.findByGroup(styles, group);
            holder.slotOptions().put(OPTION_SLOTS[i], group);
            List<String> lore = new ArrayList<>();
            lore.add("<#94A3B8>Группа: <#38BDF8>" + group);
            if (bound != null) {
                lore.add("<#94A3B8>Стиль: <#4ADE80>" + bound.label() + " <#64748B>(" + bound.id() + ")");
                lore.add("<#FBBF24>Нажмите, чтобы открыть редактор стиля.");
            } else {
                lore.add("<#94A3B8>Стиль: <#F87171>не привязан");
                lore.add("<#FBBF24>Нажмите, чтобы создать стиль для группы.");
            }
            inv.setItem(OPTION_SLOTS[i], this.item(bound != null ? Material.PAPER : Material.NAME_TAG,
                    "<#38BDF8><b>" + group + "</b></#38BDF8>", lore, null));
        }
        if (groups.isEmpty()) {
            inv.setItem(22, this.item(Material.PAPER,
                    "<#F87171><b>Список групп пуст</b></#F87171>",
                    List.of("<#94A3B8>Проверьте, что LuckPerms установлен и группы созданы.",
                            "<#64748B>Можно привязать группу вручную в config.yml."), null));
        }
        inv.setItem(45, this.item(Material.ARROW, "<#CBD5E1>Назад", List.of(), null));
        inv.setItem(53, this.item(Material.CLOCK, "<#4ADE80>Обновить список групп", List.of(), null));
        player.openInventory(inv);
    }

    private String shortText(String text, int max) {
        if (text == null) {
            return "";
        }
        String safe = text.replace("\n", " ");
        return safe.length() <= max ? safe : safe.substring(0, max - 1) + "…";
    }

    // ------------------------------------------------------------------ click routing

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof AuraNickMenuHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() == null
                || !event.getClickedInventory().equals(event.getView().getTopInventory())) {
            return;
        }
        int slot = event.getRawSlot();
        switch (holder.kind()) {
            case PLAYER -> this.clickPlayer(player, slot);
            case CUSTOM -> this.clickCustom(player, slot);
            case COLOR_PICKER -> this.clickColorPicker(player, holder, slot);
            case CATALOG -> this.clickCatalog(player, holder, slot);
            case STYLES -> this.clickStyles(player, slot);
            case ADMIN -> this.clickAdmin(player, slot);
            case ADMIN_STYLES -> this.clickAdminStyles(player, slot);
            case STYLE_EDITOR -> this.clickStyleEditor(player, holder, slot);
            case GROUP_SELECTOR -> this.clickGroupSelector(player, holder, slot);
            case GROUP_OVERVIEW -> this.clickGroupOverview(player, holder, slot);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof AuraNickMenuHolder) {
            event.setCancelled(true);
        }
    }

    private void clickPlayer(Player player, int slot) {
        if (slot == 4 || slot == 29) {
            this.click(player);
            this.openPlayerMenu(player);
        } else if (slot == 20) {
            this.click(player);
            this.openGradientCatalog(player, GradientCatalog.ALL_ID, 0);
        } else if (slot == 22) {
            if (!this.canCustom(player)) {
                this.plugin.message(player, "<#F87171>▪ Нужно право <#E2E8F0>auranick.custom<#F87171>.");
                this.deny(player);
                return;
            }
            this.click(player);
            this.openCustomMenu(player);
        } else if (slot == 24) {
            this.click(player);
            this.applyRandomPreset(player, false, null, 0);
        } else if (slot == 31) {
            this.click(player);
            this.sendHelp(player);
        } else if (slot == 33) {
            this.plugin.getCustomGradientService().reset(player);
            this.plugin.message(player, "<#4ADE80>▪ Личный градиент сброшен и выключен.");
            this.click(player);
            this.openPlayerMenu(player);
        } else if (slot == 49) {
            this.click(player);
            player.closeInventory();
        }
    }

    private void clickCatalog(Player player, AuraNickMenuHolder holder, int slot) {
        String tabCategory = holder.slotOptions().get(slot);
        if (slot >= 10 && slot <= 16 && tabCategory != null) {
            this.click(player);
            this.openGradientCatalog(player, tabCategory, 0);
            return;
        }
        if (slot == 53) {
            this.click(player);
            this.applyRandomPreset(player, true, holder.category(), holder.page());
            return;
        }
        if (slot == 45) {
            this.click(player);
            this.openPlayerMenu(player);
            return;
        }
        if (slot == 48) {
            this.click(player);
            this.openGradientCatalog(player, holder.category(), Math.max(0, holder.page() - 1));
            return;
        }
        if (slot == 50) {
            this.click(player);
            this.openGradientCatalog(player, holder.category(), holder.page() + 1);
            return;
        }
        if (slot == 49) {
            this.click(player);
            player.closeInventory();
            return;
        }
        String presetId = holder.slotOptions().get(slot);
        if (presetId == null) {
            return;
        }
        GradientPreset preset = GradientCatalog.byId(presetId);
        if (preset == null) {
            return;
        }
        if (!this.canCustom(player)) {
            this.plugin.message(player, "<#F87171>▪ Нужно право <#E2E8F0>auranick.custom<#F87171>.");
            this.deny(player);
            return;
        }
        this.plugin.getCustomGradientService().applyPreset(player, preset);
        this.plugin.message(player, "<#4ADE80>▪ Градиент <#E2E8F0>" + preset.name()
                + " <#4ADE80>применён и включён.");
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.65f, 1.5f);
        this.openGradientCatalog(player, holder.category(), holder.page());
    }

    private void applyRandomPreset(Player player, boolean reopenCatalog, String category, int page) {
        if (!this.canCustom(player)) {
            this.plugin.message(player, "<#F87171>Нужно право <#FBBF24>auranick.custom<#F87171>.");
            this.deny(player);
            return;
        }
        GradientPreset preset = GradientCatalog.random();
        if (preset == null) {
            return;
        }
        this.plugin.getCustomGradientService().applyPreset(player, preset);
        this.plugin.message(player, "<#4ADE80>▪ Случайный градиент <#E2E8F0>" + preset.name()
                + " <#4ADE80>применён и включён.");
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.65f, 1.5f);
        if (reopenCatalog) {
            this.openGradientCatalog(player, category, page);
        } else {
            this.openPlayerMenu(player);
        }
    }

    private void sendHelp(Player player) {
        this.plugin.message(player, "<#38BDF8>▪ <#E2E8F0>AuraNick <#64748B>» <#94A3B8>справка");
        this.plugin.message(player, "<#64748B>▸ <#CBD5E1>Каталог градиентов: <#E2E8F0>"
                + GradientCatalog.all().size() + " готовых палитр <#64748B>в "
                + GradientCatalog.categories().size() + " категориях");
        this.plugin.message(player, "<#64748B>▸ <#CBD5E1>Свой градиент: <#E2E8F0>2–3 цвета, жирный и курсив");
        this.plugin.message(player, "<#64748B>▸ <#CBD5E1>Случайный градиент: <#E2E8F0>быстрый выбор из каталога");
        this.plugin.message(player, "<#64748B>▸ <#CBD5E1>Стили рангов: <#E2E8F0>выдаются правами или группами LuckPerms");
    }

    private boolean matchesPreset(PlayerNickData data, GradientPreset preset) {
        if (data == null || preset == null) {
            return false;
        }
        List<String> colors = new ArrayList<>();
        int limit = this.plugin.getCustomGradientService().maxColors();
        for (String raw : preset.colors()) {
            String hex = NickStyleRegistry.normalizeHex(raw);
            if (hex != null && !colors.contains(hex)) {
                colors.add(hex);
                if (colors.size() >= limit) {
                    break;
                }
            }
        }
        if (colors.size() == 1) {
            colors.add(colors.get(0));
        }
        return data.colors().equals(colors)
                && data.bold() == preset.bold()
                && data.italic() == preset.italic();
    }

    private void clickCustom(Player player, int slot) {
        if (slot == 20) {
            this.click(player);
            this.openColorPicker(player, 0);
        } else if (slot == 22) {
            this.click(player);
            this.openColorPicker(player, 1);
        } else if (slot == 24) {
            this.click(player);
            this.openColorPicker(player, 2);
        } else if (slot == 29) {
            this.plugin.getCustomGradientService().toggleBold(player);
            this.click(player);
            this.openCustomMenu(player);
        } else if (slot == 31) {
            this.plugin.getCustomGradientService().toggleItalic(player);
            this.click(player);
            this.openCustomMenu(player);
        } else if (slot == 33) {
            if (!this.canCustom(player)) {
                this.deny(player);
                return;
            }
            PlayerNickData data = this.plugin.getCustomGradientService().get(player);
            this.plugin.getCustomGradientService().setEnabled(player, !data.enabled());
            this.click(player);
            this.openCustomMenu(player);
        } else if (slot == 50) {
            this.plugin.getCustomGradientService().reset(player);
            this.plugin.message(player, "<#4ADE80>▪ Настройки личного градиента сброшены.");
            this.click(player);
            this.openCustomMenu(player);
        } else if (slot == 45) {
            this.click(player);
            this.openPlayerMenu(player);
        } else if (slot == 49) {
            this.click(player);
            player.closeInventory();
        }
    }

    private void clickColorPicker(Player player, AuraNickMenuHolder holder, int slot) {
        int idx = this.optionIndex(slot);
        if (idx >= 0 && idx < PRESET_COLORS.length) {
            this.plugin.getCustomGradientService().setColor(player, holder.colorIndex(), PRESET_COLORS[idx]);
            this.plugin.message(player, "<#4ADE80>▪ Цвет <#E2E8F0>" + PRESET_COLORS[idx] + " <#4ADE80>применён.");
            this.click(player);
            this.openCustomMenu(player);
            return;
        }
        if (slot == 45) {
            this.click(player);
            this.openCustomMenu(player);
            return;
        }
        if (slot == 49) {
            this.click(player);
            player.closeInventory();
            return;
        }
        if (slot == 50 && holder.colorIndex() == 2) {
            this.plugin.getCustomGradientService().clearThirdColor(player);
            this.plugin.message(player, "<#4ADE80>▪ Третий цвет убран.");
            this.click(player);
            this.openCustomMenu(player);
            return;
        }
        if (slot == 53) {
            int colorIndex = holder.colorIndex();
            player.closeInventory();
            this.plugin.getChatInput().request(player,
                    "Введите HEX-цвет для позиции " + (colorIndex + 1) + ":",
                    input -> {
                        if (input == null) {
                            this.openCustomMenu(player);
                            return;
                        }
                        String hex = NickStyleRegistry.normalizeHex(input);
                        if (hex == null) {
                            this.plugin.message(player,
                                    "<#F87171>▪ Неверный HEX-цвет. Нужен формат <#E2E8F0>#RRGGBB<#F87171>.");
                            this.openColorPicker(player, colorIndex);
                            return;
                        }
                        this.plugin.getCustomGradientService().setColor(player, colorIndex, hex);
                        this.plugin.message(player, "<#4ADE80>▪ Цвет применён: <#E2E8F0>" + hex);
                        this.openCustomMenu(player);
                    });
        }
    }

    private void clickStyles(Player player, int slot) {
        if (slot == 45) {
            this.click(player);
            this.openPlayerMenu(player);
            return;
        }
        int idx = this.optionIndex(slot);
        List<NickStyle> styles = this.plugin.styles();
        if (idx < 0 || idx >= styles.size()) {
            return;
        }
        NickStyle style = styles.get(idx);
        boolean unlocked = NickStyleRegistry.isUnlocked(player, style,
                this.plugin::hasPermission, this.plugin.getGroupBridge()::inGroup);
        if (unlocked) {
            this.plugin.message(player, "<#4ADE80>Стиль «" + style.label()
                    + "» доступен. Он выбирается автоматически по весу.");
            this.click(player);
        } else {
            String unlock = !style.groups().isEmpty()
                    ? "группой LuckPerms <#FBBF24>" + style.groupPath()
                    : "правом <#FBBF24>" + String.join(" | ", style.permissions());
            this.plugin.message(player, "<#F87171>Стиль «" + style.label()
                    + "» закрыт. Открывается " + unlock + "<#F87171>.");
            this.deny(player);
        }
    }

    private void clickAdmin(Player player, int slot) {
        if (slot == 10) {
            this.click(player);
            this.openAdminStyles(player);
        } else if (slot == 12) {
            this.click(player);
            this.openGroupOverview(player);
        } else if (slot == 14) {
            this.plugin.reloadPluginConfig();
            this.plugin.message(player, "<#4ADE80>Конфигурация AuraNick перезагружена.");
            this.click(player);
            this.openAdminMenu(player);
        } else if (slot == 22) {
            this.click(player);
            player.closeInventory();
        }
    }

    private void clickAdminStyles(Player player, int slot) {
        if (slot == 45) {
            this.click(player);
            this.openAdminMenu(player);
            return;
        }
        if (slot == 53) {
            player.closeInventory();
            this.plugin.getChatInput().request(player,
                    "Введите ID нового стиля (латиница, цифры, _ или -):", input -> {
                        if (input == null) {
                            this.openAdminStyles(player);
                            return;
                        }
                        String id = input.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "_");
                        if (id.isBlank() || id.length() > 24) {
                            this.plugin.message(player, "<#F87171>Некорректный ID стиля.");
                            this.openAdminStyles(player);
                            return;
                        }
                        if (this.plugin.findStyle(id) != null) {
                            this.plugin.message(player, "<#F87171>Стиль с ID <#FBBF24>" + id + " <#F87171>уже есть.");
                            this.openAdminStyles(player);
                            return;
                        }
                        List<NickStyle> styles = this.plugin.styles();
                        int idx = Math.abs(id.hashCode()) % PRESET_COLORS.length;
                        int idx2 = (idx + 7) % PRESET_COLORS.length;
                        if (idx2 == idx) {
                            idx2 = (idx + 1) % PRESET_COLORS.length;
                        }
                        String c1 = PRESET_COLORS[idx];
                        String c2 = PRESET_COLORS[idx2];
                        int maxWeight = styles.stream().mapToInt(NickStyle::weight).max().orElse(0);
                        String format = "<gradient:" + c1 + ":" + c2 + ">%player_name%</gradient>";
                        NickStyle created = new NickStyle(id, id, List.of(), List.of(),
                                maxWeight + 10, format, "", "", List.of(c1, c2));
                        this.plugin.upsertStyle(created);
                        this.plugin.message(player, "<#4ADE80>Стиль <#FBBF24>" + id + " <#4ADE80>создан.");
                        this.click(player);
                        this.openStyleEditor(player, id);
                    });
            return;
        }
        int idx = this.optionIndex(slot);
        List<NickStyle> styles = this.plugin.styles();
        if (idx >= 0 && idx < styles.size()) {
            this.click(player);
            this.openStyleEditor(player, styles.get(idx).id());
        }
    }

    private void clickStyleEditor(Player player, AuraNickMenuHolder holder, int slot) {
        String styleId = holder.styleId();
        NickStyle style = this.plugin.findStyle(styleId);
        if (style == null) {
            this.openAdminStyles(player);
            return;
        }
        if (slot == 10) {
            this.click(player);
            this.openGroupSelector(player, styleId);
        } else if (slot == 11) {
            player.closeInventory();
            this.plugin.getChatInput().request(player,
                    "Введите право (можно через |), '-' — убрать права:", input -> {
                        if (input == null) {
                            this.openStyleEditor(player, styleId);
                            return;
                        }
                        List<String> perms = new ArrayList<>();
                        if (!input.equals("-")) {
                            for (String part : input.split("[|,]")) {
                                String perm = part.trim();
                                if (!perm.isEmpty() && !perms.contains(perm)) {
                                    perms.add(perm);
                                }
                            }
                        }
                        NickStyle current = this.plugin.findStyle(styleId);
                        if (current == null) {
                            this.openAdminStyles(player);
                            return;
                        }
                        this.plugin.upsertStyle(new NickStyle(current.id(), current.label(), perms,
                                current.groups(), current.weight(), current.format(),
                                current.prefix(), current.suffix(), current.colors()));
                        this.plugin.message(player, "<#4ADE80>Права стиля обновлены.");
                        this.openStyleEditor(player, styleId);
                    });
        } else if (slot == 12) {
            player.closeInventory();
            this.plugin.getChatInput().request(player,
                    "Введите вес стиля (целое число 0–100000):", input -> {
                        if (input == null) {
                            this.openStyleEditor(player, styleId);
                            return;
                        }
                        int weight;
                        try {
                            weight = Integer.parseInt(input.trim());
                        } catch (NumberFormatException error) {
                            this.plugin.message(player, "<#F87171>Нужно целое число.");
                            this.openStyleEditor(player, styleId);
                            return;
                        }
                        weight = Math.max(0, Math.min(100_000, weight));
                        NickStyle current = this.plugin.findStyle(styleId);
                        if (current == null) {
                            this.openAdminStyles(player);
                            return;
                        }
                        this.plugin.upsertStyle(new NickStyle(current.id(), current.label(),
                                current.permissions(), current.groups(), weight, current.format(),
                                current.prefix(), current.suffix(), current.colors()));
                        this.plugin.message(player, "<#4ADE80>Вес обновлён: <#FBBF24>" + weight);
                        this.openStyleEditor(player, styleId);
                    });
        } else if (slot == 13) {
            player.closeInventory();
            this.plugin.getChatInput().request(player,
                    "Введите формат MiniMessage (обязательно с %player_name%):", input -> {
                        if (input == null) {
                            this.openStyleEditor(player, styleId);
                            return;
                        }
                        String format = input.trim();
                        if (format.isEmpty() || !format.contains("%player_name%")) {
                            this.plugin.message(player, "<#F87171>Формат должен содержать <#FBBF24>%player_name%<#F87171>.");
                            this.openStyleEditor(player, styleId);
                            return;
                        }
                        NickStyle current = this.plugin.findStyle(styleId);
                        if (current == null) {
                            this.openAdminStyles(player);
                            return;
                        }
                        List<String> colors = NickStyleRegistry.extractColors(format);
                        if (colors.isEmpty()) {
                            colors = current.colors();
                        }
                        this.plugin.upsertStyle(new NickStyle(current.id(), current.label(),
                                current.permissions(), current.groups(), current.weight(), format,
                                current.prefix(), current.suffix(), colors));
                        this.plugin.message(player, "<#4ADE80>Формат стиля обновлён.");
                        this.openStyleEditor(player, styleId);
                    });
        } else if (slot == 15) {
            player.closeInventory();
            this.plugin.getChatInput().request(player,
                    "Введите название стиля (до 32 символов):", input -> {
                        if (input == null) {
                            this.openStyleEditor(player, styleId);
                            return;
                        }
                        String label = input.trim();
                        if (label.isEmpty() || label.length() > 32) {
                            this.plugin.message(player, "<#F87171>Название должно быть от 1 до 32 символов.");
                            this.openStyleEditor(player, styleId);
                            return;
                        }
                        NickStyle current = this.plugin.findStyle(styleId);
                        if (current == null) {
                            this.openAdminStyles(player);
                            return;
                        }
                        this.plugin.upsertStyle(new NickStyle(current.id(), label,
                                current.permissions(), current.groups(), current.weight(),
                                current.format(), current.prefix(), current.suffix(), current.colors()));
                        this.plugin.message(player, "<#4ADE80>Название обновлено.");
                        this.openStyleEditor(player, styleId);
                    });
        } else if (slot == 16 && !style.groups().isEmpty()) {
            this.plugin.upsertStyle(new NickStyle(style.id(), style.label(), style.permissions(),
                    List.of(), style.weight(), style.format(), style.prefix(), style.suffix(), style.colors()));
            this.plugin.message(player, "<#4ADE80>Привязка группы снята.");
            this.click(player);
            this.openStyleEditor(player, styleId);
        } else if (slot == 22) {
            this.click(player);
            this.openAdminStyles(player);
        } else if (slot == 26) {
            this.click(player);
            this.openAdminMenu(player);
        }
    }

    private void clickGroupSelector(Player player, AuraNickMenuHolder holder, int slot) {
        String styleId = holder.styleId();
        NickStyle style = this.plugin.findStyle(styleId);
        if (style == null) {
            this.openAdminStyles(player);
            return;
        }
        if (slot == 45) {
            this.click(player);
            this.openStyleEditor(player, styleId);
            return;
        }
        if (slot == 49) {
            this.plugin.upsertStyle(new NickStyle(style.id(), style.label(), style.permissions(),
                    List.of(), style.weight(), style.format(), style.prefix(), style.suffix(), style.colors()));
            this.plugin.message(player, "<#4ADE80>Стиль отвязан от группы.");
            this.click(player);
            this.openGroupSelector(player, styleId);
            return;
        }
        String group = holder.slotOptions().get(slot);
        if (group != null) {
            this.plugin.upsertStyle(new NickStyle(style.id(), style.label(), style.permissions(),
                    List.of(group), style.weight(), style.format(), style.prefix(), style.suffix(), style.colors()));
            this.plugin.message(player, "<#4ADE80>Стиль «" + style.label()
                    + "» привязан к группе LuckPerms <#FBBF24>" + group + "<#4ADE80>.");
            this.click(player);
            this.openGroupSelector(player, styleId);
        }
    }

    private void clickGroupOverview(Player player, AuraNickMenuHolder holder, int slot) {
        if (slot == 45) {
            this.click(player);
            this.openAdminMenu(player);
            return;
        }
        if (slot == 53) {
            this.click(player);
            this.openGroupOverview(player);
            return;
        }
        String group = holder.slotOptions().get(slot);
        if (group == null) {
            return;
        }
        NickStyle bound = NickStyleRegistry.findByGroup(this.plugin.styles(), group);
        if (bound != null) {
            this.click(player);
            this.openStyleEditor(player, bound.id());
            return;
        }
        NickStyle created = this.createStyleForGroup(group);
        this.plugin.upsertStyle(created);
        this.plugin.message(player, "<#4ADE80>Для группы <#FBBF24>" + group
                + " <#4ADE80>создан стиль <#FBBF24>" + created.id() + "<#4ADE80>.");
        this.click(player);
        this.openStyleEditor(player, created.id());
    }

    private NickStyle createStyleForGroup(String group) {
        List<NickStyle> styles = this.plugin.styles();
        String base = group.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "_");
        if (base.isBlank()) {
            base = "group";
        }
        String id = base;
        int suffix = 2;
        while (this.plugin.findStyle(id) != null) {
            id = base + "_" + suffix++;
        }
        int idx = Math.abs(group.hashCode()) % PRESET_COLORS.length;
        int idx2 = (idx + 7) % PRESET_COLORS.length;
        if (idx2 == idx) {
            idx2 = (idx + 1) % PRESET_COLORS.length;
        }
        String c1 = PRESET_COLORS[idx];
        String c2 = PRESET_COLORS[idx2];
        int maxWeight = styles.stream().mapToInt(NickStyle::weight).max().orElse(0);
        String label = group.isEmpty()
                ? "Группа"
                : Character.toUpperCase(group.charAt(0)) + group.substring(1);
        String format = "<gradient:" + c1 + ":" + c2 + ">%player_name%</gradient>";
        return new NickStyle(id, label, List.of(), List.of(group), maxWeight + 10,
                format, "", "", List.of(c1, c2));
    }
}
