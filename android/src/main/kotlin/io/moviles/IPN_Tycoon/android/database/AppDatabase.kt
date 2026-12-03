package io.moviles.IPN_Tycoon.android.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import io.moviles.IPN_Tycoon.data.local.daos.EscuelaDao
import io.moviles.IPN_Tycoon.data.local.entities.EscuelaEntity

@Database(entities = [EscuelaEntity::class], version = 6, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun escuelaDao(): EscuelaDao
}

/** v5: guarda la reputación por decisiones y el avance de producción sin borrar partidas. */
val MIGRACION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE escuelas ADD COLUMN reputacionBonus INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE escuelas ADD COLUMN produccionJson TEXT NOT NULL DEFAULT ''")
    }
}

/** v6: guarda el avance de los logros de cada partida. */
val MIGRACION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE escuelas ADD COLUMN logrosJson TEXT NOT NULL DEFAULT ''")
    }
}
