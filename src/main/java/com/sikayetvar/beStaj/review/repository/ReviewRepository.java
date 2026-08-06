package com.sikayetvar.beStaj.review.repository;

import com.sikayetvar.beStaj.review.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findByBookIdOrderByCreatedAtDesc(Long bookId);

    List<Review> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<Review> findByBookIdAndUserId(Long bookId, Long userId);

    long countByBookId(Long bookId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.book.id = :bookId")
    Double averageRatingForBook(@Param("bookId") Long bookId);

    @Query("SELECT r.user.id FROM Review r WHERE r.book.id = :bookId AND r.rating >= :minRating")
    List<Long> findUserIdsByBookIdAndRatingGreaterThanEqual(
            @Param("bookId") Long bookId, @Param("minRating") int minRating);

    @Query("SELECT r.book.id FROM Review r WHERE r.user.id = :userId AND r.rating >= :minRating")
    List<Long> findBookIdsByUserIdAndRatingGreaterThanEqual(
            @Param("userId") Long userId, @Param("minRating") int minRating);
}
