package com.sikayetvar.beStaj.review.dto;

import java.util.List;

public record BookReviewsResponse(
        List<ReviewResponse> reviews,
        double averageRating,
        long reviewCount
) {
}
