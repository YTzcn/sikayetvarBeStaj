package com.sikayetvar.beStaj.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewCreateRequest(
        @NotNull(message = "Puan boş olamaz")
        @Min(value = 1, message = "Puan en az 1 olmalıdır")
        @Max(value = 5, message = "Puan en fazla 5 olmalıdır")
        Integer rating,

        @Size(max = 1000, message = "Yorum en fazla 1000 karakter olabilir")
        String comment
) {
}
