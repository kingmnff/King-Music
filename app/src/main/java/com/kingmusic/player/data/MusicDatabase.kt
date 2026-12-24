package com.kingmusic.player.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SongOverride::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        WaveformEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class MusicDatabase : RoomDatabase() {

    abstract fun musicDao(): MusicDao

    companion object {
        private const val NAME = "king_music.db"

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `waveforms` (" +
                        "`songId` INTEGER NOT NULL, `frameMs` INTEGER NOT NULL, " +
                        "`rms` BLOB NOT NULL, `bass` BLOB NOT NULL, PRIMARY KEY(`songId`))"
                )
            }
        }

        @Volatile
        private var instance: MusicDatabase? = null

        fun build(context: Context): MusicDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MusicDatabase::class.java,
                    NAME
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
    }
}
