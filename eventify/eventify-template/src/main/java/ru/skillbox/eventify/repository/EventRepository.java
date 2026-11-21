package ru.skillbox.eventify.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.skillbox.eventify.entity.Event;

import java.time.OffsetDateTime;

public interface EventRepository extends JpaRepository<Event, Long> {

    /**
     * GET /events?from=...&to=... — from/to опциональны, поэтому три варианта
     */
    Page<Event> findByDateTimeBetween(OffsetDateTime from, OffsetDateTime to, Pageable pageable);

    Page<Event> findByDateTimeGreaterThanEqual(OffsetDateTime from, Pageable pageable);

    Page<Event> findByDateTimeLessThanEqual(OffsetDateTime to, Pageable pageable);

    @Modifying
    @Query("UPDATE Event e SET e.availableTickets = e.availableTickets - :n " +
            "WHERE e.id = :id AND e.availableTickets >= :n")
    int tryReserveTickets(Long id, int n);

    /**
     * Возвращает места в пул после отмены брони
     */
    @Modifying
    @Query("UPDATE Event e SET e.availableTickets = e.availableTickets + :n " +
            "WHERE e.id = :id")
    void incrementAvailableTickets(Long id, int n);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Event e
            SET e.totalTickets = :newTotal,
                e.availableTickets = :newTotal - (e.totalTickets - e.availableTickets)
            WHERE e.id = :id AND (e.totalTickets - e.availableTickets) <= :newTotal
            """)
    int updateTotalTickets(@Param("id") Long id, @Param("newTotal") int newTotal);
}

