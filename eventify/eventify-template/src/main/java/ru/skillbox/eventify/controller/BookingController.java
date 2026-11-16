package ru.skillbox.eventify.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.skillbox.eventify.dto.BookingResponse;
import ru.skillbox.eventify.dto.CreateBookingRequest;
import ru.skillbox.eventify.dto.ErrorResponse;
import ru.skillbox.eventify.dto.UpdateBookingRequest;
import ru.skillbox.eventify.security.AuthenticatedUserService;
import ru.skillbox.eventify.service.BookingService;

import java.util.List;

@Tag(name = "Bookings", description = "Бронирования пользователя")
@RestController
@RequestMapping("/bookings")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class BookingController {

    private final BookingService bookingService;
    private final AuthenticatedUserService authenticatedUserService;

    @Operation(summary = "Забронировать билеты")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Бронь успешно создана"),
            @ApiResponse(responseCode = "400", description = "Некорректные параметры брони",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Недостаточно мест",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Пользователь не может создать бронь",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse createBooking(@Valid @RequestBody CreateBookingRequest request) {
        return bookingService.createBooking(authenticatedUserService.getCurrentUserId(), request);
    }

    @Operation(summary = "Мои бронирования")
    @GetMapping
    public List<BookingResponse> getMyBookings() {
        return bookingService.getUserBookings(authenticatedUserService.getCurrentUserId());
    }

    @Operation(summary = "Бронирование по id (только своё)")
    @GetMapping("/{id}")
    public BookingResponse getBooking(@PathVariable Long id) {
        return bookingService.getBooking(id, authenticatedUserService.getCurrentUserEmail(), false);
    }

    @Operation(summary = "Изменить количество билетов в брони")
    @PutMapping("/{id}")
    public BookingResponse updateBooking(@PathVariable Long id,
                                         @Valid @RequestBody UpdateBookingRequest request) {
        return bookingService.updateBooking(id, authenticatedUserService.getCurrentUserId(), request);
    }

    @Operation(summary = "Отменить бронирование")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelBooking(@PathVariable Long id) {
        bookingService.cancelBooking(id, authenticatedUserService.getCurrentUserId());
    }
}

