package ru.skillbox.eventify.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;

@Builder
public record NotificationPreferencesDto(
        @NotNull Boolean notifyNewEvents,
        @NotNull Boolean notifyUpcoming,
        @NotNull @Min(1) @Max(24) Integer notifyBeforeHours) {
}

