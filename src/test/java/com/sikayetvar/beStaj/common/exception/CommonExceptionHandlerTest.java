package com.sikayetvar.beStaj.common.exception;

import com.sikayetvar.beStaj.ai.exception.openai.OpenAiIntegrationException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CommonExceptionHandlerTest {

    private final CommonExceptionHandler handler = new CommonExceptionHandler();

    @Test
    void handleResourceNotFoundException_returnsNotFound() {
        ProblemDetail problemDetail = handler.handleResourceNotFoundException(
                new ResourceNotFoundException("kitap", 42L));

        assertThat(problemDetail.getStatus()).isEqualTo(HttpStatus.NOT_FOUND.value());
        assertThat(problemDetail.getDetail()).isEqualTo("ID'si 42 olan kitap bulunamadı.");
    }

    @Test
    void handleOpenAiIntegrationException_returnsBadGateway() {
        ProblemDetail problemDetail = handler.handleOpenAiIntegrationException(
                new OpenAiIntegrationException("OpenAI isteği gönderilirken bir hata oluştu."));

        assertThat(problemDetail.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY.value());
        assertThat(problemDetail.getDetail()).isEqualTo("OpenAI isteği gönderilirken bir hata oluştu.");
    }

    @Test
    void handleValidationException_returnsBadRequestWithFirstFieldErrorMessage() {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "chatRequest");
        bindingResult.addError(new FieldError("chatRequest", "message", "Mesaj alanı boş olamaz."));
        MethodArgumentNotValidException exception = mock(MethodArgumentNotValidException.class);
        when(exception.getBindingResult()).thenReturn(bindingResult);

        ProblemDetail problemDetail = handler.handleValidationException(exception);

        assertThat(problemDetail.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problemDetail.getDetail()).isEqualTo("Mesaj alanı boş olamaz.");
    }
}
