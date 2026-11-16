package ru.skillbox.eventify.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import ru.skillbox.eventify.dto.ErrorDetail;
import ru.skillbox.eventify.dto.ErrorResponse;

import java.util.List;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusiness(BusinessException ex) {
        return build(HttpStatus.valueOf(toHttpStatus(ex.getCode()).value()),
                ex.getCode(), ErrorResponse.Level.WARNING, ex.getMessage(), null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        List<ErrorDetail> details = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> new ErrorDetail(fe.getField(), fe.getDefaultMessage()))
                .toList();
        return build(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED,
                ErrorResponse.Level.WARNING, "Ошибка валидации запроса", details);
    }

    // Некорректное тело запроса (битый JSON) — честный 400 вместо 500.
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex) {
        return build(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED,
                ErrorResponse.Level.WARNING, "Некорректное тело запроса", null);
    }

    // Неверный тип параметра пути/ query, например /bookings/abc вместо числа.
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return build(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED,
                ErrorResponse.Level.WARNING,
                "Некорректное значение параметра: " + ex.getName(), null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        return build(HttpStatus.FORBIDDEN, ErrorCode.FORBIDDEN,
                ErrorResponse.Level.WARNING, ex.getMessage(), null);
    }

    // Существующий путь не найден — 404 с понятным сообщением вместо 500.
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResource(NoResourceFoundException ex) {
        return build(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND,
                ErrorResponse.Level.WARNING,
                "Ресурс не найден: " + ex.getResourcePath(), null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
        log.error("Непредвиденная ошибка", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_ERROR,
                ErrorResponse.Level.ERROR, "Внутренняя ошибка сервера", null);
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, ErrorCode code,
                                                ErrorResponse.Level level,
                                                String message, List<ErrorDetail> details) {
        ErrorResponse response = ErrorResponse.builder()
                .code(code.name())
                .level(level)
                .message(message)
                .build();
        if (details != null) {
            response.setDetails(details);
        }
        return ResponseEntity.status(status).body(response);
    }

    private HttpStatus toHttpStatus(ErrorCode code) {
        return switch (code) {
            case VALIDATION_FAILED -> HttpStatus.BAD_REQUEST;
            case UNAUTHORIZED -> HttpStatus.UNAUTHORIZED;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT, BUSINESS_RULE_VIOLATION -> HttpStatus.CONFLICT;
            case INTERNAL_ERROR -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }
}
//@Slf4j
//@RestControllerAdvice
//public class GlobalExceptionHandler {
//
//    @ExceptionHandler(BusinessException.class)
//    public ResponseEntity<ErrorResponse> handleBusiness(BusinessException ex) {
//        return ResponseEntity.status(toHttpStatus(ex.getCode()))
//                .body(ErrorResponse.builder()
//                        .code(ex.getCode().name())
//                        .level(ErrorResponse.Level.WARNING)
//                        .message(ex.getMessage())
//                        .build());
//    }
//
//    @ExceptionHandler(MethodArgumentNotValidException.class)
//    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
//        List<ErrorDetail> details = ex.getBindingResult().getFieldErrors().stream()
//                .map(fe -> new ErrorDetail(fe.getField(), fe.getDefaultMessage()))
//                .toList();
//        return ResponseEntity.badRequest()
//                .body(ErrorResponse.builder()
//                        .code(ErrorCode.VALIDATION_FAILED.name())
//                        .level(ErrorResponse.Level.WARNING)
//                        .message("Ошибка валидации запроса")
//                        .details(details)
//                        .build());
//    }
//
//    @ExceptionHandler(AccessDeniedException.class)
//    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
//        return ResponseEntity.status(HttpStatus.FORBIDDEN)
//                .body(ErrorResponse.builder()
//                        .code(ErrorCode.FORBIDDEN.name())
//                        .level(ErrorResponse.Level.WARNING)
//                        .message(ex.getMessage())
//                        .build());
//    }
//
//    @ExceptionHandler(Exception.class)
//    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
//        log.error("Непредвиденная ошибка", ex);
//        return ResponseEntity.internalServerError()
//                .body(ErrorResponse.builder()
//                        .code(ErrorCode.VALIDATION_FAILED.name())
//                        .level(ErrorResponse.Level.ERROR)
//                        .message("Внутренняя ошибка сервера")
//                        .build());
//    }
//
//    private HttpStatus toHttpStatus(ErrorCode code) {
//        return switch (code) {
//            case VALIDATION_FAILED -> HttpStatus.BAD_REQUEST;
//            case UNAUTHORIZED -> HttpStatus.UNAUTHORIZED;
//            case FORBIDDEN -> HttpStatus.FORBIDDEN;
//            case NOT_FOUND -> HttpStatus.NOT_FOUND;
//            case CONFLICT, BUSINESS_RULE_VIOLATION -> HttpStatus.CONFLICT;
//        };
//    }
//}

