package co.masterbranch.calendar.service;

import co.masterbranch.calendar.domain.Event;
import co.masterbranch.calendar.domain.EventType;
import co.masterbranch.calendar.dto.availability.AvailabilityQueryDTO;
import co.masterbranch.calendar.repository.EventRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AvailabilityServiceTest {

    @Mock
    private EventRepository eventRepository;
    @InjectMocks
    private AvailabilityService availabilityService;

    // ── constants ────────────────────────────────────────────────────────

    private static final String OWNER = "owner-1";
    private static final String TZ = "Asia/Ho_Chi_Minh"; // UTC+7

    // 2026-03-05 in UTC
    private static final Instant DAY_START_UTC = Instant.parse("2026-03-05T00:00:00Z");
    private static final Instant DAY_END_UTC = Instant.parse("2026-03-05T23:59:59Z");

    // Working hours 09:00-17:00 local (Asia/Ho_Chi_Minh = UTC+7)
    // -> UTC: 02:00-10:00
    private static final LocalTime WORK_START = LocalTime.of(9, 0);
    private static final LocalTime WORK_END = LocalTime.of(17, 0);
    private static final Instant WORK_START_UTC = Instant.parse("2026-03-05T02:00:00Z");
    private static final Instant WORK_END_UTC = Instant.parse("2026-03-05T10:00:00Z");

    // ── helpers ──────────────────────────────────────────────────────────

    private AvailabilityQueryDTO.Request request(Instant from, Instant to, int slotMinutes) {
        return new AvailabilityQueryDTO.Request(OWNER, from, to, TZ, WORK_START, WORK_END, slotMinutes);
    }

    private Event event(Instant start, Instant end) {
        return Event.builder()
                .id(1L).title("busy").startAt(start).endAt(end)
                .timezone("UTC").type(EventType.APPOINTMENT).ownerId(OWNER)
                .build();
    }

    // ═══════════════════════════════════════════════════════════════════
    // 1. Validation – AvailabilityQueryDTO constraints
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("1. Validation – AvailabilityQueryDTO constraints")
    class ValidationTests {

        @Test
        @DisplayName("from after to -> isToAfterFrom returns false")
        void fromAfterTo_failsValidation() {
            var req = request(DAY_END_UTC, DAY_START_UTC, 30);
            assertThat(req.isToAfterFrom()).isFalse();
        }

        @Test
        @DisplayName("valid from/to -> isToAfterFrom returns true")
        void validRange_passes() {
            var req = request(DAY_START_UTC, DAY_END_UTC, 30);
            assertThat(req.isToAfterFrom()).isTrue();
        }

        @Test
        @DisplayName("workingEnd before workingStart -> isWorkingEndAfterWorkingStart returns false")
        void workingEndBeforeStart_failsValidation() {
            var req = new AvailabilityQueryDTO.Request(OWNER, DAY_START_UTC, DAY_END_UTC, TZ, LocalTime.of(17, 0), LocalTime.of(9, 0), 30);
            assertThat(req.isWorkingEndAfterWorkingStart()).isFalse();
        }

        @Test
        @DisplayName("null from -> isToAfterFrom returns true (deferred to @NotNull)")
        void nullFrom_deferredToNotNull() {
            var req = new AvailabilityQueryDTO.Request(OWNER, null, DAY_END_UTC, TZ, WORK_START, WORK_END, 30);
            assertThat(req.isToAfterFrom()).isTrue();
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    // 4. Availability tests — free slot calculation
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("4. Availability – free slot calculation")
    class AvailabilityTests {

        @Test
        @DisplayName("No events -> entire working window split into slots")
        void noEvents_entireWindowFree() {
            var req = request(DAY_START_UTC, DAY_END_UTC, 60);
            when(eventRepository.findOverlapping(eq(OWNER), any(), any()))
                    .thenReturn(List.of());

            AvailabilityQueryDTO.Response resp = availabilityService.availabilityQuery(req);

            // 09:00-17:00 local = 8 hours -> 8 x 60min slots
            assertThat(resp.getAvailableSlots()).hasSize(8);
            assertThat(resp.getTimezone()).isEqualTo(TZ);
            // First slot starts at 02:00 UTC (09:00 local)
            assertThat(resp.getAvailableSlots().get(0).getStartAt()).isEqualTo(WORK_START_UTC);
            // Last slot ends at 10:00 UTC (17:00 local)
            assertThat(resp.getAvailableSlots().get(7).getEndAt()).isEqualTo(WORK_END_UTC);
        }

        @Test
        @DisplayName("30-min slots, no events -> 16 slots in 8h window")
        void noEvents_30minSlots() {
            var req = request(DAY_START_UTC, DAY_END_UTC, 30);
            when(eventRepository.findOverlapping(eq(OWNER), any(), any()))
                    .thenReturn(List.of());

            AvailabilityQueryDTO.Response resp = availabilityService.availabilityQuery(req);

            // 8 hours / 30 min = 16 slots
            assertThat(resp.getAvailableSlots()).hasSize(16);
        }

        @Test
        @DisplayName("Event covers first hour -> first slot removed")
        void eventCoversFirstHour_firstSlotRemoved() {
            var req = request(DAY_START_UTC, DAY_END_UTC, 60);
            // Event at 09:00-10:00 local = 02:00-03:00 UTC
            Event busy = event(WORK_START_UTC, Instant.parse("2026-03-05T03:00:00Z"));
            when(eventRepository.findOverlapping(eq(OWNER), any(), any()))
                    .thenReturn(List.of(busy));

            AvailabilityQueryDTO.Response resp = availabilityService.availabilityQuery(req);

            // 7 remaining 60-min slots (10:00-17:00 local)
            assertThat(resp.getAvailableSlots()).hasSize(7);
            // First available slot starts at 03:00 UTC (10:00 local)
            assertThat(resp.getAvailableSlots().get(0).getStartAt())
                    .isEqualTo(Instant.parse("2026-03-05T03:00:00Z"));
        }

        @Test
        @DisplayName("Event in the middle splits free time, remainder discarded if < slot")
        void eventInMiddle_splitsWindow() {
            var req = request(DAY_START_UTC, DAY_END_UTC, 60);
            // Event at 10:30-11:30 local = 03:30-04:30 UTC (splits 10:00-12:00 window)
            Event busy = event(
                    Instant.parse("2026-03-05T03:30:00Z"),
                    Instant.parse("2026-03-05T04:30:00Z")
            );
            when(eventRepository.findOverlapping(eq(OWNER), any(), any()))
                    .thenReturn(List.of(busy));

            AvailabilityQueryDTO.Response resp = availabilityService.availabilityQuery(req);

            // Free: 02:00-03:30 (1h30m -> 1 slot), 04:30-10:00 (5h30m -> 5 slots) = 6 slots
            assertThat(resp.getAvailableSlots()).hasSize(6);
        }

        @Test
        @DisplayName("Event covers entire working window -> no slots")
        void eventCoversEntireWindow_noSlots() {
            var req = request(DAY_START_UTC, DAY_END_UTC, 60);
            Event busy = event(WORK_START_UTC, WORK_END_UTC);
            when(eventRepository.findOverlapping(eq(OWNER), any(), any()))
                    .thenReturn(List.of(busy));

            AvailabilityQueryDTO.Response resp = availabilityService.availabilityQuery(req);

            assertThat(resp.getAvailableSlots()).isEmpty();
        }

        @Test
        @DisplayName("Two adjacent events -> gap between them produces slots")
        void twoAdjacentEvents_gapProducesSlots() {
            var req = request(DAY_START_UTC, DAY_END_UTC, 60);
            // Event 1: 09:00-11:00 local = 02:00-04:00 UTC
            // Event 2: 14:00-17:00 local = 07:00-10:00 UTC
            // Free: 11:00-14:00 local = 04:00-07:00 UTC -> 3 x 60min slots
            Event e1 = event(WORK_START_UTC, Instant.parse("2026-03-05T04:00:00Z"));
            Event e2 = event(Instant.parse("2026-03-05T07:00:00Z"), WORK_END_UTC);
            when(eventRepository.findOverlapping(eq(OWNER), any(), any()))
                    .thenReturn(List.of(e1, e2));

            AvailabilityQueryDTO.Response resp = availabilityService.availabilityQuery(req);

            assertThat(resp.getAvailableSlots()).hasSize(3);
            assertThat(resp.getAvailableSlots().get(0).getStartAt())
                    .isEqualTo(Instant.parse("2026-03-05T04:00:00Z"));
        }

        @Test
        @DisplayName("Two overlapping events are merged before subtraction")
        void overlappingEvents_mergedCorrectly() {
            var req = request(DAY_START_UTC, DAY_END_UTC, 60);
            // Event 1: 02:00-05:00 UTC, Event 2: 04:00-06:00 UTC -> merged: 02:00-06:00 UTC
            // Free: 06:00-10:00 UTC -> 4 slots
            Event e1 = event(WORK_START_UTC, Instant.parse("2026-03-05T05:00:00Z"));
            Event e2 = event(Instant.parse("2026-03-05T04:00:00Z"), Instant.parse("2026-03-05T06:00:00Z"));
            when(eventRepository.findOverlapping(eq(OWNER), any(), any()))
                    .thenReturn(List.of(e1, e2));

            AvailabilityQueryDTO.Response resp = availabilityService.availabilityQuery(req);

            assertThat(resp.getAvailableSlots()).hasSize(4);
            assertThat(resp.getAvailableSlots().get(0).getStartAt())
                    .isEqualTo(Instant.parse("2026-03-05T06:00:00Z"));
        }

        @Test
        @DisplayName("Query range narrower than working hours -> window is clamped")
        void queryRangeNarrowerThanWorkingHours_clamped() {
            // Query from 04:00 to 08:00 UTC (11:00-15:00 local) within 09:00-17:00 working hours
            Instant from = Instant.parse("2026-03-05T04:00:00Z");
            Instant to = Instant.parse("2026-03-05T08:00:00Z");
            var req = request(from, to, 60);
            when(eventRepository.findOverlapping(eq(OWNER), any(), any()))
                    .thenReturn(List.of());

            AvailabilityQueryDTO.Response resp = availabilityService.availabilityQuery(req);

            // Clamped window: 04:00-08:00 UTC = 4 hours -> 4 slots
            assertThat(resp.getAvailableSlots()).hasSize(4);
            assertThat(resp.getAvailableSlots().get(0).getStartAt()).isEqualTo(from);
            assertThat(resp.getAvailableSlots().get(3).getEndAt()).isEqualTo(to);
        }

        @Test
        @DisplayName("Multi-day query -> slots from each day")
        void multiDayQuery_slotsFromEachDay() {
            // Query spans 2 days
            Instant from = Instant.parse("2026-03-05T00:00:00Z");
            Instant to = Instant.parse("2026-03-06T23:59:59Z");
            var req = request(from, to, 60);
            when(eventRepository.findOverlapping(eq(OWNER), any(), any()))
                    .thenReturn(List.of());

            AvailabilityQueryDTO.Response resp = availabilityService.availabilityQuery(req);

            // 2 days × 8 hours = 16 slots
            assertThat(resp.getAvailableSlots()).hasSize(16);
        }

        @Test
        @DisplayName("Event partially outside window is clamped to window bounds")
        void eventPartiallyOutsideWindow_clampedToBounds() {
            var req = request(DAY_START_UTC, DAY_END_UTC, 60);
            // Event starts before working hours and ends at 03:00 UTC (10:00 local)
            Event busy = event(
                    Instant.parse("2026-03-05T01:00:00Z"), // before work start
                    Instant.parse("2026-03-05T03:00:00Z")
            );
            when(eventRepository.findOverlapping(eq(OWNER), any(), any()))
                    .thenReturn(List.of(busy));

            AvailabilityQueryDTO.Response resp = availabilityService.availabilityQuery(req);

            // Busy clamped to 02:00-03:00 UTC -> free: 03:00-10:00 = 7 slots
            assertThat(resp.getAvailableSlots()).hasSize(7);
            assertThat(resp.getAvailableSlots().get(0).getStartAt())
                    .isEqualTo(Instant.parse("2026-03-05T03:00:00Z"));
        }
    }
}