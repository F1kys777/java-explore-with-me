package ru.practicum.event;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.practicum.event.model.Event;
import ru.practicum.event.model.EventState;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface EventRepository extends JpaRepository<Event, Long> {
    public static final String PUBLIC_WHERE = """
        FROM events e
        WHERE CAST(e.state AS text) = 'PUBLISHED'
        AND (CAST(:text AS text) IS NULL
        OR LOWER(e.annotation) LIKE '%' || LOWER(CAST(:text AS text)) || '%'
        OR LOWER(e.description) LIKE '%' || LOWER(CAST(:text AS text)) || '%')
        AND (CAST(:categories AS text) IS NULL
        OR e.category_id = ANY(CAST(string_to_array(CAST(:categories AS text), ',') AS bigint[])))
        AND (CAST(:paid AS boolean) IS NULL OR e.paid = CAST(:paid AS boolean))
        AND (CAST(:rangeStart AS timestamp) IS NULL
        OR e.event_date >= CAST(:rangeStart AS timestamp))
        AND (CAST(:rangeEnd AS timestamp) IS NULL
        OR e.event_date <= CAST(:rangeEnd AS timestamp))
        AND (CAST(:rangeStart AS timestamp) IS NOT NULL
        OR CAST(:rangeEnd AS timestamp) IS NOT NULL
        OR e.event_date > LOCALTIMESTAMP)
        AND (CAST(:onlyAvailable AS boolean) IS NOT TRUE
        OR e.participant_limit = 0
        OR (SELECT count(*) FROM requests r
        WHERE r.event_id = e.id
        AND CAST(r.status AS text) = 'CONFIRMED') < e.participant_limit)
        """;

    public static final String ADMIN_WHERE = """
        FROM events e
        WHERE (CAST(:users AS text) IS NULL
        OR e.initiator_id = ANY(CAST(string_to_array(CAST(:users AS text), ',') AS bigint[])))
        AND (CAST(:states AS text) IS NULL
        OR CAST(e.state AS text) = ANY(string_to_array(CAST(:states AS text), ',')))
        AND (CAST(:categories AS text) IS NULL
        OR e.category_id = ANY(CAST(string_to_array(CAST(:categories AS text), ',') AS bigint[])))
        AND (CAST(:rangeStart AS timestamp) IS NULL
        OR e.event_date >= CAST(:rangeStart AS timestamp))
        AND (CAST(:rangeEnd AS timestamp) IS NULL
        OR e.event_date <= CAST(:rangeEnd AS timestamp))
        """;

    Optional<Event> findByIdAndInitiatorId(Long id, Long initiatorId);

    Optional<Event> findByIdAndState(Long id, EventState state);

    long countByCategoryId(Long categoryId);

    @Query(value = "SELECT e.* FROM events e JOIN compilation_events ce ON ce.event_id = e.id " +
            "WHERE ce.compilation_id = :compilationId ORDER BY e.id", nativeQuery = true)
    List<Event> findEventsByCompilationId(@Param("compilationId") Long compilationId);

    @Query(value = "SELECT e.* FROM events e WHERE e.initiator_id = :initiatorId ORDER BY e.id LIMIT :size OFFSET :from",
            nativeQuery = true)
    List<Event> findUserEvents(@Param("initiatorId") Long initiatorId, @Param("from") int from, @Param("size") int size);

    @Query(value = "SELECT e.* " + ADMIN_WHERE + "ORDER BY e.id LIMIT :size OFFSET :from", nativeQuery = true)
    List<Event> findEventsByAdminFilters(@Param("users") String users, @Param("states") String states,
            @Param("categories") String categories, @Param("rangeStart") LocalDateTime rangeStart,
            @Param("rangeEnd") LocalDateTime rangeEnd, @Param("from") int from, @Param("size") int size);

    @Query(value = "SELECT e.* " + PUBLIC_WHERE + "ORDER BY e.event_date ASC, e.id ASC LIMIT :size OFFSET :from",
            nativeQuery = true)
    List<Event> findPublishedEvents(@Param("text") String text, @Param("categories") String categories,
            @Param("paid") Boolean paid, @Param("rangeStart") LocalDateTime rangeStart,
            @Param("rangeEnd") LocalDateTime rangeEnd, @Param("onlyAvailable") Boolean onlyAvailable,
            @Param("from") int from, @Param("size") int size);

    @Query(value = "SELECT e.* " + PUBLIC_WHERE + "ORDER BY e.id", nativeQuery = true)
    List<Event> findPublishedEventsForViewsSorting(@Param("text") String text, @Param("categories") String categories,
            @Param("paid") Boolean paid, @Param("rangeStart") LocalDateTime rangeStart,
            @Param("rangeEnd") LocalDateTime rangeEnd, @Param("onlyAvailable") Boolean onlyAvailable);
}
