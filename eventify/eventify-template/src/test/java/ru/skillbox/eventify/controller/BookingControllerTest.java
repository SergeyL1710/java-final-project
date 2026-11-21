package ru.skillbox.eventify.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.skillbox.eventify.config.SecurityConfig;
import ru.skillbox.eventify.dto.BookingResponse;
import ru.skillbox.eventify.dto.EventResponse;
import ru.skillbox.eventify.entity.User;
import ru.skillbox.eventify.entity.UserRole;
import ru.skillbox.eventify.exception.BookingAlreadyConfirmedException;
import ru.skillbox.eventify.exception.BookingExpiredException;
import ru.skillbox.eventify.exception.NotEnoughTicketsException;
import ru.skillbox.eventify.exception.ResourceNotFoundException;
import ru.skillbox.eventify.repository.UserRepository;
import ru.skillbox.eventify.security.AuthenticatedUserService;
import ru.skillbox.eventify.security.JwtAuthenticationFilter;
import ru.skillbox.eventify.security.JwtService;
import ru.skillbox.eventify.service.BookingService;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookingController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class,
        AuthenticatedUserService.class})
class BookingControllerTest {

    private static final Long USER_ID = 10L;
    private static final Long BOOKING_ID = 100L;
    private static final String EMAIL = "user@example.com";

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JwtService jwtService;

    @MockitoBean
    BookingService bookingService;

    @MockitoBean
    UserRepository userRepository; // нужен AuthenticatedUserService

    private String token;

    @BeforeEach
    void setUp() {
        User user = new User();
        user.setId(USER_ID);
        user.setEmail(EMAIL);
        user.setRole(UserRole.USER);
        token = jwtService.generateToken(user);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
    }

    // ---------- createBooking ----------

    @Test
    @DisplayName("Создание брони: валидный запрос — 201, userId из контекста проброшен в сервис")
    void createBooking_validRequest_returns201() throws Exception {
        when(bookingService.createBooking(eq(USER_ID), any()))
                .thenReturn(bookingResponse(false));

        mockMvc.perform(post("/bookings")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventId": 1, "ticketCount": 2}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticketCount").value(2))
                .andExpect(jsonPath("$.confirmed").value(false))
                .andExpect(jsonPath("$.event.title").value("Концерт"));

