package ru.auracode.expansion.auranick;

import java.util.List;

/**
 * Описание одного стиля никнейма AuraNick.
 */
public final class NickStyle {
    private final String id;
    private final String label;
    private final List<String> permissions;
    private final List<String> groups;
    private final int weight;
    private final String format;
    private final String prefix;
    private final String suffix;
    private final List<String> colors;

    public NickStyle(String id, String label, List<String> permissions, List<String> groups, int weight,
                     String format, String prefix, String suffix, List<String> colors) {
        this.id = id == null ? "default" : id;
        this.label = label == null || label.isBlank() ? this.id : label;
        this.permissions = permissions == null ? List.of() : List.copyOf(permissions);
        this.groups = groups == null ? List.of() : List.copyOf(groups);
        this.weight = weight;
        this.format = format == null ? "" : format;
        this.prefix = prefix == null ? "" : prefix;
        this.suffix = suffix == null ? "" : suffix;
        this.colors = colors == null ? List.of() : List.copyOf(colors);
    }

    public String id() {
        return this.id;
    }

    public String label() {
        return this.label;
    }

    public List<String> permissions() {
        return this.permissions;
    }

    public List<String> groups() {
        return this.groups;
    }

    public int weight() {
        return this.weight;
    }

    public String format() {
        return this.format;
    }

    public String prefix() {
        return this.prefix;
    }

    public String suffix() {
        return this.suffix;
    }

    public List<String> colors() {
        return this.colors;
    }

    public boolean fallback() {
        return this.permissions.isEmpty() && this.groups.isEmpty();
    }

    public boolean gradient() {
        return this.colors.size() >= 2;
    }

    public String primaryColor() {
        return this.colors.isEmpty() ? "#FFFFFF" : this.colors.get(0);
    }

    public String colorPath() {
        return String.join(" → ", this.colors);
    }

    public String groupPath() {
        return this.groups.isEmpty() ? "не привязана" : String.join(", ", this.groups);
    }
}
