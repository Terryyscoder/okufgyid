package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "catalog_items",
    indices = [
        Index(value = ["userId", "name"]),
        Index(value = ["userId", "code"]),
        Index(value = ["userId", "languageTag"])
    ]
)
data class CatalogItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val name: String,
    val normalizedName: String,
    val code: String = "",
    val languageTag: String = "ENGLISH", // HINDI, ENGLISH, HINGLISH
    val unit: String = "pcs",
    val salePrice: Double = 0.0,
    val purchasePrice: Double? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
)
