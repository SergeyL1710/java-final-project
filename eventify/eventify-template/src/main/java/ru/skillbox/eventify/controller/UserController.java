package ru.skillbox.eventify.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.skillbox.eventify.dto.ErrorResponse;
import ru.skillbox.eventify.security.AuthenticatedUserService;
import ru.skillbox.eventify.service.TelegramLinkService;

@Tag(name = "User", description = "Профиль пользователя")
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class UserController {

    private final TelegramLinkService telegramLinkService;
    private final AuthenticatedUserService authenticatedUserService;

    @Operation(summary = "Инициировать привязку Telegram",
            description = "Возвращает одноразовый код привязки (plain text). " +
                    "Код нужно отправить Telegram-боту, чтобы привязать аккаунт. " +
                    "Код действует 15 минут, повторная генерация заменяет предыдущий")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Код привязки сгенерирован",
                    content = @Content(mediaType = MediaType.TEXT_PLAIN_VALUE,
                            schema = @Schema(implementation = String.class),
                            examples = @ExampleObject(value = "a1b2c3d4"))),
            @ApiResponse(responseCode = "401", description = "Пользователь не найден по токену",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping(value = "/telegram/link", produces = MediaType.TEXT_PLAIN_VALUE)
    public String initiateTelegramLink() {
        return telegramLinkService.generateLinkCode(
                authenticatedUserService.getCurrentUserId());
    }
}

