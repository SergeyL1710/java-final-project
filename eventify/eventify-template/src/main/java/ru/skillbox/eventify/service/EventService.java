package ru.skillbox.eventify.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import ru.skillbox.eventify.dto.EventCreateRequest;
import ru.skillbox.eventify.dto.EventResponse;
import ru.skillbox.eventify.dto.EventUpdateRequest;

import java.time.OffsetDateTime;

public interface EventService {

    Page<EventResponse> getEvents(OffsetDateTime from, OffsetDateTime to, Pageable pageable);

    EventResponse getEvent(Long id);

    EventResponse createEvent(EventCreateRequest request);

    EventResponse updateEvent(Long id, EventUpdateRequest request);

    void deleteEvent(Long id);
}

