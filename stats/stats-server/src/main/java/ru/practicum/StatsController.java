package ru.practicum;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequiredArgsConstructor
@Slf4j
public class StatsController {
    private final StatsService statService;

    @PostMapping("/hit")
    @ResponseStatus(HttpStatus.CREATED)
    public void create(@Valid @RequestBody HitDto hitDto) {
        log.info("StatsController: method create, hitDto - {}", hitDto);
        statService.save(hitDto);
    }

    @GetMapping("/stats")
    public List<HitStatDto> getStats(
            @RequestParam("start")
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime start,

            @RequestParam("end")
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime end,

            @RequestParam(value = "uris", required = false) List<String> uris,

            @RequestParam(value = "unique", defaultValue = "false") boolean unique) {
        log.info("StatsController: method getStats, start - {}, end - {}, uris - {}, unique - {}", start,end,uris,unique);
        return statService.getStats(start, end, uris, unique);
    }
}
