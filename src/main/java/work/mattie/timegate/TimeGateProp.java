package work.mattie.timegate;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Configuration properties for the {@link TimeGate} limiter.
 * <p>
 * These properties define Redis key naming, cache behavior, and
 * synchronization characteristics used to prevent race conditions
 * when incrementing counters.
 * </p>
 *
 * <p>
 * Example configuration in {@code application.yml}:
 * </p>
 *
 * <pre>{@code
 * time-gate:
 *   key-prefix: limiter
 *   race-condition-maximum-size: 2000
 *   race-condition-expire-after-access: 5m
 * }</pre>
 *
 * <p>
 * This class is automatically bound when annotated with
 * {@link org.springframework.boot.context.properties.EnableConfigurationProperties}
 * or when used in a Spring Boot autoconfiguration module.
 * </p>
 *
 * @author Mattie
 * @since 1.0
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "time-gate")
public class TimeGateProp {

    /**
     * Prefix applied to all Redis keys managed by {@link TimeGate}.
     * <p>
     * This helps isolate rate-limit data for different services or
     * environments (e.g., {@code auth}, {@code payment}, etc.).
     * </p>
     */
    private String keyPrefix;

    /**
     * Maximum number of per-key synchronization entries cached in memory.
     * <p>
     * This controls how many unique keys are tracked simultaneously
     * in the local Caffeine cache for thread-level synchronization.
     * Entries beyond this limit will be evicted using LRU policy.
     * </p>
     * <p>
     * Default: {@code 1000}
     * </p>
     */
    private Integer raceConditionMaximumSize = 1000;

    /**
     * Duration after which unused synchronization entries in the local cache
     * will expire and be removed.
     * <p>
     * Helps reduce memory usage by cleaning up old lock objects
     * for inactive keys.
     * </p>
     * <p>
     * Default: {@code 10 minutes}
     * </p>
     */
    private Duration raceConditionExpireAfterAccess = Duration.ofMinutes(10);
}
