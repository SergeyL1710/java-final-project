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
import ru.skillbox.eventify.entity.User;
import ru.skillbox.eventify.entity.UserRole;
import ru.skillbox.eventify.exception.ResourceNotFoundException;
import ru.skillbox.eventify.repository.UserRepository;
import ru.skillbox.eventify.security.AuthenticatedUserService;
import ru.skillbox.eventify.security.JwtAuthenticationFilter;
import ru.skillbox.eventify.security.JwtService;
import ru.skillbox.eventify.service.TelegramLinkService;

import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class,
        AuthenticatedUserService.class})
class UserControllerTest {

    private static final Long USER_ID = 10L;
    private static final String EMAIL = "user@example.com";

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JwtService jwtService;

    @MockitoBean
    TelegramLinkService telegramLinkService;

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

    // ---------- initiateTelegramLink ----------

    @Test
    @DisplayName("Привязка Telegram: код сгенерирован — 200, plain text, userId проброшен в сервис")
    void initiateTelegramLink_returnsPlainTextCode() throws Exception {
        when(telegramLinkService.generateLinkCode(USER_ID)).thenReturn("A1B2C3D4");

        mockMvc.perform(post("/user/telegram/link")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
                .andExpect(content().string("A1B2C3D4"));

        verify(telegramLinkService).generateLinkCode(USER_ID);
    }

    @Test
    @DisplayName("Привязка Telegram: без токена — 401, сервис не вызван")
    void initiateTelegramLink_unauthenticated_returns401() throws Exception {
        mockMvc.perform(post("/user/telegram/link"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(telegramLinkService);
    }

    @Test
    @DisplayName("Привязка Telegram: пользователь не найден — 404")
    void initiateTelegramLink_userNotFound_returns404() throws Exception {
        when(telegramLinkService.generateLinkCode(USER_ID))
                .thenThrow(new ResourceNotFoundException("Пользователь", USER_ID));

        mockMvc.perform(post("/user/telegram/link")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }
}
