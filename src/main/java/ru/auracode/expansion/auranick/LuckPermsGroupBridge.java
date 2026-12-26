package ru.auracode.expansion.auranick;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.user.User;
import net.luckperms.api.query.QueryOptions;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;

/**
 * Интеграция с LuckPerms: проверка групп игрока и список групп для админ-меню.
 */
public final class LuckPermsGroupBridge {
    private final AuraNickPlugin plugin;
    private final VaultPermissionBridge vault = new VaultPermissionBridge();
    private LuckPerms api;
    private boolean searched;

    public LuckPermsGroupBridge(AuraNickPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean enabled() {
        if (this.plugin == null) {
            return true;
        }
        return this.plugin.getConfig().getBoolean("luckperms.enabled", true);
    }

    public boolean includeInherited() {
        if (this.plugin == null) {
            return true;
        }
        return this.plugin.getConfig().getBoolean("luckperms.include_inherited", true);
    }

    public LuckPerms getApi() {
        if (!this.searched) {
            this.searched = true;
            try {
                if (Bukkit.getServer().getPluginManager().getPlugin("LuckPerms") != null) {
                    this.api = LuckPermsProvider.get();
                }
            } catch (Throwable ignored) {
                this.api = null;
            }
        }
        return this.api;
    }

    public boolean available() {
        return this.getApi() != null;
    }

    public boolean inGroup(OfflinePlayer player, String group) {
        if (!this.enabled() || player == null || group == null || group.isBlank()) {
            return false;
        }
        LuckPerms lp = this.getApi();
        if (lp != null) {
            try {
                User user = lp.getUserManager().getUser(player.getUniqueId());
                if (user == null && !player.isOnline()) {
                    try {
                        user = lp.getUserManager().loadUser(player.getUniqueId())
                                .get(400, TimeUnit.MILLISECONDS);
                    } catch (Throwable ignoredLoad) {
                        user = null;
                    }
                }
                if (user != null) {
                    String primary = user.getPrimaryGroup();
                    if (primary != null && primary.equalsIgnoreCase(group)) {
                        return true;
                    }
                    if (this.includeInherited()) {
                        QueryOptions options = user.getQueryOptions();
                        for (Group inherited : user.getInheritedGroups(options)) {
                            if (inherited.getName().equalsIgnoreCase(group)) {
                                return true;
                            }
                        }
                    }
                    return false;
                }
            } catch (Throwable ignored) {
                // Если API не ответил — пробуем Vault ниже.
            }
        }
        return this.vault.inGroup(player, group);
    }

    public List<String> loadedGroups() {
        Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        LuckPerms lp = this.getApi();
        if (lp != null) {
            try {
                for (Group group : lp.getGroupManager().getLoadedGroups()) {
                    if (group.getName() != null && !group.getName().isBlank()) {
                        names.add(group.getName());
                    }
                }
                if (names.isEmpty()) {
                    try {
                        lp.getGroupManager().loadAllGroups().get(2, TimeUnit.SECONDS);
                        for (Group group : lp.getGroupManager().getLoadedGroups()) {
                            if (group.getName() != null && !group.getName().isBlank()) {
                                names.add(group.getName());
                            }
                        }
                    } catch (Throwable ignored) {
                        // Не блокируем меню, если LuckPerms ещё не загрузил группы.
                    }
                }
            } catch (Throwable ignored) {
                // Ниже подхватим группы из Vault.
            }
        }
        names.addAll(this.vault.groups());
        return new ArrayList<>(names);
    }
}
