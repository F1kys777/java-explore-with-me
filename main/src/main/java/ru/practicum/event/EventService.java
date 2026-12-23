package ru.practicum.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.category.CategoriesRepository;
import ru.practicum.category.model.Category;
import ru.practicum.event.dto.*;
import ru.practicum.event.mapper.EventMapper;
import ru.practicum.event.model.Event;
import ru.practicum.event.model.EventSort;
import ru.practicum.event.model.EventState;
import ru.practicum.exception.BadRequestException;
import ru.practicum.exception.ConflictException;
import ru.practicum.exception.NotFoundException;
import ru.practicum.request.RequestRepository;
import ru.practicum.request.dto.ParticipationRequestDto;
import ru.practicum.request.mapper.RequestMapper;
import ru.practicum.request.model.Request;
import ru.practicum.request.model.RequestStatus;
import ru.practicum.user.UserRepository;
import ru.practicum.user.model.AdminState;
import ru.practicum.user.model.User;
import ru.practicum.validation.EntityFinder;
import ru.practicum.validation.Validator;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class EventService {
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final CategoriesRepository categoriesRepository;
    private final RequestRepository requestRepository;
    private final EventMapper eventMapper;
    private final RequestMapper requestMapper;
    private final EventStat eventStat;
    private final Validator validator;
    private final EntityFinder entityFinder;

    public List<EventShortDto> getPublishedEvents(String text, List<Long> categoryIds, Boolean paid,
                                                  LocalDateTime rangeStart, LocalDateTime rangeEnd, Boolean onlyAvailable,
                                                  EventSort sort, int offset, int limit, String clientIp, String endpointPath) {
        validator.validatePagination(offset, limit);
        validator.validateDateRange(rangeStart, rangeEnd);

        String searchText = text == null || text.isBlank() ? null : text;
        String categoryIdsAsString = validator.toCommaSeparatedString(categoryIds);
        boolean onlyAvailableEvents = Boolean.TRUE.equals(onlyAvailable);
        EventSort effectiveSort = sort == null ? EventSort.EVENT_DATE : sort;

        List<EventShortDto> foundEvents;
        if (effectiveSort == EventSort.VIEWS) {
            List<Event> eventsForViewsSorting = eventRepository.findPublishedEventsForViewsSorting(searchText, categoryIdsAsString,
                    paid, rangeStart, rangeEnd, onlyAvailableEvents);
            foundEvents = toShortDtos(eventsForViewsSorting).stream()
                    .sorted(Comparator.comparing(EventShortDto::getViews).reversed()
                            .thenComparing(EventShortDto::getId))
                    .skip(offset)
                    .limit(limit)
                    .toList();
        } else {
            List<Event> eventsByDate = eventRepository.findPublishedEvents(searchText, categoryIdsAsString, paid,
                    rangeStart, rangeEnd, onlyAvailableEvents, offset, limit);
            foundEvents = toShortDtos(eventsByDate);
        }
        log.info("Найдено опубликованных событий - {}", foundEvents.size());
        eventStat.sendHit(endpointPath, clientIp);
        return foundEvents;
    }

    public EventFullDto getPublishedEvent(Long eventId, String clientIp, String endpointPath) {
        Event event = entityFinder.findOrThrow(eventRepository.findByIdAndState(eventId, EventState.PUBLISHED), Event.class, eventId);
        EventFullDto eventFullDto = toFullDto(event);
        eventStat.sendHit(endpointPath, clientIp);
        log.info("Опубликованное событие с id - {} получено", eventId);
        return eventFullDto;
    }

    public List<EventShortDto> getUserEvents(Long userId, int offset, int limit) {
        validator.validatePagination(offset, limit);
        entityFinder.findOrThrow(userRepository, userId, User.class);
        List<EventShortDto> result = toShortDtos(eventRepository.findUserEvents(userId, offset, limit));
        log.info("Найдено событий пользователя с id - {}, в кол-ве {} шт.", userId, result.size());
        return result;
    }

    public EventFullDto getUserEvent(Long userId, Long eventId) {
        EventFullDto result = toFullDto(findUserEvent(userId, eventId));
        log.info("Событие с id - {} пользователя с id - {}, получено", eventId, userId);
        return result;
    }

    @Transactional
    public EventFullDto createEvent(Long userId, NewEventDto request) {
        User initiator = entityFinder.findOrThrow(userRepository, userId, User.class);
        if (request.getCategory() == null) {
            throw new BadRequestException("Категория не может быть пустой.");
        }
        Category category = resolveCategory(request.getCategory());
        validator.validateEventDateForCreate(request.getEventDate());

        Event savedEvent = eventRepository.save(eventMapper.toEvent(request, category, initiator));
        log.info("Создано событие с id - {}", savedEvent.getId());
        return eventMapper.toFullDto(savedEvent, 0L, 0L);
    }

    @Transactional
    public EventFullDto updateUserEvent(Long userId, Long eventId, UpdateEventUserRequest request) {
        Event event = findUserEvent(userId, eventId);

        if (event.getState() == EventState.PUBLISHED) {
            throw new ConflictException("Изменить можно только неопубликованные или отменённые события");
        }
        validator.validateEventDateForUpdate(request.getEventDate(), 2, "Дата события должна быть как" +
                " минимум через 2 часа от текущего момента");

        Category category = resolveCategory(request.getCategory());
        eventMapper.updateFromUser(request, event, category);
        Event savedEvent = eventRepository.save(event);
        EventFullDto result = toFullDto(savedEvent);
        log.info("Событие с id - {} изменено пользователем с id - {}", eventId, userId);
        return result;
    }

    public List<ParticipationRequestDto> getEventParticipants(Long userId, Long eventId) {
        findUserEvent(userId, eventId);
        List<ParticipationRequestDto> result = requestMapper.toDtoList(requestRepository.findAllByEventId(eventId));
        log.info("Найдено заявок на событие с id - {}, в кол-ве {} шт.", eventId, result.size());
        return result;
    }

    @Transactional
    public EventRequestStatusUpdateResult updateRequestsStatus(Long userId, Long eventId, EventRequestStatusUpdateRequest request) {
        Event event = findUserEvent(userId, eventId);

        RequestStatus newStatus = request.getStatus();
        if (newStatus != RequestStatus.CONFIRMED && newStatus != RequestStatus.REJECTED) {
            throw new BadRequestException("Статус запроса должен быть CONFIRMED или REJECTED");
        }
        List<Long> requestIds = request.getRequestIds();
        if (requestIds == null || requestIds.isEmpty()) {
            throw new BadRequestException("Id запросов не должны быть пустыми");
        }

        List<Request> selectedRequests = requestRepository.findAllByEventIdAndIdIn(eventId, requestIds);
        if (selectedRequests.size() != requestIds.size()) {
            throw new NotFoundException("Запрос не найден");
        }
        for (Request selectedRequest : selectedRequests) {
            if (selectedRequest.getStatus() != RequestStatus.PENDING) {
                throw new ConflictException("Запрос должен иметь статус PENDING");
            }
        }

        if (newStatus == RequestStatus.REJECTED) {
            selectedRequests.forEach(selectedRequest -> selectedRequest.setStatus(RequestStatus.REJECTED));
            requestRepository.saveAll(selectedRequests);
            log.info("Отклонены заявки события c  id - {} в количестве - {}", eventId, selectedRequests.size());
            return requestMapper.toUpdateResult(List.of(), selectedRequests);
        }

        long confirmedRequests = countConfirmedRequests(eventId);
        int participantLimit = event.getParticipantLimit();
        if (participantLimit > 0 && confirmedRequests + selectedRequests.size() > participantLimit) {
            throw new ConflictException("Лимит участников достигнут");
        }

        selectedRequests.forEach(selectedRequest -> selectedRequest.setStatus(RequestStatus.CONFIRMED));
        requestRepository.saveAll(selectedRequests);

        List<Request> rejectedRequests = new ArrayList<>();
        if (participantLimit > 0 && confirmedRequests + selectedRequests.size() == participantLimit) {
            Set<Long> selectedRequestIds = selectedRequests.stream()
                    .map(Request::getId)
                    .collect(Collectors.toSet());
            for (Request pendingRequest : requestRepository.findAllByEventIdAndStatus(eventId, RequestStatus.PENDING)) {
                if (!selectedRequestIds.contains(pendingRequest.getId())) {
                    pendingRequest.setStatus(RequestStatus.REJECTED);
                    rejectedRequests.add(pendingRequest);
                }
            }
            requestRepository.saveAll(rejectedRequests);
        }

        log.info("Подтверждены заявки события c id - {} в количестве - {}", eventId, selectedRequests.size());
        return requestMapper.toUpdateResult(selectedRequests, rejectedRequests);
    }

    public List<EventFullDto> getAdminEvents(List<Long> userIds, List<EventState> states, List<Long> categoryIds,
                                             LocalDateTime rangeStart, LocalDateTime rangeEnd, int offset, int limit) {
        validator.validatePagination(offset, limit);
        validator.validateDateRange(rangeStart, rangeEnd);

        List<Event> foundEvents = eventRepository.findEventsByAdminFilters(
                validator.toCommaSeparatedString(userIds),
                validator.toCommaSeparatedString(states),
                validator.toCommaSeparatedString(categoryIds),
                rangeStart, rangeEnd, offset, limit);
        if (foundEvents.isEmpty()) {
            return List.of();
        }

        Map<Long, Long> viewsByEventId = eventStat.getViewsByEvents(foundEvents);
        Map<Long, Long> confirmedByEventId = countConfirmedRequestsForEvents(foundEvents);
        List<EventFullDto> result = foundEvents.stream()
                .map(event -> eventMapper.toFullDto(event, confirmedByEventId.getOrDefault(event.getId(), 0L),
                        viewsByEventId.getOrDefault(event.getId(), 0L)))
                .toList();
        log.info("Найдено событий администратором в кол-ве - {} шт.", result.size());
        return result;
    }

    @Transactional
    public EventFullDto updateEventByAdmin(Long eventId, UpdateEventAdminRequest request) {
        Event event = entityFinder.findOrThrow(eventRepository, eventId, Event.class);

        if (request.getStateAction() == AdminState.PUBLISH_EVENT && event.getState() != EventState.PENDING) {
            throw new ConflictException("Невозможно опубликовать событие c неподходящим статусом " + event.getState());
        }
        if (request.getStateAction() == AdminState.REJECT_EVENT && event.getState() == EventState.PUBLISHED) {
            throw new ConflictException("Невозможно отклонить событие c неподходящим статусом " + event.getState());
        }
        if (request.getStateAction() == AdminState.PUBLISH_EVENT) {
            LocalDateTime resultingEventDate = request.getEventDate() == null
                    ? event.getEventDate()
                    : request.getEventDate();
            validator.validateEventDateForPublish(resultingEventDate,
                    "Начало события должно быть как минимум через 1 час после публикации.");
        } else {
            validator.validateEventDateNotInPast(request.getEventDate());
        }

        Category category = resolveCategory(request.getCategory());
        eventMapper.updateFromAdmin(request, event, category);
        Event savedEvent = eventRepository.save(event);
        EventFullDto result = toFullDto(savedEvent);
        log.info("Событие с id - {} изменено администратором, статус - {}", eventId, savedEvent.getState());
        return result;
    }

    public List<EventShortDto> toShortDtos(List<Event> events) {
        if (events.isEmpty()) {
            return List.of();
        }
        Map<Long, Long> viewsByEventId = eventStat.getViewsByEvents(events);
        Map<Long, Long> confirmedByEventId = countConfirmedRequestsForEvents(events);
        return events.stream()
                .map(event -> eventMapper.toShortDto(
                        event,
                        confirmedByEventId.getOrDefault(event.getId(), 0L),
                        viewsByEventId.getOrDefault(event.getId(), 0L)))
                .toList();
    }

    private Map<Long, Long> countConfirmedRequestsForEvents(List<Event> events) {
        List<Long> eventIds = events.stream().map(Event::getId).toList();
        Map<Long, Long> confirmedByEventId = new HashMap<>();
        for (Object[] row : requestRepository.countByEventIdsAndStatus(eventIds, RequestStatus.CONFIRMED.name())) {
            confirmedByEventId.put((Long) row[0], (Long) row[1]);
        }
        return confirmedByEventId;
    }

    private EventFullDto toFullDto(Event event) {
        Map<Long, Long> viewsByEventId = eventStat.getViewsByEvents(List.of(event));
        return eventMapper.toFullDto(event, countConfirmedRequests(event.getId()), viewsByEventId.getOrDefault(event.getId(),
                0L));
    }

    private long countConfirmedRequests(Long eventId) {
        return requestRepository.countByEventIdAndStatus(eventId, RequestStatus.CONFIRMED);
    }

    private Event findUserEvent(Long userId, Long eventId) {
        entityFinder.findOrThrow(userRepository, userId, User.class);
        return entityFinder.findOrThrow(eventRepository.findByIdAndInitiatorId(eventId, userId), Event.class, eventId);
    }

    private Category resolveCategory(Long categoryId) {
        return categoryId == null
                ? null
                : entityFinder.findOrThrow(categoriesRepository, categoryId, Category.class);
    }
}
