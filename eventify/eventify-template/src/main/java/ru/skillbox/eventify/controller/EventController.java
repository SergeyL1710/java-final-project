package ru.skillbox.eventify.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;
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
    @GetMapping
    public Page<EventResponse> getEvents(
            @RequestParam(required = false) OffsetDateTime from,
            @RequestParam(required = false) OffsetDateTime to,
            @PageableDefault(size = 10, sort = "dateTime", direction = Sort.Direction.ASC)
            Pageable pageable) {
        return eventService.getEvents(from, to, pageable);
    }

    @Operation(summary = "Мероприятие по id")
    @GetMapping("/{id}")
    public EventResponse getEvent(@PathVariable Long id) {
        return eventService.getEvent(id);
    }
}

