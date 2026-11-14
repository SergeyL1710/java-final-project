package ru.skillbox.eventify.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import ru.skillbox.eventify.dto.EventCreateRequest;
import ru.skillbox.eventify.dto.EventResponse;
import ru.skillbox.eventify.dto.EventUpdateRequest;
import ru.skillbox.eventify.entity.Event;

@Mapper(componentModel = "spring")
public interface EventMapper {

    EventResponse toResponse(Event event);

    @Mapping(target = "location", ignore = true)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "availableTickets", ignore = true)
        // задаёт сервис: = totalTickets
    Event toEntity(EventCreateRequest request);

    @Mapping(target = "location", ignore = true)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "availableTickets", ignore = true)
    void updateEntity(@MappingTarget Event event, EventUpdateRequest request);
}

