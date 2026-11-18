package ru.skillbox.eventify.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;
import ru.skillbox.eventify.dto.ErrorResponse;
import ru.skillbox.eventify.dto.EventResponse;
import ru.skillbox.eventify.service.EventService;

import java.time.OffsetDateTime;

@Tag(name = "Events", description = "Просмотр мероприятий")
@RestController
@RequestMapping("/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;

    @Operation(summary = "Список мероприятий с фильтром по датам и пагинацией")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Страница мероприятий"),
            @ApiResponse(responseCode = "400", description = "Некорректный формат дат или параметров пагинации",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping
    public Page<EventResponse> getEvents(
            @RequestParam(required = false) OffsetDateTime from,
            @RequestParam(required = false) OffsetDateTime to,
            @PageableDefault(size = 10, sort = "dateTime", direction = Sort.Direction.ASC)
            Pageable pageable) {
        return eventService.getEvents(from, to, pageable);
    }

    @Operation(summary = "Мероприятие по id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Мероприятие найдено"),
            @ApiResponse(responseCode = "404", description = "Мероприятие не найдено",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/{id}")
    public EventResponse getEvent(@PathVariable Long id) {
        return eventService.getEvent(id);
    }
}

