package ru.auracode.expansion.auranick;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * /auranick — меню игрока и быстрые команды личного градиента.
 */
public final class AuraNickCommand implements CommandExecutor, TabCompleter {
    private final AuraNickPlugin plugin;

    public AuraNickCommand(AuraNickPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Команда /auranick доступна только игрокам.");
            return true;
        }
        if (!player.hasPermission("auranick.use")) {
            this.plugin.message(player, "<#F87171>Нет права <#FBBF24>auranick.use<#F87171>.");
            return true;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            this.plugin.getMenuService().openPlayerMenu(player);
            return true;
        }
        if (args[0].equalsIgnoreCase("styles") || args[0].equalsIgnoreCase("gradients")) {
            this.plugin.getMenuService().openGradientCatalog(player, GradientCatalog.ALL_ID, 0);
            return true;
        }
        if (args[0].equalsIgnoreCase("reset")) {
            this.plugin.getCustomGradientService().reset(player);
            this.plugin.message(player, "<#4ADE80>Личный градиент сброшен и выключен.");
            return true;
        }
        if (args[0].equalsIgnoreCase("set")) {
            if (!this.plugin.hasPermission(player, "auranick.custom")) {
                this.plugin.message(player, "<#F87171>Нужно право <#FBBF24>auranick.custom<#F87171>.");
                return true;
            }
            if (args.length < 3 || args.length > 4) {
                this.plugin.message(player, "<#FBBF24>Использование: <#CBD5E1>/auranick set <#RRGGBB> <#RRGGBB> [<#RRGGBB>]");
                return true;
            }
            List<String> colors = new ArrayList<>();
            for (int i = 1; i < args.length; i++) {
                String hex = NickStyleRegistry.normalizeHex(args[i]);
                if (hex == null) {
                    this.plugin.message(player, "<#F87171>Неверный цвет <#FBBF24>" + args[i]
                            + "<#F87171>. Нужен формат <#FBBF24>#RRGGBB<#F87171>.");
                    return true;
                }
                colors.add(hex);
            }
            this.plugin.getCustomGradientService().setColor(player, 0, colors.get(0));
            this.plugin.getCustomGradientService().setColor(player, 1, colors.get(1));
            if (colors.size() >= 3) {
                this.plugin.getCustomGradientService().setColor(player, 2, colors.get(2));
            } else {
                this.plugin.getCustomGradientService().clearThirdColor(player);
            }
            this.plugin.getCustomGradientService().setEnabled(player, true);
            this.plugin.message(player, "<#4ADE80>Личный градиент установлен: <#FBBF24>"
                    + String.join(" → ", colors) + "<#4ADE80> и включён.");
            return true;
        }
        if (args[0].equalsIgnoreCase("help")) {
            this.plugin.message(player, "<#FBBF24><b>AuraNick</b> <#64748B>— команды:");
            this.plugin.message(player, "<#CBD5E1>/auranick <#64748B>— открыть меню профиля");
            this.plugin.message(player, "<#CBD5E1>/auranick gradients <#64748B>— каталог готовых градиентов");
            this.plugin.message(player, "<#CBD5E1>/auranick set <#RRGGBB> <#RRGGBB> [<#RRGGBB>] <#64748B>— задать градиент");
            this.plugin.message(player, "<#CBD5E1>/auranick reset <#64748B>— сбросить личный градиент");
            return true;
        }
        this.plugin.message(player, "<#F87171>Неизвестная подкоманда. Используйте <#FBBF24>/auranick help<#F87171>.");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> result = new ArrayList<>();
            for (String option : List.of("menu", "gradients", "styles", "set", "reset", "help")) {
                if (option.startsWith(prefix)) {
                    result.add(option);
                }
            }
            return result;
        }
        return List.of();
    }
}
