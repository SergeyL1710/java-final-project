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
import ru.skillbox.eventify.dto.NotificationPreferencesDto;
import ru.skillbox.eventify.entity.User;
import ru.skillbox.eventify.entity.UserRole;
import ru.skillbox.eventify.exception.ResourceNotFoundException;
import ru.skillbox.eventify.repository.UserRepository;
import ru.skillbox.eventify.security.AuthenticatedUserService;
import ru.skillbox.eventify.security.JwtAuthenticationFilter;
import ru.skillbox.eventify.security.JwtService;
import ru.skillbox.eventify.service.NotificationPreferencesService;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(NotificationPreferencesController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class,
        AuthenticatedUserService.class})
class NotificationPreferencesControllerTest {

    private static final Long USER_ID = 10L;
    private static final String EMAIL = "user@example.com";

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JwtService jwtService;

    @MockitoBean
    NotificationPreferencesService preferencesService;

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

    // ---------- getPreferences ----------

    @Test
    @DisplayName("Получение настроек: с токеном — 200, userId проброшен в сервис")
    void getPreferences_authenticated_returns200() throws Exception {
        when(preferencesService.getPreferences(USER_ID))
                .thenReturn(prefsDto(true, true, 24));

        mockMvc.perform(get("/user/notifications")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notifyNewEvents").value(true))
                .andExpect(jsonPath("$.notifyUpcoming").value(true))
                .andExpect(jsonPath("$.notifyBeforeHours").value(24));

        verify(preferencesService).getPreferences(USER_ID);
    }

    @Test
    @DisplayName("Получение настроек: без токена — 401, сервис не вызван")
    void getPreferences_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/user/notifications"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(preferencesService);
    }

    // ---------- updatePreferences ----------

    @Test
    @DisplayName("Обновление настроек: валидные значения — 200, userId и тело проброшены в сервис")
    void updatePreferences_valid_returns200() throws Exception {
        when(preferencesService.updatePreferences(eq(USER_ID), any()))
                .thenReturn(prefsDto(false, false, 3));

        mockMvc.perform(put("/user/notifications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"notifyNewEvents": false, "notifyUpcoming": false, "notifyBeforeHours": 3}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notifyBeforeHours").value(3));

        verify(preferencesService).updatePreferences(eq(USER_ID), any());
    }

    @Test
    @DisplayName("Обновление настроек: notifyBeforeHours вне диапазона — 400, сервис не вызван")
    void updatePreferences_beforeHoursOutOfRange_returns400() throws Exception {
        mockMvc.perform(put("/user/notifications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"notifyNewEvents": true, "notifyUpcoming": true, "notifyBeforeHours": 0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        verifyNoInteractions(preferencesService);
    }

    @Test
    @DisplayName("Обновление настроек: пользователь не найден — 404")
    void updatePreferences_userNotFound_returns404() throws Exception {
        when(preferencesService.updatePreferences(eq(USER_ID), any()))
                .thenThrow(new ResourceNotFoundException("Пользователь", USER_ID));

        mockMvc.perform(put("/user/notifications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"notifyNewEvents": true, "notifyUpcoming": true, "notifyBeforeHours": 24}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    @DisplayName("Обновление настроек: без токена — 401, сервис не вызван")
    void updatePreferences_unauthenticated_returns401() throws Exception {
        mockMvc.perform(put("/user/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"notifyNewEvents": true, "notifyUpcoming": true, "notifyBeforeHours": 3}
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(preferencesService);
    }

    // ---------- deletePreferences ----------

    @Test
    @DisplayName("Удаление настроек: с токеном — 204, userId проброшен в сервис")
    void deletePreferences_authenticated_returns204() throws Exception {
        mockMvc.perform(delete("/user/notifications")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        verify(preferencesService).deletePreferences(USER_ID);
    }

    @Test
    @DisplayName("Удаление настроек: настройки не созданы — 404")
    void deletePreferences_notCreated_returns404() throws Exception {
        doThrow(new ResourceNotFoundException("Настройки", USER_ID))
                .when(preferencesService).deletePreferences(USER_ID);

        mockMvc.perform(delete("/user/notifications")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    private NotificationPreferencesDto prefsDto(boolean newEvents, boolean upcoming, int hours) {
        return NotificationPreferencesDto.builder()
                .notifyNewEvents(newEvents).notifyUpcoming(upcoming).notifyBeforeHours(hours)
                .build();
    }

    @Test
    @DisplayName("Удаление настроек: без токена — 401, сервис не вызван")
    void deletePreferences_unauthenticated_returns401() throws Exception {
        mockMvc.perform(delete("/user/notifications"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(preferencesService);
    }
}
