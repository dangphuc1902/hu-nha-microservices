package com.fpm_2025.wallet_service.service;

import com.fpm2025.domain.dto.response.CategoryResponse;
import com.fpm2025.domain.enums.CategoryType;
import com.fpm_2025.wallet_service.entity.CategoryEntity;
import com.fpm_2025.wallet_service.exception.ResourceNotFoundException;
import com.fpm_2025.wallet_service.exception.DuplicateResourceException;
import com.fpm_2025.wallet_service.dto.payload.request.CreateCategoryRequest;
import com.fpm_2025.wallet_service.repository.CategoryRepository;
import com.fpm_2025.wallet_service.service.imp.CategoryServiceImp;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class CategoryService implements CategoryServiceImp {

    private final CategoryRepository categoryRepository;
    private final Logger logger = LoggerFactory.getLogger(CategoryService.class);

    @Override
    @Transactional
    public CategoryResponse createCategory(Long userId, CreateCategoryRequest request) {
        logger.info("Creating new category: {}", request.getName());

        if (categoryRepository.existsVisibleByName(userId, request.getName())) {
            throw new DuplicateResourceException("Category with name '" + request.getName() + "' already exists");
        }

        Integer depth = 1;
        if (request.getParentId() != null) {
            CategoryEntity parent = categoryRepository.findVisibleById(userId, request.getParentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Parent category not found with id: " + request.getParentId()));

            if (!parent.getType().equals(request.getType())) {
                throw new IllegalArgumentException("Parent and child categories must have the same type");
            }

            if (parent.getDepth() + 1 > 3) {
                throw new RuntimeException("Category depth exceeded");
            }
            depth = parent.getDepth() + 1;
        }

        CategoryEntity category = CategoryEntity.builder()
                .name(request.getName())
                .userId(userId)
                .parentId(request.getParentId())
                .iconPath(request.getIconPath())
                .type(request.getType())
                .depth(depth)
                .build();

        CategoryEntity savedCategory = categoryRepository.save(category);
        logger.info("Category created successfully with id: {}", savedCategory.getId());

        return mapToResponse(savedCategory);
    }

    @Override
    public List<CategoryResponse> getAllCategories(Long userId) {
        logger.info("Fetching all categories");
        List<CategoryEntity> categories = categoryRepository.findVisible(userId);
        return categories.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<CategoryResponse> getCategoriesByType(Long userId, CategoryType type) {
        logger.info("Fetching categories by type: {}", type);
        List<CategoryEntity> categories = categoryRepository.findVisibleByType(userId, type);
        return categories.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<CategoryResponse> getRootCategories(Long userId) {
        logger.info("Fetching root categories");
        List<CategoryEntity> categories = categoryRepository.findVisibleRoots(userId);
        return categories.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<CategoryResponse> getRootCategoriesByType(Long userId, CategoryType type) {
        logger.info("Fetching root categories by type: {}", type);
        List<CategoryEntity> categories = categoryRepository.findVisibleRootsByType(userId, type);
        return categories.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public CategoryResponse getCategoryById(Long userId, Long id) {
        logger.info("Fetching category with id: {}", id);
        CategoryEntity category = categoryRepository.findVisibleById(userId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));
        return mapToResponse(category);
    }

    @Override
    public CategoryResponse getCategoryWithChildren(Long userId, Long id) {
        logger.info("Fetching category with children, id: {}", id);
        CategoryEntity category = categoryRepository.findVisibleById(userId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));
        return mapToResponseWithChildren(category, categoryRepository.findVisibleChildren(userId, id));
    }

    @Override
    public List<CategoryResponse> getSubCategories(Long userId, Long parentId) {
        logger.info("Fetching sub-categories for parent id: {}", parentId);

        if (categoryRepository.findVisibleById(userId, parentId).isEmpty()) {
            throw new ResourceNotFoundException("Parent category not found with id: " + parentId);
        }

        List<CategoryEntity> subCategories = categoryRepository.findVisibleChildren(userId, parentId);
        return subCategories.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteCategory(Long userId, Long id) {
        logger.info("Deleting category with id: {}", id);

        CategoryEntity category = categoryRepository.findVisibleById(userId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));

        if (category.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "System categories cannot be deleted");
        }

        List<CategoryEntity> children = categoryRepository.findVisibleChildren(userId, id);
        if (!children.isEmpty()) {
            throw new IllegalStateException("Cannot delete category with sub-categories. Delete sub-categories first.");
        }

        categoryRepository.delete(category);
        logger.info("Category deleted successfully with id: {}", id);
    }

    private CategoryResponse mapToResponse(CategoryEntity entity) {
        return CategoryResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .parentId(entity.getParentId())
                .userId(entity.getUserId())
                .iconPath(entity.getIconPath())
                .type(entity.getType())
                .children(Collections.emptyList())
                .build();
    }

    private CategoryResponse mapToResponseWithChildren(CategoryEntity entity, List<CategoryEntity> childEntities) {
        List<CategoryResponse> children = childEntities.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

        return CategoryResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .parentId(entity.getParentId())
                .userId(entity.getUserId())
                .iconPath(entity.getIconPath())
                .type(entity.getType())
                .children(children)
                .build();
    }
}
