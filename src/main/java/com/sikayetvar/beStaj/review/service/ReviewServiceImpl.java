package com.sikayetvar.beStaj.review.service;

import com.sikayetvar.beStaj.ai.service.AiChatService;
import com.sikayetvar.beStaj.auth.entity.User;
import com.sikayetvar.beStaj.auth.repository.UserRepository;
import com.sikayetvar.beStaj.book.entity.Book;
import com.sikayetvar.beStaj.book.repository.BookRepository;
import com.sikayetvar.beStaj.common.exception.ResourceNotFoundException;
import com.sikayetvar.beStaj.review.dto.BookReviewsResponse;
import com.sikayetvar.beStaj.review.dto.ReviewCreateRequest;
import com.sikayetvar.beStaj.review.dto.ReviewResponse;
import com.sikayetvar.beStaj.review.dto.ReviewUpdateRequest;
import com.sikayetvar.beStaj.review.dto.SentimentResponse;
import com.sikayetvar.beStaj.review.entity.Review;
import com.sikayetvar.beStaj.review.entity.Sentiment;
import com.sikayetvar.beStaj.review.exception.DuplicateReviewException;
import com.sikayetvar.beStaj.review.exception.EmptyReviewCommentException;
import com.sikayetvar.beStaj.review.exception.SentimentParsingException;
import com.sikayetvar.beStaj.review.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    static final String SENTIMENT_SYSTEM_PROMPT =
            "Sen bir kitap yorumu duygu analizi asistanısın. Sana verilen yorum metnini analiz et. "
                    + "Yanıtı SADECE şu JSON formatında ver, başka açıklama ekleme: "
                    + "{\"sentiment\":\"POSITIVE veya NEUTRAL veya NEGATIVE\",\"summary\":\"...\"}. "
                    + "sentiment alanı yalnızca POSITIVE, NEUTRAL veya NEGATIVE değerlerinden biri olabilir. "
                    + "summary alanı yorumun en fazla 120 karakterlik, Türkçe, tek cümlelik bir özeti olmalı.";

    private final ReviewRepository reviewRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;
    private final AiChatService aiChatService;
    private final TransactionTemplate transactionTemplate;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public ReviewResponse createReview(Long bookId, ReviewCreateRequest request, String username) {

        Book book = findBookOrThrow(bookId);
        User user = findUserOrThrow(username);

        reviewRepository.findByBookIdAndUserId(bookId, user.getId())
                .ifPresent(existing -> {
                    throw new DuplicateReviewException(bookId);
                });

        Review review = new Review(book, user, request.rating(), request.comment());
        Review saved = reviewRepository.save(review);

        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public BookReviewsResponse getReviewsForBook(Long bookId) {

        findBookOrThrow(bookId);

        List<ReviewResponse> reviews = reviewRepository.findByBookIdOrderByCreatedAtDesc(bookId).stream()
                .map(this::toResponse)
                .toList();
        Double averageRating = reviewRepository.averageRatingForBook(bookId);
        long reviewCount = reviewRepository.countByBookId(bookId);

        return new BookReviewsResponse(reviews, averageRating == null ? 0.0 : averageRating, reviewCount);
    }

    @Override
    @Transactional
    public ReviewResponse updateReview(Long reviewId, ReviewUpdateRequest request, String username) {

        Review review = findReviewOrThrow(reviewId);
        requireOwner(review, username);
        review.setRating(request.rating());
        review.setComment(request.comment());

        return toResponse(review);
    }

    @Override
    @Transactional
    public void deleteReview(Long reviewId, String username, boolean isAdmin) {

        Review review = findReviewOrThrow(reviewId);
        if (!isAdmin)
            requireOwner(review, username);

        review.delete();
    }

    /**
     * Değerlendirmenin yorum metnini AI ile analiz edip duygu (POSITIVE/NEUTRAL/NEGATIVE) + kısa özet
     * üretir, kalıcı olarak kaydeder. Daha önce üretilmişse tekrar AI'a gitmeden mevcut sonucu döner.
     * OpenAI çağrısı transaction dışında yapılır, sadece veritabanı yazımı transaction içindedir.
     *
     * @param reviewId Duygu analizi üretilecek değerlendirmenin id değeri
     * @return Değerlendirmenin duygu analizi sonucu
     */
    @Override
    public SentimentResponse analyzeSentiment(Long reviewId) {

        Review review = findReviewOrThrow(reviewId);

        if (review.getSentiment() != null)
            return toSentimentResponse(review);

        requireNonBlankComment(review);

        SentimentPayload payload = parseSentiment(
                aiChatService.getChatReply(SENTIMENT_SYSTEM_PROMPT, review.getComment()));
        log.info("Değerlendirme {} için duygu analizi üretildi: {}", reviewId, payload.sentiment());

        return transactionTemplate.execute(status -> {
            Review freshReview = findReviewOrThrow(reviewId);
            freshReview.assignSentiment(payload.sentiment(), payload.summary());
            return toSentimentResponse(freshReview);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public SentimentResponse getSentiment(Long reviewId) {
        return toSentimentResponse(findReviewOrThrow(reviewId));
    }

    private void requireNonBlankComment(Review review) {
        if (review.getComment() == null || review.getComment().isBlank())
            throw new EmptyReviewCommentException(
                    "Yorum metni olmayan bir değerlendirme için duygu analizi yapılamaz.");
    }

    private SentimentPayload parseSentiment(String reply) {

        SentimentPayload payload;
        try {
            payload = objectMapper.readValue(reply, SentimentPayload.class);
        } catch (JacksonException exception) {
            log.error(exception.getMessage(), exception);
            throw new SentimentParsingException("OpenAI modelinden geçerli bir JSON yanıtı alınamadı.", exception);
        }

        if (payload.sentiment() == null)
            throw new SentimentParsingException("OpenAI modelinden geçerli bir duygu değeri alınamadı.");
        if (payload.summary() == null || payload.summary().isBlank())
            throw new SentimentParsingException("OpenAI modelinden özet alınamadı.");
        if (payload.summary().length() > 120)
            throw new SentimentParsingException("OpenAI modelinden alınan özet 120 karakterden uzun.");

        return payload;
    }

    private SentimentResponse toSentimentResponse(Review review) {
        return new SentimentResponse(review.getSentiment(), review.getSentimentSummary());
    }

    private record SentimentPayload(Sentiment sentiment, String summary) {
    }

    private Book findBookOrThrow(Long bookId) {
        return bookRepository.findById(bookId).orElseThrow(() -> new ResourceNotFoundException("kitap", bookId));
    }

    private User findUserOrThrow(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("kullanıcı", username));
    }

    private Review findReviewOrThrow(Long reviewId) {
        return reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("değerlendirme", reviewId));
    }

    private void requireOwner(Review review, String username) {
        if (!review.getUser().getUsername().equals(username))
            throw new AccessDeniedException("Bu değerlendirme size ait değil.");
    }

    private ReviewResponse toResponse(Review review) {
        return new ReviewResponse(
                review.getId(),
                review.getBook().getId(),
                review.getUser().getUsername(),
                review.getRating(),
                review.getComment(),
                review.getCreatedAt());
    }
}
