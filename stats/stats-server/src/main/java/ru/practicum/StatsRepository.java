package ru.practicum;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.practicum.model.Hit;

import java.time.LocalDateTime;
import java.util.List;

public interface StatsRepository extends JpaRepository<Hit, Long> {
    @Query(value = """
            SELECT app, uri, COUNT(*) AS hits
            FROM endpoint_hits
            WHERE timestamp BETWEEN :start AND :end
            GROUP BY app, uri
            ORDER BY hits DESC
            """, nativeQuery = true)
    List<Object[]> getStats(@Param("start") LocalDateTime start,
                            @Param("end") LocalDateTime end);

    @Query(value = """
            SELECT app, uri, COUNT(*) AS hits
            FROM endpoint_hits
            WHERE timestamp BETWEEN :start AND :end
              AND uri IN (:uris)
            GROUP BY app, uri
            ORDER BY hits DESC
            """, nativeQuery = true)
    List<Object[]> getStatsByUris(@Param("start") LocalDateTime start,
                                  @Param("end") LocalDateTime end,
                                  @Param("uris") List<String> uris);

    @Query(value = """
            SELECT app, uri, COUNT(DISTINCT ip) AS hits
            FROM endpoint_hits
            WHERE timestamp BETWEEN :start AND :end
            GROUP BY app, uri
            ORDER BY hits DESC
            """, nativeQuery = true)
    List<Object[]> getUniqueStats(@Param("start") LocalDateTime start,
                                  @Param("end") LocalDateTime end);

    @Query(value = """
            SELECT app, uri, COUNT(DISTINCT ip) AS hits
            FROM endpoint_hits
            WHERE timestamp BETWEEN :start AND :end
              AND uri IN (:uris)
            GROUP BY app, uri
            ORDER BY hits DESC
            """, nativeQuery = true)
    List<Object[]> getUniqueStatsByUris(@Param("start") LocalDateTime start,
                                        @Param("end") LocalDateTime end,
                                        @Param("uris") List<String> uris);
}
