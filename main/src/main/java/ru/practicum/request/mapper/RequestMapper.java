package ru.practicum.request.mapper;

import org.springframework.stereotype.Component;
import ru.practicum.event.model.Event;
import ru.practicum.event.dto.EventRequestStatusUpdateResult;
import ru.practicum.request.dto.ParticipationRequestDto;
import ru.practicum.request.model.Request;
import ru.practicum.request.model.RequestStatus;
import ru.practicum.user.model.User;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
public class RequestMapper {

    public ParticipationRequestDto toDto(Request request) {
        if (request == null) {
            return null;
        }
        ParticipationRequestDto dto = new ParticipationRequestDto();
        dto.setCreated(request.getCreated());
        dto.setEvent(request.getEvent().getId());
        dto.setId(request.getId());
        dto.setRequester(request.getRequester().getId());
        dto.setStatus(request.getStatus());
        return dto;
    }

    public List<ParticipationRequestDto> toDtoList(List<Request> requests) {
        if (requests == null) {
            return List.of();
        }
        return requests.stream().map(this::toDto).toList();
    }

    public Request toRequest(Event event, User requester) {
        Request request = new Request();
        request.setEvent(event);
        request.setRequester(requester);
        request.setCreated(LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS));
        request.setStatus(RequestStatus.PENDING);
        return request;
    }

    public EventRequestStatusUpdateResult toUpdateResult(List<Request> confirmed, List<Request> rejected) {
        EventRequestStatusUpdateResult result = new EventRequestStatusUpdateResult();
        result.setConfirmedRequests(toDtoList(confirmed));
        result.setRejectedRequests(toDtoList(rejected));
        return result;
    }
}
