package ru.skillbox.eventify.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.skillbox.eventify.entity.Booking;
import ru.skillbox.eventify.repository.BookingRepository;
import ru.skillbox.eventify.repository.EventRepository;

import java.time.OffsetDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class BookingExpiryScheduler {

    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;

    @Scheduled(fixedDelay = 60_000)
    @Transactional
    public void releaseExpiredBookings() {
        List<Booking> expired = bookingRepository
                .findByConfirmedFalseAndExpiryTimeBefore(OffsetDateTime.now());
        for (Booking booking : expired) {
            eventRepository.incrementAvailableTickets(
                    booking.getEvent().getId(), booking.getTicketCount());
            bookingRepository.delete(booking);
        }
        if (!expired.isEmpty()) {
            log.info("Истекло броней: {}, места возвращены", expired.size());
        }
    }
}
