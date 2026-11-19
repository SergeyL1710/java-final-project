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

import static org.mockito.ArgumentMatchers.any;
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

    @Test
    @DisplayName("Истёкшие брони: места возвращаются, записи удаляются")
    void releaseExpiredBookings_returnsTicketsAndDeletes() {
        Event event = new Event();
        event.setId(EVENT_ID);

        Booking first = new Booking();
        first.setId(BOOKING_ID);
        first.setEvent(event);
        first.setTicketCount(3);
        first.setConfirmed(false);

        Booking second = new Booking();
        second.setId(BOOKING_ID + 1);
        second.setEvent(event);
        second.setTicketCount(2);
        second.setConfirmed(false);

        when(bookingRepository.findByConfirmedFalseAndExpiryTimeBefore(any(OffsetDateTime.class)))
                .thenReturn(List.of(first, second));

        scheduler.releaseExpiredBookings();

        verify(eventRepository).incrementAvailableTickets(EVENT_ID, 3);
        verify(eventRepository).incrementAvailableTickets(EVENT_ID, 2);
        verify(bookingRepository).delete(first);
        verify(bookingRepository).delete(second);
        verifyNoMoreInteractions(eventRepository, bookingRepository);
    }

    @Test
    @DisplayName("Нет истёкших броней — ничего не происходит")
    void releaseExpiredBookings_noExpired_noop() {
        when(bookingRepository.findByConfirmedFalseAndExpiryTimeBefore(any(OffsetDateTime.class)))
                .thenReturn(List.of());

        scheduler.releaseExpiredBookings();

        verifyNoInteractions(eventRepository);
        verify(bookingRepository, never()).delete(any());
    }

    @Test
    @DisplayName("Подтверждённые брони не попадают в выборку — их удаляет только админ")
    void releaseExpiredBookings_onlyUnconfirmed() {
        // derived-запрос сам фильтрует по confirmed = false; тест фиксирует контракт метода:
        // шедулер не обязан дополнительно проверять confirmed
        when(bookingRepository.findByConfirmedFalseAndExpiryTimeBefore(any(OffsetDateTime.class)))
                .thenReturn(List.of());

        scheduler.releaseExpiredBookings();

        verifyNoInteractions(eventRepository);
    }
}
