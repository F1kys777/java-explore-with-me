package ru.practicum.compilation;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.practicum.compilation.model.Compilation;

import java.util.List;

public interface CompilationRepository extends JpaRepository<Compilation, Long> {

    @Query(value = "SELECT c.* FROM compilations c WHERE (CAST(:pinned AS boolean) IS NULL " +
            "OR c.pinned = CAST(:pinned AS boolean)) ORDER BY c.id LIMIT :size OFFSET :from", nativeQuery = true)
    List<Compilation> findCompilations(@Param("pinned") Boolean pinned, @Param("from") int from, @Param("size") int size);
}
