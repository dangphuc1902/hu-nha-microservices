package com.fpm2025.domain.dto.response;

import com.fpm2025.domain.enums.CategoryType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionResponse implements Serializable {
    private Long id;
    private Long userId;
    private Long walletId;
    private String walletName;
    private Long categoryId;
    private String categoryName;
    private String categoryIcon;
    private String categoryColor;
    private BigDecimal amount;
    private String currency;
    private CategoryType type;
    private String description;
    private String note;
    private String location;
    private Boolean isRecurring;
    private LocalDateTime transactionDate;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    /** SHARED | PRIVATE | TOTAL_ONLY */
    private String visibility;
    /** MANUAL | BANK_AUTO */
    private String source;
    /** Null = giao dich tu ghi chua duoc nguoi dung xac nhan */
    private LocalDateTime confirmedAt;
}
