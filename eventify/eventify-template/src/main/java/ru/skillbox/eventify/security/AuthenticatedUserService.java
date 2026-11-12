package ru.skillbox.eventify.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import ru.skillbox.eventify.entity.User;
import ru.skillbox.eventify.exception.InvalidCredentialsException;
import ru.skillbox.eventify.repository.UserRepository;

@Component
@RequiredArgsConstructor
public class AuthenticatedUserService {

    private final UserRepository userRepository;

    /** email текущего пользователя — берётся из JWT-фильтра */
    public String getCurrentUserEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth.getName();
    }

    public Long getCurrentUserId() {
        User user = userRepository.findByEmail(getCurrentUserEmail())
                .orElseThrow(InvalidCredentialsException::new);
        return user.getId();
    }
}

