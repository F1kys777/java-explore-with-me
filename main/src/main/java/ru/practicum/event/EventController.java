package ru.practicum.event;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.practicum.event.dto.*;
import ru.practicum.event.model.EventSort;
import ru.practicum.request.dto.ParticipationRequestDto;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequiredArgsConstructor
@Slf4j
public class EventController {

    private final EventService eventService;

    @GetMapping("/events")
    public List<EventShortDto> getEvents(@RequestParam(required = false) String text,
                                         @RequestParam(required = false) List<Long> categories,
                                         @RequestParam(required = false) Boolean paid,
                                         @RequestParam(required = false)
                                             @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime rangeStart,
                                         @RequestParam(required = false)
                                             @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime rangeEnd,
                                         @RequestParam(defaultValue = "false") Boolean onlyAvailable,
                                         @RequestParam(required = false) EventSort sort,
                                         @RequestParam(defaultValue = "0") int from,
                                         @RequestParam(defaultValue = "10") int size,
                                         HttpServletRequest servletRequest) {
        log.info("EventController: method getEvents, text - {}, list Categories - {}," +
                        " paid - {}, rangeStart - {}, rangeEnd - {}, onlyAvailable - {}, EventSort sort - {}, start from - {}," +
                        " size - {}, HttpServletRequest - {}", text, categories, paid,rangeStart,rangeEnd,onlyAvailable,
                sort, from, size, servletRequest);
        return eventService.getPublishedEvents(text, categories, paid, rangeStart, rangeEnd, onlyAvailable, sort, from,
                size, servletRequest.getRemoteAddr(), servletRequest.getRequestURI());
    }

    @GetMapping("/events/{id}")
    public EventFullDto getEvent(@PathVariable Long id, HttpServletRequest servletRequest) {
        log.info("EventController: method getEvent, Event id - {}, HttpServletRequest - {}", id, servletRequest);
        return eventService.getPublishedEvent(id, servletRequest.getRemoteAddr(), servletRequest.getRequestURI());
    }

    @GetMapping("/users/{userId}/events")
    public List<EventShortDto> getUserEvents(@PathVariable Long userId, @RequestParam(defaultValue = "0") int from,
                                             @RequestParam(defaultValue = "10") int size) {
        log.info("EventController: method getUserEvents, User id - {}, start from - {}, size - {}", userId, from, size);
        return eventService.getUserEvents(userId, from, size);
    }

    @PostMapping("/users/{userId}/events")
    @ResponseStatus(HttpStatus.CREATED)
    public EventFullDto createEvent(@PathVariable Long userId, @Valid @RequestBody NewEventDto request) {
        log.info("EventController: method createEvent, User id - {}, NewEventDto - {}", userId, request);
        return eventService.createEvent(userId, request);
    }

    @GetMapping("/users/{userId}/events/{eventId}")
    public EventFullDto getUserEvent(@PathVariable Long userId, @PathVariable Long eventId) {
        log.info("EventController: method getUserEvent, User id - {}, Event Id - {}", userId, eventId);
        return eventService.getUserEvent(userId, eventId);
    }

    @PatchMapping("/users/{userId}/events/{eventId}")
    public EventFullDto updateEvent(@PathVariable Long userId, @PathVariable Long eventId, @Valid @RequestBody UpdateEventUserRequest request) {
        log.info("EventController: method updateEvent, User id - {}, Event Id - {}, UpdateEventUserRequest - {}",
                userId, eventId, request);
        return eventService.updateUserEvent(userId, eventId, request);
    }

    @GetMapping("/users/{userId}/events/{eventId}/requests")
    public List<ParticipationRequestDto> getEventParticipants(@PathVariable Long userId, @PathVariable Long eventId) {
        log.info("EventController: method getEventParticipants, User id - {}, Event Id - {}", userId, eventId);
        return eventService.getEventParticipants(userId, eventId);
    }

    @PatchMapping("/users/{userId}/events/{eventId}/requests")
    public EventRequestStatusUpdateResult updateParticipantsStatus(@PathVariable Long userId, @PathVariable Long eventId,
                                         @Valid @RequestBody EventRequestStatusUpdateRequest request) {
        log.info("EventController: method updateParticipantsStatus, User id - {}, Event Id - {}, EventRequestStatusUpdateRequest - {}",
                userId, eventId, request);
        return eventService.updateRequestsStatus(userId, eventId, request);
    }
}
