package ru.practicum.event;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import ru.practicum.HitDto;
import ru.practicum.HitStatDto;
import ru.practicum.StatsClient;
import ru.practicum.event.model.Event;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class EventStat {
    private static final String APP_NAME = "ewm-main-service";

    private final StatsClient statsClient;

    public Map<Long, Long> getViewsByEvents(List<Event> events) {
        List<String> uris = events.stream()
                .map(event -> "/events/" + event.getId())
                .distinct()
                .toList();
        List<HitStatDto> stats;
        try {
            stats = statsClient.getStats(LocalDateTime.of(2000, 1, 1, 0, 0),
                    LocalDateTime.now().plusMinutes(1), uris, true);
        } catch (RestClientException exception) {
            log.warn("Сервис статистики недоступен: {}", exception.getMessage());
            return Map.of();
        }

        Map<String, Long> hitsByUri = new HashMap<>();
        for (HitStatDto stat : stats) {
            hitsByUri.merge(stat.getUri(), stat.getHits() == null ? 0L : stat.getHits(), Long::sum);
        }

        Map<Long, Long> viewsByEventId = new HashMap<>();
        for (Event event : events) {
            viewsByEventId.put(event.getId(), hitsByUri.getOrDefault("/events/" + event.getId(), 0L));
        }
        return viewsByEventId;
    }

    public void sendHit(String endpointPath, String clientIp) {
        HitDto hit = new HitDto();
        hit.setApp(APP_NAME);
        hit.setUri(endpointPath);
        hit.setIp(clientIp);
        hit.setTimestamp(LocalDateTime.now());
        try {
            statsClient.saveHit(hit);
            log.info("Отправлен хит: uri={}, ip={}", endpointPath, clientIp);
        } catch (RestClientException exception) {
            log.warn("Не удалось отправить хит в сервис статистики: {}", exception.getMessage());
        }
    }
}
