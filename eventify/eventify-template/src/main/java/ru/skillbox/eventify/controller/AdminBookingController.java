package ru.skillbox.eventify.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.skillbox.eventify.dto.BookingResponse;
import ru.skillbox.eventify.service.BookingService;

@Tag(name = "Admin · Bookings", description = "Управление бронированиями (только админ)")
@RestController
@RequestMapping("/admin/bookings")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class AdminBookingController {

    private final BookingService bookingService;

    @Operation(summary = "Все бронирования с фильтрами")
    @GetMapping
    public Page<BookingResponse> getBookings(
            @RequestParam(required = false) Long eventId,
            @RequestParam(required = false, name = "unconfirmedOnly") Boolean unconfirmedOnly,
            @PageableDefault(size = 10) Pageable pageable) {
        return bookingService.getBookings(eventId, Boolean.TRUE.equals(unconfirmedOnly), pageable);
    }

    @Operation(summary = "Подтвердить бронирование")
    @PutMapping("/{id}/confirm")
    public BookingResponse confirmBooking(@PathVariable Long id) {
        bookingService.confirmBooking(id);
        return bookingService.getBooking(id, null, true);
    }

    @Operation(summary = "Удалить бронирование")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBooking(@PathVariable Long id) {
        bookingService.deleteBooking(id);
    }
}

