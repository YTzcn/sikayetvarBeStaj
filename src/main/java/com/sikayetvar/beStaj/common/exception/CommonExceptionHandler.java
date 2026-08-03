package com.sikayetvar.beStaj.common.exception;

import com.sikayetvar.beStaj.ai.exception.openai.OpenAiIntegrationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Slf4j
public class CommonExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleResourceNotFoundException(ResourceNotFoundException exception) {

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        problemDetail.setTitle("Kayıt bulunamadı");

        return problemDetail;
    }

    // bu ikisi eskiden AiExceptionHandler'daydı ama artık book modülünden de fırlayabiliyor
    // ai'a özel değil genel hatalar oldukları için ayrı bir handler yerine buraya taşıdım AiExceptionHandler'ı da sildim
    @ExceptionHandler(OpenAiIntegrationException.class)
    public ProblemDetail handleOpenAiIntegrationException(OpenAiIntegrationException exception) {

        log.error(exception.getMessage(), exception);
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
