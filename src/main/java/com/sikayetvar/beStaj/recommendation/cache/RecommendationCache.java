package com.sikayetvar.beStaj.recommendation.cache;

import com.sikayetvar.beStaj.recommendation.dto.RecommendedBookResponse;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Kullanıcı bazlı öneri sonuçlarını 10 dakika boyunca (expire-after-write) bellekte tutan basit bir cache.
 * Kısmi yenileme kararını (hangi kitapların yeni eklendiği) çağıran servis verir, bu sınıf sadece
 * son hesaplanan sonucu ve o an ki beğeni listesi anlık görüntüsünü saklar/döner.
 */
@Component
public class RecommendationCache {

    private static final Duration TTL = Duration.ofMinutes(10);

    private final Map<Long, CacheEntry> entries = new ConcurrentHashMap<>();
    private final Clock clock;

    public RecommendationCache() {
        this(Clock.systemUTC());
    }

    RecommendationCache(Clock clock) {
        this.clock = clock;
    }

    public Optional<CacheEntry> get(Long userId) {

        CacheEntry entry = entries.get(userId);
        if (entry == null)
            return Optional.empty();

        if (Duration.between(entry.computedAt(), clock.instant()).compareTo(TTL) > 0) {
            entries.remove(userId);
            return Optional.empty();
        }

        return Optional.of(entry);
    }

    public void put(Long userId, List<RecommendedBookResponse> recommendations, Set<Long> likedBookIdsSnapshot) {
        entries.put(userId, new CacheEntry(recommendations, Set.copyOf(likedBookIdsSnapshot), clock.instant()));
    }

    public record CacheEntry(
            List<RecommendedBookResponse> recommendations,
            Set<Long> likedBookIdsSnapshot,
            Instant computedAt
    ) {
    }
}
