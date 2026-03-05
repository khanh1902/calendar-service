package co.masterbranch.calendar.dto.event;

import co.masterbranch.calendar.domain.EventType;
import co.masterbranch.common.config.validation.ValidTimezone;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.Instant;

public class CreateEventDTO {
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Request {
        @JsonProperty("title")
        @NotBlank(message = "Title is required")
        private String title;
        @JsonProperty("start_at")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
        @NotNull(message = "start_at time is required")
        private Instant startAt;
        @JsonProperty("end_at")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
        @NotNull(message = "end_at time is required")
        private Instant endAt;
        @JsonProperty("timezone")
        @NotBlank(message = "timezone is required")
        @ValidTimezone
        private String timezone;
        @JsonProperty("type")
        @NotNull(message = "type is required")
        private EventType type;
        @JsonProperty("owner_id")
        @NotBlank(message = "owner_id is required")
        private String ownerId;
        @JsonProperty("notes")
        private String notes;
        @JsonProperty("location")
        private String location;
        @JsonProperty("attendees")
        private String attendees;

        @AssertTrue(message = "end_at must be before start_at")
        public boolean isEndTimeAfterStartTime() {
            if (startAt == null || endAt == null) {
                return true; // Validation for null is handled by @NotNull
            }
            return startAt.isBefore(endAt);
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {
        @JsonProperty("id")
        private Long id;
        @JsonProperty("title")
        private String title;
        @JsonProperty("start_at")
        private Instant startAt;
        @JsonProperty("end_at")
        private Instant endAt;
        @JsonProperty("timezone")
        private String timezone;
        @JsonProperty("type")
        private EventType type;
        @JsonProperty("owner_id")
        private String ownerId;
        @JsonProperty("notes")
        private String notes;
        @JsonProperty("location")
        private String location;
        @JsonProperty("attendees")
        private String attendees;
    }
}

