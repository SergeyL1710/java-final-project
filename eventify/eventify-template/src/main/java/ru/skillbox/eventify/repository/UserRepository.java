package ru.skillbox.eventify.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.skillbox.eventify.entity.User;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Логин и проверка «email занят» при регистрации
     */
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);
}

