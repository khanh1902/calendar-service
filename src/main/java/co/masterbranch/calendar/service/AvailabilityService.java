package co.masterbranch.calendar.service;

import co.masterbranch.calendar.domain.Event;
import co.masterbranch.calendar.dto.availability.AvailabilityQueryDTO;
import co.masterbranch.calendar.repository.EventRepository;
import co.masterbranch.common.util.InstantUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AvailabilityService {
    private final EventRepository eventRepository;

    /**
     * Finds available time slots for a given owner within a date range.
     *
     * <p>Request fields:
     * <ul>
     *   <li>{@code from}, {@code to} — absolute range boundaries as UTC {@link java.time.Instant}</li>
     *   <li>{@code timezone} — IANA timezone (e.g. "Asia/Ho_Chi_Minh"), used to determine
     *       calendar day boundaries and interpret working hours</li>
     *   <li>{@code workingStart}, {@code workingEnd} — {@link java.time.LocalTime} in the user's
     *       local timezone (no zone info); converted to UTC using {@code timezone}</li>
     *   <li>{@code slotMinutes} — desired slot duration in minutes</li>
     * </ul>
     *
     * <p>Algorithm: iterates each calendar day (in user's timezone), builds a working-hour window,
     * loads busy events from DB (stored in UTC), subtracts busy intervals, and splits free time
     * into fixed-duration slots. All internal calculations use UTC {@link java.time.Instant}.
     */
    public AvailabilityQueryDTO.Response availabilityQuery(AvailabilityQueryDTO.Request dto) {
        ZoneId zone = ZoneId.of(dto.getTimezone());

        Instant rangeStart = dto.getFrom();
        Instant rangeEnd = dto.getTo();

        LocalDate startDate = rangeStart.atZone(zone).toLocalDate();
        LocalDate endDate = rangeEnd.atZone(zone).toLocalDate();

        List<AvailabilityQueryDTO.Slot> slots = new ArrayList<>();

        LocalDate d = startDate;
        while (!d.isAfter(endDate)) {
            AvailabilityQueryDTO.Slot dayWindow = buildDayWindow(d, dto.getWorkingStart(), dto.getWorkingEnd(), zone, rangeStart, rangeEnd);
            if (dayWindow != null) {
                List<AvailabilityQueryDTO.Slot> busy = loadBusy(dto.getOwnerId(), dayWindow);
                List<AvailabilityQueryDTO.Slot> mergedBusy = mergeBusy(busy);
                List<AvailabilityQueryDTO.Slot> free = subtract(dayWindow, mergedBusy);
                slots.addAll(splitToSlots(free, dto.getSlotMinutes(), zone));
            }
            d = d.plusDays(1);
        }

        slots.sort(Comparator.comparing(AvailabilityQueryDTO.Slot::getStartAt));
        return new AvailabilityQueryDTO.Response(dto.getTimezone(), slots);
    }

    private AvailabilityQueryDTO.Slot buildDayWindow(
            LocalDate date,
            LocalTime workingStart,
            LocalTime workingEnd,
            ZoneId zone,
            Instant rangeStart,
            Instant rangeEnd
    ) {
        ZonedDateTime ws = ZonedDateTime.of(date, workingStart, zone);
        ZonedDateTime we = ZonedDateTime.of(date, workingEnd, zone);

        Instant dayStart = ws.toInstant();
        Instant dayEnd = we.toInstant();

        Instant windowStart =  InstantUtils.max(dayStart, rangeStart);
        Instant windowEnd =  InstantUtils.min(dayEnd, rangeEnd);

        if (!windowStart.isBefore(windowEnd)) {
            return null;
        }
        return new AvailabilityQueryDTO.Slot(windowStart, windowEnd);
    }

    /**
     * Loads busy intervals for the owner that overlap with the given window.
     * Queries events from DB (stored in UTC), clamps each event to the window bounds,
     * and returns the resulting busy slots sorted by start time.
     */
    private List<AvailabilityQueryDTO.Slot> loadBusy(String ownerId, AvailabilityQueryDTO.Slot window) {
        List<Event> events = eventRepository.findOverlapping(ownerId, window.getStartAt(), window.getEndAt());

        List<AvailabilityQueryDTO.Slot> busy = new ArrayList<>();
        for (var e : events) {
            Instant s = InstantUtils.max(e.getStartAt(), window.getStartAt());
            Instant t =  InstantUtils.min(e.getEndAt(), window.getEndAt());
            if (s.isBefore(t)) {
                busy.add(new AvailabilityQueryDTO.Slot(s, t));
            }
        }

        busy.sort(Comparator.comparing(AvailabilityQueryDTO.Slot::getStartAt));
        return busy;
    }

    /**
     * Merges overlapping or adjacent busy intervals into non-overlapping ones.
     * Input must be sorted by start time. Uses a sweep-line approach:
     * extends the current interval if the next one overlaps, otherwise starts a new one.
     */
    private List<AvailabilityQueryDTO.Slot> mergeBusy(List<AvailabilityQueryDTO.Slot> intervals) {
        if (intervals.isEmpty()) return List.of();

        List<AvailabilityQueryDTO.Slot> merged = new ArrayList<>();
        AvailabilityQueryDTO.Slot cur = intervals.getFirst();

        for (int i = 1; i < intervals.size(); i++) {
            AvailabilityQueryDTO.Slot next = intervals.get(i);
            if (!next.getStartAt().isAfter(cur.getEndAt())) {
                cur = new AvailabilityQueryDTO.Slot(cur.getStartAt(),  InstantUtils.max(cur.getEndAt(), next.getEndAt()));
            } else {
                merged.add(cur);
                cur = next;
            }
        }
        merged.add(cur);
        return merged;
    }

    /**
     * Subtracts busy intervals from the working-hour window to produce free intervals.
     * Walks a cursor through the window, emitting a free slot for each gap between busy intervals.
     * Busy intervals must be sorted and non-overlapping (use {@link #mergeBusy} first).
     */
    private List<AvailabilityQueryDTO.Slot> subtract(AvailabilityQueryDTO.Slot window, List<AvailabilityQueryDTO.Slot> busy) {
        List<AvailabilityQueryDTO.Slot> free = new ArrayList<>();
        Instant cursor = window.getStartAt();

        for (var b : busy) {
            if (cursor.isBefore(b.getStartAt())) {
                free.add(new AvailabilityQueryDTO.Slot(cursor, b.getStartAt()));
            }
            cursor =  InstantUtils.max(cursor, b.getEndAt());
        }

        if (cursor.isBefore(window.getEndAt())) {
            free.add(new AvailabilityQueryDTO.Slot(cursor, window.getEndAt()));
        }

        return free;
    }

    /**
     * Splits free intervals into fixed-duration slots of {@code slotMinutes} minutes.
     * Remaining time shorter than one slot at the end of a free interval is discarded.
     */
    private List<AvailabilityQueryDTO.Slot> splitToSlots(List<AvailabilityQueryDTO.Slot> free, int slotMinutes, ZoneId zone) {
        Duration step = Duration.ofMinutes(slotMinutes);
        List<AvailabilityQueryDTO.Slot> slots = new ArrayList<>();
        for (var r : free) {
            Instant s = r.getStartAt();
            while (!s.plus(step).isAfter(r.getEndAt())) {
                Instant e = s.plus(step);
                Instant start = s.atZone(zone).toInstant();
                Instant end = e.atZone(zone).toInstant();
                slots.add(new AvailabilityQueryDTO.Slot(start, end));
                s = e;
            }
        }

        return slots;
    }
}
