package ru.skillbox.eventify.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import ru.skillbox.eventify.dto.EventCreateRequest;
import ru.skillbox.eventify.dto.EventResponse;
import ru.skillbox.eventify.dto.EventUpdateRequest;
import ru.skillbox.eventify.entity.Event;
import ru.skillbox.eventify.exception.ConflictException;
import ru.skillbox.eventify.exception.ResourceNotFoundException;
import ru.skillbox.eventify.mapper.EventMapper;
import ru.skillbox.eventify.repository.BookingRepository;
import ru.skillbox.eventify.repository.EventRepository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EventServiceImplTest {

    private static final Long EVENT_ID = 10L;

    @Mock
    private EventRepository eventRepository;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private EventMapper eventMapper;
    @InjectMocks
    private EventServiceImpl service;

    private Event event;
    private final Pageable pageable = PageRequest.of(0, 10);

    @BeforeEach
    void setUp() {
        event = new Event();
        event.setId(EVENT_ID);
        event.setTitle("Камерный вечер");
        event.setTotalTickets(50);
        event.setAvailableTickets(20);
        event.setDateTime(OffsetDateTime.now().plusDays(3));

        when(eventMapper.toResponse(any(Event.class)))
                .thenReturn(mock(EventResponse.class));
    }

    // ---------- getEvents: 4 комбинации фильтров ----------

    @Test
    @DisplayName("Список: оба фильтра → findByDateTimeBetween")
    void getEvents_fromAndTo() {
        OffsetDateTime from = OffsetDateTime.now().plusDays(1);
        OffsetDateTime to = OffsetDateTime.now().plusDays(5);
        when(eventRepository.findByDateTimeBetween(from, to, pageable))
                .thenReturn(new PageImpl<>(List.of(event)));

        service.getEvents(from, to, pageable);

        verify(eventRepository).findByDateTimeBetween(from, to, pageable);
    }

    @Test
    @DisplayName("Список: только from → findByDateTimeGreaterThanEqual")
    void getEvents_onlyFrom() {
        OffsetDateTime from = OffsetDateTime.now().plusDays(1);
        when(eventRepository.findByDateTimeGreaterThanEqual(from, pageable))
                .thenReturn(new PageImpl<>(List.of(event)));

        service.getEvents(from, null, pageable);

        verify(eventRepository).findByDateTimeGreaterThanEqual(from, pageable);
    }

    @Test
    @DisplayName("Список: только to → findByDateTimeLessThanEqual")
    void getEvents_onlyTo() {
        OffsetDateTime to = OffsetDateTime.now().plusDays(5);
        when(eventRepository.findByDateTimeLessThanEqual(to, pageable))
                .thenReturn(new PageImpl<>(List.of(event)));

        service.getEvents(null, to, pageable);

        verify(eventRepository).findByDateTimeLessThanEqual(to, pageable);
    }

    @Test
    @DisplayName("Список: без фильтров → findAll")
    void getEvents_noFilters() {
        when(eventRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(event)));

        service.getEvents(null, null, pageable);

        verify(eventRepository).findAll(pageable);
    }

    // ---------- getEvent ----------

    @Test
    @DisplayName("Мероприятие не найдено — 404")
    void getEvent_notFound() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getEvent(EVENT_ID))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ---------- createEvent ----------

    @Test
    @DisplayName("Создание: availableTickets = totalTickets — все места свободны")
    void createEvent_allTicketsAvailable() {
        EventCreateRequest request = new EventCreateRequest(
                "Лекция", "Описание", OffsetDateTime.now().plusDays(2), 100, "https://example.com/cover.jpg");
        Event entity = new Event();
        entity.setTotalTickets(100);
        when(eventMapper.toEntity(request)).thenReturn(entity);
        when(eventRepository.save(any(Event.class))).thenAnswer(inv -> inv.getArgument(0));

        service.createEvent(request);

        assertThat(entity.getAvailableTickets()).isEqualTo(100);
        verify(eventRepository).save(entity);
    }

    // ---------- updateEvent: главная бизнес-ветка ----------

    @Test
    @DisplayName("Обновление: totalTickets — атомарный UPDATE, save не вызывается")
    void updateEvent_changeTotal_atomicUpdate() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(eventRepository.updateTotalTickets(EVENT_ID, 40)).thenReturn(1);

        service.updateEvent(EVENT_ID, new EventUpdateRequest(
                null, null, null, 40, null));

        verify(eventRepository).updateTotalTickets(EVENT_ID, 40);
        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    @DisplayName("Обновление: UPDATE не прошёл (меньше забронированных) — 409")
    void updateEvent_totalBelowOccupied_throws() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(eventRepository.updateTotalTickets(EVENT_ID, 25)).thenReturn(0);

        assertThatThrownBy(() -> service.updateEvent(EVENT_ID,
                new EventUpdateRequest(
                        null, null, null, 25, null)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("забронированных");

        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    @DisplayName("Обновление без totalTickets — пересчёта нет")
    void updateEvent_withoutTotal_noRecalc() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));

        service.updateEvent(EVENT_ID, new EventUpdateRequest(
                "Новое название", null, null, null, null));

        assertThat(event.getTotalTickets()).isEqualTo(50);
        verify(eventRepository, never()).updateTotalTickets(anyLong(), anyInt());
        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    @DisplayName("Обновление несуществующего мероприятия — 404")
    void updateEvent_notFound() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateEvent(EVENT_ID,
                new EventUpdateRequest(
                        "x", null, null, null, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Обновление только полей: маппер применён, пересчёта нет; сохранение — через dirty checking")
    void updateEvent_fieldsOnly_appliesMapperWithoutRecalc() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));

        EventUpdateRequest request = new EventUpdateRequest(
                "Новое название", "Описание", OffsetDateTime.now().plusDays(4), null, null);

        service.updateEvent(EVENT_ID, request);

        verify(eventMapper).updateEntity(event, request); // имя метода сверьте с фактическим
        verify(eventRepository, never()).updateTotalTickets(anyLong(), anyInt());
        verify(eventRepository, never()).save(any(Event.class));
    }

    // ---------- deleteEvent ----------

    @Test
    @DisplayName("Удаление с активными бронями — 409, мероприятие не удалено")
    void deleteEvent_hasBookings_throws() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(bookingRepository.existsByEventId(EVENT_ID)).thenReturn(true);

        assertThatThrownBy(() -> service.deleteEvent(EVENT_ID))
                .isInstanceOf(ConflictException.class);

        verify(eventRepository, never()).delete(any(Event.class));
    }

    @Test
    @DisplayName("Удаление без броней — мероприятие удалено")
    void deleteEvent_noBookings_success() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(bookingRepository.existsByEventId(EVENT_ID)).thenReturn(false);

        service.deleteEvent(EVENT_ID);

        verify(eventRepository).delete(event);
    }

    @Test
    @DisplayName("Удаление несуществующего мероприятия — 404")
    void deleteEvent_notFound() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteEvent(EVENT_ID))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}

