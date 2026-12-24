package ru.practicum.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.practicum.user.model.User;

import java.util.List;

public interface UserRepository extends JpaRepository<User, Long> {

    long countByEmail(String email);

    @Query(value = "SELECT u.* FROM users u WHERE (CAST(:ids AS text) IS NULL " +
            "OR u.id = ANY(CAST(string_to_array(CAST(:ids AS text), ',') AS bigint[]))) ORDER BY u.id LIMIT :size OFFSET :from",
            nativeQuery = true)
    List<User> findUsers(@Param("ids") String ids, @Param("from") int from, @Param("size") int size);
}
