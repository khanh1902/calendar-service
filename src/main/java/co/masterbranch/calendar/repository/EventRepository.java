package co.masterbranch.calendar.repository;

import co.masterbranch.calendar.domain.Event;
import co.masterbranch.calendar.domain.EventType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Date;
import java.util.List;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {
    @Query("""
        select (count(e) > 0)
        from Event e
        where e.ownerId = :ownerId
          and e.type = :type
          and e.startAt < :newEndAt
          and e.endAt > :newStartAt
    """)
    boolean existsOverlapByOwnerAndType(
            @Param("ownerId") String ownerId,
            @Param("type") EventType type,
            @Param("newStartAt") Instant newStartAt,
            @Param("newEndAt") Instant newEndAt
    );

    @Query("""
        select e
        from Event e
        where e.ownerId = :ownerId
          and e.startAt < :to
          and e.endAt > :from
        order by e.startAt asc
    """)
    List<Event> findOverlapping(
            @Param("ownerId") String ownerId,
            @Param("from") Instant from,
            @Param("to") Instant to
    );
}
