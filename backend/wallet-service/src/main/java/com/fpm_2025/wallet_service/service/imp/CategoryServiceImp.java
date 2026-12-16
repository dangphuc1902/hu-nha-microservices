package com.fpm_2025.wallet_service.service.imp;

import com.fpm2025.domain.dto.response.CategoryResponse;
import com.fpm2025.domain.enums.CategoryType;
import com.fpm_2025.wallet_service.dto.payload.request.CreateCategoryRequest;

import java.util.List;

public interface CategoryServiceImp {
    CategoryResponse createCategory(Long userId, CreateCategoryRequest request);
    List<CategoryResponse> getAllCategories(Long userId);
    List<CategoryResponse> getCategoriesByType(Long userId, CategoryType type);
    List<CategoryResponse> getRootCategories(Long userId);
    List<CategoryResponse> getRootCategoriesByType(Long userId, CategoryType type);
    CategoryResponse getCategoryById(Long userId, Long id);
    CategoryResponse getCategoryWithChildren(Long userId, Long id);
    List<CategoryResponse> getSubCategories(Long userId, Long parentId);
    void deleteCategory(Long userId, Long id);
}
