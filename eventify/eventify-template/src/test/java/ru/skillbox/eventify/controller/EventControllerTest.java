package ru.skillbox.eventify.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.skillbox.eventify.config.SecurityConfig;
import ru.skillbox.eventify.dto.EventResponse;
import ru.skillbox.eventify.exception.ResourceNotFoundException;
import ru.skillbox.eventify.repository.UserRepository;
import ru.skillbox.eventify.security.AuthenticatedUserService;
import ru.skillbox.eventify.security.JwtAuthenticationFilter;
import ru.skillbox.eventify.security.JwtService;
import ru.skillbox.eventify.service.EventService;

import java.time.OffsetDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(EventController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class,
        AuthenticatedUserService.class})
class EventControllerTest {

    private static final Long EVENT_ID = 1L;

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    EventService eventService;

    @MockitoBean
    UserRepository userRepository; // нужен AuthenticatedUserService

    // ---------- getEvents ----------

    @Test
    @DisplayName("Список мероприятий: без фильтров — 200, пагинация по умолчанию")
    void getEvents_withoutFilters_returnsPage() throws Exception {
        when(eventService.getEvents(isNull(), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(eventResponse()), PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Концерт"))
                .andExpect(jsonPath("$.content[0].availableTickets").value(50));

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(eventService).getEvents(isNull(), isNull(), captor.capture());
        Pageable pageable = captor.getValue();
        assertThat(pageable.getPageSize()).isEqualTo(10); // @PageableDefault
        assertThat(pageable.getSort().getOrderFor("dateTime"))
                .extracting(Sort.Order::getDirection)
                .isEqualTo(Sort.Direction.ASC);
    }

    @Test
    @DisplayName("Список мероприятий: фильтры по датам проброшены в сервис")
    void getEvents_withDateFilters_passesToService() throws Exception {
        when(eventService.getEvents(any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/events")
                        .param("from", "2026-12-01T00:00:00+03:00")
                        .param("to", "2026-12-31T23:59:59+03:00"))
                .andExpect(status().isOk());

        verify(eventService).getEvents(
                eq(OffsetDateTime.parse("2026-12-01T00:00:00+03:00")),
                eq(OffsetDateTime.parse("2026-12-31T23:59:59+03:00")),
                any(Pageable.class));
    }

    @Test
    @DisplayName("Список мероприятий: некорректная дата — 400")
    void getEvents_malformedDate_returns400() throws Exception {
        mockMvc.perform(get("/events").param("from", "не-дата"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        verifyNoInteractions(eventService);
    }

    // ---------- getEvent ----------

    @Test
    @DisplayName("Мероприятие по ID: найдено — 200 без токена (эндпоинт публичный)")
    void getEvent_existingId_returns200() throws Exception {
        when(eventService.getEvent(EVENT_ID)).thenReturn(eventResponse());

        mockMvc.perform(get("/events/{id}", EVENT_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(EVENT_ID))
                .andExpect(jsonPath("$.title").value("Концерт"));
    }

    @Test
    @DisplayName("Мероприятие по ID: не найдено — 404")
    void getEvent_notFound_returns404() throws Exception {
        when(eventService.getEvent(99L))
                .thenThrow(new ResourceNotFoundException("Мероприятие", 99L));

        mockMvc.perform(get("/events/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    @DisplayName("Мероприятие по ID: нечисловой ID — 400")
    void getEvent_nonNumericId_returns400() throws Exception {
        mockMvc.perform(get("/events/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        verifyNoInteractions(eventService);
    }

    private EventResponse eventResponse() {
        return new EventResponse(EVENT_ID, "Концерт", "Описание",
                null, 100, 50, null);
    }
}
