package com.sikayetvar.beStaj.review.service;

import com.sikayetvar.beStaj.ai.service.AiChatService;
import com.sikayetvar.beStaj.auth.entity.Role;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewServiceImplTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private BookRepository bookRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AiChatService aiChatService;

    @Mock
    private TransactionTemplate transactionTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private ReviewServiceImpl reviewService;

    @BeforeEach
    void setUp() {
        reviewService = new ReviewServiceImpl(
                reviewRepository, bookRepository, userRepository, aiChatService, transactionTemplate, objectMapper);
    }

    private void stubTransactionTemplateToRunCallback() {
        when(transactionTemplate.execute(ArgumentMatchers.<TransactionCallback<SentimentResponse>>any()))
                .thenAnswer(invocation -> {
                    TransactionCallback<SentimentResponse> callback = invocation.getArgument(0);
                    return callback.doInTransaction(null);
                });
    }

    @Test
    void createReview_savesAndReturnsResponse() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        ReviewCreateRequest request = new ReviewCreateRequest(5, "Harika bir kitap");

        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(userRepository.findByUsername("ahmet")).thenReturn(Optional.of(user));
        when(reviewRepository.findByBookIdAndUserId(1L, null)).thenReturn(Optional.empty());
        when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ReviewResponse response = reviewService.createReview(1L, request, "ahmet");

        assertThat(response.rating()).isEqualTo(5);
        assertThat(response.comment()).isEqualTo("Harika bir kitap");
        assertThat(response.username()).isEqualTo("ahmet");
    }

    @Test
    void createReview_throwsWhenBookNotFound() {
        ReviewCreateRequest request = new ReviewCreateRequest(5, "Yorum");
        when(bookRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reviewService.createReview(99L, request, "ahmet"))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(reviewRepository, never()).save(any(Review.class));
    }

    @Test
    void createReview_throwsWhenUserAlreadyReviewedBook() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Review existing = new Review(book, user, 4, "Önceki yorum");
        ReviewCreateRequest request = new ReviewCreateRequest(5, "Yeni yorum");

        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(userRepository.findByUsername("ahmet")).thenReturn(Optional.of(user));
        when(reviewRepository.findByBookIdAndUserId(1L, null)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> reviewService.createReview(1L, request, "ahmet"))
                .isInstanceOf(DuplicateReviewException.class);

        verify(reviewRepository, never()).save(any(Review.class));
    }

    @Test
    void getReviewsForBook_returnsReviewsWithAverageRating() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Review review = new Review(book, user, 4, "İyi");

        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(reviewRepository.findByBookIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(review));
        when(reviewRepository.averageRatingForBook(1L)).thenReturn(4.0);
        when(reviewRepository.countByBookId(1L)).thenReturn(1L);

        BookReviewsResponse response = reviewService.getReviewsForBook(1L);

        assertThat(response.reviews()).hasSize(1);
        assertThat(response.averageRating()).isEqualTo(4.0);
        assertThat(response.reviewCount()).isEqualTo(1L);
    }

    @Test
    void getReviewsForBook_returnsZeroAverageWhenNoReviews() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);

        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(reviewRepository.findByBookIdOrderByCreatedAtDesc(1L)).thenReturn(List.of());
        when(reviewRepository.averageRatingForBook(1L)).thenReturn(null);
        when(reviewRepository.countByBookId(1L)).thenReturn(0L);

        BookReviewsResponse response = reviewService.getReviewsForBook(1L);

        assertThat(response.reviews()).isEmpty();
        assertThat(response.averageRating()).isEqualTo(0.0);
    }

    @Test
    void getReviewsForBook_throwsWhenBookNotFound() {
        when(bookRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reviewService.getReviewsForBook(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateReview_updatesRatingAndCommentWhenOwner() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Review review = new Review(book, user, 3, "Fena değil");
        ReviewUpdateRequest request = new ReviewUpdateRequest(5, "Aslında harikaymış");

        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));

        ReviewResponse response = reviewService.updateReview(1L, request, "ahmet");

        assertThat(response.rating()).isEqualTo(5);
        assertThat(response.comment()).isEqualTo("Aslında harikaymış");
    }

    @Test
    void updateReview_throwsWhenNotOwner() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Review review = new Review(book, user, 3, "Fena değil");
        ReviewUpdateRequest request = new ReviewUpdateRequest(5, "Başkasının yorumu");

        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));

        assertThatThrownBy(() -> reviewService.updateReview(1L, request, "mehmet"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void updateReview_throwsWhenNotFound() {
        ReviewUpdateRequest request = new ReviewUpdateRequest(5, "Yorum");
        when(reviewRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reviewService.updateReview(99L, request, "ahmet"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteReview_marksOwnReviewAsDeletedWithoutPhysicalDeletion() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Review review = new Review(book, user, 3, "Fena değil");
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));

        reviewService.deleteReview(1L, "ahmet", false);

        assertThat(review.isDeleted()).isTrue();
        verify(reviewRepository, never()).delete(any(Review.class));
    }

    @Test
    void deleteReview_adminCanDeleteAnyReview() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Review review = new Review(book, user, 3, "Fena değil");
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));

        reviewService.deleteReview(1L, "baskaAdmin", true);

        assertThat(review.isDeleted()).isTrue();
    }

    @Test
    void deleteReview_throwsWhenNotOwnerAndNotAdmin() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Review review = new Review(book, user, 3, "Fena değil");
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));

        assertThatThrownBy(() -> reviewService.deleteReview(1L, "mehmet", false))
                .isInstanceOf(AccessDeniedException.class);

        assertThat(review.isDeleted()).isFalse();
        verify(reviewRepository, never()).delete(any(Review.class));
    }

    @Test
    void deleteReview_throwsWhenNotFound() {
        when(reviewRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reviewService.deleteReview(99L, "ahmet", false))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void analyzeSentiment_generatesAndPersistsWhenNotYetAnalyzed() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Review review = new Review(book, user, 5, "Harika bir kitap, çok beğendim");
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));
        when(aiChatService.getChatReply(anyString(), anyString()))
                .thenReturn("{\"sentiment\":\"POSITIVE\",\"summary\":\"Okuyucu kitabı çok beğenmiş.\"}");
        stubTransactionTemplateToRunCallback();

        SentimentResponse response = reviewService.analyzeSentiment(1L);

        assertThat(response.sentiment()).isEqualTo(Sentiment.POSITIVE);
        assertThat(response.summary()).isEqualTo("Okuyucu kitabı çok beğenmiş.");
        assertThat(review.getSentiment()).isEqualTo(Sentiment.POSITIVE);
    }

    @Test
    void analyzeSentiment_returnsExistingResultWithoutCallingAiWhenAlreadyAnalyzed() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Review review = new Review(book, user, 5, "Harika bir kitap");
        review.assignSentiment(Sentiment.POSITIVE, "Zaten üretilmiş özet");
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));

        SentimentResponse response = reviewService.analyzeSentiment(1L);

        assertThat(response.summary()).isEqualTo("Zaten üretilmiş özet");
        verifyNoInteractionsWithAi();
    }

    @Test
    void analyzeSentiment_throwsWhenReviewNotFound() {
        when(reviewRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reviewService.analyzeSentiment(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void analyzeSentiment_throwsWhenCommentIsBlank() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Review review = new Review(book, user, 5, "   ");
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));

        assertThatThrownBy(() -> reviewService.analyzeSentiment(1L))
                .isInstanceOf(EmptyReviewCommentException.class);

        verifyNoInteractionsWithAi();
    }

    @Test
    void analyzeSentiment_throwsWhenAiReturnsInvalidJson() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Review review = new Review(book, user, 5, "Harika bir kitap");
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));
        when(aiChatService.getChatReply(anyString(), anyString())).thenReturn("bu json değil");

        assertThatThrownBy(() -> reviewService.analyzeSentiment(1L))
                .isInstanceOf(SentimentParsingException.class);
    }

    @Test
    void analyzeSentiment_throwsWhenAiReturnsInvalidSentimentValue() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Review review = new Review(book, user, 5, "Harika bir kitap");
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));
        when(aiChatService.getChatReply(anyString(), anyString()))
                .thenReturn("{\"sentiment\":\"COOL\",\"summary\":\"Özet\"}");

        assertThatThrownBy(() -> reviewService.analyzeSentiment(1L))
                .isInstanceOf(SentimentParsingException.class);
    }

    @Test
    void analyzeSentiment_throwsWhenSummaryTooLong() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Review review = new Review(book, user, 5, "Harika bir kitap");
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));
        String tooLongSummary = "a".repeat(121);
        when(aiChatService.getChatReply(anyString(), anyString()))
                .thenReturn("{\"sentiment\":\"POSITIVE\",\"summary\":\"" + tooLongSummary + "\"}");

        assertThatThrownBy(() -> reviewService.analyzeSentiment(1L))
                .isInstanceOf(SentimentParsingException.class);
    }

    @Test
    void getSentiment_returnsStoredResult() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Review review = new Review(book, user, 5, "Harika bir kitap");
        review.assignSentiment(Sentiment.NEGATIVE, "Olumsuz bir özet");
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));

        SentimentResponse response = reviewService.getSentiment(1L);

        assertThat(response.sentiment()).isEqualTo(Sentiment.NEGATIVE);
        assertThat(response.summary()).isEqualTo("Olumsuz bir özet");
    }

    @Test
    void getSentiment_returnsNullFieldsWhenNotYetAnalyzed() {
        Book book = new Book("Simyacı", "978-0000000009", 1988);
        User user = new User("ahmet", "hash", Role.USER);
        Review review = new Review(book, user, 5, "Harika bir kitap");
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));

        SentimentResponse response = reviewService.getSentiment(1L);

        assertThat(response.sentiment()).isNull();
        assertThat(response.summary()).isNull();
    }

    @Test
    void getSentiment_throwsWhenReviewNotFound() {
        when(reviewRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reviewService.getSentiment(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private void verifyNoInteractionsWithAi() {
        verifyNoInteractions(aiChatService);
    }
}
