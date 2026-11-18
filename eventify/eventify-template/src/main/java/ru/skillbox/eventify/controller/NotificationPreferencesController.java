package ru.skillbox.eventify.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.skillbox.eventify.dto.ErrorResponse;
import ru.skillbox.eventify.dto.NotificationPreferencesDto;
import ru.skillbox.eventify.security.AuthenticatedUserService;
import ru.skillbox.eventify.service.NotificationPreferencesService;

@Tag(name = "User · Notifications", description = "Настройки уведомлений")
@RestController
@RequestMapping("/user/notifications")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class NotificationPreferencesController {

    private final NotificationPreferencesService preferencesService;
    private final AuthenticatedUserService authenticatedUserService;

    @Operation(summary = "Мои настройки уведомлений")
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Настройки пользователя; если не настроены — значения по умолчанию " +
                            "(новые мероприятия: вкл, предстоящие: вкл, напоминание за 24 часа)")
    })
    @GetMapping
    public NotificationPreferencesDto getPreferences() {
        return preferencesService.getPreferences(authenticatedUserService.getCurrentUserId());
    }

    @Operation(summary = "Обновить настройки уведомлений")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Настройки сохранены"),
            @ApiResponse(responseCode = "400", description = "Некорректные значения настроек",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Пользователь не найден",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PutMapping
    public NotificationPreferencesDto updatePreferences(
            @Valid @RequestBody NotificationPreferencesDto preferences) {
        return preferencesService.updatePreferences(
                authenticatedUserService.getCurrentUserId(), preferences);
    }

    @Operation(summary = "Удалить настройки уведомлений")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Настройки удалены; далее действует значения по умолчанию"),
            @ApiResponse(responseCode = "404", description = "Настройки не созданы",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePreferences() {
        preferencesService.deletePreferences(authenticatedUserService.getCurrentUserId());
    }
}

