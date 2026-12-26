package ru.auracode.expansion.auranick;

import net.milkbowl.vault.permission.Permission;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.util.ArrayList;
import java.util.List;

/**
 * Мягкая интеграция с Vault: офлайн-права и резервная проверка групп.
 */
public final class VaultPermissionBridge {
    private Permission permission;
    private boolean searched;

    public Permission get() {
        if (this.permission == null && !this.searched) {
            this.searched = true;
            try {
                if (Bukkit.getServer().getPluginManager().getPlugin("Vault") == null) {
                    return null;
                }
                RegisteredServiceProvider<Permission> registration =
                        Bukkit.getServer().getServicesManager().getRegistration(Permission.class);
                if (registration != null) {
                    this.permission = registration.getProvider();
                }
            } catch (Throwable ignored) {
                this.permission = null;
            }
        }
        return this.permission;
    }

    public boolean hasOffline(OfflinePlayer player, String permission) {
        if (player == null || permission == null || permission.isBlank()) {
            return false;
        }
        Permission vault = this.get();
        if (vault == null) {
            return false;
        }
        try {
            return vault.playerHas(null, player, permission);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public boolean inGroup(OfflinePlayer player, String group) {
        if (player == null || group == null || group.isBlank()) {
            return false;
        }
        Permission vault = this.get();
        if (vault == null) {
            return false;
        }
        try {
            return vault.playerInGroup(null, player, group);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public List<String> groups() {
        List<String> result = new ArrayList<>();
        Permission vault = this.get();
        if (vault == null) {
            return result;
        }
        try {
            if (!vault.hasGroupSupport()) {
                return result;
            }
            String[] groups = vault.getGroups();
            if (groups != null) {
                for (String group : groups) {
                    if (group != null && !group.isBlank()) {
                        result.add(group);
                    }
                }
            }
        } catch (Throwable ignored) {
            // LuckPerms/Vault может не поддерживать список групп — не критично.
        }
        return result;
    }
}
