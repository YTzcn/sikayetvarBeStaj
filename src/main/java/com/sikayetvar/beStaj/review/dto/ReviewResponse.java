package com.sikayetvar.beStaj.review.dto;

import java.time.Instant;

public record ReviewResponse(
        Long id,
        Long bookId,
        String username,
        Integer rating,
        String comment,
        Instant createdAt
) {
}
