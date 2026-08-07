package com.sikayetvar.beStaj.review.controller;

import com.sikayetvar.beStaj.review.dto.BookReviewsResponse;
import com.sikayetvar.beStaj.review.dto.ReviewCreateRequest;
import com.sikayetvar.beStaj.review.dto.ReviewResponse;
import com.sikayetvar.beStaj.review.dto.ReviewUpdateRequest;
import com.sikayetvar.beStaj.review.dto.SentimentResponse;
import com.sikayetvar.beStaj.review.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Validated
public class ReviewController {

    private final ReviewService reviewService;

    /**
     * Verilen kitaba giriş yapmış kullanıcı adına bir değerlendirme (1-5 puan + yorum) ekler
     *
     * @param bookId  Değerlendirilecek kitabın id değeri
     * @param request Puan ve yorum bilgisi
     * @return Oluşturulan değerlendirme
     */
    @PostMapping("/api/books/{bookId}/reviews")
    public ResponseEntity<ReviewResponse> createReview(
            @PathVariable Long bookId,
            @Valid @RequestBody ReviewCreateRequest request,
            Authentication authentication) {

        ReviewResponse created = reviewService.createReview(bookId, request, authentication.getName());

        return ResponseEntity.status(HttpStatus.CREATED)
                .header("ReviewId", created.id().toString())
                .body(created);
    }

    /**
     * Verilen kitabın tüm değerlendirmelerini ve ortalama puanını döner
     *
     * @param bookId Kitabın id değeri
     * @return Değerlendirme listesi, ortalama puan ve toplam değerlendirme sayısı
     */
    @GetMapping("/api/books/{bookId}/reviews")
    public BookReviewsResponse getReviews(@PathVariable Long bookId) {

        return reviewService.getReviewsForBook(bookId);
    }

    /**
     * Giriş yapmış kullanıcının kendi değerlendirmesini günceller
     *
     * @param id      Güncellenecek değerlendirmenin id değeri
     * @param request Yeni puan ve yorum bilgisi
     * @return Güncellenmiş değerlendirme
     */
    @PutMapping("/api/reviews/{id}")
    public ReviewResponse updateReview(
            @PathVariable Long id,
            @Valid @RequestBody ReviewUpdateRequest request,
            Authentication authentication) {

        return reviewService.updateReview(id, request, authentication.getName());
    }

    /**
     * Giriş yapmış kullanıcının kendi değerlendirmesini (ADMIN ise herhangi bir değerlendirmeyi) siler
     *
     * @param id Silinecek değerlendirmenin id değeri
     */
    @DeleteMapping("/api/reviews/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteReview(@PathVariable Long id, Authentication authentication) {

        boolean isAdmin = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_ADMIN"::equals);
        reviewService.deleteReview(id, authentication.getName(), isAdmin);
    }

    /**
     * Değerlendirmenin yorum metnini AI ile analiz edip duygu + kısa özet üretir ve kaydeder.
     * Daha önce üretilmişse tekrar AI'a gitmeden mevcut sonucu döner.
     *
     * @param id Duygu analizi üretilecek değerlendirmenin id değeri
     * @return Değerlendirmenin duygu analizi sonucu
     */
    @PostMapping("/api/reviews/{id}/sentiment")
    public ResponseEntity<?> analyzeSentiment(@PathVariable Long id) {

        return ResponseEntity.ok(reviewService.analyzeSentiment(id));
    }

    /**
     * Değerlendirmenin kayıtlı duygu analizi sonucunu döner, hiçbir zaman AI'a gitmez.
     *
     * @param id Duygu analizi getirilecek değerlendirmenin id değeri
     * @return Değerlendirmenin kayıtlı duygu analizi sonucu (henüz üretilmemişse alanlar boş/null)
     */
    @GetMapping("/api/reviews/{id}/sentiment")
    public SentimentResponse getSentiment(@PathVariable Long id) {

        return reviewService.getSentiment(id);
    }
}
