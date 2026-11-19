package ru.skillbox.eventify.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.skillbox.eventify.dto.EventCreateRequest;
import ru.skillbox.eventify.dto.EventResponse;
import ru.skillbox.eventify.dto.EventUpdateRequest;
import ru.skillbox.eventify.entity.Event;
import ru.skillbox.eventify.exception.ConflictException;
import ru.skillbox.eventify.exception.ResourceNotFoundException;
import ru.skillbox.eventify.mapper.EventMapper;
import ru.skillbox.eventify.repository.BookingRepository;
import ru.skillbox.eventify.repository.EventRepository;
import ru.skillbox.eventify.service.EventService;

import java.time.OffsetDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class EventServiceImpl implements EventService {

    private final EventRepository eventRepository;
    private final BookingRepository bookingRepository;
    private final EventMapper eventMapper;

    @Override
    @Transactional(readOnly = true)
    public Page<EventResponse> getEvents(OffsetDateTime from, OffsetDateTime to, Pageable pageable) {
        Page<Event> page;
        if (from != null && to != null) {
            page = eventRepository.findByDateTimeBetween(from, to, pageable);
        } else if (from != null) {
            page = eventRepository.findByDateTimeGreaterThanEqual(from, pageable);
        } else if (to != null) {
            page = eventRepository.findByDateTimeLessThanEqual(to, pageable);
        } else {
            page = eventRepository.findAll(pageable);
        }
        return page.map(eventMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public EventResponse getEvent(Long id) {
        return eventMapper.toResponse(findEvent(id));
    }

    @Override
    @Transactional
    public EventResponse createEvent(EventCreateRequest request) {
        log.info("Создание мероприятия '{}'", request.title());
        Event event = eventMapper.toEntity(request);
        event.setAvailableTickets(request.totalTickets()); // на старте все места свободны
        Event saved = eventRepository.save(event);
        log.info("Мероприятие id={} создано", saved.getId());
        return eventMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public EventResponse updateEvent(Long id, EventUpdateRequest request) {
        log.info("Обновление мероприятия id={}", id);
        Event event = findEvent(id);
        eventMapper.updateEntity(event, request);

        if (request.totalTickets() != null) {
            int updated = eventRepository.updateTotalTickets(id, request.totalTickets());
            if (updated == 0) {
                int occupied = event.getTotalTickets() - event.getAvailableTickets();
                throw new ConflictException(
                        "Нельзя уменьшить число мест ниже уже забронированных (" + occupied + ")");
            }
        }

        // clearAutomatically очистил контекст — перечитываем свежее состояние для ответа
        Event fresh = eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Мероприятие", id));
        return eventMapper.toResponse(fresh);
    }

    @Override
    @Transactional
    public void deleteEvent(Long id) {
        Event event = findEvent(id);
        if (bookingRepository.existsByEventId(id)) {
            throw new ConflictException(
                    "Мероприятие id=" + id + " не может быть удалено: есть бронирования");
        }
        eventRepository.delete(event);
        log.info("Мероприятие id={} удалено", id);
    }

    private Event findEvent(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Мероприятие", id));
    }
}

