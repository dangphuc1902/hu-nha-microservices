package com.fpm_2025.wallet_service.repository;

import com.fpm_2025.wallet_service.entity.CategoryEntity;
import com.fpm2025.domain.enums.CategoryType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryRepository extends JpaRepository<CategoryEntity, Long> {

    Optional<CategoryEntity> findByName(String name);

    // Moi user thay danh muc he thong (userId null) va danh muc cua chinh minh
    @Query("SELECT c FROM CategoryEntity c WHERE c.userId IS NULL OR c.userId = :userId")
    List<CategoryEntity> findVisible(@Param("userId") Long userId);

    @Query("SELECT c FROM CategoryEntity c WHERE (c.userId IS NULL OR c.userId = :userId) AND c.type = :type")
    List<CategoryEntity> findVisibleByType(@Param("userId") Long userId, @Param("type") CategoryType type);

    @Query("SELECT c FROM CategoryEntity c WHERE (c.userId IS NULL OR c.userId = :userId) AND c.parentId IS NULL")
    List<CategoryEntity> findVisibleRoots(@Param("userId") Long userId);

    @Query("SELECT c FROM CategoryEntity c WHERE (c.userId IS NULL OR c.userId = :userId) AND c.parentId IS NULL AND c.type = :type")
    List<CategoryEntity> findVisibleRootsByType(@Param("userId") Long userId, @Param("type") CategoryType type);

    @Query("SELECT c FROM CategoryEntity c WHERE (c.userId IS NULL OR c.userId = :userId) AND c.parentId = :parentId")
    List<CategoryEntity> findVisibleChildren(@Param("userId") Long userId, @Param("parentId") Long parentId);

    @Query("SELECT c FROM CategoryEntity c WHERE (c.userId IS NULL OR c.userId = :userId) AND c.id = :id")
    Optional<CategoryEntity> findVisibleById(@Param("userId") Long userId, @Param("id") Long id);

    @Query("SELECT COUNT(c) > 0 FROM CategoryEntity c WHERE (c.userId IS NULL OR c.userId = :userId) AND c.name = :name")
    boolean existsVisibleByName(@Param("userId") Long userId, @Param("name") String name);
}
