package com.fpm2025.domain.dto.request;

import com.fpm2025.domain.enums.CategoryType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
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
public class UpdateTransactionRequest implements Serializable {
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    @Digits(integer = 13, fraction = 2, message = "Amount must have at most 2 decimal places")
    private BigDecimal amount;
    private String currency;
    private CategoryType type;
    private Long categoryId;
    private LocalDateTime transactionDate;
    private String description;
    private String note;
    private String location;
    private Boolean isRecurring;
    /** SHARED | PRIVATE | TOTAL_ONLY. Null = giu nguyen. */
    private String visibility;
}
