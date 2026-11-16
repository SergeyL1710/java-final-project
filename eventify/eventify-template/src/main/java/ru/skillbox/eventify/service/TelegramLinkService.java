package ru.skillbox.eventify.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.skillbox.eventify.entity.User;
import ru.skillbox.eventify.exception.ResourceNotFoundException;
import ru.skillbox.eventify.repository.UserRepository;

import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class TelegramLinkService {

    private static final long CODE_TTL_MINUTES = 15;
    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 8;

    private final UserRepository userRepository;
    private final Random random = new SecureRandom();

    /**
     * Генерирует одноразовый код для привязки Telegram.
     * Предыдущий код пользователя затирается — активен всегда один.
     */
    @Transactional
    public String generateLinkCode(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь", userId));

        String code = generateRandomCode();
        user.setTelegramLinkCode(code);
        user.setTelegramLinkCodeExpiresAt(OffsetDateTime.now(ZoneOffset.UTC)
                .plusMinutes(CODE_TTL_MINUTES));
        return code;
    }

    private String generateRandomCode() {
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(CODE_ALPHABET.charAt(random.nextInt(CODE_ALPHABET.length())));
        }
        return sb.toString();
    }
}

