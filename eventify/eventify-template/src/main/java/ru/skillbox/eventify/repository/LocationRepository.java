package ru.skillbox.eventify.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.skillbox.eventify.entity.Location;

public interface LocationRepository extends JpaRepository<Location, Long> {
}

