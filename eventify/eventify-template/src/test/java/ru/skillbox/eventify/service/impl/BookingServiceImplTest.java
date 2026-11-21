package ru.skillbox.eventify.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import ru.skillbox.eventify.dto.CreateBookingRequest;
import ru.skillbox.eventify.dto.UpdateBookingRequest;
import ru.skillbox.eventify.entity.Booking;
import ru.skillbox.eventify.entity.Event;
import ru.skillbox.eventify.entity.User;
import ru.skillbox.eventify.exception.BookingAlreadyConfirmedException;
import ru.skillbox.eventify.exception.BookingExpiredException;
import ru.skillbox.eventify.exception.NotEnoughTicketsException;
import ru.skillbox.eventify.exception.ResourceNotFoundException;
import ru.skillbox.eventify.mapper.BookingMapper;
import ru.skillbox.eventify.repository.BookingRepository;
import ru.skillbox.eventify.repository.EventRepository;
import ru.skillbox.eventify.repository.UserRepository;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BookingServiceImplTest {

    private static final Long USER_ID = 1L;
    private static final Long OTHER_USER_ID = 2L;
    private static final Long EVENT_ID = 10L;
    private static final Long BOOKING_ID = 100L;
    private static final Duration TTL = Duration.ofMinutes(15);

    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private EventRepository eventRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private BookingMapper bookingMapper;
    @InjectMocks
    private BookingServiceImpl service;

    private User user;
    private Event event;
    private Booking booking;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(USER_ID);
        user.setEmail("user@test.com");

        event = new Event();
        event.setId(EVENT_ID);
        event.setTotalTickets(100);
        event.setAvailableTickets(5);

        booking = new Booking();
        booking.setId(BOOKING_ID);
        booking.setUser(user);
        booking.setEvent(event);
        booking.setTicketCount(2);
        booking.setCustomerEmail(user.getEmail());
        booking.setConfirmed(false);
        booking.setExpiryTime(OffsetDateTime.now().plus(TTL));
    }

    // ---------- createBooking ----------

    @Test
    @DisplayName("Создание брони: резерв мест до сохранения, срок ровно 15 минут")
    void createBooking_success() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(eventRepository.tryReserveTickets(EVENT_ID, 3)).thenReturn(1);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        service.createBooking(USER_ID, new CreateBookingRequest(EVENT_ID, 3));

        InOrder order = inOrder(eventRepository, bookingRepository);
        order.verify(eventRepository).tryReserveTickets(EVENT_ID, 3);
        order.verify(bookingRepository).save(any(Booking.class));

        var captor = ArgumentCaptor.forClass(Booking.class);
        verify(bookingRepository).save(captor.capture());
        Booking saved = captor.getValue();
        assertThat(saved.getUser()).isEqualTo(user);
        assertThat(saved.getEvent()).isEqualTo(event);
        assertThat(saved.getTicketCount()).isEqualTo(3);
        assertThat(saved.getCustomerEmail()).isEqualTo("user@test.com");
        assertThat(saved.getExpiryTime())
                .isCloseTo(OffsetDateTime.now().plus(TTL), within(2, ChronoUnit.SECONDS));
    }

    @Test
    @DisplayName("Создание брони: мероприятие не найдено — 404, места не трогаем")
    void createBooking_eventNotFound() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createBooking(USER_ID,
                new CreateBookingRequest(EVENT_ID, 1)))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(eventRepository, never()).tryReserveTickets(anyLong(), anyInt());
        verifyNoInteractions(bookingRepository);
    }

    @Test
    @DisplayName("Создание брони: нехватка мест — исключение, бронь не создаётся")
    void createBooking_notEnoughTickets() {
        event.setAvailableTickets(0);
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(eventRepository.tryReserveTickets(EVENT_ID, 2)).thenReturn(0);

        assertThatThrownBy(() -> service.createBooking(USER_ID,
                new CreateBookingRequest(EVENT_ID, 2)))
                .isInstanceOf(NotEnoughTicketsException.class);

        verify(bookingRepository, never()).save(any());
    }

    // ---------- updateBooking ----------

    @Test
    @DisplayName("Увеличение брони: дельта резервируется через tryReserveTickets")
    void updateBooking_increase_reservesDelta() {
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(booking));
        when(eventRepository.tryReserveTickets(EVENT_ID, 3)).thenReturn(1);

        service.updateBooking(BOOKING_ID, USER_ID, new UpdateBookingRequest(5));

        verify(eventRepository).tryReserveTickets(EVENT_ID, 3);
        verify(eventRepository, never()).incrementAvailableTickets(anyLong(), anyInt());
        assertThat(booking.getTicketCount()).isEqualTo(5);
        assertThat(booking.getExpiryTime())
                .isCloseTo(OffsetDateTime.now().plus(TTL), within(2, ChronoUnit.SECONDS));
    }

    @Test
    @DisplayName("Уменьшение брони: дельта возвращается в пул")
    void updateBooking_decrease_releasesDelta() {
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(booking));

        service.updateBooking(BOOKING_ID, USER_ID, new UpdateBookingRequest(1));

        verify(eventRepository).incrementAvailableTickets(EVENT_ID, 1);
        verify(eventRepository, never()).tryReserveTickets(anyLong(), anyInt());
        assertThat(booking.getTicketCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("Увеличение при нехватке мест: исключение, количество не меняется")
    void updateBooking_increase_notEnough() {
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(booking));
        when(eventRepository.tryReserveTickets(EVENT_ID, 8)).thenReturn(0);

        assertThatThrownBy(() -> service.updateBooking(BOOKING_ID, USER_ID,
                new UpdateBookingRequest(10)))
                .isInstanceOf(NotEnoughTicketsException.class);
        assertThat(booking.getTicketCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("Подтверждённую бронь менять нельзя")
    void updateBooking_confirmed_throws() {
        booking.setConfirmed(true);
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> service.updateBooking(BOOKING_ID, USER_ID,
                new UpdateBookingRequest(5)))
                .isInstanceOf(BookingAlreadyConfirmedException.class);
        verify(eventRepository, never()).tryReserveTickets(anyLong(), anyInt());
    }

    @Test
    @DisplayName("Чужую бронь менять нельзя")
    void updateBooking_notOwner_throws() {
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> service.updateBooking(BOOKING_ID, OTHER_USER_ID,
                new UpdateBookingRequest(5)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Истёкшую бронь обновлять нельзя — места и запись не трогаются")
    void updateBooking_expired_throws() {
        booking.setExpiryTime(OffsetDateTime.now().minus(TTL));
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> service.updateBooking(BOOKING_ID, USER_ID,
                new UpdateBookingRequest(5)))
                .isInstanceOf(BookingExpiredException.class);

        verify(eventRepository, never()).tryReserveTickets(anyLong(), anyInt());
        verify(eventRepository, never()).incrementAvailableTickets(anyLong(), anyInt());
        assertThat(booking.getTicketCount()).isEqualTo(2);
        assertThat(booking.getExpiryTime()).isBefore(OffsetDateTime.now()); // дедлайн не продлён
    }

    // ---------- cancelBooking ----------

    @Test
    @DisplayName("Отмена: места возвращены до удаления брони")
    void cancelBooking_success() {
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(booking));

        service.cancelBooking(BOOKING_ID, USER_ID);

        InOrder order = inOrder(eventRepository, bookingRepository);
        order.verify(eventRepository).incrementAvailableTickets(EVENT_ID, 2);
        order.verify(bookingRepository).delete(booking);
    }

    @Test
    @DisplayName("Чужую бронь отменять нельзя — места не трогаем")
    void cancelBooking_notOwner_throws() {
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> service.cancelBooking(BOOKING_ID, OTHER_USER_ID))
                .isInstanceOf(AccessDeniedException.class);
        verify(bookingRepository, never()).delete(any());
        verify(eventRepository, never()).incrementAvailableTickets(anyLong(), anyInt());
    }

    @Test
    @DisplayName("Подтверждённую бронь отменять нельзя")
    void cancelBooking_confirmed_throws() {
        booking.setConfirmed(true);
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> service.cancelBooking(BOOKING_ID, USER_ID))
                .isInstanceOf(BookingAlreadyConfirmedException.class);
        verify(bookingRepository, never()).delete(any());
    }

    @Test
    @DisplayName("Истёкшую бронь отменить можно — места возвращаются, запись удаляется")
    void cancelBooking_expired_ok() {
        booking.setExpiryTime(OffsetDateTime.now().minus(TTL));
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(booking));

        service.cancelBooking(BOOKING_ID, USER_ID);

        InOrder order = inOrder(eventRepository, bookingRepository);
        order.verify(eventRepository).incrementAvailableTickets(EVENT_ID, 2);
        order.verify(bookingRepository).delete(booking);
    }

    // ---------- confirmBooking ----------

    @Test
    @DisplayName("Админ подтверждает бронь")
    void confirmBooking_success() {
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(booking));

        service.confirmBooking(BOOKING_ID);

        assertThat(booking.getConfirmed()).isTrue();
    }

    @Test
    @DisplayName("Повторное подтверждение запрещено")
    void confirmBooking_alreadyConfirmed_throws() {
        booking.setConfirmed(true);
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> service.confirmBooking(BOOKING_ID))
                .isInstanceOf(BookingAlreadyConfirmedException.class);
    }

    @Test
    @DisplayName("Просроченную бронь подтверждать нельзя")
    void confirmBooking_expired_throws() {
        booking.setExpiryTime(OffsetDateTime.now().minus(TTL));
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> service.confirmBooking(BOOKING_ID))
                .isInstanceOf(BookingExpiredException.class);
        assertThat(booking.getConfirmed()).isFalse();
    }

    // ---------- deleteBooking (админ) ----------

    @Test
    @DisplayName("Удаление неподтверждённой брони: места возвращены в пул")
    void deleteBooking_unconfirmed_releases() {
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(booking));

        service.deleteBooking(BOOKING_ID);

        verify(eventRepository).incrementAvailableTickets(EVENT_ID, 2);
        verify(bookingRepository).delete(booking);
    }

    @Test
    @DisplayName("Удаление подтверждённой брони: места НЕ возвращаются")
    void deleteBooking_confirmed_doesNotRelease() {
        booking.setConfirmed(true);
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(booking));

        service.deleteBooking(BOOKING_ID);

        verify(eventRepository, never()).incrementAvailableTickets(anyLong(), anyInt());
        verify(bookingRepository).delete(booking);
    }

    // ---------- getBookings: 4 комбинации фильтров админского списка ----------

    @Test
    @DisplayName("Админ-список: оба фильтра → findByEventIdAndConfirmedFalse")
    void getBookings_eventIdAndUnconfirmed() {
        Pageable pageable = PageRequest.of(0, 10);
        when(bookingRepository.findByEventIdAndConfirmedFalse(EVENT_ID, pageable))
                .thenReturn(new PageImpl<>(List.of(booking)));

        service.getBookings(EVENT_ID, true, pageable);

        verify(bookingRepository).findByEventIdAndConfirmedFalse(EVENT_ID, pageable);
    }

    @Test
    @DisplayName("Админ-список: только eventId → findByEventId")
    void getBookings_onlyEventId() {
        Pageable pageable = PageRequest.of(0, 10);
        when(bookingRepository.findByEventId(EVENT_ID, pageable))
                .thenReturn(new PageImpl<>(List.of(booking)));

        service.getBookings(EVENT_ID, false, pageable);

        verify(bookingRepository).findByEventId(EVENT_ID, pageable);
    }

    @Test
    @DisplayName("Админ-список: только unconfirmedOnly → findByConfirmedFalse")
    void getBookings_onlyUnconfirmed() {
        Pageable pageable = PageRequest.of(0, 10);
        when(bookingRepository.findByConfirmedFalse(pageable))
                .thenReturn(new PageImpl<>(List.of(booking)));

        service.getBookings(null, true, pageable);

        verify(bookingRepository).findByConfirmedFalse(pageable);
    }

    @Test
    @DisplayName("Админ-список: без фильтров → findAll")
    void getBookings_noFilters() {
        Pageable pageable = PageRequest.of(0, 10);
        when(bookingRepository.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(booking)));

        service.getBookings(null, false, pageable);

        verify(bookingRepository).findAll(pageable);
    }

    // ---------- getBooking: доступ по email ----------

    @Test
    @DisplayName("Свой бронь доступна по email владельца")
    void getBooking_ownBooking_ok() {
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(booking));

        service.getBooking(BOOKING_ID, "user@test.com", false);

        verify(bookingMapper).toResponse(booking);
    }

    @Test
    @DisplayName("Чужая бронь без прав админа — AccessDeniedException")
    void getBooking_foreignBooking_throws() {
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> service.getBooking(BOOKING_ID, "stranger@test.com", false))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Админ может смотреть любую бронь")
    void getBooking_admin_ok() {
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(booking));

        service.getBooking(BOOKING_ID, "stranger@test.com", true);

        verify(bookingMapper).toResponse(booking);
    }

    // ---------- getUserBookings ----------

    @Test
    @DisplayName("Пользователь не найден — 404")
    void getUserBookings_userNotFound() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getUserBookings(USER_ID))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
