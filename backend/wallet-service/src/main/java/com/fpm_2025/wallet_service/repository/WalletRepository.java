package com.fpm_2025.wallet_service.repository;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import com.fpm_2025.wallet_service.entity.WalletEntity;
import com.fpm2025.domain.enums.WalletType;
import java.util.Optional;

public interface WalletRepository extends JpaRepository<WalletEntity, Long>{
	Optional<WalletEntity> findByUserIdAndId(Long userId, Long id);
    List<WalletEntity> findByUserId(Long userId);
    List<WalletEntity>findActiveWalletsByUserId(Long userId);
    boolean existsByUserIdAndName(Long userId, String name);
    List<WalletEntity> findByUserIdAndType(Long userId,WalletType type);
    Optional<WalletEntity> findOneByUserIdAndType(Long userId, WalletType type);
    Optional<WalletEntity> findByIdAndUserId(Long id,Long userId);

    // Khoa dong vi khi cap nhat so du de 2 giao dich dong thoi khong ghi de nhau (lost update)
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("SELECT w FROM WalletEntity w WHERE w.id = :id")
    Optional<WalletEntity> findByIdForUpdate(@org.springframework.data.repository.query.Param("id") Long id);
    BigDecimal getTotalBalanceByUserId(Long userId);
    long countByUserId(Long userId);
    List<WalletEntity> findByFamilyId(Long familyId);
}
