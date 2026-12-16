package com.fpm_2025.wallet_service.service;

import com.fpm2025.domain.dto.response.CategoryResponse;
import com.fpm2025.domain.enums.CategoryType;
import com.fpm_2025.wallet_service.dto.payload.request.CreateCategoryRequest;
import com.fpm_2025.wallet_service.entity.CategoryEntity;
import com.fpm_2025.wallet_service.exception.ResourceNotFoundException;
import com.fpm_2025.wallet_service.repository.CategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import(CategoryService.class)
class CategoryServiceTest {

    private static final Long AN = 1L;
    private static final Long BINH = 2L;

    @Autowired private CategoryService categoryService;
    @Autowired private CategoryRepository categoryRepository;

    private Long systemId;
    private Long ofAnId;

    @BeforeEach
    void setUp() {
        categoryRepository.deleteAll();
        systemId = save("An uong", null);
        ofAnId = save("Nuoi meo", AN);
    }

    private Long save(String name, Long userId) {
        return categoryRepository.save(CategoryEntity.builder().name(name).userId(userId).type(CategoryType.EXPENSE).build()).getId();
    }

    @Test
    void userSeesSystemCategoriesAndOwnOnesOnly() {
        assertThat(categoryService.getAllCategories(AN)).extracting(CategoryResponse::getId)
                .containsExactlyInAnyOrder(systemId, ofAnId);
        assertThat(categoryService.getAllCategories(BINH)).extracting(CategoryResponse::getId)
                .containsExactly(systemId);
    }

    @Test
    void systemCategoryCannotBeDeleted() {
        assertThatThrownBy(() -> categoryService.deleteCategory(AN, systemId))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
        assertThat(categoryRepository.existsById(systemId)).isTrue();
    }

    @Test
    void onlyOwnerCanDeleteOwnCategory() {
        assertThatThrownBy(() -> categoryService.deleteCategory(BINH, ofAnId)).isInstanceOf(ResourceNotFoundException.class);
        assertThat(categoryRepository.existsById(ofAnId)).isTrue();

        categoryService.deleteCategory(AN, ofAnId);
        assertThat(categoryRepository.existsById(ofAnId)).isFalse();
    }

    @Test
    void createdCategoryBelongsToItsCreator() {
        CreateCategoryRequest request = new CreateCategoryRequest();
        request.setName("Nuoi meo"); // trung ten voi danh muc cua An nhung Binh khong bi chan
        request.setType(CategoryType.EXPENSE);

        assertThat(categoryService.createCategory(BINH, request).getUserId()).isEqualTo(BINH);
    }
}
