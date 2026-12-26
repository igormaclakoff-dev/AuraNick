package ru.auracode.expansion.auranick;

import org.bukkit.OfflinePlayer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Разбор конфигурации styles и выбор стиля по правам, группам LuckPerms и весу.
 */
public final class NickStyleRegistry {
    private static final Pattern HEX = Pattern.compile("#[0-9A-Fa-f]{6}");

    private NickStyleRegistry() {
    }

    @FunctionalInterface
    public interface PermissionTester {
        boolean has(OfflinePlayer player, String permission);
    }

    @FunctionalInterface
    public interface GroupTester {
        boolean inGroup(OfflinePlayer player, String group);
    }

    public static NickStyle fallbackStyle() {
        return new NickStyle(
                "default",
                "Авантюрист",
                List.of(),
                List.of(),
                0,
                "<#F8FAFC>%player_name%</#F8FAFC>",
                "",
                "",
                List.of("#F8FAFC")
        );
    }

    public static List<NickStyle> parse(Object rawStyles) {
        List<NickStyle> styles = new ArrayList<>();
        if (rawStyles instanceof List<?> list) {
            int index = 0;
            for (Object raw : list) {
                if (!(raw instanceof Map<?, ?> map)) {
                    index++;
                    continue;
                }
                NickStyle style = parseStyle(map, index++);
                if (style != null) {
                    styles.add(style);
                }
            }
        }
        boolean hasFallback = styles.stream().anyMatch(NickStyle::fallback);
        if (!hasFallback) {
            styles.add(fallbackStyle());
        }
        if (styles.isEmpty()) {
            styles.add(fallbackStyle());
        }
        return List.copyOf(styles);
    }

    private static NickStyle parseStyle(Map<?, ?> map, int index) {
        String id = string(map.get("id"));
        if (id == null || id.isBlank()) {
            id = string(map.get("name"));
        }
        if (id == null || id.isBlank()) {
            id = "style_" + index;
        }
        id = id.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "_");
        if (id.isBlank()) {
            id = "style_" + index;
        }

        String label = string(map.get("label"));
        if (label == null || label.isBlank()) {
            label = string(map.get("display_name"));
        }
        if (label == null || label.isBlank()) {
            label = id;
        }

        Set<String> permissions = new LinkedHashSet<>();
        collectTokens(permissions, map.get("permission"), false);
        collectTokens(permissions, map.get("permissions"), false);

        Set<String> groups = new LinkedHashSet<>();
        collectTokens(groups, map.get("luckperms_group"), true);
        collectTokens(groups, map.get("luckperms_groups"), true);
        collectTokens(groups, map.get("groups"), true);

        int weight = 0;
        Object rawWeight = map.get("weight");
        if (rawWeight instanceof Number number) {
            weight = number.intValue();
        } else if (rawWeight instanceof String text) {
            try {
                weight = Integer.parseInt(text.trim());
            } catch (NumberFormatException ignored) {
                weight = 0;
            }
        }

        String prefix = string(map.get("prefix"));
        String suffix = string(map.get("suffix"));
        String format = string(map.get("format"));

        List<String> colors = new ArrayList<>();
        Object rawColors = map.get("colors");
        if (rawColors instanceof List<?> list) {
            for (Object item : list) {
                String hex = normalizeHex(string(item));
                if (hex != null && !colors.contains(hex)) {
                    colors.add(hex);
                }
            }
        } else if (rawColors instanceof String text) {
            for (String part : text.split("[,\\s]+")) {
                String hex = normalizeHex(part);
                if (hex != null && !colors.contains(hex)) {
                    colors.add(hex);
                }
            }
        }

        if (format == null || format.isBlank()) {
            if (colors.size() == 1) {
                format = "<" + colors.get(0) + ">%player_name%</" + colors.get(0) + ">";
            } else if (colors.size() >= 2) {
                format = "<gradient:" + String.join(":", colors) + ">%player_name%</gradient>";
            } else {
                format = "<#F8FAFC>%player_name%</#F8FAFC>";
            }
        }
        if (prefix == null) {
            prefix = "";
        }
        if (suffix == null) {
            suffix = "";
        }
        if (colors.isEmpty()) {
            colors.addAll(extractColors(format + " " + prefix + " " + suffix));
        }
        if (colors.isEmpty()) {
            colors.add("#FFFFFF");
        }

