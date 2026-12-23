package ru.practicum.request;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.event.EventRepository;
import ru.practicum.event.model.Event;
import ru.practicum.event.model.EventState;
import ru.practicum.exception.ConflictException;
import ru.practicum.request.dto.ParticipationRequestDto;
import ru.practicum.request.mapper.RequestMapper;
import ru.practicum.request.model.Request;
import ru.practicum.request.model.RequestStatus;
import ru.practicum.user.UserRepository;
import ru.practicum.user.model.User;
import ru.practicum.validation.EntityFinder;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class RequestService {
    private final RequestRepository requestRepository;
    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final RequestMapper requestMapper;
    private final EntityFinder entityFinder;

    public List<ParticipationRequestDto> getUserRequests(Long userId) {
        entityFinder.findOrThrow(userRepository, userId, User.class);
        List<ParticipationRequestDto> result = requestMapper.toDtoList(requestRepository.findAllByRequesterId(userId));
        log.info("Найдено заявок пользователя с id - {}, в кол-ве {} шт.", userId, result.size());
        return result;
    }

    @Transactional
    public ParticipationRequestDto createRequest(Long userId, Long eventId) throws ConflictException {
        User requester = entityFinder.findOrThrow(userRepository, userId, User.class);
        Event event = entityFinder.findOrThrow(eventRepository, eventId, Event.class);

        if (event.getInitiator().getId().equals(userId)) {
            throw new ConflictException("Инициатор не может добавить запрос к собственному событию");
        }
        if (event.getState() != EventState.PUBLISHED) {
            throw new ConflictException("Невозможно принять участие в неопубликованном мероприятии");
        }
        if (requestRepository.countByEventIdAndRequesterId(eventId, userId) > 0) {
            throw new ConflictException("Запрос уже существует");
        }

        int participantLimit = event.getParticipantLimit();
        if (participantLimit > 0) {
            long confirmedRequests = requestRepository.countByEventIdAndStatus(eventId, RequestStatus.CONFIRMED);
            if (confirmedRequests >= participantLimit) {
                throw new ConflictException("Достигнут лимит участников!");
            }
        }

        Request newRequest = requestMapper.toRequest(event, requester);
        boolean requiresConfirmation = event.getRequestModeration() && participantLimit > 0;
        newRequest.setStatus(requiresConfirmation ? RequestStatus.PENDING : RequestStatus.CONFIRMED);

        Request savedRequest = requestRepository.save(newRequest);
        log.info("Создана заявка с id - {} на событие id - {}", savedRequest.getId(), eventId);
        return requestMapper.toDto(savedRequest);
    }

    @Transactional
    public ParticipationRequestDto cancelRequest(Long userId, Long requestId) {
        Request request = entityFinder.findOrThrow(requestRepository.findByIdAndRequesterId(requestId, userId), Request.class, requestId);
        request.setStatus(RequestStatus.CANCELED);
        ParticipationRequestDto canceledRequest = requestMapper.toDto(requestRepository.save(request));
        log.info("Отменена заявка с id - {}", requestId);
        return canceledRequest;
    }
}