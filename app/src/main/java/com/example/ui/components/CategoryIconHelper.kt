package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

object CategoryIconHelper {

    fun getIcon(name: String): ImageVector {
        return when (name.lowercase()) {
            "school" -> Icons.Default.School
            "home" -> Icons.Default.Home
            "work" -> Icons.Default.Work
            "fitness", "health" -> Icons.Default.FitnessCenter
            "palette", "art" -> Icons.Default.Palette
            "shopping", "cart" -> Icons.Default.ShoppingCart
            "code", "dev" -> Icons.Default.Code
            "heart", "love" -> Icons.Default.Favorite
            "book", "read" -> Icons.Default.Book
            "travel", "flight" -> Icons.Default.Flight
            "star" -> Icons.Default.Star
            "sparkle", "ai" -> Icons.Default.AutoAwesome
            else -> Icons.Default.Folder
        }
    }

    val AVAILABLE_ICONS = listOf(
        "school" to "University",
        "home" to "Home",
        "work" to "Workplace",
        "fitness" to "Health & Fitness",
        "shopping" to "Shopping & Errands",
        "code" to "Projects & Code",
        "palette" to "Creativity",
        "book" to "Reading & Study",
        "heart" to "Personal",
        "travel" to "Travel",
        "folder" to "General List"
    )

    val PRESET_COLORS = listOf(
        "#4F46E5", // Indigo (University)
        "#059669", // Emerald (Home)
        "#D97706", // Amber (Workplace)
        "#2563EB", // Royal Blue
        "#7C3AED", // Violet
        "#DB2777", // Rose
        "#DC2626", // Red
        "#0284C7", // Sky Blue
        "#0D9488", // Teal
        "#64748B"  // Slate
    )

    fun parseColor(hex: String, fallback: Color = Color(0xFF2563EB)): Color {
        return try {
            val clean = hex.removePrefix("#")
            if (clean.length == 6) {
                Color(android.graphics.Color.parseColor("#$clean"))
            } else if (clean.length == 8) {
                Color(android.graphics.Color.parseColor("#$clean"))
            } else {
                fallback
            }
        } catch (e: Exception) {
            fallback
        }
    }
}
