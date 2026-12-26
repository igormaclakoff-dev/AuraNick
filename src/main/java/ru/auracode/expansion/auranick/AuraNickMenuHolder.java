package ru.auracode.expansion.auranick;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Маркер владельца инвентаря AuraNick: тип меню, выбранный стиль/цвет и список опций.
 */
public final class AuraNickMenuHolder implements InventoryHolder {
    public enum Kind {
        PLAYER,
        CUSTOM,
        COLOR_PICKER,
        CATALOG,
        STYLES,
        ADMIN,
        ADMIN_STYLES,
        STYLE_EDITOR,
        GROUP_SELECTOR,
        GROUP_OVERVIEW
    }

    private final Kind kind;
    private final String styleId;
    private final int colorIndex;
    private String category = "all";
    private int page;
    private final List<String> options = new ArrayList<>();
    private final Map<Integer, String> slotOptions = new HashMap<>();
    private Inventory inventory;

    public AuraNickMenuHolder(Kind kind) {
        this(kind, null, -1);
    }

    public AuraNickMenuHolder(Kind kind, String styleId, int colorIndex) {
        this.kind = kind;
        this.styleId = styleId;
        this.colorIndex = colorIndex;
    }

    public Kind kind() {
        return this.kind;
    }

    public String styleId() {
        return this.styleId;
    }

    public int colorIndex() {
        return this.colorIndex;
    }

    public String category() {
        return this.category;
    }

    public void category(String category) {
        this.category = category == null || category.isBlank() ? "all" : category;
    }

    public int page() {
        return this.page;
    }

    public void page(int page) {
        this.page = Math.max(0, page);
    }

    public List<String> options() {
        return this.options;
    }

    public Map<Integer, String> slotOptions() {
        return this.slotOptions;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return this.inventory;
    }
}
