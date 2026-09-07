package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val colorHex: String,
    val iconName: String,
    val sortOrder: Int = 0,
    val isDefault: Boolean = false,
    val isArchived: Boolean = false
) {
    companion object {
        fun defaultCategories(): List<CategoryEntity> = listOf(
            CategoryEntity(
                name = "University",
                colorHex = "#4F46E5", // Indigo
                iconName = "school",
                sortOrder = 0,
                isDefault = true
            ),
            CategoryEntity(
                name = "Home",
                colorHex = "#059669", // Emerald
                iconName = "home",
                sortOrder = 1,
                isDefault = true
            ),
            CategoryEntity(
                name = "Workplace",
                colorHex = "#D97706", // Amber
                iconName = "work",
                sortOrder = 2,
                isDefault = true
            )
        )
    }
}
