package ru.skillbox.eventify.dto;

import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ErrorResponse {
    private String code;
    private Level level;
    private String message;
    private List<ErrorDetail> details;

    public enum Level {
        INFO, WARNING, ERROR;

        @JsonValue
        public String lowerCase() {
            return name().toLowerCase();
        }
    }
}
