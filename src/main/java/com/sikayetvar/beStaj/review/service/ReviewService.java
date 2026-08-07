package com.sikayetvar.beStaj.review.service;

import com.sikayetvar.beStaj.review.dto.BookReviewsResponse;
import com.sikayetvar.beStaj.review.dto.ReviewCreateRequest;
import com.sikayetvar.beStaj.review.dto.ReviewResponse;
import com.sikayetvar.beStaj.review.dto.ReviewUpdateRequest;
import com.sikayetvar.beStaj.review.dto.SentimentResponse;

public interface ReviewService {

    ReviewResponse createReview(Long bookId, ReviewCreateRequest request, String username);

    BookReviewsResponse getReviewsForBook(Long bookId);

    ReviewResponse updateReview(Long reviewId, ReviewUpdateRequest request, String username);

    void deleteReview(Long reviewId, String username, boolean isAdmin);

    SentimentResponse analyzeSentiment(Long reviewId);

    SentimentResponse getSentiment(Long reviewId);
}
