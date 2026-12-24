package ru.practicum.category;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.practicum.category.model.Category;

import java.util.List;

public interface CategoriesRepository extends JpaRepository<Category, Long> {

    long countByName(String name);

    long countByNameAndIdNot(String name, Long id);

    @Query(value = "SELECT c.* FROM categories c ORDER BY c.id LIMIT :size OFFSET :from", nativeQuery = true)
    List<Category> findCategories(@Param("from") int from, @Param("size") int size);
}
