package co.masterbranch.calendar.controller;

import co.masterbranch.calendar.dto.availability.AvailabilityQueryDTO;
import co.masterbranch.calendar.dto.event.CreateEventDTO;
import co.masterbranch.calendar.dto.event.ListEventDTO;
import co.masterbranch.calendar.service.AvailabilityService;
import co.masterbranch.calendar.service.EventService;
import co.masterbranch.common.dto.StandardResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequiredArgsConstructor
public class EventController {
    private final EventService eventService;
    private final AvailabilityService availabilityService;

    /**
     * POST /events
     * Create an event with basic validation.
     *
     * @param request {@link CreateEventDTO.Request}
     * @return {@link StandardResponse<CreateEventDTO.Response>}
     */
    @PostMapping("/events")
    public ResponseEntity<StandardResponse<CreateEventDTO.Response>> createEvent(@Valid @RequestBody CreateEventDTO.Request request) {
        return ResponseEntity.ok(StandardResponse.create(eventService.createEvent(request)));
    }

    /**
     * GET /events?ownerId=&from;=&to;=
     * List events overlapping a time range.
     *
     * @param request {@link ListEventDTO.Request}
     * @return {@link StandardResponse<ListEventDTO.Response>}
     */
    @GetMapping("/events")
    public ResponseEntity<StandardResponse<ListEventDTO.Response>> getEvents(@Valid @ModelAttribute ListEventDTO.Request request) {
        return ResponseEntity.ok(StandardResponse.create(eventService.getEvents(request)));
    }

    /**
     * POST /availability/query
     * Return available time slots based on working hours and existing events.
     *
     * @param request {@link AvailabilityQueryDTO.Request}
     * @return {@link StandardResponse<AvailabilityQueryDTO.Response>}
     */
    @PostMapping("/availability/query")
    public ResponseEntity<StandardResponse<AvailabilityQueryDTO.Response>> queryAvailability(@Valid @RequestBody AvailabilityQueryDTO.Request request) {
        return ResponseEntity.ok(StandardResponse.create(availabilityService.availabilityQuery(request)));
    }
}
