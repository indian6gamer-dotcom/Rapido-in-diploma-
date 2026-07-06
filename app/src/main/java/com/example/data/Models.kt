package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "walkers")
data class Walker(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val avatarColorHex: String, // High-contrast avatar colors
    val rating: Float,
    val trips: Int,
    val expectedRate: Double, // Expected price range (e.g. per hour)
    val bio: String,
    val tags: String, // Comma separated values (e.g., "Silent, Pet Friendly, Fast")
    val isAvailable: Boolean = true,
    val currentLat: Double, // Mock latitude offset for map canvas
    val currentLng: Double  // Mock longitude offset for map canvas
) {
    fun getTagList(): List<String> {
        return if (tags.isEmpty()) emptyList() else tags.split(",").map { it.trim() }
    }
}

@Entity(tableName = "bookings")
data class Booking(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val walkerId: Int,
    val walkerName: String,
    val meetupPoint: String,
    val destination: String,
    val status: String, // "PENDING", "ACCEPTED", "ONGOING", "COMPLETED", "CANCELLED"
    val userPrice: Double,
    val durationMinutes: Int,
    val timestamp: Long = System.currentTimeMillis(),
    val rating: Int = 0, // Out of 5 stars
    val review: String = ""
)

@Entity(tableName = "user_profiles")
data class UserProfile(
    @PrimaryKey val id: Int = 1, // Single-user profile
    val name: String = "John Doe",
    val phoneNumber: String = "+1 (555) 019-2834",
    val isWalker: Boolean = false, // Double-sided app toggle
    val walkerRate: Double = 120.0,
    val walkerBio: String = "Love fast-paced evening strolls around Central Park. Fluent in Tech Talk & Philosophy.",
    val walkerTags: String = "Fast, Deep Conversations, Evening Walks"
)
