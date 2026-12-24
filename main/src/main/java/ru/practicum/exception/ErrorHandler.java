package ru.practicum.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;

@Slf4j
@RestControllerAdvice
public class ErrorHandler {
    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiError handleNotFound(NotFoundException exception) {
        log.warn("Объект не найден: {}", exception.getMessage());
        return build(HttpStatus.NOT_FOUND, "The required object was not found.", exception.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiError handleConflict(ConflictException exception) {
        log.warn("Конфликт: {}", exception.getMessage());
        return build(HttpStatus.CONFLICT, "For the requested operation the conditions are not met.",
                exception.getMessage());
    }

    @ExceptionHandler(BadRequestException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleBadRequest(BadRequestException exception) {
        log.warn("Некорректный запрос: {}", exception.getMessage());
        return build(HttpStatus.BAD_REQUEST, "Incorrectly made request.", exception.getMessage());
    }

    private ApiError build(HttpStatus status, String reason, String message) {
        ApiError apiError = new ApiError();
        apiError.setStatus(status.value() + " " + status.name());
        apiError.setReason(reason);
        apiError.setMessage(message);
        apiError.setTimestamp(LocalDateTime.now());
        return apiError;
    }
}