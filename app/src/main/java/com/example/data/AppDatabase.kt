package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Dao
interface WalkerDao {
    @Query("SELECT * FROM walkers ORDER BY id ASC")
    fun getAllWalkers(): Flow<List<Walker>>

    @Query("SELECT * FROM walkers WHERE id = :id")
    fun getWalkerById(id: Int): Flow<Walker?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWalker(walker: Walker)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWalkers(walkers: List<Walker>)

    @Query("UPDATE walkers SET isAvailable = :isAvailable WHERE id = :id")
    suspend fun updateWalkerAvailability(id: Int, isAvailable: Boolean)
}

@Dao
interface BookingDao {
    @Query("SELECT * FROM bookings ORDER BY timestamp DESC")
    fun getAllBookings(): Flow<List<Booking>>

    @Query("SELECT * FROM bookings WHERE id = :id")
    fun getBookingById(id: Int): Flow<Booking?>

    @Query("SELECT * FROM bookings WHERE status IN ('PENDING', 'ACCEPTED', 'ONGOING') LIMIT 1")
    fun getActiveBooking(): Flow<Booking?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooking(booking: Booking): Long

    @Query("UPDATE bookings SET status = :status WHERE id = :id")
    suspend fun updateBookingStatus(id: Int, status: String)

    @Query("UPDATE bookings SET status = :status, rating = :rating, review = :review WHERE id = :id")
    suspend fun completeBooking(id: Int, rating: Int, review: String, status: String = "COMPLETED")

    @Query("DELETE FROM bookings WHERE id = :id")
    suspend fun deleteBookingById(id: Int)
}

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profiles WHERE id = 1 LIMIT 1")
    fun getUserProfile(): Flow<UserProfile?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserProfile(profile: UserProfile)
}

@Database(entities = [Walker::class, Booking::class, UserProfile::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun walkerDao(): WalkerDao
    abstract fun bookingDao(): BookingDao
    abstract fun userProfileDao(): UserProfileDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "rapido_walk_database"
                )
                .addCallback(DatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateDatabase(database.walkerDao(), database.userProfileDao())
                }
            }
        }

        suspend fun populateDatabase(walkerDao: WalkerDao, profileDao: UserProfileDao) {
            // Seed Profile
            profileDao.insertUserProfile(UserProfile())

            // Seed Walkers with nice positions relative to center of custom map canvas
            val seedWalkers = listOf(
                Walker(
                    id = 1,
                    name = "Aarav Sharma",
                    avatarColorHex = "#FFFFD100", // Yellow
                    rating = 4.9f,
                    trips = 142,
                    expectedRate = 180.0,
                    bio = "A passionate storyteller and university senior. Love strolling through the city while discussing history, philosophy, or movies. Ready to walk at your pace!",
                    tags = "Deep Talk, Slow Paced, Pet Friendly",
                    currentLat = -0.04,
                    currentLng = 0.05
                ),
                Walker(
                    id = 2,
                    name = "Priya Patel",
                    avatarColorHex = "#FF453A", // Red
                    rating = 4.8f,
                    trips = 88,
                    expectedRate = 150.0,
                    bio = "Need an active fitness buddy? I will help you hit your steps or run. I'm a silent companion if you just want to clear your head in focus mode.",
                    tags = "Silent Walker, Fitness, Fast Paced",
                    currentLat = 0.06,
                    currentLng = -0.02
                ),
                Walker(
                    id = 3,
                    name = "Dev Malhotra",
                    avatarColorHex = "#0A84FF", // Blue
                    rating = 4.7f,
                    trips = 115,
                    expectedRate = 120.0,
                    bio = "Local explorer and street food enthusiast! I know the best hidden spots for hot tea and sunset views. Walks with me are full of laughter.",
                    tags = "Humorous, Casual Stroll, Food Guide",
                    currentLat = -0.05,
                    currentLng = -0.04
                ),
                Walker(
                    id = 4,
                    name = "Ananya Sen",
                    avatarColorHex = "#30D158", // Green
                    rating = 5.0f,
                    trips = 204,
                    expectedRate = 220.0,
                    bio = "Amateur photographer and architecture lover. I can take great aesthetic pictures of you for your social media and guide you through historical lanes.",
                    tags = "Photography, Architectural Guide, Slow Paced",
                    currentLat = 0.03,
                    currentLng = 0.04
                ),
                Walker(
                    id = 5,
                    name = "Kabir Mehta",
                    avatarColorHex = "#BF5AF2", // Purple
                    rating = 4.6f,
                    trips = 62,
                    expectedRate = 100.0,
                    bio = "Relaxed dog-lover and calm companion. Perfect if you are feeling overwhelmed and just need a friendly person to walk side-by-side with.",
                    tags = "Dog Walking, Casual Stroll, Supportive",
                    currentLat = -0.01,
                    currentLng = -0.05
                )
            )
            walkerDao.insertWalkers(seedWalkers)
        }
    }
}
