package com.axondragonscale.wallmatic.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.axondragonscale.wallmatic.BuildConfig
import com.axondragonscale.wallmatic.database.WallmaticDatabase.Companion.DB_VERSION
import com.axondragonscale.wallmatic.database.dao.WallmaticDao
import com.axondragonscale.wallmatic.database.entity.Album
import com.axondragonscale.wallmatic.database.entity.Folder
import com.axondragonscale.wallmatic.database.entity.Wallpaper

/**
 * Created by Ronak Harkhani on 23/06/24
 */
@Database(
    entities = [
        Album::class,
        Folder::class,
        Wallpaper::class,
    ],
    exportSchema = true,
    version = DB_VERSION,
)
abstract class WallmaticDatabase : RoomDatabase() {

    companion object {
        const val DB_NAME = "WallmaticDatabase"
        const val DB_VERSION = 1

        /** Must be called only once; call it from DI. */
        fun create(appContext: Context): WallmaticDatabase =
            Room.databaseBuilder(
                context = appContext,
                klass = WallmaticDatabase::class.java,
                name = DB_NAME,
            ).apply {
                // Dev installs may sit on an older schema; release builds must never wipe user data.
                if (BuildConfig.DEBUG) fallbackToDestructiveMigration(dropAllTables = true)
            }.build()
    }

    abstract fun dao(): WallmaticDao
}
