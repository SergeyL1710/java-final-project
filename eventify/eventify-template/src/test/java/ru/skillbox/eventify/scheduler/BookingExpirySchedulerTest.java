package ru.skillbox.eventify.scheduler;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.skillbox.eventify.entity.Booking;
import ru.skillbox.eventify.entity.Event;
import ru.skillbox.eventify.repository.BookingRepository;
import ru.skillbox.eventify.repository.EventRepository;

import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingExpirySchedulerTest {

    private static final Long EVENT_ID = 10L;
    private static final Long BOOKING_ID = 100L;

    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private EventRepository eventRepository;

    @InjectMocks
    private BookingExpiryScheduler scheduler;

    private Booking expiredBooking(int ticketCount) {
        Event event = new Event();
        event.setId(EVENT_ID);
        Booking booking = new Booking();
        booking.setId(BOOKING_ID);
        booking.setEvent(event);
        booking.setTicketCount(ticketCount);
        booking.setConfirmed(false);
        return booking;
    }

    @Test
    @DisplayName("Истёкшая бронь: условный DELETE удалил — места возвращены")
    void releaseExpiredBookings_deleted_restoresTickets() {
        Booking booking = expiredBooking(3);
        when(bookingRepository.findByConfirmedFalseAndExpiryTimeBefore(any(OffsetDateTime.class)))
                .thenReturn(List.of(booking));
        when(bookingRepository.deleteIfUnconfirmed(BOOKING_ID)).thenReturn(1);

        scheduler.releaseExpiredBookings();

        verify(eventRepository).incrementAvailableTickets(EVENT_ID, 3);
    }

    @Test
    @DisplayName("Гонка: бронь подтверждена между выборкой и удалением — DELETE вернул 0, места не тронуты")
    void releaseExpiredBookings_deleteRejected_noRestore() {
        Booking booking = expiredBooking(3);
        when(bookingRepository.findByConfirmedFalseAndExpiryTimeBefore(any(OffsetDateTime.class)))
                .thenReturn(List.of(booking));
        when(bookingRepository.deleteIfUnconfirmed(BOOKING_ID)).thenReturn(0);

        scheduler.releaseExpiredBookings();

        verify(eventRepository, never()).incrementAvailableTickets(anyLong(), anyInt());
    }

    @Test
    @DisplayName("Нет истёкших броней — ничего не происходит")
    void releaseExpiredBookings_noExpired_noop() {
        when(bookingRepository.findByConfirmedFalseAndExpiryTimeBefore(any(OffsetDateTime.class)))
                .thenReturn(List.of());

        scheduler.releaseExpiredBookings();

        verifyNoInteractions(eventRepository);
        verify(bookingRepository, never()).deleteIfUnconfirmed(anyLong());
    }
}

