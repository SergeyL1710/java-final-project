package ru.skillbox.eventify.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.skillbox.eventify.entity.Booking;
import ru.skillbox.eventify.entity.User;

import java.time.OffsetDateTime;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    /**
     * GET /bookings — свои брони (спека отдаёт плоский массив, без пагинации)
     */
    @EntityGraph(attributePaths = "event")
    List<Booking> findByUserOrderByCreatedAtDesc(User user);

    /**
     * GET /admin/bookings — 4 комбинации фильтров eventId + unconfirmedOnly
     */
    @EntityGraph(attributePaths = "event")
    Page<Booking> findByEventId(Long eventId, Pageable pageable);

    @EntityGraph(attributePaths = "event")
    Page<Booking> findByConfirmedFalse(Pageable pageable);

    @EntityGraph(attributePaths = "event")
    Page<Booking> findByEventIdAndConfirmedFalse(Long eventId, Pageable pageable);

    @EntityGraph(attributePaths = "event")
    Page<Booking> findAll(Pageable pageable); // уже есть в JpaRepository, оставлен для читаемости

    boolean existsByEventId(Long eventId);

    List<Booking> findByConfirmedFalseAndExpiryTimeBefore(OffsetDateTime now);

    /**
     * Удаляет бронь только если она до сих пор неподтверждена.
     * Возвращает 1, если бронь удалена этой транзакцией, 0 — если её
     * успели подтвердить (или удалить) между выборкой и удалением.
     */
    @Modifying
    @Query("DELETE FROM Booking b WHERE b.id = :id AND b.confirmed = false")
    int deleteIfUnconfirmed(@Param("id") Long id);
}

