# 🕒 TimeGate

**TimeGate** is a lightweight Java library that limits how often a specific action can occur within a defined time window — for example, restricting login attempts or API requests.  
It uses **Redis** for distributed counting and **Caffeine** for efficient local synchronization.  
Fully compatible with **Spring Boot** and easy to integrate.

---

## 🚀 Features

- ⚡ **Redis-backed distributed limiter**
- 🧠 **Thread-safe synchronization** via Caffeine
- 🧩 **Spring Boot ready** (`@ConfigurationProperties`)
- ⏱️ **Automatic key expiration (TTL)**
- 💡 Simple API → `isAllowed()`

---

## 📦 Installation (Maven)

Add this dependency to your `pom.xml`:

```xml
<dependency>
    <groupId>work.mattie</groupId>
    <artifactId>timegate</artifactId>
    <version>1.0.0</version>
</dependency>
```
Add these dependencies if not already included:
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-redis</artifactId>
</dependency>

<dependency>
    <groupId>com.github.ben-manes.caffeine</groupId>
    <artifactId>caffeine</artifactId>
</dependency>

<dependency>
    <groupId>org.projectlombok</groupId>
    <artifactId>lombok</artifactId>
    <scope>provided</scope>
</dependency>
```
## ⚙️ Configuration

In your application.yml or application.properties:
```yaml
time-gate:
  key-prefix: limiter
  race-condition-maximum-size: 1000
  race-condition-expire-after-access: 10m
```
| Property                                       | Type       | Default | Description             |
| ---------------------------------------------- | ---------- | ------- | ----------------------- |
| `time-gate.key-prefix`                         | `String`   | —       | Prefix for Redis keys   |
| `time-gate.race-condition-maximum-size`        | `Integer`  | `1000`  | Max Caffeine cache size |
| `time-gate.race-condition-expire-after-access` | `Duration` | `10m`   | TTL for local sync keys |

## 💻 Usage Example
```java
import org.springframework.stereotype.Service;
import java.time.Duration;
import work.mattie.timegate.TimeGate;

@Service
public class LoginService {

    private final TimeGate timeGate;

    public LoginService(TimeGate timeGate) {
        this.timeGate = timeGate;
    }

    public boolean attemptLogin(String username) {
        boolean allowed = timeGate.isAllowed(
                "login:" + username,
                3,                      // Max 3 attempts
                Duration.ofMinutes(5)   // Within 5 minutes
        );

        if (!allowed) {
            System.out.println("Too many login attempts for " + username);
        }
        return allowed;
    }
}
```

## 🧩 Spring Boot Auto-Configuration
To make TimeGate available automatically via dependency injection, add this class:
```java
package work.mattie.timegate;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;

@Configuration
@ConditionalOnClass(StringRedisTemplate.class)
@EnableConfigurationProperties(TimeGateProp.class)
public class TimeGateAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public TimeGate timeGate(TimeGateProp props, StringRedisTemplate redisTemplate) {
        return new TimeGate(props, redisTemplate);
    }
}
```

## 🧪 Unit Tests
```java
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import java.time.Duration;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TimeGateTest {

    private StringRedisTemplate redisTemplate;
    private ValueOperations<String, String> valueOps;
    private TimeGate timeGate;

    @BeforeEach
    void setup() {
        redisTemplate = mock(StringRedisTemplate.class);
        valueOps = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);

        TimeGateProp prop = new TimeGateProp();
        prop.setKeyPrefix("test");
        timeGate = new TimeGate(prop, redisTemplate);
    }

    @Test
    void shouldAllowFirstAttempt() {
        when(valueOps.increment("test:user1")).thenReturn(1L);
        assertTrue(timeGate.isAllowed("user1", 3, Duration.ofMinutes(1)));
    }

    @Test
    void shouldBlockAfterLimitReached() {
        when(valueOps.increment("test:user2")).thenReturn(4L);
        assertFalse(timeGate.isAllowed("user2", 3, Duration.ofMinutes(1)));
    }
}
```
Run tests:
```shell
mvn test
```
## 🧠 How It Works
1. isAllowed(key, maxRetries, ttl) increments a Redis counter atomically.
2. On the first increment, it sets an expiration (ttl).
3. If the count exceeds maxRetries, it denies access.
4. Redis TTL automatically resets after expiration.
5. Local Caffeine cache ensures JVM threads synchronize without Redis overhead.

## 📁 Project Structure

```bash
src/
 ├── main/java/work/mattie/timegate/
 │   ├── TimeGate.java                # Core limiter
 │   ├── TimeGateProp.java            # Spring Boot config properties
 │   ├── TimeGateAutoConfiguration.java
 └── test/java/work/mattie/timegate/
     └── TimeGateTest.java
```
## 🔧 Dependencies
| Library                | Purpose                    |
| ---------------------- | -------------------------- |
| Spring Boot Data Redis | Redis connection           |
| Caffeine               | Local cache for sync       |
| JUnit 5                | Testing                    |
| Mockito                | Mock Redis for tests       |
| Lombok                 | Clean property boilerplate |

## 🧑‍💻 Author

Backend Engineer — 18+ years Java experience
Expert in Spring Boot, Redis, EJB, and scalable enterprise systems
GitHub: [Mattie Works](https://github.com/Mattie-Works/timegate#)

## 🪪 License
MIT License © 2025 Mattie-Work
```sql
Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the “Software”), to deal
in the Software without restriction...

```

🕒 **TimeGate** — simple, safe, and scalable access limiting for modern Java backends.