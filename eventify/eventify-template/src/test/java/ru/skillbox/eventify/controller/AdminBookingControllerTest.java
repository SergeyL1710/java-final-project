package ru.skillbox.eventify.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.skillbox.eventify.config.SecurityConfig;
import ru.skillbox.eventify.dto.BookingResponse;
import ru.skillbox.eventify.dto.EventResponse;
import ru.skillbox.eventify.entity.User;
import ru.skillbox.eventify.entity.UserRole;
import ru.skillbox.eventify.exception.BookingAlreadyConfirmedException;
import ru.skillbox.eventify.exception.BookingExpiredException;
import ru.skillbox.eventify.exception.ResourceNotFoundException;
import ru.skillbox.eventify.repository.UserRepository;
import ru.skillbox.eventify.security.AuthenticatedUserService;
import ru.skillbox.eventify.security.JwtAuthenticationFilter;
import ru.skillbox.eventify.security.JwtService;
import ru.skillbox.eventify.service.BookingService;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminBookingController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class,
        AuthenticatedUserService.class})
class AdminBookingControllerTest {

    private static final Long BOOKING_ID = 100L;

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JwtService jwtService;

    @MockitoBean
    BookingService bookingService;

    @MockitoBean
    UserRepository userRepository; // нужен AuthenticatedUserService

    private String adminToken;
    private String userToken;

    @BeforeEach
    void setUp() {
        User admin = new User();
        admin.setId(1L);
        admin.setEmail("admin@example.com");
        admin.setRole(UserRole.ADMIN);
        adminToken = jwtService.generateToken(admin);
        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(admin));

        User user = new User();
        user.setId(2L);
        user.setEmail("user@example.com");
        user.setRole(UserRole.USER);
        userToken = jwtService.generateToken(user);
        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
    }

    // ---------- getBookings ----------

    @Test
    @DisplayName("Админ-список: оба фильтра проброшены в сервис")
    void getBookings_withBothFilters_passesParamsToService() throws Exception {
        when(bookingService.getBookings(eq(10L), eq(true), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/admin/bookings")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("eventId", "10")
                        .param("unconfirmedOnly", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());

        verify(bookingService).getBookings(eq(10L), eq(true), any(Pageable.class));
    }

    @Test
    @DisplayName("Админ-список: без фильтров — unconfirmedOnly трактуется как false, пагинация по умолчанию")
    void getBookings_withoutFilters_usesDefaults() throws Exception {
        when(bookingService.getBookings(isNull(), eq(false), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/admin/bookings")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(bookingService).getBookings(isNull(), eq(false), captor.capture());
        assertThat(captor.getValue().getPageSize()).isEqualTo(10); // из @PageableDefault
    }

    @Test
    @DisplayName("Админ-список: ответ содержит данные броней")
    void getBookings_returnsBookingData() throws Exception {
        when(bookingService.getBookings(isNull(), eq(false), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(bookingResponse())));

        mockMvc.perform(get("/admin/bookings")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].customerEmail").value("user@example.com"))
                .andExpect(jsonPath("$.content[0].ticketCount").value(2))
                .andExpect(jsonPath("$.content[0].confirmed").value(false))
                .andExpect(jsonPath("$.content[0].event.title").value("Концерт"));
    }

    @Test
    @DisplayName("Админ-список: доступ под пользователем — 403, сервис не вызван")
    void getBookings_userRole_returns403() throws Exception {
        mockMvc.perform(get("/admin/bookings")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        verifyNoInteractions(bookingService);
    }

    @Test
    @DisplayName("Админ-список: без токена — 401, сервис не вызван")
    void getBookings_anonymous_returns401() throws Exception {
        mockMvc.perform(get("/admin/bookings"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(bookingService);
    }

    // ---------- confirmBooking ----------

    @Test
    @DisplayName("Подтверждение админом — 204, ID проброшен в сервис")
    void confirmBooking_admin_returns204() throws Exception {
        mockMvc.perform(put("/admin/bookings/{id}/confirm", BOOKING_ID)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        verify(bookingService).confirmBooking(BOOKING_ID);
    }

    @Test
    @DisplayName("Подтверждение: бронь не найдена — 404 с ErrorResponse")
    void confirmBooking_notFound_returns404() throws Exception {
        doThrow(new ResourceNotFoundException("Бронирование", BOOKING_ID))
                .when(bookingService).confirmBooking(BOOKING_ID);

        mockMvc.perform(put("/admin/bookings/{id}/confirm", BOOKING_ID)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    @DisplayName("Подтверждение уже подтверждённой брони — 409")
    void confirmBooking_alreadyConfirmed_returns409() throws Exception {
        doThrow(new BookingAlreadyConfirmedException(BOOKING_ID))
                .when(bookingService).confirmBooking(BOOKING_ID);

        mockMvc.perform(put("/admin/bookings/{id}/confirm", BOOKING_ID)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    @DisplayName("Подтверждение просроченной брони — 409")
    void confirmBooking_expired_returns409() throws Exception {
        doThrow(new BookingExpiredException(BOOKING_ID))
                .when(bookingService).confirmBooking(BOOKING_ID);

        mockMvc.perform(put("/admin/bookings/{id}/confirm", BOOKING_ID)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    @DisplayName("Подтверждение под пользователем — 403, сервис не вызван")
    void confirmBooking_userRole_returns403() throws Exception {
        mockMvc.perform(put("/admin/bookings/{id}/confirm", BOOKING_ID)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        verify(bookingService, never()).confirmBooking(anyLong());
    }

    // ---------- deleteBooking ----------

    @Test
    @DisplayName("Удаление админом — 204, ID проброшен в сервис")
    void deleteBooking_admin_returns204() throws Exception {
        mockMvc.perform(delete("/admin/bookings/{id}", BOOKING_ID)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        verify(bookingService).deleteBooking(BOOKING_ID);
    }

    @Test
    @DisplayName("Удаление: бронь не найдена — 404 с ErrorResponse")
    void deleteBooking_notFound_returns404() throws Exception {
        doThrow(new ResourceNotFoundException("Бронирование", BOOKING_ID))
                .when(bookingService).deleteBooking(BOOKING_ID);

        mockMvc.perform(delete("/admin/bookings/{id}", BOOKING_ID)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    @DisplayName("Удаление под пользователем — 403, сервис не вызван")
    void deleteBooking_userRole_returns403() throws Exception {
        mockMvc.perform(delete("/admin/bookings/{id}", BOOKING_ID)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        verify(bookingService, never()).deleteBooking(anyLong());
    }

    @Test
    @DisplayName("Удаление без токена — 401, сервис не вызван")
    void deleteBooking_anonymous_returns401() throws Exception {
        mockMvc.perform(delete("/admin/bookings/{id}", BOOKING_ID))
                .andExpect(status().isUnauthorized());

        verify(bookingService, never()).deleteBooking(anyLong());
    }

    private BookingResponse bookingResponse() {
        return new BookingResponse(BOOKING_ID,
                new EventResponse(10L, "Концерт", "Описание", null, 100, 50, null),
                "user@example.com", 2, null, null, false, "Europe/Moscow");
    }
}
