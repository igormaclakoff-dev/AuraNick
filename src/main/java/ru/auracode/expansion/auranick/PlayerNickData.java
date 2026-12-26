package ru.auracode.expansion.auranick;

import java.util.ArrayList;
import java.util.List;

/**
 * Личные настройки градиентного никнейма игрока.
 */
public final class PlayerNickData {
    private String name;
    private final List<String> colors = new ArrayList<>();
    private boolean bold;
    private boolean italic;
    private boolean enabled;

    public PlayerNickData(String name, List<String> colors, boolean bold, boolean italic, boolean enabled) {
        this.name = name == null ? "" : name;
        if (colors != null) {
            for (String color : colors) {
                String hex = NickStyleRegistry.normalizeHex(color);
                if (hex != null && !this.colors.contains(hex) && this.colors.size() < 3) {
                    this.colors.add(hex);
                }
            }
        }
        this.bold = bold;
        this.italic = italic;
        this.enabled = enabled;
    }

    public String name() {
        return this.name;
    }

    public void name(String name) {
        this.name = name == null ? "" : name;
    }

    public List<String> colors() {
        return this.colors;
    }

    public boolean bold() {
        return this.bold;
    }

    public void bold(boolean bold) {
        this.bold = bold;
    }

    public boolean italic() {
        return this.italic;
    }

    public void italic(boolean italic) {
        this.italic = italic;
    }

    public boolean enabled() {
        return this.enabled;
    }

    public void enabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String signature() {
        return String.join(",", this.colors) + "|" + this.bold + "|" + this.italic + "|" + this.enabled;
    }
}
