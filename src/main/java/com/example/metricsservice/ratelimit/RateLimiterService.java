package com.example.metricsservice.ratelimit;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Service
public class RateLimiterService {

    private final Cache<String, Bucket> clientBuckets;
    private final Bucket globalPostBucket;
    private final int clientLimit;

    public RateLimiterService(
            @Value("${app.rate-limit.client-limit-per-second:10}") int clientLimit,
            @Value("${app.rate-limit.global-post-limit-per-second:1000}") int globalPostLimit,
            @Value("${app.rate-limit.cache-ttl-hours:1}") int cacheTtlHours,
            @Value("${app.rate-limit.cache-max-size:100000}") long cacheMaxSize
    ) {
        this.clientLimit = clientLimit;
        this.clientBuckets = Caffeine.newBuilder()
                .maximumSize(cacheMaxSize)
                .expireAfterAccess(cacheTtlHours, TimeUnit.HOURS)
                .build();

        var globalLimitBandwidth = Bandwidth.builder()
                .capacity(globalPostLimit)
                .refillGreedy(globalPostLimit, Duration.ofSeconds(1))
                .build();

        this.globalPostBucket = Bucket.builder()
                .addLimit(globalLimitBandwidth)
                .build();
    }

    /**
     * Выполняет проверку и списание токенов для входящего HTTP-запроса.
     * <p>
     * Проверка выполняется в два этапа:
     * 1. Проверяется и списывается токен из персонального бакета клиента.
     * 2. Для POST-запросов дополнительно проверяется бакет системы.
     *    Если глобальный лимит превышен, ранее списанный токен клиента возвращается обратно
     *
     * @param clientId уникальный идентификатор клиента из JWT
     * @param method HTTP-метод запроса (GET, POST и т.д.)
     */
    public boolean tryConsume(String clientId, String method) {
        String upperMethod = method.toUpperCase();

        var clientBucket = getClientBucket(clientId, upperMethod);
        if (!clientBucket.tryConsume(1)) {
            return false;
        }

        if (HttpMethod.POST.name().equals(upperMethod)) {
            if (!globalPostBucket.tryConsume(1)) {
                clientBucket.addTokens(1);
                return false;
            }
        }

        return true;
    }

    private Bucket getClientBucket(String clientId, String method) {
        String key = clientId + ":" + method;
        return clientBuckets.get(key, k -> createNewClientBucket());
    }

    private Bucket createNewClientBucket() {
        Bandwidth clientLimitBandwidth = Bandwidth.builder()
                .capacity(clientLimit)
                .refillGreedy(clientLimit, Duration.ofSeconds(1))
                .build();

        return Bucket.builder()
                .addLimit(clientLimitBandwidth)
                .build();
    }
}
