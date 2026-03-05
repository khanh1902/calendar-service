package co.masterbranch.calendar.domain;

import co.masterbranch.common.domain.Auditable;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(
        name = "calendar_events",
        indexes = {
                @Index(name = "idx_calendar_events_owner_time", columnList = "owner_id, start_at, end_at")
        }
)
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class Event extends Auditable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "start_at", nullable = false)
    private Instant startAt;

    @Column(name = "end_at", nullable = false)
    private Instant endAt;

    @Column(name = "timezone", nullable = false, length = 100)
    private String timezone;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 50)
    private EventType type;

    @Column(name = "owner_id", nullable = false, length = 255)
    private String ownerId;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "location", length = 255)
    private String location;

    @Column(name = "attendees", columnDefinition = "TEXT")
    private String attendees;
}
