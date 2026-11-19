package ru.skillbox.eventify.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public record EventUpdateRequest(
        @NotBlank @Size(max = 100) String title,
        String description,
        OffsetDateTime dateTime,      // @NotNull снят: null = «не менять»
        @Min(1) Integer totalTickets, // null = «не менять», минимум 1 по спеке
        String coverUrl) {
}
