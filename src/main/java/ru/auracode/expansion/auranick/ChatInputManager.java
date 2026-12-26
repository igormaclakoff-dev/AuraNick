package ru.auracode.expansion.auranick;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Ввод значений через чат для HEX-цветов, форматов и других полей в меню AuraNick.
 */
public final class ChatInputManager implements Listener {
    private final AuraNickPlugin plugin;
    private final Map<UUID, PendingInput> pending = new ConcurrentHashMap<>();

    private record PendingInput(Consumer<String> callback, long expiresAt) {
    }

    public ChatInputManager(AuraNickPlugin plugin) {
        this.plugin = plugin;
    }

    public void request(Player player, String prompt, Consumer<String> callback) {
        if (player == null || callback == null) {
            return;
        }
        this.pending.put(player.getUniqueId(),
                new PendingInput(callback, System.currentTimeMillis() + 60_000L));
        this.plugin.message(player, "<#38BDF8>" + prompt);
        this.plugin.message(player,
                "<#64748B>Введите значение в чат. Для отмены напишите <#FBBF24>отмена<#64748B>. Время — 60 секунд.");
    }

    public boolean isWaiting(Player player) {
        return player != null && this.pending.containsKey(player.getUniqueId());
    }

    public void cancel(Player player) {
        if (player != null) {
            this.pending.remove(player.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        PendingInput input = this.pending.get(player.getUniqueId());
        if (input == null) {
            return;
        }
        event.setCancelled(true);
        this.pending.remove(player.getUniqueId());
        String text = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        if (input.expiresAt() < System.currentTimeMillis()) {
            Bukkit.getScheduler().runTask(this.plugin, () -> this.invoke(player, input.callback(), null));
            this.plugin.message(player, "<#F87171>Время ввода истекло.");
            return;
        }
        if (text.equalsIgnoreCase("отмена") || text.equalsIgnoreCase("cancel")) {
            text = null;
        }
        String value = text;
        Bukkit.getScheduler().runTask(this.plugin, () -> this.invoke(player, input.callback(), value));
    }

    private void invoke(Player player, Consumer<String> callback, String value) {
        try {
            callback.accept(value);
        } catch (Throwable error) {
            this.plugin.getLogger().warning("Ошибка обработки ввода AuraNick: " + error.getMessage());
            this.plugin.message(player, "<#F87171>Не удалось применить значение. Проверьте формат и попробуйте снова.");
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.pending.remove(event.getPlayer().getUniqueId());
    }
}
