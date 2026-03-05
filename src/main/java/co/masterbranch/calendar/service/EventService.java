package co.masterbranch.calendar.service;

import co.masterbranch.calendar.domain.Event;
import co.masterbranch.calendar.domain.EventType;
import co.masterbranch.calendar.dto.event.CreateEventDTO;
import co.masterbranch.calendar.dto.event.ListEventDTO;
import co.masterbranch.calendar.mapper.EventMapper;
import co.masterbranch.calendar.repository.EventRepository;
import co.masterbranch.common.config.exceptions.ConflictException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EventService {
    private final EventRepository eventRepository;
    private final EventMapper eventMapper;

    @Transactional(rollbackFor = Exception.class)
    public CreateEventDTO.Response createEvent(CreateEventDTO.Request dto) {
        if (dto.getType().equals(EventType.APPOINTMENT)) {
            boolean conflict = eventRepository.existsOverlapByOwnerAndType(
                    dto.getOwnerId(),
                    dto.getType(),
                    dto.getStartAt(),
                    dto.getEndAt()
            );
            if (conflict) {
                throw new ConflictException("Appointment overlaps with an existing appointment.");
            }
        }
        Event event = eventMapper.toEntity(dto);
        eventRepository.save(event);
        return eventMapper.toDto(event);
    }

    public ListEventDTO.Response getEvents(ListEventDTO.Request dto) {
        List<Event> events = eventRepository.findOverlapping(dto.getOwnerId(), dto.getFrom(), dto.getTo());
        List<ListEventDTO.Response.Event> eventDTOs = events.stream().map(eventMapper::toListEventDto).toList();
        return new ListEventDTO.Response(eventDTOs);
    }
}
