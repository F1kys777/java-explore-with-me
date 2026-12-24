package ru.practicum.request;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.practicum.request.model.Request;
import ru.practicum.request.model.RequestStatus;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RequestRepository extends JpaRepository<Request, Long> {

    List<Request> findAllByRequesterId(Long requesterId);

    List<Request> findAllByEventId(Long eventId);

    Optional<Request> findByIdAndRequesterId(Long id, Long requesterId);

    long countByEventIdAndRequesterId(Long eventId, Long requesterId);

    long countByEventIdAndStatus(Long eventId, RequestStatus status);

    List<Request> findAllByEventIdAndStatus(Long eventId, RequestStatus status);

    List<Request> findAllByEventIdAndIdIn(Long eventId, Collection<Long> ids);

    @Query(value = "SELECT r.event_id, COUNT(*) FROM requests r WHERE r.status = :status AND r.event_id IN (:eventIds) " +
            "GROUP BY r.event_id", nativeQuery = true)
    List<Object[]> countByEventIdsAndStatus(@Param("eventIds") Collection<Long> eventIds, @Param("status") String status);
}
