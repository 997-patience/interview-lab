package com.example.knowledge.cache;

import com.example.knowledge.pojo.KnowledgeSource;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

@Component
public class KnowledgeSearchCache {
    private static final Duration TTL = Duration.ofMinutes(10);

    private final StringRedisTemplate redis;
    private final ObjectMapper json;
    private final boolean enabled;
    private final AtomicLong revision = new AtomicLong();
    private final String instanceId = UUID.randomUUID().toString();

    public KnowledgeSearchCache(StringRedisTemplate redis, ObjectMapper json,
                                @Value("${app.redis-enabled:false}") boolean enabled) {
        this.redis = redis;
        this.json = json;
        this.enabled = enabled;
    }

    public List<KnowledgeSource> getOrLoad(String query, Supplier<List<KnowledgeSource>> load) {
        if (!enabled) {
            return load.get();
        }
        // Use the same revision for the lookup and the write, even if a document changes during retrieval.
        String key = keyFor(query);
        var cached = read(key);
        if (cached.isPresent()) {
            return cached.get();
        }
        List<KnowledgeSource> result = load.get();
        try {
            redis.opsForValue().set(key, json.writeValueAsString(result), TTL);
        } catch (Exception ignored) {
            // Redis is optional. Keep the result already retrieved from the database.
        }
        return result;
    }

    public void invalidateAfterCommit() {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                revision.incrementAndGet();
            }
        });
    }

    public String status() {
        if (!enabled) {
            return "disabled";
        }
        try (var connection = Objects.requireNonNull(redis.getConnectionFactory()).getConnection()) {
            return "PONG".equals(connection.ping()) ? "connected" : "unavailable";
        } catch (Exception e) {
            return "unavailable";
        }
    }

    private Optional<List<KnowledgeSource>> read(String key) {
        try {
            String cached = redis.opsForValue().get(key);
            if (cached != null) {
                return Optional.ofNullable(json.readValue(cached, new TypeReference<List<KnowledgeSource>>() {}));
            }
        } catch (Exception ignored) {
            // A cache failure is treated as a miss.
        }
        return Optional.empty();
    }

    private String keyFor(String query) {
        try {
            var digest = MessageDigest.getInstance("SHA-256").digest(query.getBytes(StandardCharsets.UTF_8));
            return "interview:search:" + instanceId + ":" + revision.get() + ":" + HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
    }
}
