package com.sikayetvar.beStaj.recommendation.controller;

import com.sikayetvar.beStaj.recommendation.dto.RecommendedBookResponse;
import com.sikayetvar.beStaj.recommendation.service.RecommendationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationService recommendationService;

    /**
     * Giriş yapmış kullanıcının favorilediği/yüksek puan verdiği kitaplara göre kişiselleştirilmiş
     * kitap önerileri üretir
     *
     * @param authentication Giriş yapmış kullanıcı bilgisi
     * @return Kayıt varsa 200 ve önerilen kitaplar, yoksa (yeterli veri yoksa) 204
     */
    @GetMapping("/api/recommendations")
    public ResponseEntity<List<RecommendedBookResponse>> getRecommendations(Authentication authentication) {

        List<RecommendedBookResponse> recommendations =
                recommendationService.getRecommendationsForUser(authentication.getName());

        return recommendations.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(recommendations);
    }
}
