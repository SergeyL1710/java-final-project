package ru.skillbox.eventify.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.skillbox.eventify.entity.Booking;
import ru.skillbox.eventify.entity.User;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    /**
     * GET /bookings — свои брони (спека отдаёт плоский массив, без пагинации)
     */
    List<Booking> findByUser(User user);

    /**
     * GET /admin/bookings — 4 комбинации фильтров eventId + unconfirmedOnly
     */
    Page<Booking> findByEventId(Long eventId, Pageable pageable);

    Page<Booking> findByConfirmedFalse(Pageable pageable);

    Page<Booking> findByEventIdAndConfirmedFalse(Long eventId, Pageable pageable);

    Page<Booking> findAll(Pageable pageable); // уже есть в JpaRepository, оставлен для читаемости

    boolean existsByEventId(Long eventId);
}

