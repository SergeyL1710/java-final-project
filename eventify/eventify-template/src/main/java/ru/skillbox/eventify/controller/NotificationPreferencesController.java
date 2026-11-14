package ru.skillbox.eventify.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import ru.skillbox.eventify.dto.NotificationPreferencesDto;
import ru.skillbox.eventify.security.AuthenticatedUserService;
import ru.skillbox.eventify.service.NotificationPreferencesService;
import ru.skillbox.eventify.service.TelegramLinkService;

@Tag(name = "User · Notifications", description = "Настройки уведомлений")
@RestController
@RequestMapping("/user/notifications")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class NotificationPreferencesController {

    private final NotificationPreferencesService preferencesService;
    private final AuthenticatedUserService authenticatedUserService;
    private final TelegramLinkService telegramLinkService;

    @Operation(summary = "Мои настройки уведомлений")
    @GetMapping
    public NotificationPreferencesDto getPreferences() {
        return preferencesService.getPreferences(authenticatedUserService.getCurrentUserId());
    }

    @Operation(summary = "Обновить настройки уведомлений")
    @PutMapping
    public NotificationPreferencesDto updatePreferences(
            @Valid @RequestBody NotificationPreferencesDto preferences) {
        return preferencesService.updatePreferences(
                authenticatedUserService.getCurrentUserId(), preferences);
    }

    @Operation(summary = "Удалить настройки уведомлений")
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePreferences() {
        preferencesService.deletePreferences(authenticatedUserService.getCurrentUserId());
    }

    @Operation(summary = "Инициировать привязку Telegram")
    @PostMapping(value = "/telegram/link", produces = MediaType.TEXT_PLAIN_VALUE)
    public String initiateTelegramLink() {
        return telegramLinkService.generateLinkCode(
                authenticatedUserService.getCurrentUserId());
    }
}

