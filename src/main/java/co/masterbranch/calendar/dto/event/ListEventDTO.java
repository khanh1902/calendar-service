package co.masterbranch.calendar.dto.event;

import co.masterbranch.calendar.domain.EventType;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.Instant;
import java.util.Date;
import java.util.List;

public class ListEventDTO {
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Request {
        @NotBlank(message = "ownerId is required")
        private String ownerId;
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
        @NotNull(message = "from date is required")
        private Instant from;
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
        @NotNull(message = "to date is required")
        private Instant to;

        @AssertTrue(message = "from must be before to")
        public boolean isEndTimeAfterStartTime() {
            if (from == null || to == null) {
                return true; // Validation for null is handled by @NotNull
            }
            return from.isBefore(to);
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {
        @JsonProperty("events")
        private List<Event> events;

        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        public static class Event {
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
}
