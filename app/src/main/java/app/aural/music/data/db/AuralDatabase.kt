package app.aural.music.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SongEntity::class,
        SongOverrideEntity::class,
        SongStatEntity::class,
        PlayHistoryEntity::class,
        PlaylistEntity::class,
        PlaylistSongEntity::class,
        ExcludedFolderEntity::class,
        LyricsOverrideEntity::class,
        CustomEqPresetEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AuralDatabase : RoomDatabase() {
    abstract fun dao(): AuralDao

    companion object {
        @Volatile
        private var INSTANCE: AuralDatabase? = null

        fun getInstance(context: Context): AuralDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AuralDatabase::class.java,
                    "aural_music.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
