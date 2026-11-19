package ru.skillbox.eventify.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.skillbox.eventify.config.SecurityConfig;
import ru.skillbox.eventify.dto.EventResponse;
import ru.skillbox.eventify.entity.User;
import ru.skillbox.eventify.entity.UserRole;
import ru.skillbox.eventify.exception.ConflictException;
import ru.skillbox.eventify.exception.ResourceNotFoundException;
import ru.skillbox.eventify.repository.UserRepository;
import ru.skillbox.eventify.security.AuthenticatedUserService;
import ru.skillbox.eventify.security.JwtAuthenticationFilter;
import ru.skillbox.eventify.security.JwtService;
import ru.skillbox.eventify.service.EventService;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminEventController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class,
        AuthenticatedUserService.class})
class AdminEventControllerTest {

    private static final Long EVENT_ID = 10L;
    private static final String VALID_EVENT_JSON = """
            {"title": "Концерт", "description": "Описание",
             "dateTime": "2026-12-01T18:00:00+03:00", "totalTickets": 100}
            """;

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JwtService jwtService;

    @MockitoBean
    EventService eventService;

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

    // ---------- createEvent ----------

    @Test
    @DisplayName("Создание админом — 201, тело запроса дошло до сервиса, ответ содержит поля")
    void createEvent_admin_returns201() throws Exception {
        when(eventService.createEvent(any()))
                .thenReturn(new EventResponse(EVENT_ID, "Концерт", "Описание",
                        null, 100, 100, null));

        mockMvc.perform(post("/admin/events")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_EVENT_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(EVENT_ID))
                .andExpect(jsonPath("$.totalTickets").value(100))
                .andExpect(jsonPath("$.availableTickets").value(100));

        verify(eventService).createEvent(any());
    }

    @Test
    @DisplayName("Создание: пустой заголовок — 400, сервис не вызван")
    void createEvent_missingTitle_returns400() throws Exception {
        mockMvc.perform(post("/admin/events")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description": "Без заголовка", "totalTickets": 100}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        verifyNoInteractions(eventService);
    }

    @Test
    @DisplayName("Создание: битый JSON — 400, сервис не вызван")
    void createEvent_malformedJson_returns400() throws Exception {
        mockMvc.perform(post("/admin/events")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{не-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        verifyNoInteractions(eventService);
    }

    @Test
    @DisplayName("Создание под пользователем — 403, сервис не вызван")
    void createEvent_userRole_returns403() throws Exception {
        mockMvc.perform(post("/admin/events")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_EVENT_JSON))
                .andExpect(status().isForbidden());

        verifyNoInteractions(eventService);
    }

    @Test
    @DisplayName("Создание без токена — 401, сервис не вызван")
    void createEvent_anonymous_returns401() throws Exception {
        mockMvc.perform(post("/admin/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_EVENT_JSON))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(eventService);
    }

    // ---------- updateEvent ----------

    @Test
    @DisplayName("Обновление админом — 200, ID и тело проброшены в сервис")
    void updateEvent_admin_returns200() throws Exception {
        when(eventService.updateEvent(eq(EVENT_ID), any()))
                .thenReturn(new EventResponse(EVENT_ID, "Концерт", "Описание",
                        null, 50, 30, null));

        mockMvc.perform(put("/admin/events/{id}", EVENT_ID)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Концерт", "totalTickets": 50,
                                 "dateTime": "2026-12-01T18:00:00+03:00"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(EVENT_ID))
                .andExpect(jsonPath("$.totalTickets").value(50));

        verify(eventService).updateEvent(eq(EVENT_ID), any());
    }

    @Test
    @DisplayName("Обновление несуществующего мероприятия — 404")
    void updateEvent_notFound_returns404() throws Exception {
        when(eventService.updateEvent(eq(EVENT_ID), any()))
                .thenThrow(new ResourceNotFoundException("Мероприятие", EVENT_ID));

        mockMvc.perform(put("/admin/events/{id}", EVENT_ID)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_EVENT_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    @DisplayName("Обновление: число мест ниже забронированных — 409")
    void updateEvent_totalBelowOccupied_returns409() throws Exception {
        when(eventService.updateEvent(eq(EVENT_ID), any()))
                .thenThrow(new ConflictException(
                        "Нельзя уменьшить число мест ниже уже забронированных"));

        mockMvc.perform(put("/admin/events/{id}", EVENT_ID)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Концерт", "totalTickets": 10,
                                 "dateTime": "2026-12-01T18:00:00+03:00"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    @DisplayName("Обновление под пользователем — 403, сервис не вызван")
    void updateEvent_userRole_returns403() throws Exception {
        mockMvc.perform(put("/admin/events/{id}", EVENT_ID)
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_EVENT_JSON))
                .andExpect(status().isForbidden());

        verify(eventService, never()).updateEvent(anyLong(), any());
    }

    @Test
    @DisplayName("Обновление без токена — 401, сервис не вызван")
    void updateEvent_anonymous_returns401() throws Exception {
        mockMvc.perform(put("/admin/events/{id}", EVENT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_EVENT_JSON))
                .andExpect(status().isUnauthorized());

        verify(eventService, never()).updateEvent(anyLong(), any());
    }

    // ---------- deleteEvent ----------

    @Test
    @DisplayName("Удаление админом — 204, ID проброшен в сервис")
    void deleteEvent_admin_returns204() throws Exception {
        mockMvc.perform(delete("/admin/events/{id}", EVENT_ID)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        verify(eventService).deleteEvent(EVENT_ID);
    }

    @Test
    @DisplayName("Удаление несуществующего мероприятия — 404")
    void deleteEvent_notFound_returns404() throws Exception {
        doThrow(new ResourceNotFoundException("Мероприятие", EVENT_ID))
                .when(eventService).deleteEvent(EVENT_ID);

        mockMvc.perform(delete("/admin/events/{id}", EVENT_ID)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    @DisplayName("Удаление мероприятия с бронями — 409 с ErrorResponse")
    void deleteEvent_hasBookings_returns409() throws Exception {
        doThrow(new ConflictException("Нельзя удалить мероприятие: есть бронирования"))
                .when(eventService).deleteEvent(EVENT_ID);

        mockMvc.perform(delete("/admin/events/{id}", EVENT_ID)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"))
                .andExpect(jsonPath("$.level").value("warning"));

        verify(eventService).deleteEvent(EVENT_ID); // вызов был, отклонил сервис
    }

    @Test
    @DisplayName("Удаление под пользователем — 403, сервис не вызван")
    void deleteEvent_userRole_returns403() throws Exception {
        mockMvc.perform(delete("/admin/events/{id}", EVENT_ID)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        verify(eventService, never()).deleteEvent(anyLong());
    }

    @Test
    @DisplayName("Удаление без токена — 401, сервис не вызван")
    void deleteEvent_anonymous_returns401() throws Exception {
        mockMvc.perform(delete("/admin/events/{id}", EVENT_ID))
                .andExpect(status().isUnauthorized());

        verify(eventService, never()).deleteEvent(anyLong());
    }
}
