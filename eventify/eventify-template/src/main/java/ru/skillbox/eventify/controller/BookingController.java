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
            @ApiResponse(responseCode = "404", description = "Мероприятие или пользователь не найдены",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Недостаточно свободных мест",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse createBooking(@Valid @RequestBody CreateBookingRequest request) {
        return bookingService.createBooking(authenticatedUserService.getCurrentUserId(), request);
    }

    @Operation(summary = "Мои бронирования")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Список бронирований текущего пользователя")
    })
    @GetMapping
    public List<BookingResponse> getMyBookings() {
        return bookingService.getUserBookings(authenticatedUserService.getCurrentUserId());
    }

    @Operation(summary = "Бронирование по id (только своё)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Бронирование найдено"),
            @ApiResponse(responseCode = "403", description = "Бронирование другого пользователя",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Бронирование не найдено",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/{id}")
    public BookingResponse getBooking(@PathVariable Long id) {
        return bookingService.getBooking(id, authenticatedUserService.getCurrentUserEmail(), false);
    }

    @Operation(summary = "Изменить количество билетов в брони",
            description = "При изменении количества билетов дедлайн подтверждения продлевается")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Бронирование обновлено"),
            @ApiResponse(responseCode = "400", description = "Некорректное количество билетов",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Бронирование другого пользователя",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Бронирование не найдено",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Бронь уже подтверждена или недостаточно свободных мест",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PutMapping("/{id}")
    public BookingResponse updateBooking(@PathVariable Long id,
                                         @Valid @RequestBody UpdateBookingRequest request) {
        return bookingService.updateBooking(id, authenticatedUserService.getCurrentUserId(), request);
    }

    @Operation(summary = "Отменить бронирование")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Бронирование отменено, места возвращены в пул"),
            @ApiResponse(responseCode = "403", description = "Бронирование другого пользователя",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Бронирование не найдено",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Бронирование уже подтверждено",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelBooking(@PathVariable Long id) {
        bookingService.cancelBooking(id, authenticatedUserService.getCurrentUserId());
    }
}

