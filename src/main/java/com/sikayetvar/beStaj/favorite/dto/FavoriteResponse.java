package com.sikayetvar.beStaj.favorite.dto;

import java.time.Instant;

public record FavoriteResponse(
        Long id,
        Long bookId,
        Instant createdAt
) {
}
