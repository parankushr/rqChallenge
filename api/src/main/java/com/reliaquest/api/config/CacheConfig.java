package com.reliaquest.api.config;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
@ConditionalOnProperty(name = "employee.cache.enabled", havingValue = "true")
public class CacheConfig {

    @Value("${employee.cache.ttl-seconds:300}")
    private long ttlSeconds;

    @Bean
    public EmployeeCache employeeCache() {
        log.info("Initializing employee cache with TTL of {} seconds", ttlSeconds);
        return new EmployeeCache(ttlSeconds);
    }

    @Getter
    public static class EmployeeCache {
        private final Map<String, CacheEntry<?>> cache = new ConcurrentHashMap<>();
        private final long ttlSeconds;

        public EmployeeCache(long ttlSeconds) {
            this.ttlSeconds = ttlSeconds;
        }

        public <T> void put(String key, T value) {
            cache.put(key, new CacheEntry<>(value, Instant.now().plusSeconds(ttlSeconds)));
            log.debug("Cached entry with key: {}", key);
        }

        @SuppressWarnings("unchecked")
        public <T> T get(String key) {
            CacheEntry<?> entry = cache.get(key);
            if (entry == null) {
                log.debug("Cache miss for key: {}", key);
                return null;
            }

            if (entry.isExpired()) {
                cache.remove(key);
                log.debug("Cache entry expired for key: {}", key);
                return null;
            }

            log.debug("Cache hit for key: {}", key);
            return (T) entry.getValue();
        }

        public void delete(String key) {
            cache.remove(key);
            log.debug("Evicted cache entry with key: {}", key);
        }

        public void clear() {
            cache.clear();
            log.debug("Evicted all cache entries");
        }

        public int size() {
            return cache.size();
        }

        private static class CacheEntry<T> {
            private final T value;
            private final Instant expiryTime;

            public CacheEntry(T value, Instant expiryTime) {
                this.value = value;
                this.expiryTime = expiryTime;
            }

            public T getValue() {
                return value;
            }

            public boolean isExpired() {
                return Instant.now().isAfter(expiryTime);
            }
        }
    }
}
