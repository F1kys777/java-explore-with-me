package ru.practicum.user;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.exception.ConflictException;
import ru.practicum.user.dto.NewUserRequest;
import ru.practicum.user.dto.UserDto;
import ru.practicum.user.mapper.UserMapper;
import ru.practicum.user.model.User;
import ru.practicum.validation.EntityFinder;
import ru.practicum.validation.Validator;

import java.util.List;


@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class UserService {
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final Validator validator;
    private final EntityFinder entityFinder;

    public List<UserDto> getUsers(List<Long> userIds, int offset, int limit) {
        validator.validatePagination(offset, limit);
        String userIdsAsString = validator.toCommaSeparatedString(userIds);
        List<UserDto> result = userRepository.findUsers(userIdsAsString, offset, limit).stream()
                .map(userMapper::toDto)
                .toList();
        log.info("Найдено пользователей - {}", result.size());
        return result;
    }

    @Transactional
    public UserDto createUser(NewUserRequest request) {
        if (userRepository.countByEmail(request.getEmail()) > 0) {
            throw new ConflictException("Пользователь с email - " + request.getEmail() + " уже существует!");
        }
        User savedUser = userRepository.save(userMapper.toUser(request));
        log.info("Создан пользователь с  id - {}", savedUser.getId());
        return userMapper.toDto(savedUser);
    }

    @Transactional
    public void deleteUser(Long userId) {
        entityFinder.findOrThrow(userRepository, userId, User.class);
        userRepository.deleteById(userId);
        log.info("Удалён пользователь с  id - {}", userId);
    }
}
