package com.example.data

import kotlinx.coroutines.flow.Flow

class WalkRepository(private val db: AppDatabase) {
    val allWalkers: Flow<List<Walker>> = db.walkerDao().getAllWalkers()
    val allBookings: Flow<List<Booking>> = db.bookingDao().getAllBookings()
    val activeBooking: Flow<Booking?> = db.bookingDao().getActiveBooking()
    val userProfile: Flow<UserProfile?> = db.userProfileDao().getUserProfile()

    fun getWalkerById(id: Int): Flow<Walker?> {
        return db.walkerDao().getWalkerById(id)
    }

    suspend fun insertWalker(walker: Walker) {
        db.walkerDao().insertWalker(walker)
    }

    suspend fun updateWalkerAvailability(id: Int, isAvailable: Boolean) {
        db.walkerDao().updateWalkerAvailability(id, isAvailable)
    }

    suspend fun createBooking(booking: Booking): Long {
        return db.bookingDao().insertBooking(booking)
    }

    suspend fun updateBookingStatus(id: Int, status: String) {
        db.bookingDao().updateBookingStatus(id, status)
    }

    suspend fun completeBooking(id: Int, rating: Int, review: String) {
        db.bookingDao().completeBooking(id, rating, review, "COMPLETED")
    }

    suspend fun deleteBooking(id: Int) {
        db.bookingDao().deleteBookingById(id)
    }

    suspend fun saveUserProfile(profile: UserProfile) {
        db.userProfileDao().insertUserProfile(profile)
    }
}
