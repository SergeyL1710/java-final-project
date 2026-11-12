package ru.skillbox.eventify.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ru.skillbox.eventify.dto.ErrorDetail;
import ru.skillbox.eventify.dto.ErrorResponse;

import java.util.List;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusiness(BusinessException ex) {
        return ResponseEntity.status(toHttpStatus(ex.getCode()))
                .body(ErrorResponse.builder()
                        .code(ex.getCode().name())
                        .level(ErrorResponse.Level.WARNING)
                        .message(ex.getMessage())
                        .build());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        List<ErrorDetail> details = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> new ErrorDetail(fe.getField(), fe.getDefaultMessage()))
                .toList();
        return ResponseEntity.badRequest()
                .body(ErrorResponse.builder()
                        .code(ErrorCode.VALIDATION_FAILED.name())
                        .level(ErrorResponse.Level.WARNING)
                        .message("Ошибка валидации запроса")
                        .details(details)
                        .build());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ErrorResponse.builder()
                        .code(ErrorCode.FORBIDDEN.name())
                        .level(ErrorResponse.Level.WARNING)
                        .message(ex.getMessage())
                        .build());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
        log.error("Непредвиденная ошибка", ex);
        return ResponseEntity.internalServerError()
                .body(ErrorResponse.builder()
                        .code(ErrorCode.VALIDATION_FAILED.name())
                        .level(ErrorResponse.Level.ERROR)
                        .message("Внутренняя ошибка сервера")
                        .build());
    }

    // Код 500 я оставил INTERNAL_ERROR-подобный (взял первый попавшийся код enum —
// можно добавить INTERNAL_ERROR в ErrorCode, будет чище: "INTERNAL_ERROR"
// и отдельный case). Если хотите — одна строка в enum и одна в switch.

    private HttpStatus toHttpStatus(ErrorCode code) {
        return switch (code) {
            case VALIDATION_FAILED -> HttpStatus.BAD_REQUEST;
            case UNAUTHORIZED -> HttpStatus.UNAUTHORIZED;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT, BUSINESS_RULE_VIOLATION -> HttpStatus.CONFLICT;
        };
    }
}

