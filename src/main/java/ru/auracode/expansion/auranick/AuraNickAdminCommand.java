package ru.auracode.expansion.auranick;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * /auranickadmin — управление стилями AuraNick и привязкой групп LuckPerms.
 */
public final class AuraNickAdminCommand implements CommandExecutor, TabCompleter {
    private final AuraNickPlugin plugin;

    public AuraNickAdminCommand(AuraNickPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("auranick.admin")) {
            this.plugin.message(sender, "<#F87171>Нет права <#FBBF24>auranick.admin<#F87171>.");
            return true;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (!(sender instanceof Player player)) {
                this.sendHelp(sender);
                return true;
            }
            this.plugin.getMenuService().openAdminMenu(player);
            return true;
        }
        if (args[0].equalsIgnoreCase("reload")) {
            this.plugin.reloadPluginConfig();
            this.plugin.message(sender, "<#4ADE80>Конфигурация AuraNick и кэш перезагружены.");
            return true;
        }
        if (args[0].equalsIgnoreCase("styles")) {
            List<NickStyle> styles = this.plugin.styles();
            this.plugin.message(sender, "<#FBBF24><b>Стили AuraNick</b> <#64748B>(" + styles.size() + "):");
            for (NickStyle style : styles) {
                this.plugin.message(sender, "<#CBD5E1>" + style.id() + " <#64748B>— <#F8FAFC>"
                        + style.label() + " <#64748B>| группа: <#38BDF8>" + style.groupPath()
                        + " <#64748B>| права: <#FBBF24>"
                        + (style.permissions().isEmpty() ? "нет" : String.join(" | ", style.permissions()))
                        + " <#64748B>| вес: <#CBD5E1>" + style.weight());
            }
            return true;
        }
        if (args[0].equalsIgnoreCase("group") || args[0].equalsIgnoreCase("bind")) {
            if (args.length < 3) {
                this.plugin.message(sender, "<#FBBF24>Использование: <#CBD5E1>/auranickadmin group <стиль> <группа|none>");
                return true;
            }
            NickStyle style = this.plugin.findStyle(args[1]);
            if (style == null) {
                this.plugin.message(sender, "<#F87171>Стиль <#FBBF24>" + args[1] + " <#F87171>не найден.");
                return true;
            }
            List<String> groups = "none".equalsIgnoreCase(args[2]) || "-".equalsIgnoreCase(args[2])
                    ? List.of() : List.of(args[2].toLowerCase(Locale.ROOT));
            this.plugin.upsertStyle(new NickStyle(style.id(), style.label(), style.permissions(),
                    groups, style.weight(), style.format(), style.prefix(), style.suffix(), style.colors()));
            if (groups.isEmpty()) {
                this.plugin.message(sender, "<#4ADE80>Стиль <#FBBF24>" + style.id() + " <#4ADE80>отвязан от группы.");
            } else {
                this.plugin.message(sender, "<#4ADE80>Стиль <#FBBF24>" + style.id()
                        + " <#4ADE80>привязан к группе LuckPerms <#FBBF24>" + groups.get(0));
            }
            return true;
        }
        if (args[0].equalsIgnoreCase("unbind")) {
            if (args.length < 2) {
                this.plugin.message(sender, "<#FBBF24>Использование: <#CBD5E1>/auranickadmin unbind <стиль>");
                return true;
            }
            NickStyle style = this.plugin.findStyle(args[1]);
            if (style == null) {
                this.plugin.message(sender, "<#F87171>Стиль <#FBBF24>" + args[1] + " <#F87171>не найден.");
                return true;
            }
            this.plugin.upsertStyle(new NickStyle(style.id(), style.label(), style.permissions(),
                    List.of(), style.weight(), style.format(), style.prefix(), style.suffix(), style.colors()));
            this.plugin.message(sender, "<#4ADE80>Привязка группы со стиля <#FBBF24>" + style.id() + " <#4ADE80>снята.");
            return true;
        }
        if (args[0].equalsIgnoreCase("create")) {
            if (args.length < 2) {
                this.plugin.message(sender, "<#FBBF24>Использование: <#CBD5E1>/auranickadmin create <id> [группа|none] [название]");
                return true;
            }
            String id = args[1].toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "_");
            if (id.isBlank() || id.length() > 24) {
                this.plugin.message(sender, "<#F87171>Некорректный ID стиля.");
                return true;
            }
            if (this.plugin.findStyle(id) != null) {
                this.plugin.message(sender, "<#F87171>Стиль <#FBBF24>" + id + " <#F87171>уже существует.");
                return true;
            }
            String group = args.length >= 3 && !args[2].equalsIgnoreCase("none") && !args[2].equals("-")
                    ? args[2].toLowerCase(Locale.ROOT) : "";
            String displayName = id;
            if (args.length >= 4) {
                displayName = String.join(" ", java.util.Arrays.copyOfRange(args, 3, args.length));
            }
            List<NickStyle> styles = this.plugin.styles();
            int maxWeight = styles.stream().mapToInt(NickStyle::weight).max().orElse(0);
            int seed = Math.abs((id + "|" + group).hashCode());
            String[] palette = {"#38BDF8", "#818CF8", "#A78BFA", "#F472B6", "#FBBF24", "#FB923C", "#34D399", "#22D3EE"};
            String c1 = palette[seed % palette.length];
            String c2 = palette[(seed / 3 + 3) % palette.length];
            if (c1.equals(c2)) {
                c2 = palette[(seed + 1) % palette.length];
            }
            String format = "<gradient:" + c1 + ":" + c2 + ">%player_name%</gradient>";
            NickStyle created = new NickStyle(id, displayName, List.of(), group.isEmpty() ? List.of() : List.of(group),
                    maxWeight + 10, format, "", "", List.of(c1, c2));
            this.plugin.upsertStyle(created);
            this.plugin.message(sender, "<#4ADE80>Стиль <#FBBF24>" + id + " <#4ADE80>создан"
                    + (group.isEmpty() ? "" : " для группы <#FBBF24>" + group) + "<#4ADE80>.");
            return true;
        }
        if (args[0].equalsIgnoreCase("help")) {
            this.sendHelp(sender);
            return true;
        }
        this.sendHelp(sender);
        return true;
    }

    private void sendHelp(CommandSender sender) {
        this.plugin.message(sender, "<#FBBF24><b>AuraNick Admin</b> <#64748B>— команды:");
        this.plugin.message(sender, "<#CBD5E1>/auranickadmin <#64748B>— админ-меню");
        this.plugin.message(sender, "<#CBD5E1>/auranickadmin reload <#64748B>— перечитать config.yml");
        this.plugin.message(sender, "<#CBD5E1>/auranickadmin styles <#64748B>— список стилей");
        this.plugin.message(sender, "<#CBD5E1>/auranickadmin group <стиль> <группа|none> <#64748B>— привязка LuckPerms-группы");
        this.plugin.message(sender, "<#CBD5E1>/auranickadmin unbind <стиль> <#64748B>— снять привязку группы");
        this.plugin.message(sender, "<#CBD5E1>/auranickadmin create <id> [группа|none] [название] <#64748B>— новый стиль");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("auranick.admin")) {
            return List.of();
        }
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> result = new ArrayList<>();
            for (String option : List.of("menu", "reload", "styles", "group", "bind", "unbind", "create", "help")) {
                if (option.startsWith(prefix)) {
                    result.add(option);
                }
            }
            return result;
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("group") || args[0].equalsIgnoreCase("bind")
                || args[0].equalsIgnoreCase("unbind"))) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            List<String> result = new ArrayList<>();
            for (NickStyle style : this.plugin.styles()) {
                if (style.id().startsWith(prefix)) {
                    result.add(style.id());
                }
            }
            return result;
        }
        if (args.length == 3 && (args[0].equalsIgnoreCase("group") || args[0].equalsIgnoreCase("bind")
                || args[0].equalsIgnoreCase("create"))) {
            String prefix = args[2].toLowerCase(Locale.ROOT);
            Set<String> options = new LinkedHashSet<>();
            options.add("none");
            options.addAll(this.plugin.getGroupBridge().loadedGroups());
            List<String> result = new ArrayList<>();
            for (String option : options) {
                if (option.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                    result.add(option);
                }
            }
            return result;
        }
        return List.of();
    }
}
