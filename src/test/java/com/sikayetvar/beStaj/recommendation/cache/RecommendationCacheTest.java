package com.sikayetvar.beStaj.recommendation.cache;

import com.sikayetvar.beStaj.book.dto.AuthorResponse;
import com.sikayetvar.beStaj.book.dto.BookResponse;
import com.sikayetvar.beStaj.recommendation.dto.RecommendedBookResponse;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class RecommendationCacheTest {

    @Test
    void get_returnsEmptyWhenNothingCached() {
        RecommendationCache cache = new RecommendationCache(new MutableClock(Instant.now()));

        assertThat(cache.get(1L)).isEmpty();
    }

    @Test
    void put_thenGet_returnsSameEntryWithinTtl() {
        MutableClock clock = new MutableClock(Instant.now());
        RecommendationCache cache = new RecommendationCache(clock);
        List<RecommendedBookResponse> recommendations = List.of(recommendation(1L, 3.0));

        cache.put(1L, recommendations, Set.of(10L));
        clock.advance(Duration.ofMinutes(9));

        Optional<RecommendationCache.CacheEntry> result = cache.get(1L);

        assertThat(result).isPresent();
        assertThat(result.get().recommendations()).isEqualTo(recommendations);
        assertThat(result.get().likedBookIdsSnapshot()).isEqualTo(Set.of(10L));
    }

    @Test
    void get_returnsEmptyAfterTtlExpires() {
        MutableClock clock = new MutableClock(Instant.now());
        RecommendationCache cache = new RecommendationCache(clock);

        cache.put(1L, List.of(recommendation(1L, 3.0)), Set.of(10L));
        clock.advance(Duration.ofMinutes(10).plusSeconds(1));

        assertThat(cache.get(1L)).isEmpty();
    }

    @Test
    void differentUsers_doNotAffectEachOther() {
        MutableClock clock = new MutableClock(Instant.now());
        RecommendationCache cache = new RecommendationCache(clock);
        List<RecommendedBookResponse> forUser1 = List.of(recommendation(1L, 3.0));
        List<RecommendedBookResponse> forUser2 = List.of(recommendation(2L, 4.0));

        cache.put(1L, forUser1, Set.of(10L));
        cache.put(2L, forUser2, Set.of(20L));

        assertThat(cache.get(1L).orElseThrow().recommendations()).isEqualTo(forUser1);
        assertThat(cache.get(2L).orElseThrow().recommendations()).isEqualTo(forUser2);
    }

    private static RecommendedBookResponse recommendation(Long bookId, double score) {
        BookResponse book = new BookResponse(bookId, "Kitap " + bookId, "isbn-" + bookId, 2000,
                List.of(new AuthorResponse(1L, "Yazar")));
        return new RecommendedBookResponse(book, score);
    }

    private static final class MutableClock extends Clock {

        private Instant instant;

        private MutableClock(Instant instant) {
            this.instant = instant;
        }

        void advance(Duration duration) {
            instant = instant.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
