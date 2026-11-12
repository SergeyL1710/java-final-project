package ru.skillbox.eventify.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.skillbox.eventify.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Логин и проверка «email занят» при регистрации
     */
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);
}

