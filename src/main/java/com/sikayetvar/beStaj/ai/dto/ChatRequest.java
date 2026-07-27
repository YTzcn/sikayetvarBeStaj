package com.sikayetvar.beStaj.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * İstemciden gelen sohbet isteğini temsil eder.
 *
 * @param message kullanıcının modele iletmek istediği mesaj metni
 */
public record ChatRequest(
        @NotBlank(message = "Mesaj alanı boş olamaz.")
        @Size(max = 2000, message = "Mesaj alanı en fazla 2000 karakter olabilir.")
        String message
) {
}
