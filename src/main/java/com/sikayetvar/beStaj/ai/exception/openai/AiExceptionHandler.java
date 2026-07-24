package com.sikayetvar.beStaj.ai.exception.openai;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * AI modülünde oluşan hataları anlamlı HTTP yanıtlarına çevirir.
 */
@RestControllerAdvice(basePackages = "com.sikayetvar.beStaj.ai")
public class AiExceptionHandler {

    @ExceptionHandler(OpenAiIntegrationException.class)
    public ProblemDetail handleOpenAiIntegrationException(OpenAiIntegrationException exception) {

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, exception.getMessage());
        problemDetail.setTitle("OpenAI isteği başarısız oldu");

        return problemDetail;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidationException(MethodArgumentNotValidException exception) {

        String detail = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(FieldError::getDefaultMessage)
                .orElse("Geçersiz istek");
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        problemDetail.setTitle("Geçersiz istek");

        return problemDetail;
    }
}
