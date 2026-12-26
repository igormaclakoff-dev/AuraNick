package ru.auracode.expansion.auranick;

import java.util.List;

/**
 * Готовая палитра для каталога градиентов AuraNick.
 */
public record GradientPreset(String id, String name, String category,
                             List<String> colors, boolean bold, boolean italic) {

    public GradientPreset {
        colors = colors == null ? List.of() : List.copyOf(colors);
    }

    public String gradientOpen() {
        if (this.colors.size() >= 3) {
            return "<gradient:" + this.colors.get(0) + ":" + this.colors.get(1) + ":"
                    + this.colors.get(2) + ">";
        }
        if (this.colors.size() == 2) {
            return "<gradient:" + this.colors.get(0) + ":" + this.colors.get(1) + ">";
        }
        return "<" + (this.colors.isEmpty() ? "#FFFFFF" : this.colors.get(0)) + ">";
    }

    public String format(String text) {
        String body = text == null || text.isBlank() ? "Player" : text;
        if (this.italic) {
            body = "<i>" + body + "</i>";
        }
        if (this.bold) {
            body = "<b>" + body + "</b>";
        }
        return this.gradientOpen() + body + (this.colors.size() >= 2 ? "</gradient>" : "");
    }

    public String preview(String playerName) {
        return this.format(playerName);
    }

    public String colorPath() {
        return String.join(" → ", this.colors);
    }

    public String styleNote() {
        if (this.bold && this.italic) {
            return "жирный курсив";
        }
        if (this.bold) {
            return "жирный";
        }
        if (this.italic) {
            return "курсив";
        }
        return "обычный";
    }
}
