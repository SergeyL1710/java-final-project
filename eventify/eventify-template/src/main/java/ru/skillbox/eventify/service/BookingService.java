package ru.skillbox.eventify.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import ru.skillbox.eventify.dto.BookingResponse;
import ru.skillbox.eventify.dto.CreateBookingRequest;
import ru.skillbox.eventify.dto.UpdateBookingRequest;

public interface BookingService {

    BookingResponse createBooking(Long userId, CreateBookingRequest request);

    java.util.List<BookingResponse> getUserBookings(Long userId);

    BookingResponse getBooking(Long id, String userEmail, boolean isAdmin);

    BookingResponse updateBooking(Long id, Long userId, UpdateBookingRequest request);

    void cancelBooking(Long id, Long userId);

    Page<BookingResponse> getBookings(Long eventId, boolean unconfirmedOnly, Pageable pageable);

    void confirmBooking(Long id);

    void deleteBooking(Long id);
}

