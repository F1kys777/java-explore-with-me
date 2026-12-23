package ru.practicum.compilation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.compilation.dto.CompilationDto;
import ru.practicum.compilation.dto.NewCompilationDto;
import ru.practicum.compilation.dto.UpdateCompilationRequest;
import ru.practicum.compilation.mapper.CompilationMapper;
import ru.practicum.compilation.model.Compilation;
import ru.practicum.event.EventRepository;
import ru.practicum.event.EventService;
import ru.practicum.event.model.Event;
import ru.practicum.exception.NotFoundException;
import ru.practicum.validation.EntityFinder;
import ru.practicum.validation.Validator;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class CompilationService {
    private final CompilationRepository compilationRepository;
    private final EventRepository eventRepository;
    private final CompilationMapper compilationMapper;
    private final EventService eventService;
    private final Validator validator;
    private final EntityFinder entityFinder;

    public List<CompilationDto> getCompilations(Boolean pinned, int offset, int limit) {
        validator.validatePagination(offset, limit);
        List<CompilationDto> result = compilationRepository.findCompilations(pinned, offset, limit).stream()
                .map(this::toDto)
                .toList();
        log.info("Найдено подборок - {} шт.", result.size());
        return result;
    }

    public CompilationDto getCompilation(Long compilationId) {
        CompilationDto result = toDto(entityFinder.findOrThrow(compilationRepository, compilationId, Compilation.class));
        log.info("Подборка с id - {} получена", compilationId);
        return result;
    }

    @Transactional
    public CompilationDto createCompilation(NewCompilationDto request) {
        List<Event> compilationEvents = loadEvents(request.getEvents());
        Compilation savedCompilation = compilationRepository.save(compilationMapper.toCompilation(request, compilationEvents));
        log.info("Создана подборка c id - {}", savedCompilation.getId());
        return compilationMapper.toDto(savedCompilation, eventService.toShortDtos(compilationEvents));
    }

    @Transactional
    public CompilationDto updateCompilation(Long compilationId, UpdateCompilationRequest request) {
        Compilation compilation = entityFinder.findOrThrow(compilationRepository, compilationId, Compilation.class);
        List<Event> compilationEvents = request.getEvents() == null ? null : loadEvents(request.getEvents());
        compilationMapper.update(request, compilation, compilationEvents);
        Compilation savedCompilation = compilationRepository.save(compilation);

        List<Event> resultEvents = compilationEvents != null
                ? compilationEvents
                : eventRepository.findEventsByCompilationId(compilationId);
        log.info("Изменена подборка c id - {}", compilationId);
        return compilationMapper.toDto(savedCompilation, eventService.toShortDtos(resultEvents));
    }

    @Transactional
    public void deleteCompilation(Long compilationId) {
        entityFinder.findOrThrow(compilationRepository, compilationId, Compilation.class);
        compilationRepository.deleteById(compilationId);
        log.info("Удалена подборка c id - {}", compilationId);
    }

    private CompilationDto toDto(Compilation compilation) {
        List<Event> compilationEvents = eventRepository.findEventsByCompilationId(compilation.getId());
        return compilationMapper.toDto(compilation, eventService.toShortDtos(compilationEvents));
    }

    private List<Event> loadEvents(List<Long> eventIds) {
        if (eventIds == null || eventIds.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> uniqueEventIds = new ArrayList<>(new LinkedHashSet<>(eventIds));
        List<Event> foundEvents = eventRepository.findAllById(uniqueEventIds);
        if (foundEvents.size() != uniqueEventIds.size()) {
            Set<Long> foundEventIds = foundEvents.stream().map(Event::getId).collect(Collectors.toSet());
            Long missingEventId = uniqueEventIds.stream()
                    .filter(eventId -> !foundEventIds.contains(eventId))
                    .findFirst()
                    .orElse(null);
            throw new NotFoundException("Event c id - " + missingEventId + " не найден.");
        }
        return foundEvents;
    }
}
