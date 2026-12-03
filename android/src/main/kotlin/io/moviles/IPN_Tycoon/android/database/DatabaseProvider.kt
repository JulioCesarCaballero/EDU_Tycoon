package io.moviles.IPN_Tycoon.android.database

import android.content.Context
import androidx.room.Room

object DatabaseProvider {
    private var db: AppDatabase? = null

    fun getDatabase(context: Context): AppDatabase {
        return db ?: synchronized(this) {
            val instance = Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "ipn_tycoon_db"
            )
                .addMigrations(MIGRACION_4_5, MIGRACION_5_6)
                // Solo las versiones previas a la publicación se recrean desde cero
                .fallbackToDestructiveMigrationFrom(1, 2, 3)
                .build()
            db = instance
            instance
        }
    }
}
