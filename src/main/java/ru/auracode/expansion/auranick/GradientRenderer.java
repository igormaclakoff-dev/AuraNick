package ru.auracode.expansion.auranick;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Единая точка форматирования: MiniMessage, legacy-цвета, амперсанд и чистый текст,
 * плюс собственный линейный градиент по произвольному числу цветовых остановок.
 */
public final class GradientRenderer {
    private static final Pattern AMP_HEX = Pattern.compile("&#([A-Fa-f0-9]{6})");
    private static final Pattern HEX_TOKEN = Pattern.compile("#?[0-9A-Fa-f]{6}");

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final LegacyComponentSerializer LEGACY_SECTION =
            LegacyComponentSerializer.builder().character('§').hexColors().build();
    private static final LegacyComponentSerializer LEGACY_SECTION_X =
            LegacyComponentSerializer.builder().character('§').hexColors()
                    .useUnusualXRepeatedCharacterHexFormat().build();
    private static final LegacyComponentSerializer LEGACY_AMP =
            LegacyComponentSerializer.builder().character('&').hexColors().build();
    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    public enum Mode {
        MINI_MESSAGE,
        LEGACY,
        AMP,
        PLAIN
    }

    private GradientRenderer() {
    }

    public static String normalizeTemplate(String template) {
        if (template == null) {
            return "";
        }
        return AMP_HEX.matcher(template).replaceAll("<#$1>");
    }

    public static Component parse(String template) {
        String safe = template == null ? "" : template;
        String normalized = normalizeTemplate(safe);
        if (normalized.isEmpty()) {
            return Component.empty();
        }
        try {
            return MM.deserialize(normalized);
        } catch (Exception ignored) {
            try {
                return LegacyComponentSerializer.legacyAmpersand().deserialize(safe);
            } catch (Exception ignoredAgain) {
                return Component.text(safe);
            }
        }
    }

    public static String serialize(Component component, Mode mode) {
        Component safe = component == null ? Component.empty() : component;
        Mode target = mode == null ? Mode.MINI_MESSAGE : mode;
        try {
            return switch (target) {
                case MINI_MESSAGE -> MM.serialize(safe);
                case LEGACY -> LEGACY_SECTION_X.serialize(safe);
                case AMP -> LEGACY_AMP.serialize(safe);
                case PLAIN -> PLAIN.serialize(safe);
            };
        } catch (Exception ignored) {
            return PLAIN.serialize(safe);
        }
    }

    public static String parseModeSuffix(String raw) {
        if (raw == null) {
            return null;
        }
        String lower = raw.toLowerCase(Locale.ROOT);
        if (lower.endsWith("_minimessage") || lower.endsWith("_mm")) {
            return lower.substring(0, lower.lastIndexOf('_'));
        }
        if (lower.endsWith("_legacy") || lower.endsWith("_amp")
                || lower.endsWith("_clean") || lower.endsWith("_plain")) {
            return lower.substring(0, lower.lastIndexOf('_'));
        }
        return null;
    }

    public static Mode modeFromSuffix(String suffix) {
        if (suffix == null) {
            return Mode.MINI_MESSAGE;
        }
        return switch (suffix.toLowerCase(Locale.ROOT)) {
            case "legacy" -> Mode.LEGACY;
            case "amp" -> Mode.AMP;
            case "clean", "plain", "raw" -> Mode.PLAIN;
            default -> Mode.MINI_MESSAGE;
        };
    }

    public static Component gradient(String text, List<String> colors) {
        if (text == null || text.isEmpty()) {
            return Component.empty();
        }
        List<TextColor> stops = new ArrayList<>();
        if (colors != null) {
            for (String hex : colors) {
                TextColor color = parseColor(hex);
                if (color != null) {
                    stops.add(color);
                }
            }
        }
        if (stops.isEmpty()) {
            return Component.text(text);
        }
        if (stops.size() == 1) {
            return Component.text(text, stops.get(0));
        }
        Component result = Component.empty();
        int length = text.length();
        for (int i = 0; i < length; i++) {
            double position = length <= 1 ? 0.0 : i / (double) (length - 1);
            result = result.append(Component.text(text.charAt(i)).color(interpolate(stops, position)));
        }
        return result;
    }

    public static TextColor parseColor(String raw) {
        String hex = NickStyleRegistry.normalizeHex(raw);
        return hex == null ? null : TextColor.fromHexString(hex);
    }

    public static boolean isHexToken(String token) {
        return token != null && HEX_TOKEN.matcher(token).matches();
    }

    private static TextColor interpolate(List<TextColor> stops, double position) {
        double clamped = Math.max(0.0, Math.min(1.0, position));
        double scaled = clamped * (stops.size() - 1);
        int index = Math.min(stops.size() - 2, (int) Math.floor(scaled));
        double local = scaled - index;
        TextColor from = stops.get(index);
        TextColor to = stops.get(index + 1);
        int red = (int) Math.round(from.red() + (to.red() - from.red()) * local);
        int green = (int) Math.round(from.green() + (to.green() - from.green()) * local);
        int blue = (int) Math.round(from.blue() + (to.blue() - from.blue()) * local);
        return TextColor.color(clamp(red), clamp(green), clamp(blue));
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }
}
