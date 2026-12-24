package ru.practicum.validation;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Component;
import ru.practicum.exception.NotFoundException;

import java.util.Optional;

@Component
public class EntityFinder {

    public <T> T findOrThrow(JpaRepository<T, Long> repository, Long entityId, Class<T> entityType) {
        return repository.findById(entityId)
                .orElseThrow(() -> new NotFoundException(
                        entityType.getSimpleName() + " с id=" + entityId + " не найден."));
    }

    public <T> T findOrThrow(Optional<T> entity, Class<T> entityType, Long entityId) {
        return entity.orElseThrow(() -> new NotFoundException(
                entityType.getSimpleName() + " с id=" + entityId + " не найден."));
    }
}