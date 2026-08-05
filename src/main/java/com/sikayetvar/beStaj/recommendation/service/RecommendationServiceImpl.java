package com.sikayetvar.beStaj.recommendation.service;

import com.sikayetvar.beStaj.auth.entity.User;
import com.sikayetvar.beStaj.auth.repository.UserRepository;
import com.sikayetvar.beStaj.book.dto.AuthorResponse;
import com.sikayetvar.beStaj.book.dto.BookResponse;
import com.sikayetvar.beStaj.book.entity.Author;
import com.sikayetvar.beStaj.book.entity.Book;
import com.sikayetvar.beStaj.book.repository.BookRepository;
import com.sikayetvar.beStaj.common.exception.ResourceNotFoundException;
import com.sikayetvar.beStaj.favorite.repository.FavoriteRepository;
import com.sikayetvar.beStaj.recommendation.dto.RecommendedBookResponse;
import com.sikayetvar.beStaj.review.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class RecommendationServiceImpl implements RecommendationService {

    private static final int MIN_RATING = 4;
    private static final double CO_OCCURRENCE_WEIGHT = 3.0;
    private static final double SHARED_AUTHOR_WEIGHT = 2.0;
    private static final double SHARED_TAG_WEIGHT = 1.0;
    private static final int DEFAULT_LIMIT = 5;

    private final BookRepository bookRepository;
    private final ReviewRepository reviewRepository;
    private final FavoriteRepository favoriteRepository;
    private final UserRepository userRepository;

    /**
     * Kullanıcının favorilediği/yüksek puan verdiği kitaplara göre hibrit (collaborative + content-based)
     * bir skorlama ile kişiselleştirilmiş kitap önerileri üretir. Harici bir arama/öneri altyapısı
     * kullanılmaz, mevcut Review/Favorite/Book verisi üzerinde çalışır: co-occurrence (aynı beğeniye
     * sahip kullanıcıların başka neyi beğendiği) ve ortak yazar/etiket sinyalleri birleştirilir.
     *
     * @param username Önerilerin üretileceği, giriş yapmış kullanıcının kullanıcı adı
     * @return Skora göre azalan sırada en fazla {@value DEFAULT_LIMIT} öneri, kullanıcının hiç
     *         favori/yüksek puanlı kitabı yoksa (cold start) boş liste
     */
    @Override
    @Transactional(readOnly = true)
    public List<RecommendedBookResponse> getRecommendationsForUser(String username) {

        User user = findUserOrThrow(username);
        Set<Long> likedBookIds = likedBookIdsOf(user.getId());

        if (likedBookIds.isEmpty())
            return List.of();

        Map<Long, Double> scores = new HashMap<>();
        addCollaborativeScores(likedBookIds, scores);
        addContentBasedScores(likedBookIds, scores);
        likedBookIds.forEach(scores::remove);

        return scores.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(DEFAULT_LIMIT)
                .map(entry -> toRecommendedBookResponse(entry.getKey(), entry.getValue()))
                .toList();
    }

    private void addCollaborativeScores(Set<Long> likedBookIds, Map<Long, Double> scores) {

        // Önce TÜM beğenilen kitapların "kim beğenmiş" listeleri birleştirilir (union, dedup) - aksi halde
        // birden fazla kitabımızı paylaşan aynı kişi birden fazla kez sayılır ve gereksiz yere ağırlık kazanır
        Set<Long> signalUserIds = new HashSet<>();
        for (Long likedBookId : likedBookIds) {
            signalUserIds.addAll(favoriteRepository.findUserIdsByBookId(likedBookId));
            signalUserIds.addAll(
                    reviewRepository.findUserIdsByBookIdAndRatingGreaterThanEqual(likedBookId, MIN_RATING));
        }

        for (Long signalUserId : signalUserIds) {
            for (Long candidateId : likedBookIdsOf(signalUserId)) {
                if (likedBookIds.contains(candidateId))
                    continue;
                scores.merge(candidateId, CO_OCCURRENCE_WEIGHT, Double::sum);
            }
        }
    }

    private void addContentBasedScores(Set<Long> likedBookIds, Map<Long, Double> scores) {

        List<Book> likedBooks = bookRepository.findAllById(likedBookIds);

        for (Book candidate : bookRepository.findAll()) {
            if (likedBookIds.contains(candidate.getId()))
                continue;

            long sharedAuthors = 0;
            long sharedTags = 0;
            for (Book likedBook : likedBooks) {
                sharedAuthors += countIntersection(
                        likedBook.getAuthors().stream().map(Author::getId).toList(),
                        candidate.getAuthors().stream().map(Author::getId).toList());
                sharedTags += countIntersection(likedBook.getTags(), candidate.getTags());
            }

            if (sharedAuthors > 0 || sharedTags > 0)
                scores.merge(candidate.getId(),
                        sharedAuthors * SHARED_AUTHOR_WEIGHT + sharedTags * SHARED_TAG_WEIGHT, Double::sum);
        }
    }

    private Set<Long> likedBookIdsOf(Long userId) {
        Set<Long> ids = new HashSet<>(favoriteRepository.findBookIdsByUserId(userId));
        ids.addAll(reviewRepository.findBookIdsByUserIdAndRatingGreaterThanEqual(userId, MIN_RATING));
        return ids;
    }

    private static <T> long countIntersection(Collection<T> first, Collection<T> second) {
        return first.stream().filter(second::contains).count();
    }

    private User findUserOrThrow(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("kullanıcı", username));
    }

    private RecommendedBookResponse toRecommendedBookResponse(Long bookId, double score) {

        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new ResourceNotFoundException("kitap", bookId));
        List<AuthorResponse> authors = book.getAuthors().stream()
                .map(author -> new AuthorResponse(author.getId(), author.getName()))
                .toList();
        BookResponse bookResponse = new BookResponse(
                book.getId(), book.getTitle(), book.getIsbn(), book.getPublishedYear(), authors);

        return new RecommendedBookResponse(bookResponse, score);
    }
}
