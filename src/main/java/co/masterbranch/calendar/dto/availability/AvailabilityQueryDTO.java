package co.masterbranch.calendar.dto.availability;

import co.masterbranch.common.config.validation.ValidTimezone;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.Instant;
import java.time.LocalTime;
import java.util.List;

public class AvailabilityQueryDTO {
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Request {
        @JsonProperty("owner_id")
        @NotBlank(message = "owner_id is required")
        private String ownerId;
        @JsonProperty("from")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
        @NotNull(message = "from is required")
        private Instant from;
        @JsonProperty("to")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
        @NotNull(message = "to is required")
        private Instant to;
        @JsonProperty("timezone")
        @ValidTimezone
        @NotBlank(message = "timezone is required")
        private String timezone;
        @JsonProperty("working_start")
        @NotNull(message = "working_start is required")
        private LocalTime workingStart;
        @JsonProperty("working_end")
        @NotNull(message = "working_end is required")
        private LocalTime workingEnd;
        @JsonProperty("slot_minutes")
        @NotNull(message = "slot_minutes is required")
        @Min(value = 1, message = "slot_minutes must be at least 1")
        private Integer slotMinutes;

        @AssertTrue(message = "from must be before to")
        public boolean isToAfterFrom() {
            if (from == null || to == null) {
                return true; // Validation for null is handled by @NotNull
            }
            return from.isBefore(to);
        }

        @AssertTrue(message = "working_start must be before working_end")
        public boolean isWorkingEndAfterWorkingStart() {
            if (workingEnd == null || workingStart == null) {
                return true; // Validation for null is handled by @NotNull
            }
            return workingStart.isBefore(workingEnd);
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {
        @JsonProperty("timezone")
        private String timezone;
        @JsonProperty("available_slots")
        private List<Slot> availableSlots;

    }
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Slot {
        @JsonProperty("start_at")
        private Instant startAt;
        @JsonProperty("end_at")
        private Instant endAt;
    }
}
