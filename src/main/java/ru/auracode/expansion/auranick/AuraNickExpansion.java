package ru.auracode.expansion.auranick;

import me.clip.placeholderapi.PlaceholderAPI;
import me.clip.placeholderapi.expansion.Configurable;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * AuraNick — расширение PlaceholderAPI для градиентных никнеймов, стилей по правам
 * и группам LuckPerms, личных градиентов и динамических цветных плейсхолдеров.
 */
public class AuraNickExpansion extends PlaceholderExpansion implements Configurable, Listener {
    public static final String VERSION = "1.1.0";

    private final AuraNickPlugin plugin;
    private final LuckPermsGroupBridge groupBridge;
    private final VaultPermissionBridge vault = new VaultPermissionBridge();
    private final NickCache cache = new NickCache();
    private final ThreadLocal<Boolean> resolving = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private volatile boolean listenerRegistered;

    public AuraNickExpansion() {
        this(null);
    }

    public AuraNickExpansion(AuraNickPlugin plugin) {
        this.plugin = plugin;
        this.groupBridge = new LuckPermsGroupBridge(plugin);
    }

    @Override
    public String getIdentifier() {
        return "auranick";
    }

    @Override
    public String getName() {
        return "AuraNick";
    }

    @Override
    public String getAuthor() {
        return "IgMacla";
    }

    @Override
    public String getVersion() {
        return VERSION;
    }

    @Override
    public String getDescription() {
        return "Градиентные никнеймы, стили по правам и группам LuckPerms, личный градиент и динамические цвета AuraNick";
    }

    @Override
    public List<String> getPlaceholders() {
        return List.of(
                "auranick_format",
                "auranick_minimessage",
                "auranick_format_legacy",
                "auranick_format_amp",
                "auranick_format_clean",
                "auranick_plain",
                "auranick_name",
                "auranick_style",
                "auranick_style_id",
                "auranick_style_label",
                "auranick_weight",
                "auranick_permission",
                "auranick_color",
                "auranick_colors",
                "auranick_gradient",
                "auranick_prefix",
                "auranick_suffix",
                "auranick_has",
                "auranick_custom",
                "auranick_available",
                "auranick_total_styles",
                "auranick_next_style",
                "auranick_next_style_label",
                "auranick_style_<id>",
                "auranick_gradient_<цвет>_<цвет>_<текст>",
                "auranick_solid_<цвет>_<текст>",
                "auranick_version"
        );
    }

    @Override
    public Map<String, Object> getDefaults() {
        Map<String, Object> defaults = new LinkedHashMap<>();
        defaults.put("cache_time_seconds", 20);
        defaults.put("cleanup_interval_minutes", 5);
        defaults.put("dynamic_placeholder", true);
        defaults.put("preview_placeholder", true);
        defaults.put("resolve_external_placeholders", true);
        defaults.put("styles", defaultStyles());
        return defaults;
    }

    private static List<Map<String, Object>> defaultStyles() {
        List<Map<String, Object>> styles = new ArrayList<>();
        styles.add(style("default", "Авантюрист", "", 0,
                "<#F8FAFC>%player_name%</#F8FAFC>", "", ""));
        styles.add(style("adventurer", "Искатель приключений", "auranick.style.adventurer", 10,
                "<gradient:#34D399:#A7F3D0>%player_name%</gradient>", "", ""));
        styles.add(style("vip", "VIP", "auranick.style.vip", 20,
                "<gradient:#38BDF8:#818CF8><b>%player_name%</b></gradient>", "", ""));
        styles.add(style("premium", "Премиум", "auranick.style.premium", 30,
                "<gradient:#FBBF24:#FB923C>%player_name%</gradient>",
                "<#FBBF24>✦ </#FBBF24>", ""));
        styles.add(style("legend", "Легенда", "auranick.style.legend", 40,
                "<gradient:#F472B6:#A78BFA:#60A5FA><b>%player_name%</b></gradient>", "", ""));
        styles.add(style("owner", "Основатель", "auranick.style.owner", 100,
                "<gradient:#F87171:#FBBF24:#FDE047><b>%player_name%</b></gradient>",
                "<b><#FBBF24>♛ </#FBBF24></b>", ""));
        return styles;
    }