        verify(bookingService).createBooking(eq(USER_ID), any());
    }

    @Test
    @DisplayName("Создание брони: ноль билетов — 400, сервис не вызван")
    void createBooking_zeroTickets_returns400() throws Exception {
        mockMvc.perform(post("/bookings")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventId": 1, "ticketCount": 0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        verifyNoInteractions(bookingService);
    }

    @Test
    @DisplayName("Создание брони: мероприятие не найдено — 404")
    void createBooking_unknownEvent_returns404() throws Exception {
        when(bookingService.createBooking(eq(USER_ID), any()))
                .thenThrow(new ResourceNotFoundException("Мероприятие", 1L));

        mockMvc.perform(post("/bookings")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventId": 1, "ticketCount": 2}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    @DisplayName("Создание брони: недостаточно мест — 409 с текстом о нехватке")
    void createBooking_notEnoughTickets_returns409() throws Exception {
        when(bookingService.createBooking(eq(USER_ID), any()))
                .thenThrow(new NotEnoughTicketsException(2, 0));

        mockMvc.perform(post("/bookings")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventId": 1, "ticketCount": 2}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE_VIOLATION"))
                .andExpect(jsonPath("$.message")
                        .value("Недостаточно мест: запрошено 2, доступно 0"));
    }

    @Test
    @DisplayName("Создание брони: без токена — 401, сервис не вызван")
    void createBooking_unauthenticated_returns401() throws Exception {
        mockMvc.perform(post("/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventId": 1, "ticketCount": 2}
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(bookingService);
    }

    // ---------- getMyBookings ----------

    @Test
    @DisplayName("Мои брони: с токеном — 200, список от сервиса")
    void getMyBookings_authenticated_returns200() throws Exception {
        when(bookingService.getUserBookings(USER_ID)).thenReturn(List.of(bookingResponse(false)));

        mockMvc.perform(get("/bookings")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].customerEmail").value(EMAIL))
                .andExpect(jsonPath("$[0].event.title").value("Концерт"));
    }

    @Test
    @DisplayName("Мои брони: без токена — 401, сервис не вызван")
    void getMyBookings_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/bookings"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(bookingService);
    }

    // ---------- getBooking ----------

    @Test
    @DisplayName("Бронь по ID: своя — 200, email и признак админа переданы в сервис")
    void getBooking_ownBooking_returns200() throws Exception {
        when(bookingService.getBooking(BOOKING_ID, EMAIL, false))
                .thenReturn(bookingResponse(false));

        mockMvc.perform(get("/bookings/{id}", BOOKING_ID)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(BOOKING_ID));

        verify(bookingService).getBooking(BOOKING_ID, EMAIL, false);
    }

    @Test
    @DisplayName("Бронь по ID: чужая — 403 из сервиса")
    void getBooking_foreignBooking_returns403() throws Exception {
        when(bookingService.getBooking(BOOKING_ID, EMAIL, false))
                .thenThrow(new AccessDeniedException("Бронирование другого пользователя"));

        mockMvc.perform(get("/bookings/{id}", BOOKING_ID)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    @DisplayName("Бронь по ID: не найдена — 404")
    void getBooking_notFound_returns404() throws Exception {
        when(bookingService.getBooking(BOOKING_ID, EMAIL, false))
                .thenThrow(new ResourceNotFoundException("Бронирование", BOOKING_ID));

        mockMvc.perform(get("/bookings/{id}", BOOKING_ID)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    // ---------- updateBooking ----------

    @Test
    @DisplayName("Изменение брони: своя — 200, ID и userId проброшены в сервис")
    void updateBooking_ownBooking_returns200() throws Exception {
        when(bookingService.updateBooking(eq(BOOKING_ID), eq(USER_ID), any()))
                .thenReturn(bookingResponse(false));

        mockMvc.perform(put("/bookings/{id}", BOOKING_ID)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ticketCount": 5}
                                """))
                .andExpect(status().isOk());

        verify(bookingService).updateBooking(eq(BOOKING_ID), eq(USER_ID), any());
    }

    @Test
    @DisplayName("Изменение брони: чужая — 403, изменение не выполнено")
    void updateBooking_foreignBooking_returns403() throws Exception {
        when(bookingService.updateBooking(eq(BOOKING_ID), eq(USER_ID), any()))
                .thenThrow(new AccessDeniedException("Бронирование другого пользователя"));

        mockMvc.perform(put("/bookings/{id}", BOOKING_ID)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ticketCount": 5}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    @DisplayName("Изменение брони: уже подтверждена — 409")
    void updateBooking_confirmedBooking_returns409() throws Exception {
        when(bookingService.updateBooking(eq(BOOKING_ID), eq(USER_ID), any()))
                .thenThrow(new BookingAlreadyConfirmedException(BOOKING_ID));

        mockMvc.perform(put("/bookings/{id}", BOOKING_ID)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ticketCount": 5}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    @DisplayName("Изменение брони: не найдена — 404")
    void updateBooking_notFound_returns404() throws Exception {
        when(bookingService.updateBooking(eq(BOOKING_ID), eq(USER_ID), any()))
                .thenThrow(new ResourceNotFoundException("Бронирование", BOOKING_ID));

        mockMvc.perform(put("/bookings/{id}", BOOKING_ID)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ticketCount": 5}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    @DisplayName("Изменение брони: истекла — 409")
    void updateBooking_expiredBooking_returns409() throws Exception {
        when(bookingService.updateBooking(eq(BOOKING_ID), eq(USER_ID), any()))
                .thenThrow(new BookingExpiredException(BOOKING_ID));

        mockMvc.perform(put("/bookings/{id}", BOOKING_ID)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ticketCount": 5}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    // ---------- cancelBooking ----------

    @Test
    @DisplayName("Отмена брони: своя — 204, ID и userId проброшены в сервис")
    void cancelBooking_ownBooking_returns204() throws Exception {
        mockMvc.perform(delete("/bookings/{id}", BOOKING_ID)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        verify(bookingService).cancelBooking(BOOKING_ID, USER_ID);
    }

    @Test
    @DisplayName("Отмена брони: чужая — 403")
    void cancelBooking_foreignBooking_returns403() throws Exception {
        doThrow(new AccessDeniedException("Бронирование другого пользователя"))
                .when(bookingService).cancelBooking(BOOKING_ID, USER_ID);

        mockMvc.perform(delete("/bookings/{id}", BOOKING_ID)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    @DisplayName("Отмена брони: уже подтверждена — 409")
    void cancelBooking_confirmedBooking_returns409() throws Exception {
        doThrow(new BookingAlreadyConfirmedException(BOOKING_ID))
                .when(bookingService).cancelBooking(BOOKING_ID, USER_ID);

        mockMvc.perform(delete("/bookings/{id}", BOOKING_ID)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    @DisplayName("Отмена брони: не найдена — 404")
    void cancelBooking_notFound_returns404() throws Exception {
        doThrow(new ResourceNotFoundException("Бронирование", BOOKING_ID))
                .when(bookingService).cancelBooking(BOOKING_ID, USER_ID);

        mockMvc.perform(delete("/bookings/{id}", BOOKING_ID)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    @DisplayName("Отмена брони: истекла — 204, отмена разрешена, места вернёт сервис")
    void cancelBooking_expiredBooking_returns204() throws Exception {
        mockMvc.perform(delete("/bookings/{id}", BOOKING_ID)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        verify(bookingService).cancelBooking(BOOKING_ID, USER_ID);
    }

    private BookingResponse bookingResponse(boolean confirmed) {
        return new BookingResponse(BOOKING_ID,
                new EventResponse(1L, "Концерт", "Описание",
                        OffsetDateTime.parse("2026-12-01T18:00:00+03:00"), 100, 50, null),
                EMAIL, 2, null, null, confirmed, "Europe/Moscow");
    }
}
