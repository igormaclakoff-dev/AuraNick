package ru.auracode.expansion.auranick;

import me.clip.placeholderapi.PlaceholderAPI;
import me.clip.placeholderapi.PlaceholderHook;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * AuraNick — Paper-плагин: меню игрока, личный градиент, стили по правам и группам LuckPerms,
 * админ-меню и регистрация PlaceholderAPI-расширения auranick.
 */
public final class AuraNickPlugin extends JavaPlugin {
    private VaultPermissionBridge vaultBridge;
    private LuckPermsGroupBridge groupBridge;
    private CustomGradientService customGradientService;
    private AuraNickExpansion expansion;
    private ChatInputManager chatInput;
    private MenuService menuService;

    @Override
    public void onEnable() {
        this.saveDefaultConfig();
        this.vaultBridge = new VaultPermissionBridge();
        this.groupBridge = new LuckPermsGroupBridge(this);
        this.customGradientService = new CustomGradientService(this);
        this.expansion = new AuraNickExpansion(this);

        if (this.getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            this.replaceLegacyExternalExpansion();
            if (this.expansion.register()) {
                this.getLogger().info("PlaceholderAPI-расширение auranick зарегистрировано.");
            } else {
                this.getLogger().warning("Не удалось зарегистрировать PlaceholderAPI-расширение auranick.");
            }
        } else {
            this.getLogger().warning("PlaceholderAPI не найден: плейсхолдеры AuraNick недоступны.");
        }

        this.chatInput = new ChatInputManager(this);
        this.menuService = new MenuService(this);
        this.getServer().getPluginManager().registerEvents(this.chatInput, this);
        this.getServer().getPluginManager().registerEvents(this.menuService, this);

        PluginCommand playerCommand = this.getCommand("auranick");
        if (playerCommand != null) {
            AuraNickCommand executor = new AuraNickCommand(this);
            playerCommand.setExecutor(executor);
            playerCommand.setTabCompleter(executor);
        }
        PluginCommand adminCommand = this.getCommand("auranickadmin");
        if (adminCommand != null) {
            AuraNickAdminCommand executor = new AuraNickAdminCommand(this);
            adminCommand.setExecutor(executor);
            adminCommand.setTabCompleter(executor);
        }
        this.getLogger().info("AuraNick включён: стилей " + this.styles().size()
                + ", LuckPerms " + (this.groupBridge.available() ? "подключён" : "не найден") + ".");
    }

    /**
     * Если в plugins/PlaceholderAPI/expansions остался старый Expansion-AuraNick-1.0.0.jar,
     * PlaceholderAPI успевает загрузить его раньше плагина. Отключаем старое расширение
     * и пробуем удалить его jar, чтобы зарегистрировать актуальную версию 1.1.0.
     */
    private void replaceLegacyExternalExpansion() {
        try {
            Map<String, PlaceholderHook> hooks = PlaceholderAPI.getPlaceholders();
            for (PlaceholderHook hook : new ArrayList<>(hooks.values())) {
                if (hook instanceof PlaceholderExpansion old
                        && old != this.expansion
                        && "auranick".equalsIgnoreCase(old.getIdentifier())) {
                    boolean removed = PlaceholderAPI.unregisterExpansion(old);
                    this.getLogger().info("Найдено старое внешнее расширение auranick "
                            + old.getVersion() + " — " + (removed ? "отключено" : "не удалось отключить") + ".");
                }
            }
        } catch (Throwable ignored) {
            // PlaceholderAPI мог ещё не инициализировать карту расширений — не критично.
        }
        try {
            Plugin papi = this.getServer().getPluginManager().getPlugin("PlaceholderAPI");
            if (papi != null) {
                File oldJar = new File(papi.getDataFolder(),
                        "expansions" + File.separator + "Expansion-AuraNick-1.0.0.jar");
                if (oldJar.exists() && oldJar.delete()) {
                    this.getLogger().info("Удалён устаревший Expansion-AuraNick-1.0.0.jar из expansions.");
                }
            }
        } catch (Throwable ignored) {
            // На Windows загруженный jar может оставаться заблокированным до остановки сервера.
        }
    }

    @Override
    public void onDisable() {
        if (this.customGradientService != null) {
            this.customGradientService.save();
        }
        if (this.expansion != null && this.expansion.isRegistered()) {
            this.expansion.unregister();
        }
    }

    public AuraNickExpansion getExpansion() {
        return this.expansion;
    }

    public CustomGradientService getCustomGradientService() {
        return this.customGradientService;
    }

    public LuckPermsGroupBridge getGroupBridge() {
        return this.groupBridge;
    }

    public ChatInputManager getChatInput() {
        return this.chatInput;
    }

    public MenuService getMenuService() {
        return this.menuService;
    }

    public void message(CommandSender sender, String miniMessage) {
        if (sender == null) {
            return;
        }
        sender.sendMessage(GradientRenderer.parse(miniMessage));
    }

    public boolean hasPermission(OfflinePlayer player, String permission) {
        if (permission == null || permission.isBlank()) {
            return true;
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
        return this.vaultBridge != null && this.vaultBridge.hasOffline(player, permission);
    }

    public List<NickStyle> styles() {
        return NickStyleRegistry.parse(this.getConfig().getList("styles"));
    }

    public NickStyle findStyle(String id) {
        return NickStyleRegistry.findById(this.styles(), id);
    }

    public List<Map<String, Object>> rawStyles() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<?, ?> map : this.getConfig().getMapList("styles")) {
            Map<String, Object> copy = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                copy.put(String.valueOf(entry.getKey()), entry.getValue());
            }
            result.add(copy);
        }
        return result;
    }

    public void upsertStyle(NickStyle style) {
        if (style == null) {
            return;
        }
        List<Map<String, Object>> raw = this.rawStyles();
        Map<String, Object> replacement = NickStyleRegistry.toMap(style);
        boolean replaced = false;
        for (int i = 0; i < raw.size(); i++) {
            Object id = raw.get(i).get("id");
            if (id != null && Objects.equals(String.valueOf(id).toLowerCase(Locale.ROOT), style.id())) {
                raw.set(i, replacement);
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            raw.add(replacement);
        }
        this.getConfig().set("styles", raw);
        this.saveConfig();
        this.invalidateCache();
    }

    public void reloadPluginConfig() {
        this.reloadConfig();
        this.invalidateCache();
    }

    public void invalidateCache() {
        if (this.expansion != null) {
            this.expansion.invalidateCache();
        }
    }

    public boolean customOverrideEnabled() {
        return this.getConfig().getBoolean("custom.override_styles", true);
    }
}
