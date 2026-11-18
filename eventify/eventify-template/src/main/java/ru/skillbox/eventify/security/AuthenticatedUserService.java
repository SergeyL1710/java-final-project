package ru.skillbox.eventify.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import ru.skillbox.eventify.exception.InvalidCredentialsException;

@Component
@RequiredArgsConstructor
public class AuthenticatedUserService {

    /**
     * email текущего пользователя — берётся из JWT-фильтра
     */
    public String getCurrentUserEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth.getName();
    }

    /**
     * идентификатор пользователя — из claims токена, без запроса к БД
     */
    public Long getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getDetails() instanceof AuthenticatedUser user) {
            return user.userId();
        }
        // токен без claim'а userId (в т.ч. выпущенный до добавления claim'а)
        throw new InvalidCredentialsException();
    }
}

