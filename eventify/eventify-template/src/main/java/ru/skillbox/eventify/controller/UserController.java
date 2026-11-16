package ru.skillbox.eventify.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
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

    @Operation(summary = "Инициировать привязку Telegram")
    @PostMapping(value = "/telegram/link", produces = MediaType.TEXT_PLAIN_VALUE)
    public String initiateTelegramLink() {
        return telegramLinkService.generateLinkCode(
                authenticatedUserService.getCurrentUserId());
    }
}

