package com.sikayetvar.beStaj.review.dto;

import com.sikayetvar.beStaj.review.entity.Sentiment;

public record SentimentResponse(Sentiment sentiment, String summary) {
}
