package com.sikayetvar.beStaj.review.service;

import com.sikayetvar.beStaj.auth.entity.User;
import com.sikayetvar.beStaj.auth.repository.UserRepository;
import com.sikayetvar.beStaj.book.entity.Book;
import com.sikayetvar.beStaj.book.repository.BookRepository;
import com.sikayetvar.beStaj.common.exception.ResourceNotFoundException;
import com.sikayetvar.beStaj.review.dto.BookReviewsResponse;
import com.sikayetvar.beStaj.review.dto.ReviewCreateRequest;
import com.sikayetvar.beStaj.review.dto.ReviewResponse;
import com.sikayetvar.beStaj.review.dto.ReviewUpdateRequest;
import com.sikayetvar.beStaj.review.entity.Review;
import com.sikayetvar.beStaj.review.exception.DuplicateReviewException;
import com.sikayetvar.beStaj.review.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public ReviewResponse createReview(Long bookId, ReviewCreateRequest request, String username) {

        Book book = findBookOrThrow(bookId);
        User user = findUserOrThrow(username);

        reviewRepository.findByBookIdAndUserId(bookId, user.getId())
                .ifPresent(existing -> {
                    throw new DuplicateReviewException(bookId);
                });

        Review review = new Review(book, user, request.rating(), request.comment());
        Review saved = reviewRepository.save(review);

        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public BookReviewsResponse getReviewsForBook(Long bookId) {

        findBookOrThrow(bookId);

        List<ReviewResponse> reviews = reviewRepository.findByBookIdOrderByCreatedAtDesc(bookId).stream()
                .map(this::toResponse)
                .toList();
        Double averageRating = reviewRepository.averageRatingForBook(bookId);
        long reviewCount = reviewRepository.countByBookId(bookId);

        return new BookReviewsResponse(reviews, averageRating == null ? 0.0 : averageRating, reviewCount);
    }

    @Override
    @Transactional
    public ReviewResponse updateReview(Long reviewId, ReviewUpdateRequest request, String username) {

        Review review = findReviewOrThrow(reviewId);
        requireOwner(review, username);
        review.setRating(request.rating());
        review.setComment(request.comment());

        return toResponse(review);
    }

    @Override
    @Transactional
    public void deleteReview(Long reviewId, String username, boolean isAdmin) {

        Review review = findReviewOrThrow(reviewId);
        if (!isAdmin)
            requireOwner(review, username);

        review.delete();
    }

    private Book findBookOrThrow(Long bookId) {
        return bookRepository.findById(bookId).orElseThrow(() -> new ResourceNotFoundException("kitap", bookId));
    }

    private User findUserOrThrow(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("kullanıcı", username));
    }

    private Review findReviewOrThrow(Long reviewId) {
        return reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("değerlendirme", reviewId));
    }

    private void requireOwner(Review review, String username) {
        if (!review.getUser().getUsername().equals(username))
            throw new AccessDeniedException("Bu değerlendirme size ait değil.");
    }

    private ReviewResponse toResponse(Review review) {
        return new ReviewResponse(
                review.getId(),
                review.getBook().getId(),
                review.getUser().getUsername(),
                review.getRating(),
                review.getComment(),
                review.getCreatedAt());
    }
}
