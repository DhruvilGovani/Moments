package com.moments.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [AlbumEntity::class, MomentEntity::class],
    version = 1,
    exportSchema = false
)
abstract class MomentsDatabase : RoomDatabase() {
    abstract fun momentDao(): MomentDao

    companion object {
        @Volatile
        private var INSTANCE: MomentsDatabase? = null

        fun getInstance(context: Context): MomentsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MomentsDatabase::class.java,
                    "moments_creeper.db"
                ).build().also { INSTANCE = it }
            }
        }

        suspend fun seedIfEmpty(dao: MomentDao) {
            if (dao.getAlbumCount() > 0) return

            val baseTime = 1752500000000L
            val albums = listOf(
                AlbumEntity(
                    id = "munnar-monsoon",
                    title = "Monsoon in Munnar",
                    location = "Munnar, Kerala",
                    season = "July 2025",
                    subtitle = "Emerald tea terraces veiled in silver mist, cardamom rain on tin roofs, and winding hillside paths.",
                    createdAt = baseTime
                ),
                AlbumEntity(
                    id = "kyoto-autumn",
                    title = "Kyoto Autumn",
                    location = "Arashiyama & Higashiyama",
                    season = "November 2025",
                    subtitle = "Crimson maple leaves drifting onto moss gardens, wooden temple eaves, and quiet morning walks.",
                    createdAt = baseTime + 1000L
                ),
                AlbumEntity(
                    id = "golden-coast",
                    title = "Golden Hour Coast",
                    location = "Big Sur & Highway 1",
                    season = "August 2025",
                    subtitle = "Salt air through rolled-down windows, wild coastal cliffs, and honeyed Pacific sunsets.",
                    createdAt = baseTime + 2000L
                )
            )

            val moments = listOf(
                MomentEntity("m1", "munnar-monsoon", "First Mist Over Kolukkumalai", "July 14 • 06:15 AM", "Clouds drifted straight through the tea ridges before sunrise, turning every leaf into silver.", "https://images.unsplash.com/photo-1593693397690-362cb9666fc2?auto=format&fit=crop&w=1100&q=85", 0),
                MomentEntity("m2", "munnar-monsoon", "Raindrops on Wild Ferns", "July 14 • 11:30 AM", "A sudden downpour caught us along the forest trail; the scent of wet earth filled the air.", "https://images.unsplash.com/photo-1518531933037-91b2f5f229cc?auto=format&fit=crop&w=1100&q=85", 1),
                MomentEntity("m3", "munnar-monsoon", "Cardamom Chai Stop", "July 15 • 04:20 PM", "Warm brass tumblers of spiced tea at a roadside wooden shack.", "https://images.unsplash.com/photo-1544787219-7f47ccb76574?auto=format&fit=crop&w=1100&q=85", 2),
                MomentEntity("m4", "munnar-monsoon", "Silver Cascade Valley", "July 16 • 09:50 AM", "Monsoon streams carving bright white ribbons down the dark granite cliffs.", "https://images.unsplash.com/photo-1432405972618-c60b0225b8f9?auto=format&fit=crop&w=1100&q=85", 3),
                MomentEntity("m5", "munnar-monsoon", "Twilight Lanterns in the Estate", "July 16 • 06:45 PM", "Warm amber lights flickered across the old planter bungalows.", "https://images.unsplash.com/photo-1506744038136-46273834b3fb?auto=format&fit=crop&w=1100&q=85", 4),

                MomentEntity("k1", "kyoto-autumn", "Dawn at Kiyomizu Slope", "Nov 12 • 06:40 AM", "Empty stone lanes washed in soft amber light before the morning temple bells.", "https://images.unsplash.com/photo-1493976040374-85c8e12f0c0e?auto=format&fit=crop&w=1100&q=85", 0),
                MomentEntity("k2", "kyoto-autumn", "Crimson Momiji Reflection", "Nov 13 • 10:15 AM", "Fallen maple leaves floating like tiny red boats across the koi pond.", "https://images.unsplash.com/photo-1503899036084-c55cdd92da26?auto=format&fit=crop&w=1100&q=85", 1),
                MomentEntity("k3", "kyoto-autumn", "Whispers in the Bamboo Grove", "Nov 14 • 07:30 AM", "Tall green stalks swaying gently in the crisp autumn breeze.", "https://images.unsplash.com/photo-1545569341-9eb8b30979d9?auto=format&fit=crop&w=1100&q=85", 2),
                MomentEntity("k4", "kyoto-autumn", "Paper Lanterns at Dusk", "Nov 14 • 05:55 PM", "Warm paper lanterns flickering on along Pontocho alley.", "https://images.unsplash.com/photo-1528360983277-13d401cdc186?auto=format&fit=crop&w=1100&q=85", 3),
                MomentEntity("k5", "kyoto-autumn", "Matcha & Moss Courtyard", "Nov 15 • 02:10 PM", "Cedar shadows lengthening across raked white gravel.", "https://images.unsplash.com/photo-1528164344705-47542687000d?auto=format&fit=crop&w=1100&q=85", 4),

                MomentEntity("c1", "golden-coast", "Low Tide Mirrors", "Aug 18 • 04:45 PM", "Glassy ribbons of sand reflecting the late afternoon sky.", "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?auto=format&fit=crop&w=1100&q=85", 0),
                MomentEntity("c2", "golden-coast", "Cliffs Above Bixby", "Aug 19 • 01:20 PM", "Wild sagebrush clinging to rugged sea cliffs above turquoise surf.", "https://images.unsplash.com/photo-1519046904884-53103b34b206?auto=format&fit=crop&w=1100&q=85", 1),
                MomentEntity("c3", "golden-coast", "Open Asphalt Toward Dusk", "Aug 20 • 06:40 PM", "Windows down and miles of winding coastal highway ahead.", "https://images.unsplash.com/photo-1469854523086-cc02fe5d8800?auto=format&fit=crop&w=1100&q=85", 2),
                MomentEntity("c4", "golden-coast", "Amber Wildflower Meadow", "Aug 21 • 07:10 PM", "The final twenty minutes of sunlight turned coastal grasses into gold.", "https://images.unsplash.com/photo-1500917293891-ef795e70e1f6?auto=format&fit=crop&w=1100&q=85", 3),
                MomentEntity("c5", "golden-coast", "Bonfire Under First Stars", "Aug 21 • 08:50 PM", "Driftwood sparks rising into the cool sea breeze.", "https://images.unsplash.com/photo-1475924156734-496f6cac6ec1?auto=format&fit=crop&w=1100&q=85", 4)
            )

            albums.forEach { dao.insertAlbum(it) }
            dao.insertMoments(moments)
        }
    }
}
