package co.masterbranch.calendar.service;

import co.masterbranch.calendar.domain.Event;
import co.masterbranch.calendar.domain.EventType;
import co.masterbranch.calendar.dto.event.CreateEventDTO;
import co.masterbranch.calendar.dto.event.ListEventDTO;
import co.masterbranch.calendar.mapper.EventMapper;
import co.masterbranch.calendar.repository.EventRepository;
import co.masterbranch.common.config.exceptions.ConflictException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock EventRepository eventRepository;
    @Mock EventMapper eventMapper;
    @InjectMocks EventService eventService;

    private static final String OWNER = "owner-1";
    private static final Instant T09 = Instant.parse("2026-03-05T09:00:00Z");
    private static final Instant T10 = Instant.parse("2026-03-05T10:00:00Z");
    private static final Instant T11 = Instant.parse("2026-03-05T11:00:00Z");
    private static final Instant T12 = Instant.parse("2026-03-05T12:00:00Z");

    private CreateEventDTO.Request req(String title, Instant start, Instant end, EventType type) {
        return new CreateEventDTO.Request(title, start, end, "UTC", type, OWNER, null, null, null);
    }

    private Event entity(long id, String title, Instant start, Instant end, EventType type) {
        return Event.builder()
                .id(id).title(title).startAt(start).endAt(end)
                .timezone("UTC").type(type).ownerId(OWNER)
                .build();
    }

    private ListEventDTO.Response.Event listDto(Event e) {
        return new ListEventDTO.Response.Event(
                e.getId(), e.getTitle(), e.getStartAt(), e.getEndAt(),
                e.getTimezone(), e.getType(), e.getOwnerId(),
                null, null, null
        );
    }

    private CreateEventDTO.Response createDto(Event e) {
        return new CreateEventDTO.Response(
                e.getId(), e.getTitle(), e.getStartAt(), e.getEndAt(),
                e.getTimezone(), e.getType(), e.getOwnerId(),
                null, null, null
        );
    }

    @Nested
    @DisplayName("1. Validation")
    class ValidationTests {

        static Stream<CreateEventDTO.Request> createEvent_invalidRange() {
            return Stream.of(
                    new CreateEventDTO.Request("Meeting", T11, T10, "UTC", EventType.APPOINTMENT, OWNER, null, null, null)
            );
        }

        static Stream<CreateEventDTO.Request> createEvent_validRangeOrDeferred() {
            return Stream.of(
                    new CreateEventDTO.Request("Meeting", T10, T11, "UTC", EventType.APPOINTMENT, OWNER, null, null, null),
                    new CreateEventDTO.Request("Meeting", null, T11, "UTC", EventType.APPOINTMENT, OWNER, null, null, null)
            );
        }

        static Stream<ListEventDTO.Request> listEvent_invalidRange() {
            return Stream.of(new ListEventDTO.Request(OWNER, T12, T10));
        }

        static Stream<ListEventDTO.Request> listEvent_validRange() {
            return Stream.of(new ListEventDTO.Request(OWNER, T10, T12));
        }

        @ParameterizedTest(name = "CreateEvent invalid range -> false")
        @MethodSource("createEvent_invalidRange")
        void createEvent_invalidRange_false(CreateEventDTO.Request r) {
            assertThat(r.isEndTimeAfterStartTime()).isFalse();
        }

        @ParameterizedTest(name = "CreateEvent valid range or deferred -> true")
        @MethodSource("createEvent_validRangeOrDeferred")
        void createEvent_validOrDeferred_true(CreateEventDTO.Request r) {
            assertThat(r.isEndTimeAfterStartTime()).isTrue();
        }

        @ParameterizedTest(name = "ListEvent invalid range -> false")
        @MethodSource("listEvent_invalidRange")
        void listEvent_invalidRange_false(ListEventDTO.Request r) {
            assertThat(r.isEndTimeAfterStartTime()).isFalse();
        }

        @ParameterizedTest(name = "ListEvent valid range -> true")
        @MethodSource("listEvent_validRange")
        void listEvent_validRange_true(ListEventDTO.Request r) {
            assertThat(r.isEndTimeAfterStartTime()).isTrue();
        }
    }

    @Nested
    @DisplayName("2. Get events")
    class GetEventsTests {

        @Test
        @DisplayName("findOverlapping returns events -> mapped into response")
        void getEvents_mapsResults() {
            Event e = entity(1L, "evt", T10, T11, EventType.APPOINTMENT);

            when(eventRepository.findOverlapping(OWNER, T09, T12)).thenReturn(List.of(e));
            when(eventMapper.toListEventDto(e)).thenReturn(listDto(e));

            var resp = eventService.getEvents(new ListEventDTO.Request(OWNER, T09, T12));

            assertThat(resp.getEvents()).hasSize(1);
            assertThat(resp.getEvents().get(0).getId()).isEqualTo(1L);
            verify(eventRepository).findOverlapping(OWNER, T09, T12);
        }

        @Test
        @DisplayName("findOverlapping returns empty -> empty response")
        void getEvents_empty() {
            when(eventRepository.findOverlapping(OWNER, T10, T11)).thenReturn(List.of());

            var resp = eventService.getEvents(new ListEventDTO.Request(OWNER, T10, T11));

            assertThat(resp.getEvents()).isEmpty();
        }
    }

    @Nested
    @DisplayName("3. Create event overlap rule")
    class CreateEventOverlapTests {

        @Test
        @DisplayName("APPOINTMENT overlap -> ConflictException")
        void createAppointment_overlap_conflict() {
            var r = req("Meeting", T10, T11, EventType.APPOINTMENT);
            when(eventRepository.existsOverlapByOwnerAndType(OWNER, EventType.APPOINTMENT, T10, T11))
                    .thenReturn(true);

            assertThatThrownBy(() -> eventService.createEvent(r))
                    .isInstanceOf(ConflictException.class)
                    .hasMessageContaining("overlaps");

            verify(eventRepository, never()).save(any());
        }

        @Test
        @DisplayName("APPOINTMENT no overlap -> saved")
        void createAppointment_noOverlap_saved() {
            var r = req("Meeting", T10, T11, EventType.APPOINTMENT);
            var e = entity(1L, "Meeting", T10, T11, EventType.APPOINTMENT);

            when(eventRepository.existsOverlapByOwnerAndType(OWNER, EventType.APPOINTMENT, T10, T11))
                    .thenReturn(false);
            when(eventMapper.toEntity(r)).thenReturn(e);
            when(eventRepository.save(e)).thenReturn(e);
            when(eventMapper.toDto(e)).thenReturn(createDto(e));

            var resp = eventService.createEvent(r);

            assertThat(resp.getId()).isEqualTo(1L);
            verify(eventRepository).save(e);
        }

        @Test
        @DisplayName("BLOCK ignores overlap check -> saved")
        void createBlock_ignoresOverlapCheck() {
            var r = req("Block", T10, T11, EventType.BLOCK);
            var e = entity(1L, "Block", T10, T11, EventType.BLOCK);

            when(eventMapper.toEntity(r)).thenReturn(e);
            when(eventRepository.save(e)).thenReturn(e);
            when(eventMapper.toDto(e)).thenReturn(createDto(e));

            eventService.createEvent(r);

            verify(eventRepository, never()).existsOverlapByOwnerAndType(anyString(), any(), any(), any());
            verify(eventRepository).save(e);
        }
    }
}