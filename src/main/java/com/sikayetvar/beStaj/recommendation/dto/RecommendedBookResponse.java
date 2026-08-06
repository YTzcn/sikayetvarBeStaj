package com.sikayetvar.beStaj.recommendation.dto;

import com.sikayetvar.beStaj.book.dto.BookResponse;

public record RecommendedBookResponse(
        BookResponse book,
        double score
) {
}
