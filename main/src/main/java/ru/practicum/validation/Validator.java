package ru.practicum.validation;

import org.springframework.stereotype.Component;
import ru.practicum.exception.BadRequestException;
import ru.practicum.exception.ConflictException;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.stream.Collectors;

@Component
public class Validator {

    public void validatePagination(int offset, int limit) {
        if (offset < 0 || limit <= 0) {
            throw new BadRequestException("Параметры не могут быть равны 0 или быть отрицательными");
        }
    }

    public void validateDateRange(LocalDateTime rangeStart, LocalDateTime rangeEnd) {
        if (rangeStart != null && rangeEnd != null && rangeStart.isAfter(rangeEnd)) {
            throw new BadRequestException("Начало диапазона должно быть до его конца");
        }
    }

    public String toCommaSeparatedString(Collection<?> values) {
        if (values == null || values.isEmpty()) {
            return null;
        }
        return values.stream()
                .map(Object::toString)
                .collect(Collectors.joining(","));
    }

    public void validateEventDateForCreate(LocalDateTime eventDate) {
        if (eventDate == null || eventDate.isBefore(LocalDateTime.now().plusHours(2))) {
            throw new BadRequestException("Дата должна быть как минимум через 2 часа от текущего момента");
        }
    }

    public void validateEventDateForUpdate(LocalDateTime eventDate, int hours, String message) {
        if (eventDate != null && eventDate.isBefore(LocalDateTime.now().plusHours(hours))) {
            throw new BadRequestException(message);
        }
    }

    public void validateEventDateForPublish(LocalDateTime eventDate, String message) {
        if (eventDate != null && eventDate.isBefore(LocalDateTime.now().plusHours(1))) {
            throw new ConflictException(message);
        }
    }

    public void validateEventDateNotInPast(LocalDateTime eventDate) {
        if (eventDate != null && eventDate.isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Дата события не может быть в прошлом");
        }
    }
}
