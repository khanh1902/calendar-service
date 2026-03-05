package co.masterbranch.calendar.mapper;

import co.masterbranch.calendar.domain.Event;
import co.masterbranch.calendar.dto.event.CreateEventDTO;
import co.masterbranch.calendar.dto.event.ListEventDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.stereotype.Component;


@Mapper(componentModel = "spring")
@Component
public interface EventMapper {
    @Mapping(target = "id", ignore = true)
    Event toEntity(CreateEventDTO.Request dto);

    CreateEventDTO.Response toDto(Event entity);

    ListEventDTO.Response.Event toListEventDto(Event entity);
}
