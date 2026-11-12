package ru.skillbox.eventify.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.skillbox.eventify.dto.BookingResponse;
import ru.skillbox.eventify.entity.Booking;

@Mapper(componentModel = "spring")
public interface BookingMapper {

    @Mapping(target = "event", source = "event")
    @Mapping(target = "timezone", expression = "java(booking.getEvent().getDateTime().getOffset().toString())")
    BookingResponse toResponse(Booking booking);
}

