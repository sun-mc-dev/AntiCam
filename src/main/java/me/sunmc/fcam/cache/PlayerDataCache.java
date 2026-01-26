package me.sunmc.fcam.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.RemovalCause;
import me.sunmc.fcam.util.PlayerData;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentMap;
import java.util.logging.Logger;

/**
 * High-performance player data cache using Caffeine
 * <p>
 * Features:
 * - Automatic expiration after inactivity
 * - Size-based eviction
 * - Thread-safe operations
 * - Metrics tracking
 *
 * @author SunMC
 * @since 1.0.0
 */
public final class PlayerDataCache {

    private static final Logger LOGGER = Logger.getLogger("AntiCam");

    private final Cache<UUID, PlayerData> cache;
    private final int expirationMinutes;

    public PlayerDataCache(int expirationMinutes, int maxSize) {
        this.expirationMinutes = expirationMinutes;
        this.cache = Caffeine.newBuilder()
                .expireAfterAccess(Duration.ofMinutes(expirationMinutes))
                .maximumSize(maxSize)
                .recordStats()
                .removalListener(this::onRemoval)
                .build();

        LOGGER.info(String.format(
                "PlayerDataCache initialized (expiration: %dm, max size: %d)",
                expirationMinutes, maxSize
        ));
    }

    /**
     * Get player data, creating if absent
     */
    @NotNull
    public PlayerData get(@NotNull UUID uuid, boolean bypass) {
        return Objects.requireNonNull(cache.get(uuid, key -> new PlayerData(key, bypass)));
    }

    /**
     * Get player data if present
     */
    @Nullable
    public PlayerData getIfPresent(@NotNull UUID uuid) {
        return cache.getIfPresent(uuid);
    }

    /**
     * Put player data in cache
     */
    public void put(@NotNull UUID uuid, @NotNull PlayerData data) {
        cache.put(uuid, data);
    }

    /**
     * Invalidate player data
     */
    public void invalidate(@NotNull UUID uuid) {
        cache.invalidate(uuid);
    }

    /**
     * Invalidate all entries
     */
    public void invalidateAll() {
        cache.invalidateAll();
    }

    /**
     * Get underlying concurrent map (for iteration)
     */
    @NotNull
    public ConcurrentMap<UUID, PlayerData> asMap() {
        return cache.asMap();
    }

    /**
     * Get cache statistics
     */
    @NotNull
    public CacheStats getStats() {
        final com.github.benmanes.caffeine.cache.stats.CacheStats stats = cache.stats();
        return new CacheStats(
                cache.estimatedSize(),
                stats.hitCount(),
                stats.missCount(),
                stats.evictionCount(),
                stats.hitRate()
        );
    }

    /**
     * Cleanup expired entries manually
     */
    public void cleanUp() {
        cache.cleanUp();
    }

    /**
     * Called when entry is removed
     */
    private void onRemoval(@Nullable UUID key, @Nullable PlayerData value, @NotNull RemovalCause cause) {
        if (key != null && cause == RemovalCause.EXPIRED) {
            LOGGER.fine("Player data expired for " + key);
        }
    }

    /**
     * Cache statistics record
     */
    public record CacheStats(
            long size,
            long hits,
            long misses,
            long evictions,
            double hitRate
    ) {
        @Contract(pure = true)
        public @NotNull String formatted() {
            return String.format(
                    "Size: %d, Hits: %d, Misses: %d, Hit Rate: %.2f%%, Evictions: %d",
                    size, hits, misses, hitRate * 100, evictions
            );
        }
    }
}