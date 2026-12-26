package ru.auracode.expansion.auranick;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Потокобезопасный кэш рассчитанных никнеймов с TTL и очисткой.
 */
public final class NickCache {
    private static final long CLEANUP_INTERVAL_MS = TimeUnit.MINUTES.toMillis(5);

    private final Map<String, Entry> entries = new ConcurrentHashMap<>();
    private volatile long lastCleanup = System.currentTimeMillis();

    private record Entry(String value, long expiresAt) {
    }

    public String get(String key, long now) {
        Entry entry = this.entries.get(key);
        if (entry == null) {
            return null;
        }
        if (entry.expiresAt() <= now) {
            this.entries.remove(key, entry);
            return null;
        }
        return entry.value();
    }

    public void put(String key, String value, int ttlSeconds, long now) {
        if (key == null || value == null || ttlSeconds <= 0) {
            return;
        }
        long ttl = Math.min(ttlSeconds, 86_400) * 1000L;
        this.entries.put(key, new Entry(value, now + ttl));
    }

    public void cleanup(long now, long intervalMs) {
        long interval = Math.max(1000L, intervalMs);
        if (now - this.lastCleanup < interval) {
            return;
        }
        this.entries.entrySet().removeIf(entry -> entry.getValue().expiresAt() <= now);
        this.lastCleanup = now;
    }

    public void cleanup(long now) {
        this.cleanup(now, CLEANUP_INTERVAL_MS);
    }

    public void invalidate(UUID playerId) {
        if (playerId == null) {
            return;
        }
        String prefix = playerId + "|";
        this.entries.keySet().removeIf(key -> key.startsWith(prefix));
    }

    public void clear() {
        this.entries.clear();
    }

    public int size() {
        return this.entries.size();
    }
}
