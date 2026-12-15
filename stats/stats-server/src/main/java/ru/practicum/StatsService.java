package ru.practicum;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.model.Hit;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class StatsService {
    private final StatsRepository repository;

    @Transactional
    public void save(HitDto dto) {
        log.info("StatsService: method save, HitDto - {}", dto);
        Hit hit = new Hit();
        hit.setApp(dto.getApp());
        hit.setUri(dto.getUri());
        hit.setIp(dto.getIp());
        hit.setTimestamp(dto.getTimestamp());
        repository.save(hit);
        log.info("StatsService: method save, Hit - {}", hit);
    }

    @Transactional(readOnly = true)
    public List<HitStatDto> getStats(LocalDateTime start,
                                     LocalDateTime end,
                                     List<String> uris,
                                     boolean unique) {
        log.info("StatsService: method getStats");
        if (start.isAfter(end)) {
            throw new IllegalArgumentException("Дата начала не может быть позже даты конца");
        }

        List<Object[]> rows;
        if (uris == null || uris.isEmpty()) {
            rows = unique
                    ? repository.getUniqueStats(start, end)
                    : repository.getStats(start, end);
        } else {
            rows = unique
                    ? repository.getUniqueStatsByUris(start, end, uris)
                    : repository.getStatsByUris(start, end, uris);
        }

        List<HitStatDto> result = rows.stream()
                .map(this::toDto)
                .toList();

        log.info("StatsService: getStats result - {}", result);
        return result;
    }


    private HitStatDto toDto(Object[] row) {
        HitStatDto dto = new HitStatDto();
        dto.setApp((String) row[0]);
        dto.setUri((String) row[1]);
        dto.setHits(((Number) row[2]).longValue());
        return dto;
    }
}