    private static Map<String, Object> style(String id, String label, String permission, int weight,
                                             String format, String prefix, String suffix) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", id);
        map.put("label", label);
        map.put("permission", permission);
        map.put("luckperms_group", "");
        map.put("weight", weight);
        map.put("format", format);
        map.put("prefix", prefix);
        map.put("suffix", suffix);
        return map;
    }

    @Override
    public boolean register() {
        boolean ok = super.register();
        if (ok && !this.listenerRegistered) {
            try {
                Bukkit.getPluginManager().registerEvents(this, this.getPlaceholderAPI());
                this.listenerRegistered = true;
            } catch (Throwable ignored) {
                this.listenerRegistered = false;
            }
        }
        return ok;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        this.cache.invalidate(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.cache.invalidate(event.getPlayer().getUniqueId());
    }

    public void invalidateCache() {
        this.cache.clear();
    }

    public void invalidatePlayer(UUID playerId) {
        this.cache.invalidate(playerId);
    }

    private Object rawStyles() {
        if (this.plugin != null) {
            return this.plugin.getConfig().getList("styles");
        }
        return this.get("styles", defaultStyles());
    }

    private List<NickStyle> currentStyles() {
        return NickStyleRegistry.parse(this.rawStyles());
    }

    private int cfgInt(String key, int def) {
        if (this.plugin != null) {
            return this.plugin.getConfig().getInt(key, def);
        }
        return this.getInt(key, def);
    }

    private boolean cfgBool(String key, boolean def) {
        if (this.plugin != null) {
            return this.plugin.getConfig().getBoolean(key, def);
        }
        return this.getBoolean(key, def);
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        if (player == null || params == null || params.isBlank()) {
            return "";
        }
        if (Boolean.TRUE.equals(this.resolving.get())) {
            return "";
        }
        this.resolving.set(Boolean.TRUE);
        try {
            return this.handle(player, params);
        } catch (Throwable error) {
            this.warning("AuraNick: не удалось обработать %auranick_" + params + "%: " + error.getMessage());
            return "";
        } finally {
            this.resolving.remove();
        }
    }

    private String handle(OfflinePlayer player, String rawParam) {
        long now = System.currentTimeMillis();
        String key = rawParam.toLowerCase(Locale.ROOT);
        int cleanupMinutes = Math.max(1, this.cfgInt("cleanup_interval_minutes", 5));
        this.cache.cleanup(now, cleanupMinutes * 60_000L);

        if (key.startsWith("gradient_") || key.startsWith("solid_")) {
            return this.handleDynamic(rawParam, key);
        }

        List<NickStyle> styles = this.currentStyles();
        int ttl = this.cfgInt("cache_time_seconds", 20);
        String cacheKey = player.getUniqueId() + "|" + key + "|" + styles.hashCode()
                + "|" + this.customSignature(player);
        String cached = this.cache.get(cacheKey, now);
        if (cached != null) {
            return cached;
        }
        String value = this.compute(player, rawParam, key, styles);
        this.cache.put(cacheKey, value, ttl, now);
        return value;
    }

    private String customSignature(OfflinePlayer player) {
        if (this.plugin == null) {
            return "0";
        }
        if (!this.plugin.customOverrideEnabled()) {
            return "off";
        }
        return this.plugin.getCustomGradientService().signature(player);
    }

    private String compute(OfflinePlayer player, String rawParam, String key, List<NickStyle> styles) {
        String rawName = safeName(player);

        boolean isPreview = key.startsWith("preview_")
                || (key.startsWith("style_")
                && !key.equals("style_id")
                && !key.equals("style_label")
                && !key.equals("style_name")
                && !key.equals("style_count"));
        if (isPreview && this.cfgBool("preview_placeholder", true)) {
            String prefix = key.startsWith("preview_") ? "preview_" : "style_";
            String rest = rawParam.substring(prefix.length());
            GradientRenderer.Mode mode = GradientRenderer.Mode.MINI_MESSAGE;
            String lower = rest.toLowerCase(Locale.ROOT);
            if (lower.endsWith("_minimessage")) {
                rest = rest.substring(0, rest.length() - "_minimessage".length());
            } else if (lower.endsWith("_legacy")) {
                mode = GradientRenderer.Mode.LEGACY;
                rest = rest.substring(0, rest.length() - "_legacy".length());
            } else if (lower.endsWith("_amp")) {
                mode = GradientRenderer.Mode.AMP;
                rest = rest.substring(0, rest.length() - "_amp".length());
            } else if (lower.endsWith("_clean")) {
                mode = GradientRenderer.Mode.PLAIN;
                rest = rest.substring(0, rest.length() - "_clean".length());
            } else if (lower.endsWith("_plain")) {
                mode = GradientRenderer.Mode.PLAIN;
                rest = rest.substring(0, rest.length() - "_plain".length());
            } else if (lower.endsWith("_mm")) {
                rest = rest.substring(0, rest.length() - "_mm".length());
            }
            NickStyle previewStyle = NickStyleRegistry.findById(styles, rest);
            if (previewStyle == null) {
                return "";
            }
            RenderedNick preview = this.render(player, rawName, previewStyle, true);
            return GradientRenderer.serialize(preview.component(), mode);
        }

        NickStyle base = NickStyleRegistry.resolve(player, styles,
                this::hasPermission, this::inGroup);
        boolean customActive = this.plugin != null
                && this.plugin.customOverrideEnabled()
                && this.plugin.getCustomGradientService().isActive(player);
        NickStyle effective = customActive
                ? this.plugin.getCustomGradientService().customStyle(player)
                : base;
        RenderedNick rendered = this.render(player, rawName, effective, true);

        return switch (key) {
            case "format", "minimessage", "mm", "display" ->
                    GradientRenderer.serialize(rendered.component(), GradientRenderer.Mode.MINI_MESSAGE);
            case "format_legacy", "legacy" ->
                    GradientRenderer.serialize(rendered.component(), GradientRenderer.Mode.LEGACY);
            case "format_amp", "amp" ->
                    GradientRenderer.serialize(rendered.component(), GradientRenderer.Mode.AMP);
            case "format_clean", "clean", "plain", "raw" ->
                    GradientRenderer.serialize(rendered.component(), GradientRenderer.Mode.PLAIN);
            case "name", "player", "player_name" -> rawName;
            case "style", "style_id" -> effective.id();
            case "style_label", "style_name" -> effective.label();
            case "weight" -> String.valueOf(effective.weight());
            case "permission" -> effective.permissions().isEmpty() ? "" : effective.permissions().get(0);
            case "permissions" -> String.join(",", effective.permissions());
            case "group", "groups", "luckperms_group" -> effective.groupPath();
            case "color" -> effective.primaryColor();
            case "colors" -> effective.colorPath();
            case "gradient" -> effective.gradient() ? "true" : "false";
            case "prefix" -> GradientRenderer.serialize(rendered.prefix(),
                    GradientRenderer.Mode.MINI_MESSAGE);
            case "suffix" -> GradientRenderer.serialize(rendered.suffix(),
                    GradientRenderer.Mode.MINI_MESSAGE);
            case "has" -> customActive || !base.fallback() ? "true" : "false";
            case "custom" -> customActive ? "true" : "false";
            case "available", "style_count" -> String.valueOf(NickStyleRegistry.countAvailable(
                    player, styles, this::hasPermission, this::inGroup));
            case "total_styles", "total", "styles" -> String.valueOf(styles.size());
            case "next_style" -> {
                NickStyle next = NickStyleRegistry.nextLocked(player, styles, this::hasPermission, this::inGroup);
                yield next == null ? "" : next.id();
            }
            case "next_style_label" -> {
                NickStyle next = NickStyleRegistry.nextLocked(player, styles, this::hasPermission, this::inGroup);
                yield next == null ? "" : next.label();
            }
            case "next_style_weight" -> {
                NickStyle next = NickStyleRegistry.nextLocked(player, styles, this::hasPermission, this::inGroup);
                yield next == null ? "" : String.valueOf(next.weight());
            }
            case "version" -> VERSION;
            case "identifier" -> this.getIdentifier();
            default -> "";
        };
    }

    private RenderedNick render(OfflinePlayer player, String rawName, NickStyle style, boolean allowExternal) {
        boolean external = allowExternal && this.cfgBool("resolve_external_placeholders", true);
        Component prefix = this.renderPart(player, rawName, style.prefix(), external);
        Component body = this.renderPart(player, rawName, style.format(), external);
        Component suffix = this.renderPart(player, rawName, style.suffix(), external);
        Component full = Component.empty().append(prefix).append(body).append(suffix);
        return new RenderedNick(full, prefix, suffix);
    }

    private Component renderPart(OfflinePlayer player, String rawName, String template, boolean external) {
        if (template == null || template.isEmpty()) {
            return Component.empty();
        }
        String text = template.replace("%player_name%", rawName);
        if (external && text.indexOf('%') >= 0) {
            try {
                String resolved = PlaceholderAPI.setPlaceholders(player, text);
                if (resolved != null) {
                    text = resolved;
                }
            } catch (Throwable ignored) {
                // Внешние плейсхолдеры не обязательны: оставляем исходный текст.
            }
        }
        return GradientRenderer.parse(text);
    }

    private String handleDynamic(String rawParam, String key) {
        if (!this.cfgBool("dynamic_placeholder", true)) {
            return "";
        }
        boolean solid = key.startsWith("solid_");
        String[] parts = rawParam.split("_", -1);
        if (parts.length < 3 || !parts[0].equalsIgnoreCase(solid ? "solid" : "gradient")) {
            return "";
        }
        GradientRenderer.Mode mode = GradientRenderer.Mode.MINI_MESSAGE;
        int index = 1;
        if (index < parts.length) {
            String token = parts[index].toLowerCase(Locale.ROOT);
            switch (token) {
                case "legacy" -> {
                    mode = GradientRenderer.Mode.LEGACY;
                    index++;
                }
                case "amp" -> {
                    mode = GradientRenderer.Mode.AMP;
                    index++;
                }
                case "plain", "clean" -> {
                    mode = GradientRenderer.Mode.PLAIN;
                    index++;
                }
                case "mm", "minimessage" -> index++;
                default -> {
                }
            }
        }
        if (solid) {
            if (index >= parts.length || !GradientRenderer.isHexToken(parts[index])) {
                return "";
            }
            String hex = NickStyleRegistry.normalizeHex(parts[index]);
            index++;
            if (hex == null || index >= parts.length) {
                return "";
            }
            String text = String.join(" ", Arrays.copyOfRange(parts, index, parts.length));
            if (text.isBlank()) {
                return "";
            }
            return GradientRenderer.serialize(GradientRenderer.gradient(text, List.of(hex)), mode);
        }
        List<String> colors = new ArrayList<>();
        while (index < parts.length && colors.size() < 6 && GradientRenderer.isHexToken(parts[index])) {
            String hex = NickStyleRegistry.normalizeHex(parts[index]);
            if (hex != null && !colors.contains(hex)) {
                colors.add(hex);
            }
            index++;
        }
        if (colors.size() < 2 || index >= parts.length) {
            return "";
        }
        String text = String.join(" ", Arrays.copyOfRange(parts, index, parts.length));
        if (text.isBlank()) {
            return "";
        }
        return GradientRenderer.serialize(GradientRenderer.gradient(text, colors), mode);
    }

    // ------------------------------------------------------------------ public helpers for GUI

    public NickStyle baseStyle(OfflinePlayer player) {
        return NickStyleRegistry.resolve(player, this.currentStyles(), this::hasPermission, this::inGroup);
    }

    public NickStyle effectiveStyle(OfflinePlayer player) {
        NickStyle base = this.baseStyle(player);
        if (this.plugin != null && this.plugin.customOverrideEnabled()
                && this.plugin.getCustomGradientService().isActive(player)) {
            return this.plugin.getCustomGradientService().customStyle(player);
        }
        return base;
    }

    public int availableCount(OfflinePlayer player) {
        return NickStyleRegistry.countAvailable(player, this.currentStyles(),
                this::hasPermission, this::inGroup);
    }

    public Component componentFor(OfflinePlayer player) {
        if (Boolean.TRUE.equals(this.resolving.get())) {
            return Component.text(safeName(player));
        }
        this.resolving.set(Boolean.TRUE);
        try {
            return this.render(player, safeName(player), this.effectiveStyle(player), true).component();
        } finally {
            this.resolving.remove();
        }
    }

    public String formatFor(OfflinePlayer player, GradientRenderer.Mode mode) {
        return GradientRenderer.serialize(this.componentFor(player), mode);
    }

    public Component previewComponent(OfflinePlayer player, NickStyle style) {
        if (Boolean.TRUE.equals(this.resolving.get())) {
            return Component.text(safeName(player));
        }
        this.resolving.set(Boolean.TRUE);
        try {
            return this.render(player, safeName(player), style, true).component();
        } finally {
            this.resolving.remove();
        }
    }

    public String previewFor(OfflinePlayer player, NickStyle style, GradientRenderer.Mode mode) {
        return GradientRenderer.serialize(this.previewComponent(player, style), mode);
    }

    private boolean hasPermission(OfflinePlayer player, String permission) {
        if (permission == null || permission.isBlank()) {
            return true;
        }
        if (this.plugin != null) {
            return this.plugin.hasPermission(player, permission);
        }
        if (player != null && player.isOnline()) {
            Player online = player.getPlayer();
            if (online != null) {
                if (online.hasPermission(permission)) {
                    return true;
                }
                String current = permission;
                int dot = current.lastIndexOf('.');
                while (dot > 0) {
                    String wildcard = current.substring(0, dot) + ".*";
                    if (online.hasPermission(wildcard)) {
                        return true;
                    }
                    dot = current.lastIndexOf('.', dot - 1);
                }
                return false;
            }
        }
        return this.vault.hasOffline(player, permission);
    }

    private boolean inGroup(OfflinePlayer player, String group) {
        if (group == null || group.isBlank()) {
            return false;
        }
        return this.groupBridge.inGroup(player, group);
    }

    private static String safeName(OfflinePlayer player) {
        String name = player == null ? null : player.getName();
        return name == null ? "" : name;
    }

    private record RenderedNick(Component component, Component prefix, Component suffix) {
    }
}
