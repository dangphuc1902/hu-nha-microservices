package com.ptd.fpm_client.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "budgets")
data class Budget(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long? = null,
    val category: String,
    val limitAmount: Double,
    val spentAmount: Double = 0.0,
    val month: Int, // 1-12
    val year: Int,
    val thresholdAlert: Double = 0.8 // Default 80%
)
