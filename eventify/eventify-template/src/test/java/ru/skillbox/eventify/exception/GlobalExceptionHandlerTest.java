package ru.skillbox.eventify.exception;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import ru.skillbox.eventify.dto.ErrorResponse;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("NOT_FOUND -> 404, код и сообщение из исключения")
    void notFound_mapsTo404() {
        var ex = new ResourceNotFoundException("Мероприятие", 99L);

        ResponseEntity<ErrorResponse> response = handler.handleBusiness(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().getCode()).isEqualTo("NOT_FOUND");
        assertThat(response.getBody().getMessage()).isEqualTo("Мероприятие с id=99 не найден");
    }

    @Test
    @DisplayName("BUSINESS_RULE_VIOLATION -> 409")
    void businessRule_mapsTo409() {
        var ex = new NotEnoughTicketsException(2, 0);

        ResponseEntity<ErrorResponse> response = handler.handleBusiness(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().getCode()).isEqualTo("BUSINESS_RULE_VIOLATION");
    }

    @Test
    @DisplayName("UNAUTHORIZED -> 401")
    void unauthorized_mapsTo401() {
        var ex = new InvalidCredentialsException();

        ResponseEntity<ErrorResponse> response = handler.handleBusiness(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody().getCode()).isEqualTo("UNAUTHORIZED");
    }

    @Test
    @DisplayName("CONFLICT -> 409")
    void conflict_mapsTo409() {
        var ex = new UserAlreadyExistsException("user@example.com");

        ResponseEntity<ErrorResponse> response = handler.handleBusiness(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().getCode()).isEqualTo("CONFLICT");
    }

    @Test
    @DisplayName("Непредвиденная ошибка -> 500, внутренности не утекают клиенту")
    void unexpected_mapsTo500WithoutLeak() {
        var ex = new RuntimeException("SQLSTATE 23505: duplicate key");

        ResponseEntity<ErrorResponse> response = handler.handleUnexpected(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().getCode()).isEqualTo("INTERNAL_ERROR");
        assertThat(response.getBody().getMessage()).isEqualTo("Внутренняя ошибка сервера");
        assertThat(response.getBody().getMessage()).doesNotContain("SQLSTATE");
    }

    @Test
    @DisplayName("Отказ в доступе -> 403")
    void accessDenied_mapsTo403() {
        var response = handler.handleAccessDenied(new AccessDeniedException("нет прав"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody().getCode()).isEqualTo("FORBIDDEN");
    }
}
