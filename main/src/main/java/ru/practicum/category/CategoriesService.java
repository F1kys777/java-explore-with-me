package ru.practicum.category;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.category.dto.CategoryDto;
import ru.practicum.category.dto.NewCategoryDto;
import ru.practicum.category.mapper.CategoryMapper;
import ru.practicum.category.model.Category;
import ru.practicum.event.EventRepository;
import ru.practicum.exception.ConflictException;
import ru.practicum.validation.EntityFinder;
import ru.practicum.validation.Validator;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class CategoriesService {
    private final CategoriesRepository categoriesRepository;
    private final EventRepository eventRepository;
    private final CategoryMapper categoryMapper;
    private final EntityFinder entityFinder;
    private final Validator validator;

    public List<CategoryDto> getCategories(int offset, int limit) {
        validator.validatePagination(offset, limit);
        List<CategoryDto> result = categoriesRepository.findCategories(offset, limit).stream()
                .map(categoryMapper::toDto)
                .toList();
        log.info("Найдено категорий - {} шт.", result.size());
        return result;
    }

    public CategoryDto getCategory(Long categoryId) {
        CategoryDto result = categoryMapper.toDto(entityFinder.findOrThrow(categoriesRepository, categoryId, Category.class));
        log.info("Категория с id - {} получена", categoryId);
        return result;
    }

    @Transactional
    public CategoryDto createCategory(NewCategoryDto request) {
        if (categoriesRepository.countByName(request.getName()) > 0) {
            throw new ConflictException("Категория с названием - " + request.getName() + " уже существует");
        }
        Category savedCategory = categoriesRepository.save(categoryMapper.toCategory(request));
        log.info("Создана категория id - {}", savedCategory.getId());
        return categoryMapper.toDto(savedCategory);
    }

    @Transactional
    public CategoryDto updateCategory(Long categoryId, CategoryDto request) {
        Category category = entityFinder.findOrThrow(categoriesRepository, categoryId, Category.class);
        if (request.getName() != null && categoriesRepository.countByNameAndIdNot(request.getName(), categoryId) > 0) {
            throw new ConflictException("Категория с названием - " + request.getName() + " уже существует");
        }
        if (request.getName() != null) {
            category.setName(request.getName());
        }
        log.info("Изменена категория с id - {}", categoryId);
        return categoryMapper.toDto(categoriesRepository.save(category));
    }

    @Transactional
    public void deleteCategory(Long categoryId) {
        entityFinder.findOrThrow(categoriesRepository, categoryId, Category.class);
        if (eventRepository.countByCategoryId(categoryId) > 0) {
            throw new ConflictException("Категория с id - " + categoryId + " используется событиями");
        }
        categoriesRepository.deleteById(categoryId);
        log.info("Удалена категория id - {}", categoryId);
    }
}
