package ru.skillbox.eventify.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.skillbox.eventify.dto.BookingResponse;
import ru.skillbox.eventify.dto.CreateBookingRequest;
import ru.skillbox.eventify.dto.UpdateBookingRequest;
import ru.skillbox.eventify.entity.Booking;
import ru.skillbox.eventify.entity.Event;
import ru.skillbox.eventify.exception.BookingAlreadyConfirmedException;
import ru.skillbox.eventify.exception.BookingExpiredException;
import ru.skillbox.eventify.exception.NotEnoughTicketsException;
import ru.skillbox.eventify.exception.ResourceNotFoundException;
import ru.skillbox.eventify.mapper.BookingMapper;
import ru.skillbox.eventify.repository.BookingRepository;
import ru.skillbox.eventify.repository.EventRepository;
import ru.skillbox.eventify.repository.UserRepository;
import ru.skillbox.eventify.service.BookingService;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

    /**
     * Дедлайн подтверждения брони
     */
    private static final Duration BOOKING_TTL = Duration.ofMinutes(15);

    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final BookingMapper bookingMapper;

    @Override
    @Transactional
    public BookingResponse createBooking(Long userId, CreateBookingRequest request) {
        log.info("Пользователь {} бронирует {} билетов на мероприятие {}",
                userId, request.ticketCount(), request.eventId());
        Event event = eventRepository.findById(request.eventId())
                .orElseThrow(() -> new ResourceNotFoundException("Мероприятие", request.eventId()));

        // Атомарный вычет мест: либо все n мест зарезервированы, либо 0 — гонок нет
        int updated = eventRepository.tryReserveTickets(event.getId(), request.ticketCount());
        if (updated == 0) {
            throw new NotEnoughTicketsException(request.ticketCount(), event.getAvailableTickets());
        }

        var user = userRepository.findById(userId).orElseThrow(
                () -> new ResourceNotFoundException("Пользователь", userId));
        Booking booking = new Booking();
        booking.setUser(user);
        booking.setEvent(event);
        booking.setTicketCount(request.ticketCount());
        booking.setCustomerEmail(user.getEmail());
        booking.setExpiryTime(OffsetDateTime.now().plus(BOOKING_TTL));
        Booking saved = bookingRepository.save(booking);
        log.info("Бронирование id={} создано до {}", saved.getId(), saved.getExpiryTime());
        return bookingMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> getUserBookings(Long userId) {
        var user = userRepository.findById(userId).orElseThrow(
                () -> new ResourceNotFoundException("Пользователь", userId));
        return bookingRepository.findByUserOrderByCreatedAtDesc(user).stream()
                .map(bookingMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public BookingResponse getBooking(Long id, String userEmail, boolean isAdmin) {
        Booking booking = findBooking(id);
        if (!isAdmin && !booking.getCustomerEmail().equals(userEmail)) {
            throw new AccessDeniedException("Доступ к чужому бронированию запрещён");
        }
        return bookingMapper.toResponse(booking);
    }

    @Override
    @Transactional
    public BookingResponse updateBooking(Long id, Long userId, UpdateBookingRequest request) {
        log.info("Обновление брони id={} пользователем {}", id, userId);
        Booking booking = findBooking(id);
        if (!booking.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Изменение чужого бронирования запрещено");
        }
        if (Boolean.TRUE.equals(booking.getConfirmed())) {
            throw new BookingAlreadyConfirmedException(id);
        }
        if (booking.getExpiryTime().isBefore(OffsetDateTime.now())) {
            throw new BookingExpiredException(id);
        }
        int diff = request.ticketCount() - booking.getTicketCount();
        if (diff > 0) {
            int updated = eventRepository.tryReserveTickets(booking.getEvent().getId(), diff);
            if (updated == 0) {
                throw new NotEnoughTicketsException(request.ticketCount(),
                        booking.getEvent().getAvailableTickets());
            }
        } else if (diff < 0) {
            releaseTickets(booking.getEvent().getId(), -diff);
        }
        booking.setTicketCount(request.ticketCount());
        // Дедлайн подтверждения отсчитывается заново от последнего изменения брони
        booking.setExpiryTime(OffsetDateTime.now().plus(BOOKING_TTL));
        return bookingMapper.toResponse(booking);
    }

    @Override
    @Transactional
    public void cancelBooking(Long id, Long userId) {
        log.info("Отмена брони id={} пользователем {}", id, userId);
        Booking booking = findBooking(id);
        if (!booking.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Отмена чужого бронирования запрещена");
        }
        if (Boolean.TRUE.equals(booking.getConfirmed())) {
            throw new BookingAlreadyConfirmedException(id);
        }
        releaseTickets(booking.getEvent().getId(), booking.getTicketCount());
        bookingRepository.delete(booking);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BookingResponse> getBookings(Long eventId, boolean unconfirmedOnly, Pageable pageable) {
        Page<Booking> page;
        if (eventId != null && unconfirmedOnly) {
            page = bookingRepository.findByEventIdAndConfirmedFalse(eventId, pageable);
        } else if (eventId != null) {
            page = bookingRepository.findByEventId(eventId, pageable);
        } else if (unconfirmedOnly) {
            page = bookingRepository.findByConfirmedFalse(pageable);
        } else {
            page = bookingRepository.findAll(pageable);
        }
        return page.map(bookingMapper::toResponse);
    }

    @Override
    @Transactional
    public void confirmBooking(Long id) {
        log.info("Админ подтверждает бронь id={}", id);
        Booking booking = findBooking(id);
        if (Boolean.TRUE.equals(booking.getConfirmed())) {
            throw new BookingAlreadyConfirmedException(id);
        }
        if (booking.getExpiryTime().isBefore(OffsetDateTime.now())) {
            throw new BookingExpiredException(id);
        }
        booking.setConfirmed(true);
    }

    @Override
    @Transactional
    public void deleteBooking(Long id) {
        log.info("Админ удаляет бронь id={}", id);
        Booking booking = findBooking(id);
        if (!Boolean.TRUE.equals(booking.getConfirmed())) {
            releaseTickets(booking.getEvent().getId(), booking.getTicketCount());
        }
        bookingRepository.delete(booking);
    }

    private void releaseTickets(Long eventId, int count) {
        eventRepository.incrementAvailableTickets(eventId, count);
    }

    private Booking findBooking(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Бронирование", id));
    }
}

