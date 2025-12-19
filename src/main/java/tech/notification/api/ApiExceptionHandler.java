package tech.notification.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tech.notification.enums.Channel;
import tech.notification.service.ValidationException;

import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    public record ValidationErrorResponse(
            String error,
            String templateKey,
            Map<Channel, List<String>> detailsByChannel
    ) {}

    @ExceptionHandler(ValidationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ValidationErrorResponse handleValidation(ValidationException ex) {
        return new ValidationErrorResponse("VALIDATION_FAILED", ex.getTemplateKey(), ex.getDetailsByChannel());
    }
}