package work.mattie.timegate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link TimeGate}.
 */
class TimeGateTest {

    private StringRedisTemplate redisTemplate;
    private ValueOperations<String, String> valueOps;
    private TimeGateProp props;
    private TimeGate timeGate;

    @BeforeEach
    void setup() {
        redisTemplate = mock(StringRedisTemplate.class);
        valueOps = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);

        props = new TimeGateProp();
        props.setKeyPrefix("test");
        props.setRaceConditionMaximumSize(100);
        props.setRaceConditionExpireAfterAccess(Duration.ofMinutes(5));

        timeGate = new TimeGate(props, redisTemplate);
    }

    @Test
    void testIsAllowed_FirstCall_ShouldExpireAndReturnTrue() {
        // given
        String key = "user123";
        when(valueOps.increment("test:" + key)).thenReturn(1L);
        when(redisTemplate.expire(eq("test:" + key), any())).thenReturn(true);

        // when
        boolean result = timeGate.isAllowed(key, 3, Duration.ofSeconds(30));

        // then
        assertTrue(result);
        verify(redisTemplate).expire(eq("test:" + key), eq(Duration.ofSeconds(30)));
    }

    @Test
    void testIsAllowed_WithinLimit_ShouldReturnTrue() {
        String key = "api:limit";
        when(valueOps.increment("test:" + key)).thenReturn(2L);

        boolean result = timeGate.isAllowed(key, 3, Duration.ofMinutes(1));

        assertTrue(result);
        verify(redisTemplate, never()).expire(anyString(), any());
    }

    @Test
    void testIsAllowed_ExceedsLimit_ShouldReturnFalse() {
        String key = "login:user";
        when(valueOps.increment("test:" + key)).thenReturn(5L);

        boolean result = timeGate.isAllowed(key, 3, Duration.ofMinutes(1));

        assertFalse(result);
    }

    @Test
    void testExpire_ShouldDelegateToRedis() {
        when(redisTemplate.expire("test:abc", Duration.ofSeconds(10))).thenReturn(true);

        Boolean result = timeGate.expire("abc", Duration.ofSeconds(10));

        assertTrue(result);
        verify(redisTemplate).expire("test:abc", Duration.ofSeconds(10));
    }

    @Test
    void testIncrement_ShouldLockAndIncrementOnce() {
        String key = "critical";
        when(valueOps.increment("test:" + key)).thenReturn(1L);

        Long result = invokeIncrement(timeGate, key);

        assertEquals(1L, result);
        verify(valueOps, times(1)).increment("test:" + key);
    }

    // --- helper ---

    private Long invokeIncrement(TimeGate tg, String key) {
        try {
            var m = TimeGate.class.getDeclaredMethod("increment", String.class);
            m.setAccessible(true);
            return (Long) m.invoke(tg, key);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