        return new NickStyle(id, label, new ArrayList<>(permissions), new ArrayList<>(groups),
                weight, format, prefix, suffix, colors);
    }

    private static void collectTokens(Set<String> target, Object raw, boolean lowerCase) {
        if (raw instanceof List<?> list) {
            for (Object item : list) {
                collectTokens(target, item, lowerCase);
            }
            return;
        }
        String text = string(raw);
        if (text == null || text.isBlank()) {
            return;
        }
        for (String part : text.split("[|,]")) {
            String token = part.trim();
            if (token.isEmpty()) {
                continue;
            }
            target.add(lowerCase ? token.toLowerCase(Locale.ROOT) : token);
        }
    }

    public static NickStyle resolve(OfflinePlayer player, List<NickStyle> styles, PermissionTester tester) {
        return resolve(player, styles, tester, (p, group) -> false);
    }

    public static NickStyle resolve(OfflinePlayer player, List<NickStyle> styles,
                                    PermissionTester tester, GroupTester groupTester) {
        NickStyle best = null;
        if (styles != null) {
            for (NickStyle style : styles) {
                if (!isUnlocked(player, style, tester, groupTester)) {
                    continue;
                }
                if (best == null || style.weight() > best.weight()) {
                    best = style;
                }
            }
        }
        return best == null ? fallbackStyle() : best;
    }

    public static NickStyle findById(List<NickStyle> styles, String id) {
        if (styles == null || id == null) {
            return null;
        }
        String wanted = id.toLowerCase(Locale.ROOT);
        for (NickStyle style : styles) {
            if (style.id().equalsIgnoreCase(wanted)) {
                return style;
            }
        }
        return null;
    }

    public static NickStyle findByGroup(List<NickStyle> styles, String group) {
        if (styles == null || group == null || group.isBlank()) {
            return null;
        }
        String wanted = group.toLowerCase(Locale.ROOT);
        for (NickStyle style : styles) {
            for (String bound : style.groups()) {
                if (bound.equalsIgnoreCase(wanted)) {
                    return style;
                }
            }
        }
        return null;
    }

    public static boolean isUnlocked(OfflinePlayer player, NickStyle style, PermissionTester tester) {
        return isUnlocked(player, style, tester, (p, group) -> false);
    }

    public static boolean isUnlocked(OfflinePlayer player, NickStyle style,
                                     PermissionTester tester, GroupTester groupTester) {
        if (style == null) {
            return false;
        }
        if (style.permissions().isEmpty() && style.groups().isEmpty()) {
            return true;
        }
        if (tester != null) {
            for (String permission : style.permissions()) {
                if (permission == null || permission.isBlank() || tester.has(player, permission)) {
                    return true;
                }
            }
        }
        if (groupTester != null) {
            for (String group : style.groups()) {
                if (group != null && !group.isBlank() && groupTester.inGroup(player, group)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static int countAvailable(OfflinePlayer player, List<NickStyle> styles, PermissionTester tester) {
        return countAvailable(player, styles, tester, (p, group) -> false);
    }

    public static int countAvailable(OfflinePlayer player, List<NickStyle> styles,
                                     PermissionTester tester, GroupTester groupTester) {
        int count = 0;
        if (styles != null) {
            for (NickStyle style : styles) {
                if (isUnlocked(player, style, tester, groupTester)) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Ближайший закрытый стиль с весом выше текущего. Нужен для подсказок прогресса в меню и TAB.
     */
    public static NickStyle nextLocked(OfflinePlayer player, List<NickStyle> styles, PermissionTester tester) {
        return nextLocked(player, styles, tester, (p, group) -> false);
    }

    public static NickStyle nextLocked(OfflinePlayer player, List<NickStyle> styles,
                                       PermissionTester tester, GroupTester groupTester) {
        NickStyle current = resolve(player, styles, tester, groupTester);
        NickStyle next = null;
        if (styles != null) {
            for (NickStyle style : styles) {
                if (style.weight() <= current.weight()) {
                    continue;
                }
                if (isUnlocked(player, style, tester, groupTester)) {
                    continue;
                }
                if (next == null || style.weight() < next.weight()) {
                    next = style;
                }
            }
        }
        return next;
    }

    public static Map<String, Object> toMap(NickStyle style) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", style.id());
        map.put("label", style.label());
        if (style.permissions().size() == 1) {
            map.put("permission", style.permissions().get(0));
        } else {
            map.put("permission", "");
            if (!style.permissions().isEmpty()) {
                map.put("permissions", new ArrayList<>(style.permissions()));
            }
        }
        if (style.groups().size() == 1) {
            map.put("luckperms_group", style.groups().get(0));
        } else if (!style.groups().isEmpty()) {
            map.put("luckperms_groups", new ArrayList<>(style.groups()));
        }
        map.put("weight", style.weight());
        map.put("format", style.format());
        map.put("prefix", style.prefix());
        map.put("suffix", style.suffix());
        map.put("colors", new ArrayList<>(style.colors()));
        return map;
    }

    public static List<String> extractColors(String text) {
        List<String> result = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return result;
        }
        Matcher matcher = HEX.matcher(text);
        while (matcher.find()) {
            String hex = matcher.group().toUpperCase(Locale.ROOT);
            if (!result.contains(hex)) {
                result.add(hex);
            }
        }
        return result;
    }

    public static String normalizeHex(String raw) {
        if (raw == null) {
            return null;
        }
        String value = raw.trim();
        if (value.startsWith("#")) {
            value = value.substring(1);
        }
        if (value.length() != 6) {
            return null;
        }
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            boolean ok = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
            if (!ok) {
                return null;
            }
        }
        return "#" + value.toUpperCase(Locale.ROOT);
    }

    private static String string(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
