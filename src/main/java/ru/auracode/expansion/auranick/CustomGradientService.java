package ru.auracode.expansion.auranick;

import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Хранилище и операции с личными градиентами игроков (plugins/AuraNick/players.yml).
 */
public final class CustomGradientService {
    private final AuraNickPlugin plugin;
    private final File file;
    private final Map<UUID, PlayerNickData> data = new ConcurrentHashMap<>();

    public CustomGradientService(AuraNickPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "players.yml");
        this.load();
    }

    private List<String> defaultColors() {
        List<String> result = new ArrayList<>();
        if (this.plugin != null) {
            for (String raw : this.plugin.getConfig().getStringList("custom.default_colors")) {
                String hex = NickStyleRegistry.normalizeHex(raw);
                if (hex != null && !result.contains(hex)) {
                    result.add(hex);
                }
            }
        }
        if (result.isEmpty()) {
            result.add("#38BDF8");
            result.add("#818CF8");
        }
        if (result.size() == 1) {
            result.add(result.get(0));
        }
        while (result.size() > 3) {
            result.remove(result.size() - 1);
        }
        return result;
    }

    private PlayerNickData createDefault(String name) {
        return new PlayerNickData(name, this.defaultColors(), false, false, false);
    }

    public PlayerNickData get(OfflinePlayer player) {
        if (player == null) {
            return this.createDefault("");
        }
        PlayerNickData existing = this.data.get(player.getUniqueId());
        if (existing != null) {
            if (player.getName() != null && !player.getName().isBlank()) {
                existing.name(player.getName());
            }
            return existing;
        }
        PlayerNickData created = this.createDefault(player.getName());
        this.data.put(player.getUniqueId(), created);
        return created;
    }

    public String signature(OfflinePlayer player) {
        if (player == null) {
            return "none";
        }
        PlayerNickData d = this.data.get(player.getUniqueId());
        if (d == null) {
            return "default";
        }
        return d.signature() + "|" + this.isActive(player);
    }

    public boolean isActive(OfflinePlayer player) {
        if (player == null || this.plugin == null) {
            return false;
        }
        if (!this.plugin.getConfig().getBoolean("custom.enabled", true)) {
            return false;
        }
        PlayerNickData d = this.get(player);
        if (!d.enabled()) {
            return false;
        }
        if (this.plugin.getConfig().getBoolean("custom.require_permission", true)) {
            return this.plugin.hasPermission(player, "auranick.custom");
        }
        return true;
    }

    public NickStyle customStyle(OfflinePlayer player) {
        PlayerNickData d = this.get(player);
        List<String> colors = new ArrayList<>(d.colors());
        if (colors.size() < 2) {
            colors = this.defaultColors();
        }
        String gradient = colors.size() >= 3
                ? "<gradient:" + colors.get(0) + ":" + colors.get(1) + ":" + colors.get(2) + ">"
                : "<gradient:" + colors.get(0) + ":" + colors.get(1) + ">";
        String body = "%player_name%";
        if (d.italic()) {
            body = "<i>" + body + "</i>";
        }
        if (d.bold()) {
            body = "<b>" + body + "</b>";
        }
        return new NickStyle(
                "custom",
                "Свой градиент",
                List.of("auranick.custom"),
                List.of(),
                500,
                gradient + body + "</gradient>",
                "",
                "",
                colors
        );
    }

    public void setColor(OfflinePlayer player, int index, String rawHex) {
        PlayerNickData d = this.get(player);
        List<String> colors = d.colors();
        if (index < 0 || index > 2) {
            return;
        }
        String hex = NickStyleRegistry.normalizeHex(rawHex);
        if (index == 2 && hex == null) {
            while (colors.size() > 2) {
                colors.remove(colors.size() - 1);
            }
        } else if (hex != null) {
            if (index == 2 && this.maxColors() < 3) {
                return;
            }
            if (index < colors.size()) {
                colors.set(index, hex);
            } else if (index == colors.size() && colors.size() < Math.max(2, this.maxColors())) {
                colors.add(hex);
            } else if (index == 2 && colors.size() >= 2) {
                if (colors.size() >= 3) {
                    colors.set(2, hex);
                } else {
                    colors.add(hex);
                }
            }
        }
        if (colors.isEmpty()) {
            colors.addAll(this.defaultColors());
        }
        if (colors.size() == 1) {
            colors.add(colors.get(0));
        }
        this.save();
        this.invalidate(player);
    }

    public void clearThirdColor(OfflinePlayer player) {
        PlayerNickData d = this.get(player);
        while (d.colors().size() > 2) {
            d.colors().remove(d.colors().size() - 1);
        }
        this.save();
        this.invalidate(player);
    }

    public void toggleBold(OfflinePlayer player) {
        PlayerNickData d = this.get(player);
        d.bold(!d.bold());
        this.save();
        this.invalidate(player);
    }

    public void toggleItalic(OfflinePlayer player) {
        PlayerNickData d = this.get(player);
        d.italic(!d.italic());
        this.save();
        this.invalidate(player);
    }

    public void setEnabled(OfflinePlayer player, boolean enabled) {
        PlayerNickData d = this.get(player);
        d.enabled(enabled);
        this.save();
        this.invalidate(player);
    }

    public void applyPreset(OfflinePlayer player, GradientPreset preset) {
        if (player == null || preset == null) {
            return;
        }
        PlayerNickData d = this.get(player);
        List<String> colors = new ArrayList<>();
        int limit = this.maxColors();
        for (String raw : preset.colors()) {
            String hex = NickStyleRegistry.normalizeHex(raw);
            if (hex != null && !colors.contains(hex)) {
                colors.add(hex);
                if (colors.size() >= limit) {
                    break;
                }
            }
        }
        if (colors.isEmpty()) {
            colors.addAll(this.defaultColors());
        }
        if (colors.size() == 1) {
            colors.add(colors.get(0));
        }
        d.colors().clear();
        d.colors().addAll(colors);
        d.bold(preset.bold());
        d.italic(preset.italic());
        d.enabled(true);
        this.save();
        this.invalidate(player);
    }

    public void reset(OfflinePlayer player) {
        PlayerNickData d = this.get(player);
        d.colors().clear();
        d.colors().addAll(this.defaultColors());
        d.bold(false);
        d.italic(false);
        d.enabled(false);
        this.save();
        this.invalidate(player);
    }

    public int maxColors() {
        if (this.plugin == null) {
            return 3;
        }
        int max = this.plugin.getConfig().getInt("custom.max_colors", 3);
        return Math.max(2, Math.min(3, max));
    }

    private void invalidate(OfflinePlayer player) {
        if (player != null && this.plugin != null && this.plugin.getExpansion() != null) {
            this.plugin.getExpansion().invalidatePlayer(player.getUniqueId());
        }
    }

    private void load() {
        if (!this.file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(this.file);
        ConfigurationSection section = yaml.getConfigurationSection("players");
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            try {
                UUID id = UUID.fromString(key);
                ConfigurationSection entry = section.getConfigurationSection(key);
                if (entry == null) {
                    continue;
                }
                String name = entry.getString("name", "");
                List<String> colors = entry.getStringList("colors");
                boolean bold = entry.getBoolean("bold", false);
                boolean italic = entry.getBoolean("italic", false);
                boolean enabled = entry.getBoolean("enabled", false);
                this.data.put(id, new PlayerNickData(name, colors, bold, italic, enabled));
            } catch (IllegalArgumentException ignored) {
                // Пропускаем повреждённую запись.
            }
        }
    }

    public void save() {
        try {
            if (!this.plugin.getDataFolder().exists()) {
                this.plugin.getDataFolder().mkdirs();
            }
            YamlConfiguration yaml = new YamlConfiguration();
            for (Map.Entry<UUID, PlayerNickData> entry : this.data.entrySet()) {
                PlayerNickData d = entry.getValue();
                String base = "players." + entry.getKey() + ".";
                yaml.set(base + "name", d.name());
                yaml.set(base + "colors", new ArrayList<>(d.colors()));
                yaml.set(base + "bold", d.bold());
                yaml.set(base + "italic", d.italic());
                yaml.set(base + "enabled", d.enabled());
            }
            yaml.save(this.file);
        } catch (IOException ignored) {
            if (this.plugin != null) {
                this.plugin.getLogger().warning("Не удалось сохранить AuraNick/players.yml");
            }
        }
    }

    public Map<UUID, PlayerNickData> snapshot() {
        return new LinkedHashMap<>(this.data);
    }
}
