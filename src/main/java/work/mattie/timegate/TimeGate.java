package work.mattie.timegate;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;

/**
 * {@code TimeGate} provides a lightweight, Redis-backed access limiter.
 * <p>
 * It allows you to control how many times a specific action (identified by a key)
 * can occur within a defined time window (TTL). Once the limit is reached,
 * further requests are denied until the key expires in Redis.
 * </p>
 *
 * <p>
 * Internally, {@link StringRedisTemplate} is used for distributed counting,
 * while {@link Caffeine} provides an in-memory cache for lightweight
 * synchronization and race condition control within a single JVM instance.
 * </p>
 *
 * <h2>Use Case Example</h2>
 * <pre>{@code
 * TimeGate gate = new TimeGate(timeGateProp, redisTemplate);
 * if (gate.isAllowed("login:user123", 3, Duration.ofMinutes(5))) {
 *     // allow request
 * } else {
 *     // reject request - too many attempts within time window
 * }
 * }</pre>
 *
 * @author Mattie
 * @since 1.0
 */
public class TimeGate {

    /** Prefix for Redis keys to avoid collisions between different applications. */
    private final String prefix;

    /** Redis template for distributed key/value operations. */
    private final StringRedisTemplate redisTemplate;

    /** Local in-memory cache for synchronization locks (Caffeine). */
    private final Cache<String, Object> cache;

    /**
     * Constructs a new {@code TimeGate} instance.
     *
     * @param timeGateProp   Configuration properties for the limiter (key prefix, cache size, etc.)
     * @param redisTemplate  Spring Redis template for persistence and atomic operations
     */
    public TimeGate(TimeGateProp timeGateProp, StringRedisTemplate redisTemplate) {
        this.prefix = timeGateProp.getKeyPrefix();
        this.redisTemplate = redisTemplate;
        this.cache = Caffeine.newBuilder()
                .maximumSize(timeGateProp.getRaceConditionMaximumSize())          // LRU eviction
                .expireAfterAccess(timeGateProp.getRaceConditionExpireAfterAccess()) // TTL after inactivity
                .build();
    }

    /**
     * Builds a namespaced Redis key by combining the prefix and the user key.
     *
     * @param key The user-defined key (e.g. user ID or request name)
     * @return Fully qualified Redis key with prefix
     */
    private String redisKey(String key) {
        return prefix + ":" + key;
    }

    /**
     * Returns a per-key synchronization object used to prevent race conditions
     * across concurrent threads within the same JVM.
     *
     * @param key The Redis key to synchronize on
     * @return A lock object unique per key
     */
    private Object getSyncKey(String key) {
        return cache.asMap().computeIfAbsent(key, k -> new Object());
    }

    /**
     * Atomically increments the Redis counter for a given key.
     * Thread-safe at both JVM and Redis level.
     *
     * @param key The Redis key to increment
     * @return The incremented value
     */
    private Long increment(String key) {
        synchronized (getSyncKey(redisKey(key))) {
            return redisTemplate.opsForValue().increment(redisKey(key));
        }
    }

    /**
     * Sets an expiration time for a given Redis key.
     *
     * @param key The key to expire
     * @param ttl The time-to-live duration
     * @return {@code true} if the expiration was set successfully, {@code false} otherwise
     */
    public Boolean expire(String key, Duration ttl) {
        return redisTemplate.expire(redisKey(key), ttl);
    }

    /**
     * Determines whether an action is allowed based on retry limits and TTL.
     * <p>
     * Each call increments the Redis counter. If this is the first call (count = 1),
     * a TTL is set. Subsequent calls within the TTL window will increase the counter
     * until the maximum allowed count is reached.
     * </p>
     *
     * @param key        Unique key representing the action (e.g. "login:user123")
     * @param maxRetries Maximum number of allowed attempts within the TTL window
     * @param ttl        Duration for which attempts are tracked
     * @return {@code true} if the action is still allowed, {@code false} if the limit was reached
     */
    public boolean isAllowed(String key, int maxRetries, Duration ttl) {
        Long current = this.increment(key);

        if (current == 1) {
            this.expire(key, ttl);
        }

        return current <= maxRetries;
    }
}
