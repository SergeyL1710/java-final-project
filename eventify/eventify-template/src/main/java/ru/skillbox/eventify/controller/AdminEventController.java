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
import ru.skillbox.eventify.dto.ErrorResponse;
import ru.skillbox.eventify.dto.EventCreateRequest;
import ru.skillbox.eventify.dto.EventResponse;
import ru.skillbox.eventify.dto.EventUpdateRequest;
import ru.skillbox.eventify.service.EventService;

@Tag(name = "Admin · Events", description = "Управление мероприятиями (только админ)")
@RestController
@RequestMapping("/admin/events")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class AdminEventController {

    private final EventService eventService;

    @Operation(summary = "Создать мероприятие")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Мероприятие создано"),
            @ApiResponse(responseCode = "400", description = "Некорректные данные мероприятия",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Доступ только для администратора")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse createEvent(@Valid @RequestBody EventCreateRequest request) {
        return eventService.createEvent(request);
    }

    @Operation(summary = "Обновить мероприятие")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Мероприятие обновлено"),
            @ApiResponse(responseCode = "400", description = "Некорректные данные мероприятия",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Мероприятие не найдено",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Нельзя уменьшить число мест ниже уже забронированных",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Доступ только для администратора")
    })
    @PutMapping("/{id}")
    public EventResponse updateEvent(@PathVariable Long id,
                                     @Valid @RequestBody EventUpdateRequest request) {
        return eventService.updateEvent(id, request);
    }

    @Operation(summary = "Удалить мероприятие")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Мероприятие удалено"),
            @ApiResponse(responseCode = "404", description = "Мероприятие не найдено",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Нельзя удалить мероприятие: есть бронирования",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Доступ только для администратора")
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEvent(@PathVariable Long id) {
        eventService.deleteEvent(id);
    }
}

