package ru.skillbox.eventify.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.skillbox.eventify.dto.BookingResponse;
import ru.skillbox.eventify.dto.ErrorResponse;
import ru.skillbox.eventify.service.BookingService;

@Tag(name = "Admin · Bookings", description = "Управление бронированиями (только админ)")
@RestController
@RequestMapping("/admin/bookings")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class AdminBookingController {

    private final BookingService bookingService;

    @Operation(summary = "Все бронирования с фильтрами")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Страница бронирований"),
            @ApiResponse(responseCode = "400", description = "Некорректные параметры фильтрации или пагинации",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Доступ только для администратора")
    })
    @GetMapping
    public Page<BookingResponse> getBookings(
            @RequestParam(required = false) Long eventId,
            @RequestParam(required = false, name = "unconfirmedOnly") Boolean unconfirmedOnly,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return bookingService.getBookings(eventId, Boolean.TRUE.equals(unconfirmedOnly), pageable);
    }

    @Operation(summary = "Подтвердить бронирование")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Бронирование подтверждено"),
            @ApiResponse(responseCode = "404", description = "Бронирование не найдено",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Бронирование уже подтверждено или истек дедлайн подтверждения",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Доступ только для администратора")
    })
    @PutMapping("/{id}/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirmBooking(@PathVariable Long id) {
        bookingService.confirmBooking(id);
    }

    @Operation(summary = "Удалить бронирование")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Бронирование удалено, места возвращены в пул"),
            @ApiResponse(responseCode = "404", description = "Бронирование не найдено",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Доступ только для администратора")
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBooking(@PathVariable Long id) {
        bookingService.deleteBooking(id);
    }
}

