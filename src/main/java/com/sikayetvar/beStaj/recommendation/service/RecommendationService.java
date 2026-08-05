package com.sikayetvar.beStaj.recommendation.service;

import com.sikayetvar.beStaj.recommendation.dto.RecommendedBookResponse;

import java.util.List;

public interface RecommendationService {

    List<RecommendedBookResponse> getRecommendationsForUser(String username);
}
